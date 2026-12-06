<template>
  <div class="wrap">
    <el-card class="card" shadow="never">
      <el-avatar v-if="info.avatarUrl" :src="info.avatarUrl" :size="88" class="avatar-img" />
      <div v-else class="avatar">🐷</div>
      <div class="upload-row">
        <el-upload :http-request="uploadAvatar" :show-file-list="false" accept="image/*">
          <el-button size="small">上传头像</el-button>
        </el-upload>
        <span class="tip">建议 1:1 图片，上传后自动保存</span>
      </div>
      <h2 class="name">{{ info.realName || '管理员' }}</h2>
      <p class="sub">{{ info.nickname || '管理员' }}</p>
      <div class="rows">
        <div class="row"><span class="ico">📞</span><span class="k">电话：</span>{{ info.phone || '—' }}</div>
        <div class="row"><span class="ico">✉️</span><span class="k">邮箱：</span>{{ info.email || '—' }}</div>
        <div class="row"><span class="ico">🔑</span><span class="k">账号：</span>{{ info.username }}</div>
        <div class="row"><span class="ico">👤</span><span class="k">性别：</span>{{ info.gender || '—' }}</div>
      </div>
      <el-button type="primary" @click="$router.push('/admin/settings')">编辑资料</el-button>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';
import { useAuthStore } from '../../stores/auth';
import { normalizeUserForDisplay } from '../../utils/userDisplay';

const info = reactive({
  username: '',
  realName: '',
  nickname: '',
  phone: '',
  email: '',
  gender: '',
  avatarUrl: '',
});
const auth = useAuthStore();

onMounted(async () => {
  const { data } = await http.get('/api/auth/me');
  Object.assign(info, normalizeUserForDisplay(data || {}));
});

async function uploadAvatar(opt) {
  try {
    const fd = new FormData();
    const raw = opt.file?.raw ?? opt.file;
    fd.append('file', raw);
    const { data } = await http.post('/api/upload', fd);
    const url = data?.url || '';
    if (!url) throw new Error('上传失败');
    await http.patch('/api/auth/profile', { avatarUrl: url });
    info.avatarUrl = url;
    auth.setSession(auth.token, { ...auth.user, avatarUrl: url });
    ElMessage.success('头像已更新');
    opt.onSuccess?.({ url });
  } catch (e) {
    ElMessage.error(e.message || '上传失败');
    opt.onError?.(e);
  }
}
</script>

<style scoped>
.wrap {
  display: flex;
  justify-content: center;
  padding: 24px 0;
}
.card {
  max-width: 520px;
  width: 100%;
  text-align: center;
  border-radius: 12px !important;
}
.avatar {
  font-size: 72px;
  line-height: 1;
  margin-bottom: 16px;
}
.avatar-img {
  margin-bottom: 12px;
  border: 2px solid #e2e8f0;
}
.upload-row {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}
.tip {
  font-size: 12px;
  color: #94a3b8;
}
.name {
  margin: 0;
  font-size: 22px;
  color: #262626;
}
.sub {
  margin: 8px 0 24px;
  font-size: 14px;
  color: #8c8c8c;
}
.rows {
  text-align: left;
  max-width: 360px;
  margin: 0 auto 24px;
}
.row {
  background: #fafafa;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 10px;
  font-size: 14px;
  color: #434343;
  display: flex;
  align-items: center;
  gap: 8px;
}
.ico {
  width: 24px;
  text-align: center;
}
.k {
  color: #8c8c8c;
  min-width: 52px;
}
</style>
