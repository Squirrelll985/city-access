<template>
  <el-card>
    <template #header>
      <div class="hdr">
        <span>用户管理</span>
        <span class="hint">捐赠端注册用户（不含机构字段）</span>
      </div>
    </template>
    <el-table :data="rows" border v-loading="loading">
      <el-table-column prop="id" label="#" width="70" />
      <el-table-column prop="username" label="用户名" min-width="110" />
      <el-table-column prop="realName" label="姓名" min-width="100" />
      <el-table-column prop="phone" label="手机" width="120" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="isActive(row) ? 'success' : 'danger'">{{
            isActive(row) ? '正常' : '禁用'
          }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="{ row }">
          <el-button v-if="isActive(row)" link type="warning" size="small" @click="setStatus(row, 0)">
            禁用
          </el-button>
          <el-button v-else link type="success" size="small" @click="setStatus(row, 1)">启用</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const rows = ref([]);
const loading = ref(true);

function isActive(row) {
  return Number(row?.status) === 1;
}

async function load() {
  const { data } = await http.get('/api/admin/donation-users');
  rows.value = (data || []).filter((it) => {
    if (!it || typeof it !== 'object') return false;
    const role = String(it.role || 'USER').toUpperCase();
    if (role !== 'USER') return false;
    if (it.orgName != null && String(it.orgName).trim() !== '') return false;
    return true;
  });
}

onMounted(async () => {
  try {
    await load();
  } finally {
    loading.value = false;
  }
});

async function setStatus(row, status) {
  try {
    await http.put('/api/admin/donation-users/' + row.id + '/status', { status });
    ElMessage.success('已更新');
    await load();
  } catch (e) {
    ElMessage.error(e.message);
  }
}
</script>

<style scoped>
.hdr {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}
.hint {
  font-size: 13px;
  color: #64748b;
  font-weight: normal;
}
</style>
