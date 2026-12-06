import * as THREE from 'three';
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js';
import type { JointState } from './motionMath';
import { MUSCLE_INFO } from './muscleMeta';
import {
  applyJointDrives,
  collectBones,
  DEFAULT_JOINT_DRIVES,
  getWristWorld,
  loadGltf,
  normalizeHumanScale,
  printBoneNames,
  setExternalLayerVisibility,
  setExternalOpacity,
  tagMeshesForPick,
  type JointDrive
} from './gltfRig';

const DEG = Math.PI / 180;

/** 骨骼色 / 躯干色（略偏暖，更像「人体」剪影） */
const COL_PELVIS = 0x94a3b8;
const COL_TORSO = 0xb8c0cc;
const COL_LIMB = 0xc8d0da;
const COL_JOINT = 0x7c8aa0;

/** 沿 +Y 的肢体（髋/膝），上端为枢轴，整体向下伸 */
function verticalLimbMesh(len: number, color: number, rTop = 0.06, rBot = 0.048) {
  const g = new THREE.CylinderGeometry(rTop, rBot, len, 14);
  const m = new THREE.MeshStandardMaterial({ color, metalness: 0.12, roughness: 0.55 });
  const mesh = new THREE.Mesh(g, m);
  mesh.castShadow = true;
  mesh.position.y = -len / 2;
  return mesh;
}

/** T 姿：沿 +X 水平伸出（左上肢肩 → 肘 → 手） */
function horizontalLimbMesh(len: number, color: number) {
  const g = new THREE.CylinderGeometry(0.048, 0.056, len, 14);
  const m = new THREE.MeshStandardMaterial({ color, metalness: 0.12, roughness: 0.55 });
  const mesh = new THREE.Mesh(g, m);
  mesh.castShadow = true;
  mesh.rotation.z = Math.PI / 2;
  mesh.position.x = len / 2;
  return mesh;
}

/** 右上肢：沿 -X 伸出（不要再对整个 Group 使用 rotation.y=π，否则圆柱会与法线/躯干 occlusion 异常） */
function horizontalLimbMeshRight(len: number, color: number) {
  const g = new THREE.CylinderGeometry(0.048, 0.056, len, 14);
  const m = new THREE.MeshStandardMaterial({ color, metalness: 0.12, roughness: 0.55 });
  const mesh = new THREE.Mesh(g, m);
  mesh.castShadow = true;
  mesh.rotation.z = Math.PI / 2;
  mesh.rotation.y = Math.PI;
  mesh.position.x = -len / 2;
  return mesh;
}

function jointSphere(r: number, color = COL_JOINT) {
  const g = new THREE.SphereGeometry(r, 14, 12);
  const m = new THREE.MeshStandardMaterial({ color, metalness: 0.2, roughness: 0.45 });
  const mesh = new THREE.Mesh(g, m);
  mesh.castShadow = true;
  return mesh;
}

function muscleMesh(w: number, h: number, d: number, color: number, muscleId: string) {
  const g = new THREE.BoxGeometry(w, h, d, 1, 1, 1);
  const m = new THREE.MeshStandardMaterial({
    color,
    metalness: 0.12,
    roughness: 0.42,
    emissive: new THREE.Color(0x102030),
    emissiveIntensity: 0.12
  });
  const mesh = new THREE.Mesh(g, m);
  mesh.castShadow = true;
  mesh.userData.muscleId = muscleId;
  mesh.userData.selectable = true;
  return mesh;
}

export class RigScene {
  scene: THREE.Scene;
  camera: THREE.PerspectiveCamera;
  renderer: THREE.WebGLRenderer;
  controls: OrbitControls;
  root: THREE.Group;
  /** 程序骨架整组（切换 GLB 时隐藏） */
  proceduralGroup: THREE.Group;

  upperArmL: THREE.Group;
  forearmL: THREE.Group;
  upperArmR: THREE.Group;
  forearmR: THREE.Group;
  thighL: THREE.Group;
  shinL: THREE.Group;
  thighR: THREE.Group;
  shinR: THREE.Group;
  chest: THREE.Group;

  muscleMeshes = new Map<string, THREE.Mesh>();
  /** 程序骨架肌肉的引用，切回程序模式时恢复拾取 */
  private proceduralMuscleMeshes = new Map<string, THREE.Mesh>();
  trajectory: THREE.Line | null = null;

  /** 外部 glTF 根节点 */
  externalRoot: THREE.Object3D | null = null;
  gltfBoneMap = new Map<string, THREE.Bone>();
  /** 可在加载后替换为与你模型一致的驱动表 */
  jointDrives: Record<string, JointDrive> = { ...DEFAULT_JOINT_DRIVES };

  private raycaster = new THREE.Raycaster();
  private pointer = new THREE.Vector2();
  constructor(container: HTMLElement) {
    const w = container.clientWidth || 800;
    const h = container.clientHeight || 600;

    this.scene = new THREE.Scene();
    this.scene.background = new THREE.Color(0x0a0e17);

    this.camera = new THREE.PerspectiveCamera(42, w / Math.max(h, 1), 0.1, 200);
    this.camera.position.set(1.6, 1.4, 2.4);

    this.renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
    this.renderer.setSize(w, h);
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    this.renderer.shadowMap.enabled = true;
    container.appendChild(this.renderer.domElement);

    this.controls = new OrbitControls(this.camera, this.renderer.domElement);
    this.controls.target.set(0, 1.02, 0);
    this.controls.update();

    const hemi = new THREE.HemisphereLight(0x8fb8ff, 0x080d14, 0.85);
    this.scene.add(hemi);
    const dir = new THREE.DirectionalLight(0xffffff, 1.1);
    dir.position.set(3, 6, 4);
    dir.castShadow = true;
    this.scene.add(dir);
    const rim = new THREE.PointLight(0x22d3ee, 0.35, 20);
    rim.position.set(-2, 2, -2);
    this.scene.add(rim);

    const grid = new THREE.GridHelper(6, 24, 0x1e3a5f, 0x0f172a);
    grid.position.y = 0;
    this.scene.add(grid);

    this.root = new THREE.Group();
    this.root.position.y = 0.02;
    this.scene.add(this.root);

    this.proceduralGroup = new THREE.Group();
    this.root.add(this.proceduralGroup);

    /* 成人简化比例，总高约 1.7m：脚近似在 y≈0，头顶约 1.68 */
    const UPPER_ARM = 0.3;
    const FOREARM = 0.27;
    const THIGH = 0.42;
    const SHIN = 0.36;

    const pelvis = new THREE.Group();
    pelvis.position.set(0, 0.92, 0);
    this.proceduralGroup.add(pelvis);

    const hipW = 0.32;
    const hipD = 0.22;
    const pelvisBox = new THREE.Mesh(
      new THREE.BoxGeometry(hipW, 0.11, hipD, 2, 1, 2),
      new THREE.MeshStandardMaterial({ color: COL_PELVIS, metalness: 0.1, roughness: 0.58 })
    );
    pelvisBox.castShadow = true;
    pelvisBox.position.set(0, 0, 0);
    pelvis.add(pelvisBox);

    const torso = new THREE.Group();
    torso.position.set(0, 0.055, 0);
    pelvis.add(torso);

    /* 腹部上缘与骨盆顶端对齐（torso 原点）；VerticalLimb 从 y=0 向下伸，不要再把胸廓整体上移，否则腰段会「镂空」 */
    const abdomen = verticalLimbMesh(0.2, COL_TORSO, 0.088, 0.078);
    torso.add(abdomen);

    const chestBlock = new THREE.Group();
    chestBlock.position.set(0, 0, 0);
    torso.add(chestBlock);

    const thorax = new THREE.Mesh(
      new THREE.CylinderGeometry(0.095, 0.1, 0.2, 18),
      new THREE.MeshStandardMaterial({ color: COL_TORSO, metalness: 0.1, roughness: 0.52 })
    );
    thorax.castShadow = true;
    thorax.position.set(0, 0.1, 0);
    chestBlock.add(thorax);

    this.chest = new THREE.Group();
    this.chest.position.set(0, 0.2, 0);
    chestBlock.add(this.chest);

    const shoulderY = 0.02;
    const shoulderX = 0.21;

    this.upperArmL = new THREE.Group();
    this.upperArmL.position.set(shoulderX, shoulderY, 0);
    this.chest.add(this.upperArmL);
    this.upperArmL.add(jointSphere(0.042));
    this.upperArmL.add(horizontalLimbMesh(UPPER_ARM, COL_LIMB));

    this.forearmL = new THREE.Group();
    this.forearmL.position.set(UPPER_ARM, 0, 0);
    this.upperArmL.add(this.forearmL);
    this.forearmL.add(horizontalLimbMesh(FOREARM, COL_LIMB));

    this.upperArmR = new THREE.Group();
    this.upperArmR.position.set(-shoulderX, shoulderY, 0);
    this.chest.add(this.upperArmR);
    this.upperArmR.add(jointSphere(0.042));
    this.upperArmR.add(horizontalLimbMeshRight(UPPER_ARM, COL_LIMB));

    this.forearmR = new THREE.Group();
    this.forearmR.position.set(-UPPER_ARM, 0, 0);
    this.upperArmR.add(this.forearmR);
    this.forearmR.add(horizontalLimbMeshRight(FOREARM, COL_LIMB));

    const neck = new THREE.Group();
    neck.position.set(0, 0.215, 0);
    chestBlock.add(neck);
    const neckMesh = verticalLimbMesh(0.1, COL_TORSO, 0.055, 0.06);
    neckMesh.position.y = -0.02;
    neck.add(neckMesh);

    const head = new THREE.Mesh(
      new THREE.SphereGeometry(0.1, 20, 16),
      new THREE.MeshStandardMaterial({ color: 0xd4c4b5, metalness: 0.08, roughness: 0.65 })
    );
    head.castShadow = true;
    head.position.set(0, 0.12, 0.01);
    neck.add(head);

    this.thighL = new THREE.Group();
    this.thighL.position.set(0.1, -0.06, 0.01);
    pelvis.add(this.thighL);
    this.thighL.add(jointSphere(0.045));
    this.thighL.add(verticalLimbMesh(THIGH, COL_LIMB, 0.065, 0.052));

    this.shinL = new THREE.Group();
    this.shinL.position.set(0, -THIGH, 0);
    this.thighL.add(this.shinL);
    this.shinL.add(verticalLimbMesh(SHIN, COL_LIMB, 0.052, 0.04));

    const footL = new THREE.Mesh(
      new THREE.BoxGeometry(0.1, 0.06, 0.22, 1, 1, 2),
      new THREE.MeshStandardMaterial({ color: COL_LIMB, metalness: 0.08, roughness: 0.55 })
    );
    footL.castShadow = true;
    footL.position.set(0, -SHIN - 0.03, 0.06);
    this.shinL.add(footL);

    this.thighR = new THREE.Group();
    this.thighR.position.set(-0.1, -0.06, 0.01);
    pelvis.add(this.thighR);
    this.thighR.add(jointSphere(0.045));
    this.thighR.add(verticalLimbMesh(THIGH, COL_LIMB, 0.065, 0.052));

    this.shinR = new THREE.Group();
    this.shinR.position.set(0, -THIGH, 0);
    this.thighR.add(this.shinR);
    this.shinR.add(verticalLimbMesh(SHIN, COL_LIMB, 0.052, 0.04));

    const footR = footL.clone();
    footR.position.set(0, -SHIN - 0.03, 0.06);
    this.shinR.add(footR);

    const bi = muscleMesh(0.1, 0.2, 0.1, 0xe8486b, 'biceps_L');
    bi.position.set(FOREARM * 0.22, 0.02, 0.07);
    this.forearmL.add(bi);
    this.muscleMeshes.set('biceps_L', bi);

    const tri = muscleMesh(0.11, 0.18, 0.08, 0xf472b6, 'triceps_L');
    tri.position.set(FOREARM * 0.18, 0.01, -0.09);
    this.forearmL.add(tri);
    this.muscleMeshes.set('triceps_L', tri);

    const del = muscleMesh(0.18, 0.11, 0.16, 0xea580c, 'deltoid_L');
    del.position.set(-0.04, 0.05, 0.05);
    this.upperArmL.add(del);
    this.muscleMeshes.set('deltoid_L', del);

    const rf = muscleMesh(0.12, 0.32, 0.1, 0x9333ea, 'rectus_femoris_L');
    rf.position.set(0.05, -THIGH * 0.35, 0.06);
    this.thighL.add(rf);
    this.muscleMeshes.set('rectus_femoris_L', rf);

    const gas = muscleMesh(0.1, 0.28, 0.1, 0x16a34a, 'gastrocnemius_L');
    gas.position.set(0.04, -SHIN * 0.35, -0.07);
    this.shinL.add(gas);
    this.muscleMeshes.set('gastrocnemius_L', gas);

    const biR = muscleMesh(0.1, 0.2, 0.1, 0xe8486b, 'biceps_R');
    biR.position.set(-FOREARM * 0.22, 0.02, 0.07);
    this.forearmR.add(biR);
    this.muscleMeshes.set('biceps_R', biR);

    const triR = muscleMesh(0.11, 0.18, 0.08, 0xf472b6, 'triceps_R');
    triR.position.set(-FOREARM * 0.18, 0.01, -0.09);
    this.forearmR.add(triR);
    this.muscleMeshes.set('triceps_R', triR);

    const delR = muscleMesh(0.18, 0.11, 0.16, 0xea580c, 'deltoid_R');
    delR.position.set(0.04, 0.05, 0.05);
    this.upperArmR.add(delR);
    this.muscleMeshes.set('deltoid_R', delR);

    const rfR = muscleMesh(0.12, 0.32, 0.1, 0x9333ea, 'rectus_femoris_R');
    rfR.position.set(-0.05, -THIGH * 0.35, 0.06);
    this.thighR.add(rfR);
    this.muscleMeshes.set('rectus_femoris_R', rfR);

    const gasR = muscleMesh(0.1, 0.28, 0.1, 0x16a34a, 'gastrocnemius_R');
    gasR.position.set(-0.04, -SHIN * 0.35, -0.07);
    this.shinR.add(gasR);
    this.muscleMeshes.set('gastrocnemius_R', gasR);

    this.proceduralMusclesBackup();

    window.addEventListener('resize', () => this.onResize(container));
  }

  private proceduralMusclesBackup() {
    this.proceduralMuscleMeshes.clear();
    this.muscleMeshes.forEach((mesh, id) => this.proceduralMuscleMeshes.set(id, mesh));
  }

  /** 加载真实人体 glb/gltf；失败会抛出错误 */
  async loadExternalGltf(url: string, options?: { targetHeight?: number; logBones?: boolean }) {
    const group = await loadGltf(url);
    if (this.externalRoot) {
      this.root.remove(this.externalRoot);
      this.externalRoot = null;
    }
    normalizeHumanScale(group, options?.targetHeight ?? 1.75);
    this.gltfBoneMap = collectBones(group);
    if (options?.logBones) printBoneNames(group);
    for (const b of this.gltfBoneMap.values()) {
      b.userData._rest = new THREE.Euler(b.rotation.x, b.rotation.y, b.rotation.z, b.rotation.order);
    }
    group.traverse((o) => {
      const m = o as THREE.Mesh;
      if (m.isMesh) m.castShadow = true;
    });
    this.externalRoot = group;
    this.root.add(group);
    this.proceduralGroup.visible = false;
    this.muscleMeshes.clear();
    tagMeshesForPick(group, this.muscleMeshes);
    if (this.muscleMeshes.size === 0) {
      group.traverse((o) => {
        const m = o as THREE.Mesh;
        if (!m.isMesh) return;
        const id = m.name || `pick_${this.muscleMeshes.size}`;
        m.userData.muscleId = id;
        m.userData.selectable = true;
        this.muscleMeshes.set(id, m);
      });
    }
  }

  clearExternalGltf() {
    if (this.externalRoot) {
      this.root.remove(this.externalRoot);
      this.externalRoot = null;
    }
    this.gltfBoneMap.clear();
    this.proceduralGroup.visible = true;
    this.muscleMeshes.clear();
    this.proceduralMuscleMeshes.forEach((mesh, id) => this.muscleMeshes.set(id, mesh));
  }

  get usingGltf() {
    return !!this.externalRoot;
  }

  onResize(container: HTMLElement) {
    const w = container.clientWidth;
    const h = container.clientHeight || 1;
    this.camera.aspect = w / h;
    this.camera.updateProjectionMatrix();
    this.renderer.setSize(w, h);
  }

  applyJoints(j: JointState) {
    if (this.externalRoot && this.gltfBoneMap.size) {
      for (const b of this.gltfBoneMap.values()) {
        const rest = b.userData._rest as THREE.Euler | undefined;
        if (rest) b.rotation.set(rest.x, rest.y, rest.z, rest.order);
      }
      applyJointDrives(this.gltfBoneMap, j, this.jointDrives);
      return;
    }

    const elbow_L = j.elbow_L ?? 0;
    const shoulder_L = j.shoulder_L ?? 0;
    const elbow_R = j.elbow_R ?? 0;
    const shoulder_R = j.shoulder_R ?? 0;
    const hip_L = j.hip_L ?? 0;
    const knee_L = j.knee_L ?? 0;
    const hip_R = j.hip_R ?? 0;
    const knee_R = j.knee_R ?? 0;

    this.upperArmL.rotation.set(0, 0, shoulder_L * DEG * 0.85);
    this.forearmL.rotation.set(0, 0, -elbow_L * DEG);

    /* 右上肢沿 -X：肩/肘符号与左侧镜面对称 */
    this.upperArmR.rotation.set(0, 0, -shoulder_R * DEG * 0.85);
    this.forearmR.rotation.set(0, 0, elbow_R * DEG);

    /* 左：+hip 为髋屈（膝朝前）；右肢在骨盆左侧，绕同一世界 X 轴需取反，否则会两腿同向「后踢」 */
    this.thighL.rotation.set(hip_L * DEG * 0.9, 0, 0);
    this.shinL.rotation.set(knee_L * DEG * 0.95, 0, 0);

    this.thighR.rotation.set(-hip_R * DEG * 0.9, 0, 0);
    this.shinR.rotation.set(knee_R * DEG * 0.95, 0, 0);

    const bi = this.muscleMeshes.get('biceps_L');
    if (bi) {
      const c = 0.75 + (elbow_L / 180) * 0.35;
      bi.scale.set(1, c, 1);
    }
    const tri = this.muscleMeshes.get('triceps_L');
    if (tri) {
      const c = 1.1 - (elbow_L / 180) * 0.35;
      tri.scale.set(1, Math.max(0.65, c), 1);
    }
    const biR = this.muscleMeshes.get('biceps_R');
    if (biR) {
      const c = 0.75 + (elbow_R / 180) * 0.35;
      biR.scale.set(1, c, 1);
    }
    const triR = this.muscleMeshes.get('triceps_R');
    if (triR) {
      const c = 1.1 - (elbow_R / 180) * 0.35;
      triR.scale.set(1, Math.max(0.65, c), 1);
    }
  }

  setLayerVisibility(layers: { skin: boolean; skeleton: boolean; muscle: boolean }) {
    if (this.externalRoot) {
      setExternalLayerVisibility(this.externalRoot, layers);
      return;
    }
    this.proceduralGroup.traverse((o) => {
      const m = o as THREE.Mesh;
      if (!m.isMesh) return;
      const mat = m.material as THREE.MeshStandardMaterial;
      const mid = m.userData.muscleId as string | undefined;
      if (mid) {
        m.visible = layers.muscle;
        mat.transparent = true;
        mat.opacity = layers.muscle ? 1 : 0;
      } else {
        m.visible = layers.skeleton;
        mat.transparent = true;
        mat.opacity = layers.skeleton ? 1 : 0;
      }
    });
    if (!layers.skin) {
      /* 演示骨架无皮肤层 */
    }
  }

  setGlobalOpacity(v: number) {
    const op = Math.max(0.15, Math.min(1, v));
    if (this.externalRoot) {
      setExternalOpacity(this.externalRoot, op);
      return;
    }
    this.proceduralGroup.traverse((o) => {
      const m = o as THREE.Mesh;
      if (!m.isMesh) return;
      const mat = m.material as THREE.MeshStandardMaterial;
      mat.transparent = op < 0.999;
      mat.opacity = op;
    });
  }

  highlightMuscle(id: string | null) {
    this.muscleMeshes.forEach((mesh, key) => {
      const mats = Array.isArray(mesh.material) ? mesh.material : [mesh.material];
      for (const mat of mats) {
        const m = mat as THREE.MeshStandardMaterial;
        if (!m.emissive) continue;
        if (!id) {
          m.emissiveIntensity = 0.2;
          continue;
        }
        m.emissiveIntensity = key === id ? 0.85 : 0.15;
        m.emissive = key === id ? new THREE.Color(0x38bdf8) : new THREE.Color(0x001018);
      }
    });
  }

  mapTensionToMuscles(tension01: number) {
    const t = Math.max(0, Math.min(1, tension01));
    const cold = new THREE.Color(0x22c55e);
    const hot = new THREE.Color(0xef4444);
    const c = cold.clone().lerp(hot, t);
    this.muscleMeshes.forEach((mesh) => {
      const mats = Array.isArray(mesh.material) ? mesh.material : [mesh.material];
      for (const mat of mats) {
        const sm = mat as THREE.MeshStandardMaterial;
        if (sm?.color) sm.color.copy(c);
      }
    });
  }

  setCameraPreset(preset: 'front' | 'side' | 'top' | 'free') {
    const target = new THREE.Vector3(0, 1.02, 0);
    if (preset === 'free') return;
    if (preset === 'front') {
      this.camera.position.set(0, 1.35, 2.8);
    } else if (preset === 'side') {
      this.camera.position.set(2.8, 1.2, 0.2);
    } else if (preset === 'top') {
      this.camera.position.set(0, 3.2, 0.4);
    }
    this.controls.target.copy(target);
    this.camera.lookAt(target);
    this.controls.update();
  }

  /** 用于轨迹：左前臂末端世界坐标 */
  getLeftWristWorld(): THREE.Vector3 {
    if (this.externalRoot && this.gltfBoneMap.size) {
      return getWristWorld(this.gltfBoneMap);
    }
    const v = new THREE.Vector3(0.26, 0, 0);
    return this.forearmL.localToWorld(v);
  }

  getCameraState() {
    return {
      position: this.camera.position.toArray(),
      target: this.controls.target.toArray()
    };
  }

  applyCameraState(state: { position?: number[]; target?: number[] }) {
    if (state.position?.length === 3) {
      this.camera.position.fromArray(state.position);
    }
    if (state.target?.length === 3) {
      this.controls.target.fromArray(state.target);
    }
    this.controls.update();
  }

  pickMuscle(
    container: HTMLElement,
    evt: PointerEvent
  ): { muscleId: string; info: (typeof MUSCLE_INFO)['biceps_L'] } | null {
    const rect = container.getBoundingClientRect();
    this.pointer.x = ((evt.clientX - rect.left) / rect.width) * 2 - 1;
    this.pointer.y = -((evt.clientY - rect.top) / rect.height) * 2 + 1;
    this.raycaster.setFromCamera(this.pointer, this.camera);
    const objs: THREE.Object3D[] = [];
    this.muscleMeshes.forEach((m) => objs.push(m));
    const hits = this.raycaster.intersectObjects(objs, false);
    if (!hits.length) return null;
    const id = hits[0].object.userData.muscleId as string;
    const info = MUSCLE_INFO[id];
    if (!info) {
      return {
        muscleId: id,
        info: {
          id,
          name: id,
          origin: '—',
          insertion: '—',
          action: '—'
        }
      };
    }
    return { muscleId: id, info };
  }

  renderFrame() {
    this.controls.update();
    this.renderer.render(this.scene, this.camera);
  }

  setTrajectoryVisible(visible: boolean, points?: THREE.Vector3[]) {
    if (this.trajectory) {
      this.scene.remove(this.trajectory);
      this.trajectory.geometry.dispose();
      (this.trajectory.material as THREE.Material).dispose();
      this.trajectory = null;
    }
    if (!visible || !points?.length) return;
    const geo = new THREE.BufferGeometry().setFromPoints(points);
    const mat = new THREE.LineBasicMaterial({ color: 0x38bdf8 });
    this.trajectory = new THREE.Line(geo, mat);
    this.scene.add(this.trajectory);
  }

  dispose(container: HTMLElement) {
    this.controls.dispose();
    this.renderer.dispose();
    if (this.renderer.domElement.parentElement === container) {
      container.removeChild(this.renderer.domElement);
    }
  }
}
