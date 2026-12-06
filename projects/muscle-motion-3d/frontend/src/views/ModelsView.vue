<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '@/stores/auth';
import api from '@/api/http';

type ModelRow = {
  id: number;
  name: string;
  model_path: string;
  type: string;
  description?: string | null;
  created_at?: string;
};

const router = useRouter();
const auth = useAuthStore();

const list = ref<ModelRow[]>([]);
const total = ref(0);
const loading = ref(false);
const err = ref('');
const keyword = ref('');
const typeFilter = ref('');

const form = ref({
  name: '',
  model_path: '',
  type: 'full_body',
  description: ''
});

const typePresets = [
  { value: 'full_body', label: '全身' },
  { value: 'skeleton', label: '骨骼' },
  { value: 'muscle_only', label: '肌肉' }
];

const filteredList = computed(() => {
  let rows = list.value;
  const k = keyword.value.trim().toLowerCase();
  if (k) {
    rows = rows.filter(
      (r) =>
        r.name.toLowerCase().includes(k) ||
        r.model_path.toLowerCase().includes(k) ||
        (r.description && String(r.description).toLowerCase().includes(k))
    );
  }
  if (typeFilter.value) {
    rows = rows.filter((r) => r.type === typeFilter.value);
  }
  return rows;
});

async function load() {
  err.value = '';
  loading.value = true;
  try {
    const { data } = await api.get('/models', { params: { page: 1, pageSize: 100 } });
    if (data.code !== 0) throw new Error(data.message);
    list.value = data.data.list as ModelRow[];
    total.value = data.data.total;
  } catch (e: unknown) {
    err.value = e instanceof Error ? e.message : '加载失败';
  } finally {
    loading.value = false;
  }
}

async function add() {
  if (!auth.isAdmin) return;
  err.value = '';
  try {
    const { data } = await api.post('/models', form.value);
    if (data.code !== 0) throw new Error(data.message);
    form.value = { name: '', model_path: '', type: 'full_body', description: '' };
    await load();
  } catch (e: unknown) {
    err.value = e instanceof Error ? e.message : '添加失败';
  }
}

async function removeRow(row: ModelRow) {
  if (!auth.isAdmin) return;
  if (!confirm(`确定删除模型「${row.name}」？`)) return;
  err.value = '';
  try {
    const { data } = await api.delete(`/models/${row.id}`);
    if (data.code !== 0) throw new Error(data.message);
    await load();
  } catch (e: unknown) {
    err.value = e instanceof Error ? e.message : '删除失败';
  }
}

function copyPath(path: string) {
  navigator.clipboard.writeText(path).catch(() => {});
}

function isGlb(path: string) {
  return /\.(glb|gltf)$/i.test(path);
}

function formatDate(s?: string) {
  if (!s) return '—';
  return String(s).replace('T', ' ').slice(0, 19);
}

onMounted(load);
</script>

<template>
  <div class="page models-page">
    <header class="page-head">
      <div>
        <h2>模型库</h2>
        <p class="lead">
          管理三维资源路径（glTF/GLB 等）。仿真页「解剖模型」从此处读取列表；普通用户可浏览，<strong>admin</strong> 可增删。
        </p>
      </div>
      <div class="head-actions">
        <button type="button" class="btn" :disabled="loading" @click="load">刷新</button>
        <button type="button" class="btn btn-primary" @click="router.push('/simulation')">去仿真页加载</button>
      </div>
    </header>

    <p v-if="err" class="err">{{ err }}</p>

    <div class="toolbar card">
      <div class="field">
        <label class="label">搜索</label>
        <input v-model="keyword" class="input" placeholder="名称 / 路径 / 说明" />
      </div>
      <div class="field narrow">
        <label class="label">类型</label>
        <select v-model="typeFilter" class="input">
          <option value="">全部</option>
          <option value="full_body">全身</option>
          <option value="skeleton">骨骼</option>
          <option value="muscle_only">肌肉</option>
        </select>
      </div>
      <p class="stat">数据库共 <strong>{{ total }}</strong> 条 · 当前显示 <strong>{{ filteredList.length }}</strong> 条</p>
    </div>

    <div v-if="auth.isAdmin" class="card form-card">
      <h3>新增模型</h3>
      <div class="grid2">
        <div>
          <label class="label">名称</label>
          <input v-model="form.name" class="input" placeholder="例如：标准解剖人体" />
        </div>
        <div>
          <label class="label">资源路径或 URL</label>
          <input
            v-model="form.model_path"
            class="input"
            placeholder="/uploads/body.glb 或 https://..."
          />
        </div>
        <div>
          <label class="label">类型</label>
          <select v-model="form.type" class="input">
            <option v-for="p in typePresets" :key="p.value" :value="p.value">{{ p.label }}</option>
          </select>
        </div>
        <div class="full">
          <label class="label">说明（可选）</label>
          <textarea v-model="form.description" class="input textarea" rows="2" placeholder="来源、版权、适用场景等" />
        </div>
      </div>
      <button type="button" class="btn btn-primary" @click="add">保存到模型库</button>
    </div>

    <div v-if="loading && !list.length" class="card muted-box">加载中…</div>
    <div v-else-if="!filteredList.length" class="card muted-box">暂无数据或没有匹配项。可上传文件到 <code>backend/uploads</code> 后在此登记路径。</div>
    <div v-else class="grid-cards">
      <article v-for="row in filteredList" :key="row.id" class="card model-card">
        <div class="card-top">
          <span class="badge">{{ row.type || '—' }}</span>
          <span v-if="isGlb(row.model_path)" class="badge glb">glTF</span>
          <span class="id">#{{ row.id }}</span>
        </div>
        <h4>{{ row.name }}</h4>
        <p v-if="row.description" class="desc">{{ row.description }}</p>
        <div class="path-row">
          <code class="path">{{ row.model_path }}</code>
          <button type="button" class="btn-tiny" title="复制路径" @click="copyPath(row.model_path)">复制</button>
        </div>
        <p class="meta">创建：{{ formatDate(row.created_at) }}</p>
        <div v-if="auth.isAdmin" class="card-foot">
          <button type="button" class="btn danger" @click="removeRow(row)">删除</button>
        </div>
      </article>
    </div>
  </div>
</template>

<style scoped>
.models-page {
  max-width: 1100px;
}
.page-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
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
  max-width: 640px;
}
.head-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.toolbar {
  display: grid;
  grid-template-columns: 1fr 160px;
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
.field .label {
  margin-bottom: 4px;
}
.full {
  grid-column: 1 / -1;
}
.textarea {
  resize: vertical;
  min-height: 56px;
}
.form-card h3 {
  margin: 0 0 12px;
  font-size: 16px;
  color: var(--accent2);
}
.form-card .btn {
  margin-top: 12px;
}
.grid2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}
@media (max-width: 720px) {
  .grid2 {
    grid-template-columns: 1fr;
  }
  .toolbar {
    grid-template-columns: 1fr;
  }
}
.muted-box {
  color: var(--muted);
  text-align: center;
  padding: 28px;
}
.err {
  color: var(--danger);
  margin-bottom: 12px;
}
.grid-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 14px;
}
.model-card h4 {
  margin: 8px 0 6px;
  font-size: 16px;
}
.card-top {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 6px;
  background: rgba(56, 189, 248, 0.15);
  color: var(--accent2);
  border: 1px solid var(--border);
}
.badge.glb {
  background: rgba(34, 197, 94, 0.12);
  color: #4ade80;
}
.id {
  margin-left: auto;
  font-size: 12px;
  color: var(--muted);
}
.desc {
  font-size: 13px;
  color: var(--muted);
  margin: 0 0 8px;
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.path-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 6px;
}
.path {
  flex: 1;
  font-size: 11px;
  word-break: break-all;
  color: #7dd3fc;
  background: rgba(0, 0, 0, 0.25);
  padding: 6px 8px;
  border-radius: 6px;
}
.btn-tiny {
  flex-shrink: 0;
  padding: 4px 10px;
  font-size: 12px;
  border-radius: 6px;
  border: 1px solid var(--border);
  background: rgba(15, 23, 42, 0.8);
  color: var(--text);
  cursor: pointer;
}
.btn-tiny:hover {
  border-color: var(--accent);
}
.meta {
  margin: 0;
  font-size: 12px;
  color: var(--muted);
}
.card-foot {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid var(--border);
}
.btn.danger {
  border-color: rgba(248, 113, 113, 0.35);
  color: #fca5a5;
  background: rgba(127, 29, 29, 0.15);
  font-size: 13px;
  padding: 6px 12px;
}
</style>
