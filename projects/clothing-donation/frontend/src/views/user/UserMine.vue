<template>
  <el-card>
    <template #header>我的捐赠记录</template>
    <el-table :data="rows" border v-loading="loading">
      <el-table-column prop="id" label="#" width="70" />
      <el-table-column prop="clothingType" label="类型" />
      <el-table-column prop="quantity" label="数量" width="80" />
      <el-table-column prop="itemCondition" label="新旧" width="100" />
      <el-table-column prop="auditStatus" label="审核" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.auditStatus === 'PENDING'" type="warning">待审</el-tag>
          <el-tag v-else-if="row.auditStatus === 'APPROVED'" type="success">通过</el-tag>
          <el-tag v-else type="danger">驳回</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="170">
        <template #default="{ row }">{{ fmt(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="追踪" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="$router.push('/user/trace/' + row.id)">查看</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import http from '../../api/http';

const rows = ref([]);
const loading = ref(true);

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : '';
}

onMounted(async () => {
  try {
    const { data } = await http.get('/api/donations/mine');
    rows.value = data || [];
  } finally {
    loading.value = false;
  }
});
</script>
