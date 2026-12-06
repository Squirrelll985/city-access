<script setup lang="ts">
import { onMounted, ref } from 'vue';
import api from '@/api/http';

const rows = ref<Array<Record<string, unknown>>>([]);
const total = ref(0);
const err = ref('');

async function load() {
  err.value = '';
  try {
    const { data } = await api.get('/logs', { params: { page: 1, pageSize: 100 } });
    if (data.code !== 0) throw new Error(data.message);
    rows.value = data.data.list;
    total.value = data.data.total;
  } catch (e: unknown) {
    err.value = e instanceof Error ? e.message : '加载失败';
  }
}

onMounted(load);
</script>

<template>
  <div class="page">
    <h2>操作日志</h2>
    <p class="muted">共 {{ total }} 条（普通用户仅看自己；管理员看全部）。</p>
    <p v-if="err" class="err">{{ err }}</p>
    <div class="card table-wrap">
      <table>
        <thead>
          <tr>
            <th>时间</th>
            <th>类型</th>
            <th>详情</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in rows" :key="String(r.id)">
            <td>{{ r.created_at }}</td>
            <td>{{ r.action_type }}</td>
            <td class="mono">{{ JSON.stringify(r.action_detail) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.muted {
  color: var(--muted);
}
.err {
  color: var(--danger);
}
.table-wrap {
  overflow: auto;
}
table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
th,
td {
  border-bottom: 1px solid var(--border);
  padding: 8px 10px;
  text-align: left;
  vertical-align: top;
}
.mono {
  font-family: ui-monospace, monospace;
  word-break: break-all;
  font-size: 12px;
}
</style>
