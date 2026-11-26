<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">个人中心</div>
        <div class="page-desc">维护个人资料与账号安全，头像与姓名会展示在预约记录中</div>
      </div>
    </div>

    <div class="profile-grid">
      <!-- 左侧资料卡 -->
      <section class="profile-card">
        <div class="profile-cover"></div>
        <div class="profile-avatar-wrap">
          <el-upload
            class="avatar-uploader"
            :show-file-list="false"
            :http-request="uploadAvatar"
            accept="image/jpeg,image/jpg,image/png,image/gif,image/webp"
            :disabled="avatarUploading"
          >
            <div class="avatar-box" v-loading="avatarUploading">
              <el-avatar :size="88" :src="form.avatar ? resolveFileUrl(form.avatar) : undefined" class="profile-avatar">
                {{ avatarText(userStore.displayName) }}
              </el-avatar>
              <div class="avatar-mask">
                <el-icon><Camera /></el-icon>
                <span>更换头像</span>
              </div>
            </div>
          </el-upload>
        </div>

        <div class="profile-name">{{ userStore.displayName }}</div>
        <div class="profile-role">
          <el-tag :type="getDict(ROLE_MAP, userStore.role).type" effect="light" size="small">
            {{ getDict(ROLE_MAP, userStore.role).label }}
          </el-tag>
          <span class="profile-no">{{ userStore.user?.studentNo || '未填写学号' }}</span>
        </div>

        <div class="credit-box">
          <div class="credit-head">
            <span>信用分</span>
            <b :class="{ 'is-low': userStore.creditScore < 60 }">{{ userStore.creditScore }}</b>
          </div>
          <div class="credit-bar">
            <div
              class="credit-bar-inner"
              :class="{ 'is-low': userStore.creditScore < 60 }"
              :style="{ width: `${Math.min(Number(userStore.creditScore) || 0, 100)}%` }"
            ></div>
          </div>
          <div class="credit-tip">
            {{ userStore.creditScore < 60 ? '信用分低于 60，暂不能预约设备' : '信用分良好，可正常预约设备' }}
          </div>
        </div>

        <ul class="profile-meta">
          <li>
            <span class="meta-label">用户名</span>
            <span class="meta-value">{{ userStore.user?.username || '-' }}</span>
          </li>
          <li>
            <span class="meta-label">学号 / 工号</span>
            <span class="meta-value">{{ userStore.user?.studentNo || '-' }}</span>
          </li>
          <li>
            <span class="meta-label">注册时间</span>
            <span class="meta-value">{{ formatDate(userStore.user?.createTime) }}</span>
          </li>
        </ul>
      </section>

      <!-- 右侧表单 -->
      <PageCard class="profile-panel">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="基本资料" name="info">
            <el-form
              ref="infoFormRef"
              :model="form"
              :rules="infoRules"
              label-width="90px"
              class="profile-form"
            >
              <el-form-item label="用户名">
                <el-input :model-value="userStore.user?.username" disabled />
                <div class="field-tip">用户名由系统分配，不支持修改</div>
              </el-form-item>
              <el-form-item label="姓名" prop="realName">
                <el-input v-model="form.realName" placeholder="请输入真实姓名" maxlength="20" />
              </el-form-item>
              <el-form-item label="学号 / 工号">
                <el-input :model-value="userStore.user?.studentNo" disabled />
              </el-form-item>
              <el-form-item label="手机号" prop="phone">
                <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" />
              </el-form-item>
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="saving" @click="saveProfile">保存修改</el-button>
                <el-button @click="resetForm">重置</el-button>
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <el-tab-pane label="修改密码" name="password">
            <el-form
              ref="pwdFormRef"
              :model="pwdForm"
              :rules="pwdRules"
              label-width="110px"
              class="profile-form"
            >
              <el-form-item label="当前密码" prop="oldPassword">
                <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
              </el-form-item>
              <el-form-item label="新密码" prop="newPassword">
                <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="请输入新密码（6-20 位）" />
              </el-form-item>
              <el-form-item label="确认新密码" prop="confirmPassword">
                <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="pwdSaving" @click="savePassword">确认修改</el-button>
              </el-form-item>
            </el-form>

            <el-alert
              type="warning"
              :closable="false"
              show-icon
              title="修改密码成功后需要重新登录，请妥善保管新密码"
              class="pwd-tip"
            />
          </el-tab-pane>
        </el-tabs>
      </PageCard>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import { uploadFile } from '@/api/file'
import { changePassword } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import { resetRouter } from '@/router'
import { ROLE_MAP, getDict } from '@/utils/dict'
import { avatarText, formatDate, resolveFileUrl } from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('info')
const saving = ref(false)
const pwdSaving = ref(false)
const avatarUploading = ref(false)

const infoFormRef = ref(null)
const pwdFormRef = ref(null)

const form = reactive({
  realName: '',
  phone: '',
  email: '',
  avatar: ''
})

const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const infoRules = {
  realName: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度为 2 - 20 个字符', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的 11 位手机号', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱地址', trigger: ['blur', 'change'] }
  ]
}

function validateConfirm(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== pwdForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6 - 20 个字符', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateConfirm, trigger: 'blur' }]
}

function fillForm() {
  const user = userStore.user || {}
  form.realName = user.realName || ''
  form.phone = user.phone || ''
  form.email = user.email || ''
  form.avatar = user.avatar || ''
}

function resetForm() {
  fillForm()
  infoFormRef.value?.clearValidate()
  ElMessage.info('已恢复为当前保存的资料')
}

async function uploadAvatar(options) {
  const file = options.file
  const allowed = ['image/jpeg', 'image/jpg', 'image/png', 'image/gif', 'image/webp']
  if (!allowed.includes(file.type)) {
    ElMessage.error('仅支持 jpg / png / gif / webp 格式的图片')
    return
  }
  if (file.size / 1024 / 1024 > 5) {
    ElMessage.error('图片大小不能超过 5MB')
    return
  }
  avatarUploading.value = true
  try {
    const data = await uploadFile(file)
    const url = data?.url || data
    if (url) {
      form.avatar = url
      ElMessage.success('头像上传成功，点击「保存修改」后生效')
    }
  } catch (e) {
    // 统一错误提示
  } finally {
    avatarUploading.value = false
  }
}

async function saveProfile() {
  if (!infoFormRef.value) return
  try {
    await infoFormRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    await userStore.updateProfile({
      realName: form.realName.trim(),
      phone: form.phone.trim(),
      email: form.email.trim(),
      avatar: form.avatar || null
    })
    ElMessage.success('个人资料已更新')
  } catch (e) {
    // 统一错误提示
  } finally {
    saving.value = false
  }
}

async function savePassword() {
  if (!pwdFormRef.value) return
  try {
    await pwdFormRef.value.validate()
  } catch (e) {
    return
  }
  pwdSaving.value = true
  try {
    await changePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    ElMessage.success('密码修改成功，请重新登录')
    userStore.logout()
    resetRouter()
    router.replace('/login')
  } catch (e) {
    // 统一错误提示
  } finally {
    pwdSaving.value = false
  }
}

onMounted(async () => {
  if (!userStore.user) {
    try {
      await userStore.fetchProfile()
    } catch (e) {
      // 忽略，使用已有信息
    }
  }
  fillForm()
})
</script>

<style scoped>
.profile-grid {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.profile-card {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  text-align: center;
  padding-bottom: 20px;
}

.profile-cover {
  height: 96px;
  background: linear-gradient(120deg, #2f6bff 0%, #5c8bff 46%, #8fb4ff 100%);
  position: relative;
}

.profile-cover::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image: radial-gradient(circle at 22% 30%, rgba(255, 255, 255, 0.35) 0%, transparent 34%),
    radial-gradient(circle at 76% 70%, rgba(255, 255, 255, 0.22) 0%, transparent 30%);
}

.profile-avatar-wrap {
  display: flex;
  justify-content: center;
  margin-top: -44px;
  position: relative;
  z-index: 1;
}

.avatar-uploader :deep(.el-upload) {
  border-radius: 50%;
}

.avatar-box {
  position: relative;
  width: 88px;
  height: 88px;
  border-radius: 50%;
  border: 4px solid #fff;
  box-shadow: 0 6px 16px rgba(31, 45, 61, 0.16);
  overflow: hidden;
  cursor: pointer;
  background: #fff;
}

.profile-avatar {
  background: linear-gradient(135deg, #2f6bff, #6b96ff);
  color: #fff;
  font-size: 30px;
  font-weight: 700;
}

.avatar-mask {
  position: absolute;
  inset: 0;
  background: rgba(20, 36, 62, 0.55);
  color: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  font-size: 10px;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.avatar-mask .el-icon {
  font-size: 18px;
}

.avatar-box:hover .avatar-mask {
  opacity: 1;
}

.profile-name {
  margin-top: 12px;
  font-size: 17px;
  font-weight: 700;
  color: #17253d;
}

.profile-role {
  margin-top: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.profile-no {
  font-size: 12px;
  color: var(--text-muted);
}

.credit-box {
  margin: 18px 20px 0;
  padding: 12px 14px;
  background: #f8fafd;
  border: 1px solid var(--border-light);
  border-radius: 9px;
  text-align: left;
}

.credit-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-sub);
}

.credit-head b {
  font-size: 20px;
  color: #21a675;
}

.credit-head b.is-low {
  color: #f56c6c;
}

.credit-bar {
  height: 6px;
  border-radius: 6px;
  background: #e9eff8;
  overflow: hidden;
  margin-top: 8px;
}

.credit-bar-inner {
  height: 100%;
  border-radius: 6px;
  background: linear-gradient(90deg, #36c5a5, #2f9e7f);
  transition: width 0.5s ease;
}

.credit-bar-inner.is-low {
  background: linear-gradient(90deg, #ff9a9a, #f56c6c);
}

.credit-tip {
  margin-top: 8px;
  font-size: 11px;
  color: var(--text-muted);
}

.profile-meta {
  list-style: none;
  margin: 18px 20px 0;
  padding: 0;
  text-align: left;
}

.profile-meta li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 0;
  border-bottom: 1px dashed var(--border-light);
  font-size: 12px;
}

.profile-meta li:last-child {
  border-bottom: none;
}

.meta-label {
  color: var(--text-muted);
}

.meta-value {
  color: #2c3e57;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-panel {
  min-height: 480px;
}

.profile-panel :deep(.el-tabs__header) {
  margin-bottom: 24px;
}

.profile-form {
  max-width: 520px;
}

.avatar-inline {
  width: 220px;
}

.field-tip {
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.6;
  margin-top: 2px;
}

.pwd-tip {
  max-width: 520px;
  margin-top: 6px;
}

@media (max-width: 1100px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
  .profile-card {
    padding-bottom: 16px;
  }
  .profile-form {
    max-width: 100%;
  }
  .profile-panel {
    min-height: auto;
  }
}
</style>
