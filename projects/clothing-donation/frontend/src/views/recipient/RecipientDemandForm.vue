<template>
  <div class="wrap">
    <el-card class="points-card">
      <template #header>
        <span class="h-icon">📍</span>
        捐赠点一览
      </template>
      <el-skeleton v-if="loadingPoints" :rows="3" animated />
      <el-table v-else :data="donationPoints" size="small" stripe max-height="240">
        <el-table-column prop="name" label="名称" min-width="100" />
        <el-table-column prop="address" label="地址" show-overflow-tooltip min-width="120" />
        <el-table-column prop="openTime" label="开放时间" show-overflow-tooltip min-width="110" />
      </el-table>
    </el-card>

    <el-card>
      <template #header>提交受赠需求</template>
      <el-form :model="form" label-width="120px" style="max-width: 640px">
        <el-form-item label="衣物类型" required>
          <el-input v-model="form.clothingType" />
        </el-form-item>
        <el-form-item label="需求数量" required>
          <el-input-number v-model="form.quantity" :min="1" />
        </el-form-item>
        <el-form-item label="适用人群" required>
          <el-input v-model="form.targetGroup" placeholder="如：留守儿童、老人" />
        </el-form-item>
        <el-form-item label="接收地址" required>
          <el-input v-model="form.receiveAddress" type="textarea" rows="2" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" rows="2" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="save">提交审核</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const saving = ref(false);
const loadingPoints = ref(true);
const donationPoints = ref([]);
const form = reactive({
  clothingType: '',
  quantity: 1,
  targetGroup: '',
  receiveAddress: '',
  remark: '',
});

async function save() {
  saving.value = true;
  try {
    await http.post('/api/demands', { ...form });
    ElMessage.success('已提交');
    Object.assign(form, {
      clothingType: '',
      quantity: 1,
      targetGroup: '',
      receiveAddress: '',
      remark: '',
    });
  } catch (e) {
    ElMessage.error(e.message);
  } finally {
    saving.value = false;
  }
}

onMounted(async () => {
  try {
    const { data } = await http.get('/api/public/points');
    donationPoints.value = data || [];
  } finally {
    loadingPoints.value = false;
  }
});
</script>

<style scoped>
.wrap {
  display: block;
}
.points-card {
  margin-bottom: 16px;
}
.h-icon {
  margin-right: 6px;
  opacity: 0.9;
}
</style>
