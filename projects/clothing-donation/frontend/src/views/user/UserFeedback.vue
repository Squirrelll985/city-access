<template>
  <div class="wrap">
    <el-card>
      <template #header>反馈管理</template>
      <el-form :model="form" label-width="96px" style="max-width: 700px">
        <el-form-item label="新增反馈" />
        <el-form-item label="反馈标题" required>
          <el-input v-model="form.title" maxlength="80" placeholder="请输入反馈标题" />
        </el-form-item>
        <el-form-item label="内容" required>
          <el-input v-model="form.content" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="反馈图片（可选）">
          <div class="upload-line">
            <el-upload :http-request="uploadImage" :show-file-list="false" accept="image/*">
              <el-button>选择文件</el-button>
            </el-upload>
            <span class="file-tip">{{ form.imageUrl ? '已上传图片' : '未选择任何文件' }}</span>
          </div>
          <el-image v-if="form.imageUrl" :src="form.imageUrl" class="preview" :preview-src-list="[form.imageUrl]" />
        </el-form-item>
        <el-form-item label="评分（可选）">
          <el-rate v-model="form.rating" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="submit">提交反馈</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card style="margin-top: 16px">
      <template #header>我的反馈记录</template>
      <el-table :data="rows" border v-loading="loading">
        <el-table-column prop="title" label="标题" min-width="140" show-overflow-tooltip />
        <el-table-column prop="content" label="内容" min-width="180" show-overflow-tooltip />
        <el-table-column label="图片" width="90">
          <template #default="{ row }">
            <el-image v-if="row.imageUrl" :src="row.imageUrl" fit="cover" class="thumb" :preview-src-list="[row.imageUrl]" />
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column prop="rating" label="评分" width="90">
          <template #default="{ row }">{{ row.rating ? row.rating + ' 星' : '—' }}</template>
        </el-table-column>
        <el-table-column prop="adminReply" label="管理员回复" min-width="180" show-overflow-tooltip />
        <el-table-column prop="createTime" label="时间" width="170">
          <template #default="{ row }">{{ fmt(row.createTime) }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const loading = ref(true);
const saving = ref(false);
const rows = ref([]);
const form = reactive({
  title: '',
  content: '',
  imageUrl: '',
  rating: 0,
});

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : '';
}

async function load() {
  const { data } = await http.get('/api/feedback/mine');
  rows.value = data || [];
}

onMounted(async () => {
  try {
    await load();
  } finally {
    loading.value = false;
  }
});

async function uploadImage(opt) {
  try {
    const fd = new FormData();
    const raw = opt.file?.raw ?? opt.file;
    fd.append('file', raw);
    const { data } = await http.post('/api/upload', fd);
    form.imageUrl = data?.url || '';
    ElMessage.success('图片已上传');
    opt.onSuccess?.(data);
  } catch (e) {
    ElMessage.error(e.message || '上传失败');
    opt.onError?.(e);
  }
}

async function submit() {
  if (!form.title.trim() || !form.content.trim()) {
    return ElMessage.warning('请填写反馈标题和内容');
  }
  saving.value = true;
  try {
    await http.post('/api/feedback', {
      title: form.title,
      content: form.content,
      imageUrl: form.imageUrl || null,
      rating: form.rating || null,
    });
    ElMessage.success('反馈已提交');
    form.title = '';
    form.content = '';
    form.imageUrl = '';
    form.rating = 0;
    await load();
  } catch (e) {
    ElMessage.error(e.message || '提交失败');
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.upload-line {
  display: flex;
  align-items: center;
  gap: 10px;
}
.file-tip {
  color: #94a3b8;
  font-size: 12px;
}
.preview {
  width: 110px;
  height: 80px;
  border-radius: 6px;
  margin-top: 8px;
}
.thumb {
  width: 46px;
  height: 46px;
  border-radius: 6px;
}
</style>
