<template>
  <div class="profile-page">
    <div class="page-head">
      <h2>账号设置</h2>
      <p>查看当前管理员账号信息，并定期更新登录密码</p>
    </div>

    <div class="profile-grid">
      <div class="panel account-panel">
        <div class="account-head">
          <img v-if="profile.avatar" :src="profile.avatar" class="account-avatar" alt="" />
          <div v-else class="account-avatar account-avatar-text">{{ store.initial }}</div>
          <div class="account-name">{{ profile.name || profile.username || '平台管理员' }}</div>
          <div class="account-role">{{ profile.role || '平台管理员' }}</div>
        </div>

        <div class="account-body">
          <div class="info-row">
            <span>登录账号</span>
            <strong>{{ profile.username || '—' }}</strong>
          </div>
          <div class="info-row">
            <span>账号编号</span>
            <strong>{{ profile.id || '—' }}</strong>
          </div>
          <div class="info-row">
            <span>账号状态</span>
            <span class="dot-tag" :class="profile.status !== 0 ? 'ok' : 'danger'">
              <i></i>{{ profile.status !== 0 ? '正常使用' : '已禁用' }}
            </span>
          </div>
          <div class="info-row">
            <span>创建时间</span>
            <strong>{{ profile.createTime || '—' }}</strong>
          </div>
        </div>

        <p class="account-tip">账号由平台统一分配，如需调整权限请联系超级管理员。</p>
      </div>

      <div class="panel password-panel">
        <div class="panel-head">
          <h3>修改密码</h3>
          <span class="hint">修改后请使用新密码重新登录</span>
        </div>

        <div class="panel-body">
          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-width="96px"
            class="password-form"
            @submit.prevent
          >
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input
                v-model="form.oldPassword"
                type="password"
                show-password
                placeholder="请输入当前登录密码"
                autocomplete="off"
              />
            </el-form-item>

            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="form.newPassword"
                type="password"
                show-password
                placeholder="6 位以上，建议字母与数字组合"
                autocomplete="off"
              />
            </el-form-item>

            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input
                v-model="form.confirmPassword"
                type="password"
                show-password
                placeholder="请再次输入新密码"
                autocomplete="off"
              />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" :loading="saving" @click="submit">保存新密码</el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>

          <div class="security-tip">
            <div class="security-title">
              <el-icon><Lock /></el-icon>
              <span>密码安全建议</span>
            </div>
            <ul>
              <li>长度不少于 6 位，避免使用生日、手机号等易被猜到的组合。</li>
              <li>建议同时包含字母与数字，并定期更换。</li>
              <li>请勿将管理员账号借给他人使用，离开电脑前及时退出登录。</li>
            </ul>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Lock } from '@element-plus/icons-vue'
import { changeAdminPassword, getProfile } from '../api'
import { useAdminStore } from '../store/admin'

defineOptions({ name: 'AdminProfile' })

const store = useAdminStore()

const profile = ref({})
const formRef = ref(null)
const saving = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const rules = {
  oldPassword: [{ required: true, message: '请输入当前登录密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '新密码长度不能少于 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== form.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

function resetForm() {
  form.oldPassword = ''
  form.newPassword = ''
  form.confirmPassword = ''
  formRef.value?.clearValidate()
}

async function submit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    await changeAdminPassword({
      oldPassword: form.oldPassword,
      newPassword: form.newPassword
    })
    ElMessage.success('密码已修改，请牢记新密码')
    resetForm()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  try {
    const res = await getProfile()
    if (res.data) {
      profile.value = res.data
      store.setAdmin(res.data)
    }
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
})
</script>

<style scoped>
.profile-grid {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

/* ---------------- 账号卡片 ---------------- */
.account-panel {
  padding: 26px 22px 20px;
}

.account-head {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--line);
}

.account-avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  object-fit: cover;
  background: var(--orange-l);
  box-shadow: 0 0 0 4px #fdf6ef;
}

.account-avatar-text {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--orange-d);
  font-size: 26px;
  font-weight: 700;
}

.account-name {
  margin-top: 14px;
  color: var(--ink);
  font-size: 16px;
  font-weight: 700;
}

.account-role {
  margin-top: 6px;
  padding: 2px 10px;
  border-radius: 20px;
  background: var(--orange-l);
  color: var(--orange-d);
  font-size: 11.5px;
}

.account-body {
  padding: 8px 0 4px;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px dashed var(--line);
  font-size: 12.5px;
}

.info-row:last-child {
  border-bottom: none;
}

.info-row > span:first-child {
  color: var(--ink-3);
}

.info-row strong {
  color: var(--ink);
  font-weight: 600;
  font-family: "Times New Roman", Georgia, serif;
  font-size: 13px;
}

.account-tip {
  margin: 12px 0 0;
  padding: 11px 12px;
  border-radius: 9px;
  background: #fbf7f0;
  color: var(--ink-4);
  font-size: 11.5px;
  line-height: 1.7;
}

/* ---------------- 修改密码 ---------------- */
.password-form {
  max-width: 470px;
}

.password-form :deep(.el-form-item) {
  margin-bottom: 20px;
}

.password-form :deep(.el-input__wrapper) {
  padding: 2px 12px;
}

.security-tip {
  margin-top: 8px;
  padding: 15px 17px;
  border: 1px dashed var(--line);
  border-radius: 11px;
  background: #fdfaf5;
}

.security-title {
  display: flex;
  align-items: center;
  gap: 7px;
  color: var(--ink);
  font-size: 12.5px;
  font-weight: 700;
}

.security-title .el-icon {
  color: var(--gold);
  font-size: 14px;
}

.security-tip ul {
  margin: 9px 0 0;
  padding-left: 17px;
  color: var(--ink-3);
  font-size: 11.5px;
  line-height: 2;
}

@media (max-width: 1180px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}
</style>
