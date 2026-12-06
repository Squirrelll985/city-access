<template>
  <el-card>
    <template #header>
      <span>积分兑换记录</span>
      <span class="sub">用户兑换礼品时产生的记录，删除仅移除本条记录展示，不自动回退用户积分。</span>
    </template>
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="id" label="#" width="72" />
      <el-table-column prop="username" label="用户账号" min-width="120" />
      <el-table-column prop="realName" label="姓名" width="100" />
      <el-table-column prop="itemName" label="兑换礼品" min-width="160" />
      <el-table-column prop="pointsSpent" label="消耗积分" width="100" />
      <el-table-column prop="status" label="状态" width="100" />
      <el-table-column prop="createTime" label="兑换时间" width="180" />
      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-popconfirm title="确定删除该条记录？" @confirm="remove(row)">
            <template #reference>
              <el-button type="danger" link>删除</el-button>
            </template>
          </el-popconfirm>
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

async function load() {
  loading.value = true;
  try {
    const { data } = await http.get('/api/admin/points-redeem-records');
    rows.value = data || [];
  } finally {
    loading.value = false;
  }
}

async function remove(row) {
  try {
    await http.delete('/api/admin/points-redeem-records/' + row.id);
    ElMessage.success('已删除');
    await load();
  } catch (e) {
    ElMessage.error(e.message || '删除失败');
  }
}

onMounted(load);
</script>

<style scoped>
.sub {
  float: right;
  font-size: 12px;
  color: #94a3b8;
  font-weight: normal;
  max-width: 420px;
  text-align: right;
  line-height: 1.4;
}
</style>
