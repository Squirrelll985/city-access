<template>
  <div class="page">
    <div class="card-box">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="基本资料" name="profile">
          <el-form ref="profileForm" :model="profile" label-width="90px" style="max-width: 460px">
            <el-form-item label="用户名">
              <el-input :value="profile.username" disabled/>
            </el-form-item>
            <el-form-item label="真实姓名" prop="realName"
                          :rules="[{ required: true, message: '请输入真实姓名', trigger: 'blur' }]">
              <el-input v-model="profile.realName"/>
            </el-form-item>
            <el-form-item label="手机号" prop="phone"
                          :rules="[{ pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }]">
              <el-input v-model="profile.phone"/>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="saveProfile">保存修改</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="修改密码" name="password">
          <el-form ref="pwdForm" :model="pwd" label-width="90px" style="max-width: 460px">
            <el-form-item label="原密码" prop="oldPassword"
                          :rules="[{ required: true, message: '请输入原密码', trigger: 'blur' }]">
              <el-input v-model="pwd.oldPassword" type="password" show-password/>
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword"
                          :rules="[{ required: true, min: 6, message: '新密码至少 6 位', trigger: 'blur' }]">
              <el-input v-model="pwd.newPassword" type="password" show-password/>
            </el-form-item>
            <el-form-item label="确认密码" prop="confirm" :rules="[{ validator: checkConfirm, trigger: 'blur' }]">
              <el-input v-model="pwd.confirm" type="password" show-password/>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="savePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="我的发布" name="items">
          <el-tabs v-model="itemTab" type="card">
            <el-tab-pane label="失物信息" name="lost"/>
            <el-tab-pane label="招领信息" name="found"/>
          </el-tabs>
          <el-table :data="itemTab === 'lost' ? myLostList : myFoundList" stripe>
            <el-table-column prop="title" label="标题" min-width="160"/>
            <el-table-column prop="category" label="类别" width="100"/>
            <el-table-column label="地点" min-width="140">
              <template slot-scope="{ row }">
                {{ itemTab === 'lost' ? row.lostLocation : row.foundLocation }}
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100"/>
            <el-table-column prop="createTime" label="发布时间" width="160"/>
            <el-table-column label="操作" width="130">
              <template slot-scope="{ row }">
                <el-button type="text" @click="$router.push(`/item/${itemTab}/${row.itemId}`)">查看</el-button>
                <el-button type="text" style="color: #f56c6c" @click="removeItem(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script>
import {
  getUserInfo, updateProfile, updatePassword, myLost, myFound, deleteLost, deleteFound
} from '../api'

export default {
  name: 'Profile',
  data() {
    return {
      activeTab: 'profile',
      itemTab: 'lost',
      saving: false,
      profile: { username: '', realName: '', phone: '' },
      pwd: { oldPassword: '', newPassword: '', confirm: '' },
      myLostList: [],
      myFoundList: []
    }
  },
  mounted() {
    this.loadUser()
    this.loadItems()
  },
  methods: {
    loadUser() {
      getUserInfo().then(res => {
        this.profile = { username: res.data.username, realName: res.data.realName, phone: res.data.phone }
      })
    },
    loadItems() {
      myLost().then(res => { this.myLostList = res.data || [] })
      myFound().then(res => { this.myFoundList = res.data || [] })
    },
    saveProfile() {
      this.$refs.profileForm.validate(valid => {
        if (!valid) return
        this.saving = true
        updateProfile({ realName: this.profile.realName, phone: this.profile.phone }).then(() => {
          this.$message.success('个人信息修改成功')
          const user = JSON.parse(localStorage.getItem('user') || '{}')
          user.realName = this.profile.realName
          user.phone = this.profile.phone
          localStorage.setItem('user', JSON.stringify(user))
        }).finally(() => {
          this.saving = false
        })
      })
    },
    checkConfirm(rule, value, callback) {
      if (value !== this.pwd.newPassword) {
        callback(new Error('两次输入的密码不一致'))
      } else {
        callback()
      }
    },
    savePassword() {
      this.$refs.pwdForm.validate(valid => {
        if (!valid) return
        this.saving = true
        updatePassword({ oldPassword: this.pwd.oldPassword, newPassword: this.pwd.newPassword }).then(() => {
          this.$message.success('密码修改成功，请重新登录')
          localStorage.removeItem('token')
          localStorage.removeItem('user')
          this.$router.push('/login')
        }).finally(() => {
          this.saving = false
        })
      })
    },
    removeItem(row) {
      this.$confirm(`确定删除「${row.title}」吗？`, '提示', { type: 'warning' }).then(() => {
        const request = this.itemTab === 'lost' ? deleteLost(row.itemId) : deleteFound(row.itemId)
        request.then(() => {
          this.$message.success('删除成功')
          this.loadItems()
        })
      }).catch(() => {})
    }
  }
}
</script>
