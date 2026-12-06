<template>
  <el-card>
    <template #header>受赠需求审核</template>
    <el-table :data="rows" border v-loading="loading" max-height="520">
      <el-table-column prop="id" label="#" width="70" />
      <el-table-column prop="recipientUserId" label="机构用户ID" width="120" />
      <el-table-column prop="clothingType" label="类型" width="120" />
      <el-table-column prop="quantity" label="数量" width="80" />
      <el-table-column prop="targetGroup" label="人群" width="120" />
      <el-table-column prop="auditStatus" label="状态" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.auditStatus === 'PENDING'" type="warning">待审</el-tag>
          <el-tag v-else-if="row.auditStatus === 'APPROVED'" type="success">通过</el-tag>
          <el-tag v-else type="danger">驳回</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <template v-if="row.auditStatus === 'PENDING'">
            <el-button link type="success" @click="audit(row, true)">通过</el-button>
            <el-button link type="danger" @click="audit(row, false)">驳回</el-button>
          </template>
          <el-button
            v-else
            link
            type="primary"
            @click="$router.push('/admin/recipient-status/' + row.id)"
            >进度</el-button
          >
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import http from '../../api/http';

const rows = ref([]);
const loading = ref(true);

async function load() {
  const { data } = await http.get('/api/admin/demands');
  rows.value = data || [];
}

onMounted(async () => {
  try {
    await load();
  } finally {
    loading.value = false;
  }
});

async function audit(row, approve) {
  try {
    let remark = '';
    if (!approve) {
      const { value } = await ElMessageBox.prompt('驳回说明', '审核', { inputPlaceholder: '选填' });
      remark = value || '';
    }
    await http.post('/api/admin/demands/' + row.id + '/audit', { approve, remark });
    ElMessage.success('已处理');
    await load();
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '操作失败');
  }
}
</script>
