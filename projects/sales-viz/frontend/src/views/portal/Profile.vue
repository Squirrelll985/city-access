<template>
  <div class="profile">
    <div class="side">
      <div class="user-card">
        <el-avatar :size="66" :src="info.avatar || ''" class="avatar">
          {{ (info.realName || '会').slice(0, 1) }}
        </el-avatar>
        <div class="name">{{ info.realName || info.username }}</div>
        <el-tag size="small" type="success" effect="dark">{{ info.memberLevel }}</el-tag>
        <div class="points">
          <div class="num">{{ info.points || 0 }}</div>
          <div class="label">可用积分</div>
        </div>
      </div>
      <div class="menu">
        <div class="menu-item" :class="{ on: tab === 'info' }" @click="tab = 'info'">
          <el-icon><User /></el-icon>个人资料
        </div>
        <div class="menu-item" :class="{ on: tab === 'pwd' }" @click="tab = 'pwd'">
          <el-icon><Lock /></el-icon>修改密码
        </div>
        <div class="menu-item" :class="{ on: tab === 'level' }" @click="tab = 'level'">
          <el-icon><Medal /></el-icon>会员权益
        </div>
      </div>
    </div>

    <div class="main">
      <div class="card" v-if="tab === 'info'">
        <h3 class="section-title">个人资料</h3>
        <el-form :model="form" label-width="90px" style="max-width: 520px">
          <el-form-item label="用户名">
            <el-input :model-value="info.username" disabled />
          </el-form-item>
          <el-form-item label="姓名">
            <el-input v-model="form.realName" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" maxlength="11" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" />
          </el-form-item>
          <el-form-item label="性别">
            <el-radio-group v-model="form.gender">
              <el-radio :value="1">男</el-radio>
              <el-radio :value="2">女</el-radio>
              <el-radio :value="0">保密</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="save">保存修改</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="card" v-if="tab === 'pwd'">
        <h3 class="section-title">修改密码</h3>
        <el-form ref="pwdRef" :model="pwd" :rules="pwdRules" label-width="90px" style="max-width: 480px">
          <el-form-item label="原密码" prop="oldPassword">
            <el-input v-model="pwd.oldPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="新密码" prop="newPassword">
            <el-input v-model="pwd.newPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirm">
            <el-input v-model="pwd.confirm" type="password" show-password />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="changePwd">确认修改</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="card" v-if="tab === 'level'">
        <h3 class="section-title">会员权益</h3>
        <div class="level-banner">
          <div>
            <div class="lv-name">{{ info.memberLevel }}</div>
            <div class="lv-desc">消费 1 元累计 1 积分，积分达标自动升级，等级越高折扣越多</div>
          </div>
          <div class="lv-points">{{ info.points || 0 }} 分</div>
        </div>
        <el-table :data="levels" style="width: 100%; margin-top: 18px">
          <el-table-column prop="levelName" label="等级" width="140" />
          <el-table-column prop="minPoints" label="积分下限" width="120" />
          <el-table-column prop="maxPoints" label="积分上限" width="140" />
          <el-table-column label="会员折扣" width="120">
            <template #default="{ row }">{{ (Number(row.discount) * 10).toFixed(1) }} 折</template>
          </el-table-column>
          <el-table-column prop="remark" label="说明" />
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getUserInfo, updateUserInfo, changePassword } from '../../api'
import { useUserStore } from '../../stores/user'

const userStore = useUserStore()
const tab = ref('info')
const info = ref({})
const form = ref({ realName: '', phone: '', email: '', gender: 0 })
const pwdRef = ref()
const pwd = ref({ oldPassword: '', newPassword: '', confirm: '' })

const levels = ref([
  { levelName: '普通会员', minPoints: 0, maxPoints: 499, discount: 1.0, remark: '注册即成为普通会员' },
  { levelName: '银卡会员', minPoints: 500, maxPoints: 1999, discount: 0.98, remark: '累计积分满 500 分自动升级' },
  { levelName: '金卡会员', minPoints: 2000, maxPoints: 4999, discount: 0.97, remark: '累计积分满 2000 分自动升级' },
  { levelName: '钻石会员', minPoints: 5000, maxPoints: 999999, discount: 0.95, remark: '累计积分满 5000 分自动升级' }
])

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [{ required: true, min: 6, message: '新密码不少于 6 位', trigger: 'blur' }],
  confirm: [
    {
      validator: (r, v, cb) => (v !== pwd.value.newPassword ? cb(new Error('两次输入不一致')) : cb()),
      trigger: 'blur'
    }
  ]
}

async function load() {
  const res = await getUserInfo()
  info.value = res.data
  form.value = {
    realName: res.data.realName,
    phone: res.data.phone,
    email: res.data.email,
    gender: res.data.gender || 0
  }
}

async function save() {
  await updateUserInfo(form.value)
  ElMessage.success('保存成功')
  userStore.updateUser({ realName: form.value.realName })
  load()
}

async function changePwd() {
  await pwdRef.value.validate()
  await changePassword({ oldPassword: pwd.value.oldPassword, newPassword: pwd.value.newPassword })
  ElMessage.success('密码修改成功，请重新登录')
  userStore.logout()
  location.href = '/login'
}

onMounted(load)
</script>

<style scoped>
.profile {
  display: flex;
  gap: 18px;
  align-items: flex-start;
}

.side {
  width: 240px;
  flex-shrink: 0;
}

.user-card {
  background: #fff;
  border-radius: 14px;
  padding: 24px 20px;
  text-align: center;
}

.avatar {
  background: #2f9e44;
  font-size: 24px;
}

.name {
  font-size: 17px;
  font-weight: 600;
  margin: 12px 0 8px;
  color: #1f2937;
}

.points {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed #eef2f6;
}

.points .num {
  font-size: 24px;
  font-weight: 600;
  color: #e5484d;
}

.points .label {
  font-size: 12px;
  color: #94a3b8;
}

.menu {
  background: #fff;
  border-radius: 14px;
  padding: 8px;
  margin-top: 14px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 14px;
  border-radius: 8px;
  font-size: 14px;
  color: #475569;
  cursor: pointer;
}

.menu-item:hover {
  background: #f6f8fa;
}

.menu-item.on {
  background: #e9f7ec;
  color: #2f9e44;
  font-weight: 600;
}

.main {
  flex: 1;
}

.card {
  background: #fff;
  border-radius: 14px;
  padding: 22px 26px;
}

.level-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(100deg, #17452c, #2f8f52);
  border-radius: 12px;
  padding: 22px 26px;
  color: #fff;
}

.lv-name {
  font-size: 22px;
  font-weight: 600;
}

.lv-desc {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.75);
  margin-top: 8px;
}

.lv-points {
  font-size: 26px;
  font-weight: 600;
}
</style>
