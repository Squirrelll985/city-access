<template>
  <el-card title="个人信息">
    <el-form :model="form" label-width="100px" style="max-width:480px">
      <el-form-item label="用户名">
        <el-input v-model="form.username" disabled />
      </el-form-item>
      <el-form-item label="姓名">
        <el-input v-model="form.realName" />
      </el-form-item>
      <el-form-item label="手机">
        <el-input v-model="form.phone" />
      </el-form-item>
      <el-form-item label="邮箱">
        <el-input v-model="form.email" />
      </el-form-item>
      <el-form-item label="部门">
        <el-input v-model="form.department" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="saveProfile">保存资料</el-button>
      </el-form-item>
    </el-form>
    <el-divider />
    <div v-if="store.profile?.permissions?.length" style="margin-bottom:16px">
      <span style="margin-right:8px;color:#606266">权限码（RBAC）：</span>
      <el-tag v-for="p in store.profile.permissions" :key="p" size="small" style="margin:2px">{{ p }}</el-tag>
    </div>
    <el-divider />
    <h4>修改密码</h4>
    <el-form :model="pwd" label-width="100px" style="max-width:480px">
      <el-form-item label="原密码">
        <el-input v-model="pwd.oldPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="新密码">
        <el-input v-model="pwd.newPassword" type="password" show-password />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="savePwd">修改密码</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive, onMounted } from 'vue'
import http from '@/api/http'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'

const store = useUserStore()
const form = reactive({ username: '', realName: '', phone: '', email: '', department: '' })
const pwd = reactive({ oldPassword: '', newPassword: '' })

onMounted(async () => {
  await store.fetchProfile()
  Object.assign(form, store.profile || {})
})

async function saveProfile() {
  await http.put('/auth/profile', form)
  await store.fetchProfile()
  ElMessage.success('已保存')
}

async function savePwd() {
  await http.put('/auth/password', pwd)
  ElMessage.success('密码已修改')
  pwd.oldPassword = ''
  pwd.newPassword = ''
}
</script>
