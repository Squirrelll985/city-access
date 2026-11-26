<template>
  <el-drawer v-model="visible" direction="rtl" size="420px" :with-header="false" class="login-drawer">
    <div class="drawer-inner">
      <div class="drawer-head">
        <div class="brand">
          <span class="logo-mark">志</span>
          <div>
            <div class="brand-name">BSUS 志愿填报</div>
            <div class="brand-sub">学生-高校对接平台</div>
          </div>
        </div>
        <el-icon class="close" @click="visible = false"><Close /></el-icon>
      </div>

      <el-tabs v-model="tab" stretch class="tabs">
        <el-tab-pane label="登录" name="login">
          <el-form ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top"
                   @submit.prevent>
            <el-form-item label="用户名" prop="username">
              <el-input v-model="loginForm.username" size="large" placeholder="请输入用户名"
                        :prefix-icon="User" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="loginForm.password" size="large" type="password" show-password
                        placeholder="请输入密码" :prefix-icon="Lock" @keyup.enter="doLogin" />
            </el-form-item>
            <el-button type="primary" size="large" class="submit" :loading="loading" @click="doLogin">
              登 录
            </el-button>
          </el-form>

          <div class="demo">
            <div class="demo-title">演示账号（密码均为 123456）</div>
            <div class="demo-list">
              <el-tag v-for="d in demos" :key="d.username" class="demo-tag" @click="fill(d)">
                {{ d.label }}
              </el-tag>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="注册" name="register">
          <el-form ref="regRef" :model="regForm" :rules="regRules" label-position="top" @submit.prevent>
            <el-form-item label="用户名" prop="username">
              <el-input v-model="regForm.username" size="large" placeholder="3-20 位中文 / 字母 / 数字"
                        :prefix-icon="User" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="regForm.password" size="large" type="password" show-password
                        placeholder="至少 3 位" :prefix-icon="Lock" />
            </el-form-item>
            <el-form-item label="身份">
              <el-radio-group v-model="regForm.role">
                <el-radio-button value="STUDENT">学生</el-radio-button>
                <el-radio-button value="PARENT">家长</el-radio-button>
                <el-radio-button value="TEACHER">教师</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-row :gutter="10">
              <el-col :span="12">
                <el-form-item label="高考省份">
                  <el-select v-model="regForm.province" placeholder="选填" clearable filterable
                             style="width: 100%">
                    <el-option v-for="p in provinces" :key="p" :label="p" :value="p" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="分数">
                  <el-input-number v-model="regForm.score" :min="0" :max="750"
                                   style="width: 100%" controls-position="right" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-button type="primary" size="large" class="submit" :loading="loading" @click="doRegister">
              注 册
            </el-button>
          </el-form>
          <p class="tip">注册后即可保存志愿方案、导出 Word；浏览院校和政策无需登录。</p>
        </el-tab-pane>
      </el-tabs>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { login, register, rankOptions } from '../api'
import { setAuth } from '../store/user'

const props = defineProps({ modelValue: Boolean, initialTab: { type: String, default: 'login' } })
const emit = defineEmits(['update:modelValue'])

const router = useRouter()
const route = useRoute()

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const tab = ref(props.initialTab)
const loading = ref(false)
const loginRef = ref()
const regRef = ref()
const provinces = ref([])

const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', password: '', role: 'STUDENT', province: '', score: null })

const demos = [
  { label: '管理员', username: 'admin' },
  { label: '教师', username: 'teacher' },
  { label: '学生', username: 'student' },
  { label: '家长', username: 'parent' }
]

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const regRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_\u4e00-\u9fa5]{3,20}$/, message: '3-20 位中文/字母/数字/下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 3, max: 20, message: '密码至少 3 位', trigger: 'blur' }
  ]
}

function fill(demo) {
  loginForm.username = demo.username
  loginForm.password = '123456'
}

async function doLogin() {
  const valid = await loginRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await login({ ...loginForm })
    setAuth(res.data.token, res.data.user)
    ElMessage.success('登录成功')
    visible.value = false
    if (route.query.redirect) {
      router.push(String(route.query.redirect))
    } else if (route.path === '/') {
      router.push('/dashboard')
    }
  } finally {
    loading.value = false
  }
}

async function doRegister() {
  const valid = await regRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await register({ ...regForm })
    ElMessage.success('注册成功，正在登录')
    const res = await login({ username: regForm.username, password: regForm.password })
    setAuth(res.data.token, res.data.user)
    visible.value = false
    router.push('/dashboard')
  } finally {
    loading.value = false
  }
}

rankOptions().then((res) => {
  provinces.value = res.data?.provinces || []
}).catch(() => {})
</script>

<style scoped>
.drawer-inner {
  padding: 4px 6px;
}

.drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.logo-mark {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(135deg, #4f6ef7, #7c5cff);
  color: #fff;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-name {
  font-weight: 700;
  font-size: 15px;
  color: var(--text);
}

.brand-sub {
  font-size: 12px;
  color: var(--text-3);
}

.close {
  cursor: pointer;
  color: var(--text-3);
  font-size: 18px;
}

.tabs {
  margin-top: 6px;
}

.submit {
  width: 100%;
  margin-top: 4px;
}

.demo {
  margin-top: 22px;
  border-top: 1px dashed var(--border);
  padding-top: 14px;
}

.demo-title {
  font-size: 12px;
  color: var(--text-3);
  margin-bottom: 8px;
}

.demo-list {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.demo-tag {
  cursor: pointer;
}

.tip {
  font-size: 12px;
  color: var(--text-3);
  line-height: 1.7;
  margin-top: 12px;
}
</style>
