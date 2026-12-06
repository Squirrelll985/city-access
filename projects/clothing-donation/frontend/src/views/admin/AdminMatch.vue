<template>
  <el-card>
    <template #header>捐赠与需求匹配</template>
    <el-row :gutter="16">
      <el-col :span="12">
        <h4>待匹配捐赠（已审核通过）</h4>
        <el-table
          :data="donations"
          border
          size="small"
          highlight-current-row
          @current-change="(r) => (selDon = r)"
          v-loading="loading"
        >
          <el-table-column prop="id" label="#" width="70" />
          <el-table-column prop="clothingType" label="类型" />
          <el-table-column prop="quantity" label="数量" width="70" />
        </el-table>
      </el-col>
      <el-col :span="12">
        <h4>已通过需求</h4>
        <el-table
          :data="demands"
          border
          size="small"
          highlight-current-row
          @current-change="(r) => (selDem = r)"
          v-loading="loading"
        >
          <el-table-column prop="id" label="#" width="70" />
          <el-table-column prop="clothingType" label="类型" />
          <el-table-column prop="quantity" label="需求" width="70" />
        </el-table>
      </el-col>
    </el-row>
    <div class="act">
      <el-input v-model="remark" placeholder="匹配备注（选填）" style="max-width: 360px; margin-right: 12px" />
      <el-button type="primary" :disabled="!selDon || !selDem" :loading="saving" @click="doMatch"
        >确认匹配</el-button
      >
    </div>
    <h3>已有匹配</h3>
    <el-table :data="matches" border size="small">
      <el-table-column prop="id" label="#" width="70" />
      <el-table-column prop="donationId" label="捐赠单" />
      <el-table-column prop="demandId" label="需求单" />
      <el-table-column prop="matchStatus" label="状态" width="120" />
    </el-table>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const loading = ref(true);
const saving = ref(false);
const donations = ref([]);
const demands = ref([]);
const matches = ref([]);
const selDon = ref(null);
const selDem = ref(null);
const remark = ref('');

async function load() {
  const [d1, d2, m] = await Promise.all([
    http.get('/api/admin/matching/donations'),
    http.get('/api/admin/matching/demands'),
    http.get('/api/admin/matches'),
  ]);
  donations.value = d1.data || [];
  demands.value = d2.data || [];
  matches.value = m.data || [];
}

onMounted(async () => {
  try {
    await load();
  } finally {
    loading.value = false;
  }
});

async function doMatch() {
  saving.value = true;
  try {
    await http.post('/api/admin/match', {
      donationId: selDon.value.id,
      demandId: selDem.value.id,
      remark: remark.value || '',
    });
    ElMessage.success('匹配成功');
    selDon.value = null;
    selDem.value = null;
    await load();
  } catch (e) {
    ElMessage.error(e.message);
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
h4 {
  margin: 0 0 8px;
}
.act {
  margin: 16px 0;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
h3 {
  margin: 16px 0 8px;
}
</style>
