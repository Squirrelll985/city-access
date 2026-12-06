<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import api from '@/api/http';

type MotionBrief = {
  id: number;
  name: string;
  action_type: string;
  duration: number | string;
};

type MuscleParam = {
  id: number;
  muscle_name: string;
  contraction_ratio: string | number | null;
  tension: string | number | null;
  activation_level: string | number | null;
};

type MotionDetail = {
  id: number;
  name: string;
  action_type: string;
  duration: number | string;
  json_data: Record<string, unknown>;
  parameters?: MuscleParam[];
};

const ACTION_LABEL: Record<string, string> = {
  flex_elbow: '屈肘',
  extend_elbow: '伸肘',
  shoulder_abduction: '肩外展',
  squat: '下蹲',
  gait: '步行周期'
};

const router = useRouter();

const list = ref<MotionBrief[]>([]);
const loading = ref(false);
const detailLoading = ref(false);
const err = ref('');
const keyword = ref('');
const typeFilter = ref('');
const selectedId = ref<number | null>(null);
const detail = ref<MotionDetail | null>(null);

const filteredList = computed(() => {
  let rows = list.value;
  const k = keyword.value.trim().toLowerCase();
  if (k) {
    rows = rows.filter(
      (r) =>
        r.name.toLowerCase().includes(k) ||
        r.action_type.toLowerCase().includes(k) ||
        (ACTION_LABEL[r.action_type] && ACTION_LABEL[r.action_type].includes(k))
    );
  }
  if (typeFilter.value) {
    rows = rows.filter((r) => r.action_type === typeFilter.value);
  }
  return rows;
});

const actionOptions = computed(() => {
  const set = new Set(list.value.map((r) => r.action_type));
  return [...set].sort();
});

const jsonFormatted = computed(() => {
  if (!detail.value?.json_data) return '';
  try {
    return JSON.stringify(detail.value.json_data, null, 2);
  } catch {
    return '';
  }
});

const keyframeCount = computed(() => {
  const jd = detail.value?.json_data as { keyframes?: unknown[] } | undefined;
  return Array.isArray(jd?.keyframes) ? jd.keyframes.length : 0;
});

const isLoop = computed(() => {
  const jd = detail.value?.json_data as { loop?: boolean } | undefined;
  return !!jd?.loop;
});

function labelFor(type: string) {
  return ACTION_LABEL[type] || type;
}

async function loadList() {
  err.value = '';
  loading.value = true;
  try {
    const { data } = await api.get('/motions');
    if (data.code !== 0) throw new Error(data.message);
    list.value = data.data as MotionBrief[];
    if (list.value.length && selectedId.value == null) {
      await selectMotion(list.value[0].id);
    }
  } catch (e: unknown) {
    err.value = e instanceof Error ? e.message : '加载失败';
  } finally {
    loading.value = false;
  }
}

async function selectMotion(id: number) {
  selectedId.value = id;
  detail.value = null;
  detailLoading.value = true;
  err.value = '';
  try {
    const { data } = await api.get(`/motions/${id}`);
    if (data.code !== 0) throw new Error(data.message);
    detail.value = data.data as MotionDetail;
  } catch (e: unknown) {
    err.value = e instanceof Error ? e.message : '加载详情失败';
  } finally {
    detailLoading.value = false;
  }
}

function copyJson() {
  if (!jsonFormatted.value) return;
  navigator.clipboard.writeText(jsonFormatted.value).catch(() => {});
}

function num(v: string | number | null | undefined) {
  if (v === null || v === undefined) return '—';
  const n = Number(v);
  if (Number.isNaN(n)) return String(v);
  return n.toFixed(n % 1 === 0 ? 0 : 3);
}

watch(filteredList, (rows) => {
  if (!rows.length) {
    detail.value = null;
    selectedId.value = null;
    return;
  }
  if (selectedId.value != null && !rows.some((r) => r.id === selectedId.value)) {
    selectMotion(rows[0].id);
  }
});

onMounted(loadList);
</script>

<template>
  <div class="page motions-page">
    <header class="page-head">
      <div>
        <h2>动作库</h2>
        <p class="lead">
          每条动作对应数据库 <code>motion_sequences.json_data</code>：关键帧驱动仿真骨架。以下为只读浏览（维护可通过接口或数据库工具）。
        </p>
      </div>
      <div class="head-actions">
        <button type="button" class="btn" :disabled="loading" @click="loadList">刷新</button>
        <button type="button" class="btn btn-primary" @click="router.push('/simulation')">去仿真页播放</button>
      </div>
    </header>

    <p v-if="err" class="err">{{ err }}</p>

    <div class="toolbar card">
      <div class="field">
        <label class="label">搜索</label>
        <input v-model="keyword" class="input" placeholder="名称或动作类型" />
      </div>
      <div class="field narrow">
        <label class="label">动作类型</label>
        <select v-model="typeFilter" class="input">
          <option value="">全部</option>
          <option v-for="t in actionOptions" :key="t" :value="t">
            {{ labelFor(t) }} ({{ t }})
          </option>
        </select>
      </div>
      <p class="stat">共 <strong>{{ list.length }}</strong> 条 · 筛选后 <strong>{{ filteredList.length }}</strong> 条</p>
    </div>

    <div class="layout">
      <div class="card list-panel">
        <h3 class="panel-title">动作列表</h3>
        <div v-if="loading && !list.length" class="muted-pad">加载中…</div>
        <div v-else-if="!filteredList.length" class="muted-pad">无匹配项</div>
        <ul v-else class="item-list">
          <li v-for="m in filteredList" :key="m.id">
            <button
              type="button"
              class="item"
              :class="{ active: selectedId === m.id }"
              @click="selectMotion(m.id)"
            >
              <span class="item-name">{{ m.name }}</span>
              <span class="item-sub">
                <span class="pill">{{ labelFor(m.action_type) }}</span>
                <span class="dur">{{ Number(m.duration).toFixed(2) }}s</span>
              </span>
            </button>
          </li>
        </ul>
      </div>

      <div class="card detail-panel">
        <template v-if="detailLoading">
          <p class="muted-pad">加载详情…</p>
        </template>
        <template v-else-if="detail">
          <div class="detail-head">
            <div>
              <h3>{{ detail.name }}</h3>
              <p class="meta-line">
                <span class="pill primary">{{ labelFor(detail.action_type) }}</span>
                <code class="code-type">{{ detail.action_type }}</code>
                <span>时长 <strong>{{ Number(detail.duration).toFixed(2) }}</strong> s</span>
                <span v-if="keyframeCount">· {{ keyframeCount }} 个关键帧</span>
                <span v-if="isLoop" class="loop">· 循环</span>
              </p>
            </div>
            <button type="button" class="btn" @click="copyJson">复制 JSON</button>
          </div>

          <section class="section">
            <h4>关键帧数据</h4>
            <pre class="json-pre">{{ jsonFormatted }}</pre>
          </section>

          <section class="section">
            <h4>关联肌肉参数</h4>
            <div v-if="!detail.parameters?.length" class="muted-pad sm">暂无关联记录</div>
            <table v-else class="param-table">
              <thead>
                <tr>
                  <th>肌肉</th>
                  <th>收缩比</th>
                  <th>张力</th>
                  <th>激活</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="p in detail.parameters" :key="p.id">
                  <td>{{ p.muscle_name }}</td>
                  <td>{{ num(p.contraction_ratio) }}</td>
                  <td>{{ num(p.tension) }}</td>
                  <td>{{ num(p.activation_level) }}</td>
                </tr>
              </tbody>
            </table>
          </section>
        </template>
        <template v-else>
          <p class="muted-pad">请在左侧选择一条动作</p>
        </template>
      </div>
    </div>
  </div>
</template>

<style scoped>
.motions-page {
  max-width: 1200px;
}
.page-head {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}
.page-head h2 {
  margin: 0 0 8px;
}
.lead {
  margin: 0;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.6;
  max-width: 720px;
}
.lead code {
  font-size: 12px;
  color: var(--accent2);
}
.head-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.toolbar {
  display: grid;
  grid-template-columns: 1fr 220px;
  gap: 12px 16px;
  align-items: end;
  margin-bottom: 16px;
}
.toolbar .stat {
  grid-column: 1 / -1;
  margin: 0;
  font-size: 13px;
  color: var(--muted);
}
@media (max-width: 640px) {
  .toolbar {
    grid-template-columns: 1fr;
  }
}
.layout {
  display: grid;
  grid-template-columns: minmax(260px, 320px) 1fr;
  gap: 16px;
  align-items: start;
}
@media (max-width: 880px) {
  .layout {
    grid-template-columns: 1fr;
  }
}
.panel-title {
  margin: 0 0 12px;
  font-size: 14px;
  color: var(--accent2);
}
.item-list {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: min(68vh, 560px);
  overflow: auto;
}
.item {
  width: 100%;
  text-align: left;
  padding: 12px 14px;
  margin-bottom: 8px;
  border-radius: 10px;
  border: 1px solid var(--border);
  background: rgba(15, 23, 42, 0.45);
  color: var(--text);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 6px;
  transition: border-color 0.15s, background 0.15s;
}
.item:hover {
  border-color: rgba(56, 189, 248, 0.4);
}
.item.active {
  border-color: var(--accent);
  background: rgba(56, 189, 248, 0.08);
}
.item-name {
  font-weight: 600;
  font-size: 14px;
}
.item-sub {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--muted);
}
.pill {
  padding: 1px 8px;
  border-radius: 6px;
  background: rgba(56, 189, 248, 0.12);
  color: var(--accent2);
  font-size: 11px;
}
.pill.primary {
  background: rgba(34, 211, 238, 0.15);
}
.dur {
  font-variant-numeric: tabular-nums;
}
.detail-head {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 20px;
}
.detail-head h3 {
  margin: 0 0 8px;
  font-size: 18px;
}
.meta-line {
  margin: 0;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--muted);
}
.code-type {
  font-size: 11px;
  color: #7dd3fc;
}
.loop {
  color: #4ade80;
}
.section h4 {
  margin: 0 0 10px;
  font-size: 13px;
  color: var(--accent2);
}
.json-pre {
  margin: 0;
  background: rgba(0, 0, 0, 0.35);
  border: 1px solid var(--border);
  padding: 14px;
  border-radius: 10px;
  overflow: auto;
  font-size: 11px;
  line-height: 1.45;
  max-height: 360px;
}
.param-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
.param-table th,
.param-table td {
  border-bottom: 1px solid var(--border);
  padding: 8px 10px;
  text-align: left;
}
.param-table th {
  color: var(--muted);
  font-weight: 500;
}
.muted-pad {
  color: var(--muted);
  padding: 20px;
  text-align: center;
}
.muted-pad.sm {
  padding: 12px;
  text-align: left;
}
.err {
  color: var(--danger);
  margin-bottom: 12px;
}
</style>
