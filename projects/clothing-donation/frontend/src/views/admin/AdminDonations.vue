<template>
  <el-card>
    <template #header>
      <div class="head">
        <span>衣物捐赠审核</span>
        <div class="tips">
          <el-tag type="info" effect="light">总件数 {{ totalQuantity }}</el-tag>
          <el-tag type="warning" effect="light">待审核 {{ pendingCount }}</el-tag>
          <el-tag type="success" effect="light">近24小时新登记 {{ recentCount }}</el-tag>
        </div>
      </div>
    </template>
    <el-table :data="rows" border v-loading="loading" max-height="520">
      <el-table-column prop="id" label="#" width="70" />
      <el-table-column label="捐赠人" min-width="140">
        <template #default="{ row }">
          <span>{{ row.donorName }}</span>
          <el-tag v-if="row.isRecent" size="small" type="danger" effect="light" style="margin-left: 6px">新</el-tag>
          <span class="muted">#{{ row.donorUserId }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="clothingType" label="类型" width="120" />
      <el-table-column prop="quantity" label="数量" width="80" />
      <el-table-column prop="itemCondition" label="新旧" width="100" />
      <el-table-column prop="auditStatus" label="状态" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.auditStatus === 'PENDING'" type="warning">待审</el-tag>
          <el-tag v-else-if="row.auditStatus === 'APPROVED'" type="success">通过</el-tag>
          <el-tag v-else type="danger">驳回</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="170">
        <template #default="{ row }">{{ fmt(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="260" fixed="right">
        <template #default="{ row }">
          <template v-if="row.auditStatus === 'PENDING'">
            <el-button link type="success" @click="audit(row, true)">通过</el-button>
            <el-button link type="danger" @click="audit(row, false)">驳回</el-button>
          </template>
          <el-button v-else link type="primary" @click="$router.push('/admin/trace/' + row.id)">追踪</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import http from '../../api/http';

const rows = ref([]);
const loading = ref(true);
const pendingCount = computed(() => rows.value.filter((r) => r.auditStatus === 'PENDING').length);
const recentCount = computed(() => rows.value.filter((r) => r.isRecent).length);
const totalQuantity = computed(() =>
  rows.value.reduce((sum, r) => sum + (Number(r.quantity) || 0), 0),
);

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : '';
}

async function load() {
  const { data } = await http.get('/api/admin/donations');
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
      const { value } = await ElMessageBox.prompt('驳回说明', '审核', {
        inputPlaceholder: '选填',
      });
      remark = value || '';
    }
    await http.post('/api/admin/donations/' + row.id + '/audit', { approve, remark });
    ElMessage.success('已处理');
    await load();
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '操作失败');
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      '确认删除这条衣物捐赠记录吗？相关流转、匹配和积分记录也会一并清理。',
      '删除确认',
      {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        confirmButtonClass: 'el-button--danger',
      },
    );
    await http.delete('/api/admin/donations/' + row.id);
    ElMessage.success('已删除');
    await load();
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message || '删除失败');
  }
}
</script>

<style scoped>
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
.tips {
  display: flex;
  gap: 8px;
}
.muted {
  margin-left: 6px;
  color: #94a3b8;
  font-size: 12px;
}
</style>
