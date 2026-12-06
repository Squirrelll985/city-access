<template>
  <AppLayout title="用户管理">
    <el-row :gutter="20"><el-col :xs="24" :md="12"><el-card><h3>个人信息</h3><el-form :model="profile" label-width="80px"><el-form-item label="用户名"><el-input v-model="profile.username" disabled /></el-form-item><el-form-item label="昵称"><el-input v-model="profile.nickname" /></el-form-item><el-form-item label="邮箱"><el-input v-model="profile.email" /></el-form-item><el-form-item label="手机号"><el-input v-model="profile.phone" /></el-form-item><el-button type="primary" @click="saveProfile">保存资料</el-button></el-form></el-card></el-col><el-col :xs="24" :md="12"><el-card><h3>密码重置</h3><el-form :model="password" label-width="80px"><el-form-item label="原密码"><el-input v-model="password.oldPassword" show-password /></el-form-item><el-form-item label="新密码"><el-input v-model="password.newPassword" show-password /></el-form-item><el-button type="warning" @click="savePassword">修改密码</el-button></el-form></el-card></el-col></el-row>
  </AppLayout>
</template>
<script>
import AppLayout from '../components/AppLayout.vue'
import { getProfile, updateProfile, updatePassword } from '../api/user'
export default { components: { AppLayout }, data() { return { profile: {}, password: {} } }, async created() { this.profile = await getProfile() }, methods: { async saveProfile() { this.profile = await updateProfile(this.profile); this.$message.success('已保存') }, async savePassword() { await updatePassword(this.password); this.password = {}; this.$message.success('密码已修改') } } }
</script>
