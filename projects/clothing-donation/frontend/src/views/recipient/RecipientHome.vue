<template>
  <div class="wrap">
    <el-card class="hint-card">
      <div class="hint-line">
        <span>用户新捐赠衣物后，机构可在「捐赠中心」实时查看通过审核的衣物资源，再按需发布需求并等待匹配。</span>
        <div class="btns">
          <el-button type="primary" plain @click="$router.push('/center')">去捐赠中心</el-button>
          <el-button type="primary" @click="$router.push('/recipient/demand')">发布需求</el-button>
        </div>
      </div>
    </el-card>

    <el-card style="margin-top: 16px">
      <template #header>可申请的最新捐赠（已审核通过）</template>
      <el-table :data="latestApproved" border v-loading="loading" max-height="280">
        <el-table-column prop="id" label="#" width="70" />
        <el-table-column prop="clothingType" label="衣物类型" />
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column prop="itemCondition" label="新旧" width="100" />
        <el-table-column prop="donorName" label="捐赠人" width="120" />
        <el-table-column prop="createTime" label="时间" width="170">
          <template #default="{ row }">{{ fmt(row.createTime) }}</template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card style="margin-top: 16px">
      <template #header>我的需求</template>
      <el-table :data="rows" border v-loading="loading">
        <el-table-column prop="id" label="#" width="70" />
        <el-table-column prop="clothingType" label="衣物类型" />
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column prop="targetGroup" label="适用人群" />
        <el-table-column prop="auditStatus" label="审核" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.auditStatus === 'PENDING'" type="warning">待审</el-tag>
            <el-tag v-else-if="row.auditStatus === 'APPROVED'" type="success">通过</el-tag>
            <el-tag v-else type="danger">驳回</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="$router.push('/recipient/status/' + row.id)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import http from '../../api/http';

const rows = ref([]);
const centerItems = ref([]);
const loading = ref(true);
const latestApproved = computed(() =>
  centerItems.value.filter((x) => x.auditStatus === 'APPROVED').slice(0, 8),
);

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : '';
}

onMounted(async () => {
  try {
    const [{ data: d }, { data: c }] = await Promise.all([
      http.get('/api/demands/mine'),
      http.get('/api/donation-center/items'),
    ]);
    rows.value = d || [];
    centerItems.value = c || [];
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.wrap {
  display: block;
}
.hint-card {
  margin-bottom: 16px;
}
.hint-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  color: #475569;
}
.btns {
  display: flex;
  gap: 8px;
}
</style>
