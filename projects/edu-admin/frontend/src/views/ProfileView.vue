<template>
  <div>
    <div class="page-head">
      <div>
        <h1>个人中心</h1>
        <p>维护个人资料与账号安全</p>
      </div>
    </div>

    <div class="profile-grid">
      <div class="panel profile-card">
        <div class="profile-avatar">{{ initials }}</div>
        <h3>{{ user?.displayName || user?.username }}</h3>
        <p class="muted" style="font-size: 12px; margin: 4px 0 0">@{{ user?.username }}</p>
        <div class="role-tags">
          <el-tag :type="user?.role === 'ADMIN' ? 'danger' : 'primary'" effect="light">
            {{ roleLabel(user?.role) }}
          </el-tag>
          <el-tag type="success" effect="plain">正常</el-tag>
        </div>
        <div class="profile-meta">
          <div><span>账号</span><b>{{ user?.username }}</b></div>
          <div><span>角色</span><b>{{ roleLabel(user?.role) }}</b></div>
          <div><span>注册时间</span><b>{{ formatDateTime(user?.createdAt) }}</b></div>
          <div><span>最近登录</span><b>{{ formatDateTime(user?.lastLoginAt) }}</b></div>
        </div>
      </div>

      <div>
        <div class="panel">
          <div class="panel-head">
            <el-icon><EditPen /></el-icon>
            <h3>个人资料</h3>
            <span class="sub">修改后在系统内展示的名称</span>
          </div>
          <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-width="90px" style="max-width: 460px">
            <el-form-item label="显示名称" prop="displayName">
              <el-input v-model="profileForm.displayName" maxlength="20" placeholder="请输入显示名称" />
            </el-form-item>
            <el-form-item label="登录账号">
              <el-input :model-value="user?.username" disabled />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="profileSaving" @click="saveProfile">保存资料</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div class="panel">
          <div class="panel-head">
            <el-icon><Lock /></el-icon>
            <h3>修改密码</h3>
            <span class="sub">修改成功后需要重新登录</span>
          </div>
          <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px" style="max-width: 460px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-32 位新密码" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="pwdSaving" @click="changePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { authState, clearAuth, roleLabel, updateUser } from '../store/auth'
import { formatDateTime } from '../utils'

const router = useRouter()
const user = computed(() => authState.user)
const initials = computed(() => (user.value?.displayName || user.value?.username || 'U').slice(0, 1))

const profileFormRef = ref(null)
const pwdFormRef = ref(null)
const profileSaving = ref(false)
const pwdSaving = ref(false)

const profileForm = reactive({ displayName: user.value?.displayName || '' })
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const profileRules = {
  displayName: [{ required: true, message: '请输入显示名称', trigger: 'blur' }]
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== pwdForm.newPassword) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function saveProfile() {
  if (!(await profileFormRef.value.validate().catch(() => false))) return
  profileSaving.value = true
  try {
    const result = await authApi.updateProfile({ displayName: profileForm.displayName.trim() })
    updateUser(result.data)
    ElMessage.success('资料已更新')
  } finally {
    profileSaving.value = false
  }
}

async function changePassword() {
  if (!(await pwdFormRef.value.validate().catch(() => false))) return
  pwdSaving.value = true
  try {
    const result = await authApi.changePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    ElMessage.success(result.message || '密码修改成功，请重新登录')
    clearAuth()
    setTimeout(() => router.replace('/login'), 800)
  } finally {
    pwdSaving.value = false
  }
}
</script>
