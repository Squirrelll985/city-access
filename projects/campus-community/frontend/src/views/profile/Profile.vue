<template>
  <div class="page-container" v-loading="loading">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="mb-6"
    >
      <h1 class="text-2xl font-bold gradient-text">个人中心</h1>
      <p class="text-gray-500 dark:text-gray-400 mt-1">管理你的个人信息与账号安全</p>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <div
        v-motion
        :initial="{ opacity: 0, x: -20 }"
        :enter="{ opacity: 1, x: 0, transition: { duration: 500 } }"
        class="glass-card p-6 text-center"
      >
        <el-avatar :size="96" :src="form.avatar" class="mx-auto mb-4 ring-4 ring-indigo-100 dark:ring-indigo-900" />
        <h2 class="text-xl font-bold">{{ form.nickname }}</h2>
        <p class="text-gray-400 mt-1">@{{ form.username }}</p>
        <el-tag class="mt-3" effect="plain">{{ roleMap[form.roleType] || form.roleType }}</el-tag>
        <p class="text-xs text-gray-400 mt-4">注册时间：{{ formatTime(form.createTime) }}</p>
      </div>

      <div class="lg:col-span-2 space-y-6">
        <div
          v-motion
          :initial="{ opacity: 0, y: 20 }"
          :enter="{ opacity: 1, y: 0, transition: { delay: 100, duration: 500 } }"
          class="glass-card p-6"
        >
          <h3 class="font-semibold text-lg mb-4 flex items-center gap-2">
            <el-icon class="text-indigo-500"><User /></el-icon>
            基本信息
          </h3>
          <el-form ref="profileRef" :model="form" :rules="profileRules" label-position="top">
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-x-4">
              <el-form-item label="昵称" prop="nickname">
                <el-input v-model="form.nickname" />
              </el-form-item>
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="form.email" />
              </el-form-item>
              <el-form-item label="手机号" prop="phone">
                <el-input v-model="form.phone" />
              </el-form-item>
              <el-form-item label="头像 URL" prop="avatar">
                <el-input v-model="form.avatar" placeholder="头像图片链接" />
              </el-form-item>
            </div>
            <el-button type="primary" :loading="saving" @click="handleUpdateProfile">保存修改</el-button>
          </el-form>
        </div>

        <div
          v-motion
          :initial="{ opacity: 0, y: 20 }"
          :enter="{ opacity: 1, y: 0, transition: { delay: 200, duration: 500 } }"
          class="glass-card p-6"
        >
          <h3 class="font-semibold text-lg mb-4 flex items-center gap-2">
            <el-icon class="text-red-500"><Lock /></el-icon>
            修改密码
          </h3>
          <el-form ref="pwdRef" :model="pwdForm" :rules="pwdRules" label-position="top">
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="pwdForm.confirmPassword" type="password" show-password />
            </el-form-item>
            <el-button type="danger" plain :loading="changingPwd" @click="handleChangePassword">修改密码</el-button>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { getProfile, updateProfile, updatePassword } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { formatTime, roleMap } from '@/utils/format'

const authStore = useAuthStore()
const loading = ref(false)
const saving = ref(false)
const changingPwd = ref(false)
const profileRef = ref<FormInstance>()
const pwdRef = ref<FormInstance>()

const form = reactive({
  username: '',
  nickname: '',
  email: '',
  phone: '',
  avatar: '',
  roleType: '',
  createTime: '',
})

const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const profileRules: FormRules = {
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
}

const validateConfirmPwd = (_rule: unknown, value: string, callback: (e?: Error) => void) => {
  if (value !== pwdForm.newPassword) callback(new Error('两次密码不一致'))
  else callback()
}

const pwdRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPwd, trigger: 'blur' },
  ],
}

async function loadProfile() {
  loading.value = true
  try {
    const res = await getProfile()
    Object.assign(form, res.data)
  } finally {
    loading.value = false
  }
}

async function handleUpdateProfile() {
  const valid = await profileRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const res = await updateProfile({
      nickname: form.nickname,
      email: form.email,
      phone: form.phone,
      avatar: form.avatar,
    })
    authStore.user = res.data
    localStorage.setItem('user', JSON.stringify(res.data))
    ElMessage.success('资料更新成功')
  } finally {
    saving.value = false
  }
}

async function handleChangePassword() {
  const valid = await pwdRef.value?.validate().catch(() => false)
  if (!valid) return
  changingPwd.value = true
  try {
    await updatePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功')
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirmPassword = ''
    pwdRef.value?.resetFields()
  } finally {
    changingPwd.value = false
  }
}

onMounted(loadProfile)
</script>
