import * as THREE from 'three';
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js';

/** 把某逻辑关节角度（度）写到指定骨骼的某轴上 */
export type JointDrive = {
  bone: string;
  axis: 'x' | 'y' | 'z';
  /** 与程序骨架演示同向时为 1，动作反了可改成 -1 */
  sign?: number;
  /** 额外缩放系数（模型绑定姿势不同可调） */
  mul?: number;
};

/**
 * 默认按「常见 Mixamo / 类似人形」命名习惯；你的模型骨骼名不同请在 jointDrives 里改成实际名称。
 * 在浏览器 F12 → Console 可打印骨骼列表辅助核对。
 */
export const DEFAULT_JOINT_DRIVES: Record<string, JointDrive> = {
  shoulder_L: { bone: 'LeftArm', axis: 'z', sign: 1, mul: 0.85 },
  elbow_L: { bone: 'LeftForeArm', axis: 'z', sign: -1, mul: 1 },
  shoulder_R: { bone: 'RightArm', axis: 'z', sign: -1, mul: 0.85 },
  elbow_R: { bone: 'RightForeArm', axis: 'z', sign: 1, mul: 1 },
  hip_L: { bone: 'LeftUpLeg', axis: 'x', sign: 1, mul: 0.9 },
  knee_L: { bone: 'LeftLeg', axis: 'x', sign: 1, mul: 0.95 },
  hip_R: { bone: 'RightUpLeg', axis: 'x', sign: 1, mul: 0.9 },
  knee_R: { bone: 'RightLeg', axis: 'x', sign: 1, mul: 0.95 }
};

const loader = new GLTFLoader();
const DEG = Math.PI / 180;

function normBoneName(s: string) {
  return s.replace(/^mixamorig:/i, '').replace(/^Armature\|/i, '');
}

/** 从场景收集所有骨骼（SkinnedMesh.skeleton.bones 去重） */
export function collectBones(root: THREE.Object3D): Map<string, THREE.Bone> {
  const map = new Map<string, THREE.Bone>();
  root.traverse((o) => {
    const m = o as THREE.SkinnedMesh;
    if (m.isSkinnedMesh && m.skeleton) {
      for (const b of m.skeleton.bones) {
        if (!map.has(b.name)) map.set(b.name, b);
        const short = normBoneName(b.name);
        if (short !== b.name && !map.has(short)) map.set(short, b);
      }
    }
    if (o instanceof THREE.Bone) {
      const b = o;
      if (!map.has(b.name)) map.set(b.name, b);
      const short = normBoneName(b.name);
      if (short !== b.name && !map.has(short)) map.set(short, b);
    }
  });
  return map;
}

/** 按「短名 / 全名 / 不区分大小写 / 后缀」尝试查找 */
export function findBone(map: Map<string, THREE.Bone>, name: string): THREE.Bone | undefined {
  if (map.has(name)) return map.get(name);
  const n = normBoneName(name);
  if (map.has(n)) return map.get(n);
  const lower = n.toLowerCase();
  for (const [k, b] of map) {
    if (k.toLowerCase() === lower || normBoneName(k).toLowerCase() === lower) return b;
  }
  for (const [k, b] of map) {
    if (normBoneName(k).endsWith(n) || k.endsWith(name)) return b;
  }
  return undefined;
}

export function printBoneNames(root: THREE.Object3D) {
  const map = collectBones(root);
  console.log(
    '[GLTF 骨骼]',
    [...map.keys()].sort().join(', ')
  );
  return [...map.keys()].sort();
}

export function loadGltf(url: string): Promise<THREE.Group> {
  return new Promise((resolve, reject) => {
    loader.load(
      url,
      (gltf) => resolve(gltf.scene),
      undefined,
      (err) => reject(err instanceof Error ? err : new Error(String(err)))
    );
  });
}

/** 把模型挪到原点上方、高度约 targetHeight（米）便于与网格对齐 */
export function normalizeHumanScale(root: THREE.Object3D, targetHeight = 1.75) {
  const box = new THREE.Box3().setFromObject(root);
  const size = new THREE.Vector3();
  box.getSize(size);
  const h = size.y || 1;
  const s = targetHeight / h;
  root.scale.setScalar(s);
  root.updateMatrixWorld(true);
  const box2 = new THREE.Box3().setFromObject(root);
  const center = new THREE.Vector3();
  box2.getCenter(center);
  root.position.sub(center);
  root.position.y += box2.min.y < 0 ? -box2.min.y * s : 0;
  /* 脚底贴地近似 */
  root.updateMatrixWorld(true);
  const box3 = new THREE.Box3().setFromObject(root);
  root.position.y -= box3.min.y;
  root.updateMatrixWorld(true);
}

export function applyJointDrives(
  boneMap: Map<string, THREE.Bone>,
  joints: Record<string, number>,
  drives: Record<string, JointDrive>
) {
  for (const [key, drive] of Object.entries(drives)) {
    const deg = joints[key];
    if (deg === undefined) continue;
    const bone = findBone(boneMap, drive.bone);
    if (!bone) continue;
    const sign = drive.sign ?? 1;
    const mul = drive.mul ?? 1;
    const rad = deg * DEG * mul * sign;
    bone.rotation[drive.axis] += rad;
  }
}

/** 左腕/前臂末端世界坐标（用于轨迹）；可按骨骼名调整 */
export function getWristWorld(
  boneMap: Map<string, THREE.Bone>,
  candidates = ['LeftHand', 'mixamorig:LeftHand', 'LeftForeArm', 'mixamorig:LeftForeArm']
): THREE.Vector3 {
  const v = new THREE.Vector3(0, 0, 0);
  for (const c of candidates) {
    const b = findBone(boneMap, c);
    if (b) {
      b.getWorldPosition(v);
      return v;
    }
  }
  return v;
}

export function tagMeshesForPick(root: THREE.Object3D, muscleMeshes: Map<string, THREE.Mesh>) {
  muscleMeshes.clear();
  root.traverse((o) => {
    const m = o as THREE.Mesh;
    if (!m.isMesh || !m.geometry) return;
    const name = (m.name || '').toLowerCase();
    const materials = Array.isArray(m.material) ? m.material : [m.material];
    const mat0 = materials[0] as THREE.MeshStandardMaterial | undefined;
    if (name.includes('muscle') || name.includes('biceps') || name.includes('triceps')) {
      const id = m.name?.replace(/\s+/g, '_') || `mesh_${muscleMeshes.size}`;
      m.userData.muscleId = id;
      m.userData.selectable = true;
      muscleMeshes.set(id, m);
    } else if (mat0 && mat0.color && name.includes('delt')) {
      const id = m.name || 'deltoid_mesh';
      m.userData.muscleId = id;
      m.userData.selectable = true;
      muscleMeshes.set(id, m);
    }
  });
}

export function setExternalOpacity(root: THREE.Object3D, opacity: number) {
  const op = Math.max(0.1, Math.min(1, opacity));
  root.traverse((o) => {
    const m = o as THREE.Mesh;
    if (!m.isMesh) return;
    const mats = Array.isArray(m.material) ? m.material : [m.material];
    for (const mat of mats) {
      const sm = mat as THREE.MeshStandardMaterial;
      if (!sm || !('opacity' in sm)) continue;
      sm.transparent = op < 0.999;
      sm.opacity = op;
    }
  });
}

export function setExternalLayerVisibility(
  root: THREE.Object3D,
  layers: { skin: boolean; skeleton: boolean; muscle: boolean }
) {
  const show = layers.muscle || layers.skeleton || layers.skin;
  root.traverse((o) => {
    const m = o as THREE.Mesh;
    if (!m.isMesh) return;
    const name = (m.name || '').toLowerCase();
    const isBoneHint = name.includes('bone') || name.includes('skel');
    const isMuscleHint = name.includes('muscle') || !!m.userData.muscleId;
    if (!show) {
      m.visible = false;
      return;
    }
    if (layers.muscle && layers.skeleton) {
      m.visible = true;
      return;
    }
    if (layers.muscle && !layers.skeleton) {
      m.visible = isMuscleHint || (!isBoneHint && name.length > 0);
      return;
    }
    if (!layers.muscle && layers.skeleton) {
      m.visible = !isMuscleHint || isBoneHint;
      return;
    }
    m.visible = true;
  });
}
