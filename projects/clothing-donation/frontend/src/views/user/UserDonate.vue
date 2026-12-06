<template>
  <el-card>
    <template #header>衣物捐赠登记</template>
    <el-form :model="form" label-width="120px" style="max-width: 640px">
      <el-form-item label="捐赠点" required>
        <div class="point-select">
          <el-select v-model="form.pointId" placeholder="请选择" style="width: 100%">
            <el-option v-for="p in points" :key="p.id" :label="pointLabel(p)" :value="p.id" />
          </el-select>
          <p v-if="selectedPoint" class="point-hint">
            <span v-if="selectedPoint.openTime">开放时间：{{ selectedPoint.openTime }}</span>
            <span v-if="selectedPoint.address" class="addr"> · {{ selectedPoint.address }}</span>
          </p>
        </div>
      </el-form-item>
      <el-form-item label="衣物类型" required>
        <el-input v-model="form.clothingType" placeholder="如：冬季外套" />
      </el-form-item>
      <el-form-item label="数量" required>
        <el-input-number v-model="form.quantity" :min="1" />
      </el-form-item>
      <el-form-item label="新旧程度" required>
        <el-select v-model="form.itemCondition">
          <el-option label="全新" value="全新" />
          <el-option label="九成新" value="九成新" />
          <el-option label="八成新" value="八成新" />
          <el-option label="可穿用旧衣" value="可穿用旧衣" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" rows="2" />
      </el-form-item>
      <el-form-item label="实物照片">
        <el-upload
          :http-request="doUpload"
          list-type="picture-card"
          :on-remove="onRemove"
          v-model:file-list="fileList"
          accept="image/*"
        >
          <span style="font-size: 12px">上传照片</span>
        </el-upload>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="saving" @click="save">提交登记</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const points = ref([]);
const saving = ref(false);

const selectedPoint = computed(() => points.value.find((p) => p.id === form.pointId) || null);

function pointLabel(p) {
  return p.openTime ? `${p.name}（${p.openTime}）` : p.name;
}
const form = reactive({
  pointId: null,
  clothingType: '',
  quantity: 1,
  itemCondition: '九成新',
  remark: '',
  photoUrls: [],
});
const fileList = ref([]);

async function doUpload(opt) {
  try {
    const fd = new FormData();
    const raw = opt.file?.raw ?? opt.file;
    fd.append('file', raw);
    const res = await http.post('/api/upload', fd);
    const url = res.data.url;
    form.photoUrls.push(url);
    opt.onSuccess(res.data);
  } catch (e) {
    opt.onError(e);
  }
}

function onRemove(file) {
  const u = file.url || file.response?.url;
  form.photoUrls = form.photoUrls.filter((x) => x !== u);
}

onMounted(async () => {
  const { data } = await http.get('/api/public/points');
  points.value = data || [];
  if (points.value.length) form.pointId = points.value[0].id;
});

async function save() {
  if (!form.pointId) return ElMessage.warning('请选择捐赠点');
  saving.value = true;
  try {
    await http.post('/api/donations', { ...form });
    ElMessage.success('已提交，请等待审核');
    form.remark = '';
    form.photoUrls = [];
    fileList.value = [];
  } catch (e) {
    ElMessage.error(e.message);
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.point-select {
  width: 100%;
  max-width: 520px;
}
.point-hint {
  margin: 8px 0 0;
  font-size: 13px;
  color: #64748b;
  line-height: 1.5;
}
.point-hint .addr {
  color: #94a3b8;
}
</style>
