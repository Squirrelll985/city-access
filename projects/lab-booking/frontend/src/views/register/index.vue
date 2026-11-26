<template>
  <div class="auth-page">
    <div class="auth-shell">
      <!-- 品牌区 -->
      <aside class="auth-brand">
        <div class="brand-top">
          <div class="brand-badge"><i></i><i></i></div>
          <div>
            <div class="logo-text">智约</div>
            <div class="logo-sub">LAB BOOKING PLATFORM</div>
          </div>
        </div>

        <div class="brand-copy">
          <h1>加入智约<br />开启高效实验生活</h1>
          <p>
            注册学生账号后即可预约实验室设备、申领实验耗材，并实时查看预约进度与审批结果。
          </p>
        </div>

        <ul class="brand-features">
          <li>
            <span class="feat-icon"><el-icon><Tickets /></el-icon></span>
            <div>
              <b>预约进度可追踪</b>
              <small>待审批、已通过、使用中等状态一目了然</small>
            </div>
          </li>
          <li>
            <span class="feat-icon"><el-icon><Box /></el-icon></span>
            <div>
              <b>耗材领用线上化</b>
              <small>在线提交领用申请，审批通过后到实验室领取</small>
            </div>
          </li>
          <li>
            <span class="feat-icon"><el-icon><Bell /></el-icon></span>
            <div>
              <b>消息即时通知</b>
              <small>审批结果、使用提醒通过站内消息实时推送</small>
            </div>
          </li>
        </ul>

        <div class="brand-foot">© 2026 智约 · 实验室管理中心 · 开放时间 08:00 - 20:00</div>
      </aside>

      <!-- 表单区 -->
      <section class="auth-panel is-register">
        <div class="panel-head">
          <h2>注册学生账号</h2>
          <p>请填写真实信息，学号将作为实验室预约的凭证</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="auth-form"
          @keyup.enter="submit"
        >
          <div class="register-grid">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="form.username" placeholder="4-20 位字母或数字" clearable maxlength="20">
                <template #prefix><el-icon><User /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item label="姓名" prop="realName">
              <el-input v-model="form.realName" placeholder="请输入真实姓名" clearable maxlength="20">
                <template #prefix><el-icon><Postcard /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item label="密码" prop="password">
              <el-input
                v-model="form.password"
                type="password"
                placeholder="6-20 位密码"
                show-password
                maxlength="20"
              >
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input
                v-model="form.confirmPassword"
                type="password"
                placeholder="请再次输入密码"
                show-password
                maxlength="20"
              >
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item label="学号" prop="studentNo">
              <el-input v-model="form.studentNo" placeholder="8-20 位数字学号" clearable maxlength="20">
                <template #prefix><el-icon><School /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入手机号" clearable maxlength="11">
                <template #prefix><el-icon><Iphone /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item label="邮箱" prop="email" class="full">
              <el-input v-model="form.email" placeholder="用于接收预约提醒，如 student@lab.edu.cn" clearable maxlength="50">
                <template #prefix><el-icon><Message /></el-icon></template>
              </el-input>
            </el-form-item>
          </div>

          <el-form-item prop="agree" class="agree-item">
            <el-checkbox v-model="form.agree">
              我已阅读并同意《实验室设备使用规范》与《预约诚信管理办法》
            </el-checkbox>
          </el-form-item>

          <el-button type="primary" class="auth-submit" :loading="loading" @click="submit">
            {{ loading ? '注册中...' : '注 册' }}
          </el-button>
        </el-form>

        <div class="panel-foot">
          已有账号？<router-link to="/login">返回登录</router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/auth'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  studentNo: '',
  phone: '',
  email: '',
  agree: false
})

function validateConfirm(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 4, max: 20, message: '用户名长度为 4 - 20 个字符', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '用户名仅支持字母、数字与下划线', trigger: 'blur' }
  ],
  realName: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度为 2 - 20 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6 - 20 个字符', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateConfirm, trigger: 'blur' }],
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^\d{8,20}$/, message: '学号需为 8 - 20 位数字', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的 11 位手机号', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱地址', trigger: ['blur', 'change'] }
  ],
  agree: [
    {
      validator: (rule, value, callback) =>
        value ? callback() : callback(new Error('请先阅读并同意使用规范')),
      trigger: 'change'
    }
  ]
}

async function submit() {
  if (!formRef.value || loading.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  loading.value = true
  try {
    await register({
      username: form.username.trim(),
      password: form.password,
      realName: form.realName.trim(),
      studentNo: form.studentNo.trim(),
      phone: form.phone.trim(),
      email: form.email.trim()
    })
    ElMessage.success('注册成功，请使用新账号登录')
    router.push('/login')
  } catch (e) {
    // 错误提示由 axios 拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.agree-item {
  margin-bottom: 16px;
}

.agree-item :deep(.el-checkbox__label) {
  font-size: 12px;
  color: var(--text-sub);
  line-height: 1.6;
  white-space: normal;
}
</style>
