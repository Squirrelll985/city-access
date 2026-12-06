<script setup lang="ts">
import { onMounted, onUnmounted, ref, shallowRef, watch, computed } from 'vue';
import * as echarts from 'echarts';
import { io, Socket } from 'socket.io-client';
import { RigScene } from '@/three/RigScene';
import { sampleMotion, sampleSeriesForChart, type MotionJson } from '@/three/motionMath';
import { listMotions, listModels, saveConfig, postLog } from '@/api/resources';
import { downloadCsv, downloadJson } from '@/utils/exportCsv';

const canvasRef = ref<HTMLElement | null>(null);
const chartRef = ref<HTMLElement | null>(null);
const rig = shallowRef<RigScene | null>(null);
let chart: echarts.ECharts | null = null;
let raf = 0;
let socket: Socket | null = null;

const motions = ref<Array<{ id: number; name: string; action_type: string; duration: number }>>([]);
const selectedId = ref<number | null>(null);
const motionJson = ref<MotionJson | null>(null);

const playing = ref(false);
const time = ref(0);
const speed = ref(1);
const opacity = ref(1);
const showSkin = ref(true);
const showSkeleton = ref(true);
const showMuscle = ref(true);
const showTrajectory = ref(false);
const tensionMap = ref(false);
const jointOffset = ref({ elbow_L: 0, shoulder_L: 0 });

const cameraPreset = ref<'front' | 'side' | 'top' | 'free'>('free');

const picked = ref<{ name: string; origin: string; insertion: string; action: string } | null>(null);
const socketMsg = ref('');

const anatomyModels = ref<Array<{ id: number; name: string; model_path: string }>>([]);
const anatomyChoice = ref<string>('procedural');
const logBonesToConsole = ref(false);
const modelLoading = ref(false);
const modelLoadMsg = ref('');

const duration = computed(() => motionJson.value?.duration ?? 1);

const elbowDisplay = computed(() => {
  if (!motionJson.value) return '—';
  const j = mergeJoints(sampleMotion(motionJson.value, time.value));
  const v = j.elbow_L;
  return v === undefined ? '—' : v.toFixed(1);
});

function mergeJoints(base: Record<string, number>) {
  const out = { ...base };
  out.elbow_L = (out.elbow_L ?? 0) + (jointOffset.value.elbow_L ?? 0);
  out.shoulder_L = (out.shoulder_L ?? 0) + (jointOffset.value.shoulder_L ?? 0);
  return out;
}

function applyFrame() {
  const rigInst = rig.value;
  const mj = motionJson.value;
  if (!rigInst || !mj) return;
  const raw = sampleMotion(mj, time.value);
  rigInst.applyJoints(mergeJoints(raw));
  if (tensionMap.value) {
    const e = raw.elbow_L ?? 0;
    rigInst.mapTensionToMuscles(Math.min(1, e / 140));
  } else {
    rigInst.muscleMeshes.forEach(() => {
      /* 颜色在 mapTension 里已改；简单恢复默认需重载场景，此处略，仅演示映射开关 */
    });
  }
  rigInst.setGlobalOpacity(opacity.value);
  rigInst.setLayerVisibility({
    skin: showSkin.value,
    skeleton: showSkeleton.value,
    muscle: showMuscle.value
  });

  if (showTrajectory.value) {
    const pts = trajPoints.value;
    const w = rigInst.getLeftWristWorld();
    pts.push(w.clone());
    if (pts.length > 400) pts.shift();
    rigInst.setTrajectoryVisible(true, pts);
  } else {
    trajPoints.value = [];
    rigInst.setTrajectoryVisible(false, []);
  }
}

const trajPoints = ref<import('three').Vector3[]>([]);

function loop() {
  raf = requestAnimationFrame(loop);
  const rigInst = rig.value;
  const mj = motionJson.value;
  if (rigInst && mj && playing.value) {
    time.value += (1 / 60) * speed.value;
    const d = mj.duration || 1;
    if (mj.loop) {
      time.value = ((time.value % d) + d) % d;
    } else if (time.value >= d) {
      time.value = d;
      playing.value = false;
    }
  }
  applyFrame();
  rigInst?.renderFrame();
  updateChartPointer();
}

function updateChartPointer() {
  if (!chart || !motionJson.value) return;
  chart.setOption({
    series: [
      {
        markLine: {
          symbol: 'none',
          lineStyle: { color: '#38bdf8', type: 'dashed' },
          data: [{ xAxis: time.value }]
        }
      }
    ]
  });
}

function rebuildChart() {
  if (!chartRef.value || !motionJson.value) return;
  if (!chart) chart = echarts.init(chartRef.value);
  const { times, series } = sampleSeriesForChart(motionJson.value, 80);
  const names = Object.keys(series);
  const ecSeries = names.map((name, idx) => ({
    name,
    type: 'line' as const,
    smooth: true,
    showSymbol: false,
    data: times.map((t, i) => [t, series[name][i]]),
    markLine:
      idx === 0
        ? {
            symbol: 'none',
            lineStyle: { color: '#38bdf8', type: 'dashed' },
            data: [{ xAxis: time.value }]
          }
        : undefined
  }));
  chart.setOption({
    backgroundColor: 'transparent',
    textStyle: { color: '#94a3b8' },
    tooltip: { trigger: 'axis' },
    legend: { textStyle: { color: '#94a3b8' }, bottom: 0 },
    grid: { left: 48, right: 16, top: 24, bottom: 56 },
    xAxis: { type: 'value', name: '时间 (s)', nameTextStyle: { color: '#64748b' } },
    yAxis: { type: 'value', name: '角度 (°)', nameTextStyle: { color: '#64748b' } },
    series: ecSeries
  });
}

async function refreshAnatomyModels() {
  try {
    const res = await listModels({ page: '1', pageSize: '100' });
    if (res.code !== 0) return;
    const list = res.data.list as Array<Record<string, unknown>>;
    anatomyModels.value = list.map((row) => ({
      id: Number(row.id),
      name: String(row.name),
      model_path: String(row.model_path)
    }));
  } catch {
    anatomyModels.value = [];
  }
}

function resolveModelUrl(path: string) {
  const p = path.trim();
  if (p.startsWith('http://') || p.startsWith('https://')) return p;
  if (p.startsWith('/')) return p;
  return `/${p}`;
}

async function applyAnatomyModel() {
  const inst = rig.value;
  if (!inst) return;
  modelLoadMsg.value = '';
  if (anatomyChoice.value === 'procedural') {
    inst.clearExternalGltf();
    applyFrame();
    return;
  }
  const id = Number(anatomyChoice.value);
  const row = anatomyModels.value.find((x) => x.id === id);
  if (!row) return;
  if (!/\.(glb|gltf)$/i.test(row.model_path)) {
    modelLoadMsg.value = '当前记录的 model_path 不是 .glb/.gltf，请上传人体模型并在模型库中填写正确路径。';
    return;
  }
  const url = resolveModelUrl(row.model_path);
  modelLoading.value = true;
  try {
    await inst.loadExternalGltf(url, { logBones: logBonesToConsole.value });
    modelLoadMsg.value = `已加载：${row.name}。若姿态不对，请在 src/three/gltfRig.ts 的 DEFAULT_JOINT_DRIVES 里改骨骼名与轴。`;
    applyFrame();
    postLog('load_gltf', { model_id: id, url }).catch(() => {});
  } catch (e: unknown) {
    modelLoadMsg.value = e instanceof Error ? e.message : '模型加载失败（请检查路径、跨域或文件是否存在）';
  } finally {
    modelLoading.value = false;
  }
}

async function loadMotions() {
  try {
    const res = await listMotions();
    if (res.code !== 0) return;
    motions.value = res.data.map((x: Record<string, unknown>) => ({
      id: Number(x.id),
      name: String(x.name),
      action_type: String(x.action_type),
      duration: Number(x.duration)
    }));
    if (motions.value.length && selectedId.value == null) {
      selectedId.value = motions.value[0].id;
      await selectMotion(motions.value[0].id);
    }
  } catch {
    motions.value = [];
  }
}

async function selectMotion(id: number) {
  selectedId.value = id;
  const apiMod = await import('@/api/http');
  const { data } = await apiMod.default.get(`/motions/${id}`);
  if (data.code !== 0) return;
  motionJson.value = data.data.json_data as MotionJson;
  time.value = 0;
  trajPoints.value = [];
  rebuildChart();
  postLog('play_motion', { motion_id: id, name: data.data.name }).catch(() => {});
}

function togglePlay() {
  playing.value = !playing.value;
}

function resetMotion() {
  time.value = 0;
  playing.value = false;
}

function onPointerDown(e: PointerEvent) {
  const el = canvasRef.value;
  const rigInst = rig.value;
  if (!el || !rigInst) return;
  const hit = rigInst.pickMuscle(el, e);
  picked.value = hit
    ? { name: hit.info.name, origin: hit.info.origin, insertion: hit.info.insertion, action: hit.info.action }
    : null;
  if (hit) rigInst.highlightMuscle(hit.muscleId);
  else rigInst.highlightMuscle(null);
}

async function onSaveConfig() {
  const rigInst = rig.value;
  if (!rigInst || !motionJson.value) return;
  const name = `配置-${new Date().toISOString().slice(0, 19)}`;
  await saveConfig({
    config_name: name,
    camera_state: rigInst.getCameraState(),
    visible_layers: { skin: showSkin.value, skeleton: showSkeleton.value, muscle: showMuscle.value },
    selected_muscles: picked.value ? [picked.value.name] : [],
    params_json: {
      motion_id: selectedId.value,
      time: time.value,
      speed: speed.value,
      opacity: opacity.value,
      jointOffset: jointOffset.value
    }
  });
  postLog('save_config', { name }).catch(() => {});
  alert('已保存到「场景配置」接口');
}

function exportAnalysis() {
  if (!motionJson.value) return;
  const { times, series } = sampleSeriesForChart(motionJson.value, 40);
  const keys = Object.keys(series);
  const rows: string[][] = [['t', ...keys]];
  for (let i = 0; i < times.length; i++) {
    rows.push([String(times[i]), ...keys.map((k) => String(series[k][i]))]);
  }
  downloadCsv(`analysis-${selectedId.value ?? 'motion'}.csv`, rows);
  postLog('export', { type: 'csv' }).catch(() => {});
}

function exportMotionJson() {
  if (!motionJson.value) return;
  downloadJson(`motion-${selectedId.value ?? 'data'}.json`, motionJson.value);
}

watch([opacity, showSkin, showSkeleton, showMuscle, jointOffset, tensionMap], () => {
  applyFrame();
});

watch(cameraPreset, (v) => {
  rig.value?.setCameraPreset(v);
});

watch(time, () => {
  updateChartPointer();
});

onMounted(async () => {
  await refreshAnatomyModels();
  await loadMotions();
  if (canvasRef.value) {
    rig.value = new RigScene(canvasRef.value);
    rig.value.setCameraPreset('front');
    cameraPreset.value = 'front';
    canvasRef.value.addEventListener('pointerdown', onPointerDown);
  }
  rebuildChart();
  loop();

  socket = io('http://127.0.0.1:3000', { transports: ['websocket'] });
  socket.on('welcome', (msg: { message?: string }) => {
    socketMsg.value = msg?.message ?? '';
  });
  socket.on('sim:telemetry', () => {});
});

onUnmounted(() => {
  cancelAnimationFrame(raf);
  canvasRef.value?.removeEventListener('pointerdown', onPointerDown);
  if (rig.value && canvasRef.value) rig.value.dispose(canvasRef.value);
  chart?.dispose();
  socket?.close();
});
</script>

<template>
  <div class="sim">
    <aside class="panel left card">
      <h3>解剖模型（真实 glTF）</h3>
      <label class="label">模型来源</label>
      <select v-model="anatomyChoice" class="input">
        <option value="procedural">程序骨架（无需文件）</option>
        <option v-for="m in anatomyModels" :key="m.id" :value="String(m.id)">
          {{ m.name }} — {{ m.model_path }}
        </option>
      </select>
      <label class="checks" style="margin-top: 8px"
        ><input v-model="logBonesToConsole" type="checkbox" /> 加载后在浏览器控制台打印骨骼名称（调试用）</label
      >
      <div class="row">
        <button type="button" class="btn btn-primary" :disabled="modelLoading" @click="applyAnatomyModel">
          {{ modelLoading ? '加载中…' : '应用所选模型' }}
        </button>
      </div>
      <p v-if="modelLoadMsg" class="hint">{{ modelLoadMsg }}</p>

      <h3>动作与播放</h3>
      <label class="label">选择动作</label>
      <p v-if="!motions.length" class="warn">未获取到动作数据，请确认 MySQL 已导入且后端已执行 <code>npm run seed</code>。</p>
      <select v-else v-model.number="selectedId" class="input" @change="selectMotion(selectedId!)">
        <option v-for="m in motions" :key="m.id" :value="m.id">
          {{ m.name }}
        </option>
      </select>
      <div class="row">
        <button type="button" class="btn btn-primary" @click="togglePlay">{{ playing ? '暂停' : '播放' }}</button>
        <button type="button" class="btn" @click="resetMotion">重置</button>
      </div>
      <label class="label">时间轴 {{ time.toFixed(2) }} / {{ duration.toFixed(2) }} s</label>
      <input v-model.number="time" type="range" min="0" :max="duration" step="0.02" class="range" />

      <label class="label">播放速度 {{ speed.toFixed(2) }}×</label>
      <input v-model.number="speed" type="range" min="0.2" max="2.5" step="0.05" class="range" />

      <h3>参数</h3>
      <label class="label">左肘附加角度 (°)</label>
      <input v-model.number="jointOffset.elbow_L" type="range" min="-30" max="30" step="1" class="range" />
      <label class="label">左肩附加角度 (°)</label>
      <input v-model.number="jointOffset.shoulder_L" type="range" min="-20" max="20" step="1" class="range" />

      <label class="label">整体透明度</label>
      <input v-model.number="opacity" type="range" min="0.2" max="1" step="0.02" class="range" />

      <div class="checks">
        <label><input v-model="showSkin" type="checkbox" /> 皮肤层（占位）</label>
        <label><input v-model="showSkeleton" type="checkbox" /> 骨骼</label>
        <label><input v-model="showMuscle" type="checkbox" /> 肌肉</label>
        <label><input v-model="showTrajectory" type="checkbox" /> 轨迹</label>
        <label><input v-model="tensionMap" type="checkbox" /> 张力颜色映射</label>
      </div>

      <h3>视角</h3>
      <div class="row">
        <button type="button" class="btn" @click="cameraPreset = 'front'">正视</button>
        <button type="button" class="btn" @click="cameraPreset = 'side'">侧视</button>
        <button type="button" class="btn" @click="cameraPreset = 'top'">俯视</button>
        <button type="button" class="btn" @click="cameraPreset = 'free'">自由</button>
      </div>

      <h3>配置与导出</h3>
      <div class="row">
        <button type="button" class="btn" @click="onSaveConfig">保存场景配置</button>
      </div>
      <div class="row">
        <button type="button" class="btn" @click="exportAnalysis">导出 CSV</button>
        <button type="button" class="btn" @click="exportMotionJson">导出动作 JSON</button>
      </div>
      <p v-if="socketMsg" class="hint">{{ socketMsg }}</p>
    </aside>

    <section class="center">
      <div ref="canvasRef" class="canvas" />
      <div v-if="picked" class="tooltip card">
        <strong>{{ picked.name }}</strong>
        <p>起点：{{ picked.origin }}</p>
        <p>止点：{{ picked.insertion }}</p>
        <p>作用：{{ picked.action }}</p>
      </div>
    </section>

    <aside class="panel right card">
      <h3>数据仪表盘</h3>
      <p class="muted">当前时间：{{ time.toFixed(2) }} s</p>
      <p class="muted">主关节角度（采样）：肘 {{ elbowDisplay }}°</p>
      <div ref="chartRef" class="chart" />
    </aside>
  </div>
</template>

<style scoped>
.sim {
  display: grid;
  grid-template-columns: 300px 1fr 340px;
  gap: 12px;
  padding: 12px;
  min-height: calc(100vh - 56px);
  box-sizing: border-box;
}
@media (max-width: 1100px) {
  .sim {
    grid-template-columns: 1fr;
  }
}
.panel {
  overflow: auto;
  max-height: calc(100vh - 72px);
}
.panel h3 {
  margin: 12px 0 8px;
  font-size: 14px;
  color: var(--accent2);
}
.panel h3:first-child {
  margin-top: 0;
}
.row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 8px 0;
}
.range {
  width: 100%;
}
.checks {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: var(--muted);
}
.center {
  position: relative;
  min-height: 420px;
  border-radius: var(--radius);
  border: 1px solid var(--border);
  overflow: hidden;
  background: radial-gradient(ellipse at center, rgba(56, 189, 248, 0.06), transparent 60%);
}
.canvas {
  width: 100%;
  height: min(72vh, 720px);
}
.tooltip {
  position: absolute;
  left: 12px;
  bottom: 12px;
  max-width: 280px;
  font-size: 12px;
  pointer-events: none;
}
.tooltip p {
  margin: 4px 0;
  color: var(--muted);
}
.chart {
  width: 100%;
  height: 280px;
}
.muted {
  color: var(--muted);
  font-size: 13px;
}
.hint {
  font-size: 12px;
  color: var(--muted);
  margin-top: 8px;
}
.warn {
  font-size: 12px;
  color: #fbbf24;
  line-height: 1.5;
}
.warn code {
  color: var(--accent2);
}
</style>
