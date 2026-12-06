<template>
  <el-card>
    <template #header>去向追踪维护</template>
    <el-form inline>
      <el-form-item label="捐赠单号">
        <el-input v-model="donationId" placeholder="请输入捐赠单号（数字编号）" clearable style="width: 220px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadTrack">加载记录</el-button>
      </el-form-item>
    </el-form>
    <el-timeline v-if="tracks.length">
      <el-timeline-item v-for="t in tracks" :key="t.id" :timestamp="fmt(t.recordTime)">
        <b>{{ t.stage }}</b> {{ t.locationInfo || '' }}
        <div class="muted">{{ t.description }}</div>
      </el-timeline-item>
    </el-timeline>
    <el-divider />
    <h4>新增节点</h4>
    <el-form :model="form" label-width="100px" style="max-width: 520px">
      <el-form-item label="捐赠单号" required>
        <el-input-number v-model="form.donationId" :min="1" />
      </el-form-item>
      <el-form-item label="环节" required>
        <el-select v-model="form.stage">
          <el-option label="分站接收" value="分站接收" />
          <el-option label="分拣消毒" value="分拣消毒" />
          <el-option label="入库" value="入库" />
          <el-option label="运输途中" value="运输途中" />
          <el-option label="送达受赠点" value="送达受赠点" />
        </el-select>
      </el-form-item>
      <el-form-item label="位置">
        <el-input v-model="form.locationInfo" />
      </el-form-item>
      <el-form-item label="说明">
        <el-input v-model="form.description" type="textarea" rows="2" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const donationId = ref('');
const tracks = ref([]);
const saving = ref(false);
const form = reactive({
  donationId: null,
  stage: '分站接收',
  locationInfo: '',
  description: '',
});

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : '';
}

async function loadTrack() {
  if (!donationId.value) return;
  const { data } = await http.get('/api/admin/destinations', {
    params: { donationId: donationId.value },
  });
  tracks.value = data || [];
}

async function save() {
  saving.value = true;
  try {
    await http.post('/api/admin/destinations', { ...form });
    ElMessage.success('已添加');
    donationId.value = String(form.donationId);
    await loadTrack();
  } catch (e) {
    ElMessage.error(e.message);
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.muted {
  color: #909399;
  font-size: 13px;
}
h4 {
  margin: 0 0 12px;
}
</style>
