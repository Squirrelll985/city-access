<template>
  <div>
    <el-row :gutter="14">
      <el-col :span="14">
        <div class="page-card">
          <div class="toolbar"><span class="toolbar-title">我的高考信息</span></div>
          <el-form :model="form" label-width="100px">
            <el-form-item label="手机号">
              <el-input :model-value="user?.phone" disabled />
            </el-form-item>
            <el-form-item label="姓名">
              <el-input v-model="form.realName" />
            </el-form-item>
            <el-form-item label="身份">
              <el-input :model-value="roleText" disabled />
            </el-form-item>
            <el-form-item label="高考省份">
              <el-input v-model="form.province" placeholder="如：浙江" />
            </el-form-item>
            <el-row>
              <el-col :span="12">
                <el-form-item label="分数">
                  <el-input-number v-model="form.score" :min="0" :max="750" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="位次">
                  <el-input-number v-model="form.rankNo" :min="1" style="width: 100%" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="选科">
              <el-input v-model="form.subjects" placeholder="如：物理,化学,生物" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="saveProfile">保存信息</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-col>

      <el-col :span="10">
        <div class="page-card">
          <div class="toolbar"><span class="toolbar-title">修改密码</span></div>
          <el-form ref="pwdRef" :model="pwd" :rules="pwdRules" label-width="90px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwd.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwd.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="savePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </div>
    </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { changePassword, getProfile, updateProfile } from '../api'
import { setUser, roleText, userStore } from '../store/user'

const user = ref(userStore.user)
const saving = ref(false)
const form = reactive({ realName: '', province: '', score: null, rankNo: null, subjects: '' })

const pwdRef = ref()
const pwd = reactive({ oldPassword: '', newPassword: '' })
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6-20 位', trigger: 'blur' }
  ]
}


async function load() {
  const res = await getProfile()
  user.value = res.data
  setUser(res.data)
  Object.assign(form, {
    realName: res.data.realName || '',
    province: res.data.province || '',
    score: res.data.score,
    rankNo: res.data.rankNo,
    subjects: res.data.subjects || ''
  })
}

async function saveProfile() {
  saving.value = true
  try {
    const res = await updateProfile({ ...form })
    setUser(res.data)
    ElMessage.success('保存成功')
  } finally {
    saving.value = false
  }
}

async function savePassword() {
  const valid = await pwdRef.value.validate().catch(() => false)
  if (!valid) return
  await changePassword({ ...pwd })
  ElMessage.success('密码修改成功，下次登录请使用新密码')
  pwd.oldPassword = ''
  pwd.newPassword = ''
}


onMounted(load)
</script>
