<template>
  <el-card shadow="never">
    <template #header>衣物类型管理（按已登记捐赠统计）</template>
    <el-table :data="rows" border v-loading="loading">
      <el-table-column prop="name" label="类型名称" />
      <el-table-column prop="count" label="件数/条数" width="140" />
    </el-table>
    <p class="tip">类型名称来源于用户登记时填写的「衣物类型」字段，可在捐赠审核中规范用语。</p>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import http from '../../api/http';

const rows = ref([]);
const loading = ref(true);

onMounted(async () => {
  try {
    const { data } = await http.get('/api/admin/analytics/clothing-types');
    rows.value = data || [];
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.tip {
  margin-top: 16px;
  font-size: 13px;
  color: #8c8c8c;
}
</style>
