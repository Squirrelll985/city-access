<template>
  <el-card class="card" shadow="never">
    <el-tabs v-model="tab">
      <el-tab-pane label="基本设置" name="basic">
        <el-form :model="form" label-width="100px" class="form" style="max-width: 520px">
          <el-form-item label="头像">
            <span class="pig">🐷</span>
            <span class="tip">演示环境使用默认头像</span>
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="form.nickname" placeholder="展示名称" />
          </el-form-item>
          <el-form-item label="账号">
            <el-input v-model="form.username" disabled />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" maxlength="11" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" />
          </el-form-item>
          <el-form-item label="性别">
            <el-radio-group v-model="form.gender">
              <el-radio label="男">男</el-radio>
              <el-radio label="女">女</el-radio>
              <el-radio label="未知">未知</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="save">保存设置</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>
      <el-tab-pane label="安全设置" name="sec">
        <el-form :model="pwdForm" label-width="100px" style="max-width: 520px">
          <el-form-item label="旧密码">
            <el-input v-model="pwdForm.oldPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="pwdForm.newPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="确认新密码">
            <el-input v-model="pwdForm.confirmPassword" type="password" show-password />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="pwdSaving" @click="changePassword">修改密码</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';
import { useAuthStore } from '../../stores/auth';

const auth = useAuthStore();
const tab = ref('basic');
const saving = ref(false);
const pwdSaving = ref(false);
const form = reactive({
  username: '',
  nickname: '',
  phone: '',
  email: '',
  gender: '未知',
});
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
});

onMounted(async () => {
  const { data } = await http.get('/api/auth/me');
  if (data) {
    form.username = data.username || '';
    form.nickname = data.nickname || data.realName || '';
    form.phone = data.phone || '';
    form.email = data.email || '';
    form.gender = data.gender || '未知';
  }
});

async function save() {
  saving.value = true;
  try {
    const { data } = await http.patch('/api/auth/profile', {
      nickname: form.nickname,
      phone: form.phone,
      email: form.email,
      gender: form.gender,
    });
    if (data && typeof data === 'object' && auth.token) {
      auth.setSession(auth.token, { ...auth.user, ...data });
    }
    ElMessage.success('已保存');
  } catch (e) {
    ElMessage.error(e.message);
  } finally {
    saving.value = false;
  }
}

async function changePassword() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword || !pwdForm.confirmPassword) {
    return ElMessage.warning('请填写完整密码信息');
  }
  pwdSaving.value = true;
  try {
    await http.post('/api/auth/password', { ...pwdForm });
    ElMessage.success('密码修改成功');
    pwdForm.oldPassword = '';
    pwdForm.newPassword = '';
    pwdForm.confirmPassword = '';
  } catch (e) {
    ElMessage.error(e.message || '修改失败');
  } finally {
    pwdSaving.value = false;
  }
}
</script>

<style scoped>
.card {
  border-radius: 12px !important;
}
.pig {
  font-size: 40px;
  vertical-align: middle;
  margin-right: 12px;
}
.tip {
  font-size: 13px;
  color: #8c8c8c;
}
.form {
  padding-top: 16px;
}
</style>
