<template>
  <div class="page">
    <div class="section-title">个人中心</div>

    <div class="panel user-panel">
      <el-tabs v-model="tab" tab-position="left" class="user-tabs">
        <el-tab-pane label="基本资料" name="profile">
          <div class="pane">
            <el-form :model="profile" label-width="90px" class="form">
              <el-form-item label="头像">
                <el-upload :show-file-list="false" :http-request="uploadAvatar" accept="image/*">
                  <div class="avatar-box">
                    <el-avatar :size="72" :src="profile.avatar || ''">{{ userStore.displayName.slice(0, 1) }}</el-avatar>
                    <div class="text-muted upload-tip">点击上传头像</div>
                  </div>
                </el-upload>
              </el-form-item>
              <el-form-item label="账号">
                <el-input :model-value="userStore.user?.username" disabled />
              </el-form-item>
              <el-form-item label="昵称">
                <el-input v-model="profile.nickname" maxlength="20" />
              </el-form-item>
              <el-form-item label="手机号">
                <el-input v-model="profile.phone" maxlength="20" />
              </el-form-item>
              <el-form-item label="邮箱">
                <el-input v-model="profile.email" maxlength="50" />
              </el-form-item>
              <el-form-item>
                <el-button type="danger" :loading="saving" @click="saveProfile">保存资料</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>

        <el-tab-pane label="收货地址" name="address">
          <div class="pane">
            <div class="flex-between pane-head">
              <span class="text-muted">最多保存多个地址，结算时可选择使用</span>
              <el-button type="danger" size="small" @click="openAddressDialog()">新增地址</el-button>
            </div>
            <el-table :data="addresses" size="small">
              <el-table-column prop="receiver" label="收货人" width="100" />
              <el-table-column prop="phone" label="电话" width="130" />
              <el-table-column prop="region" label="地区" width="150" />
              <el-table-column prop="detail" label="详细地址" show-overflow-tooltip />
              <el-table-column label="默认" width="80" align="center">
                <template #default="{ row }">
                  <el-tag v-if="row.isDefault === 1" type="danger" size="small">默认</el-tag>
                  <span v-else class="text-muted">-</span>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="190" align="center">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openAddressDialog(row)">编辑</el-button>
                  <el-button v-if="row.isDefault !== 1" link type="primary" @click="setDefault(row)">设为默认</el-button>
                  <el-button link type="danger" @click="removeAddress(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!addresses.length" description="还没有收货地址" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="我的优惠券" name="coupon">
          <div class="pane">
            <div v-for="c in myCoupons" :key="c.userCouponId" class="coupon-row">
              <div class="coupon-amount">¥{{ money(c.discountAmount) }}</div>
              <div class="coupon-info">
                <div class="coupon-name">{{ c.name }}</div>
                <div class="text-muted">满 ¥{{ money(c.thresholdAmount) }} 可用 · 有效期至 {{ c.endTime }}</div>
              </div>
              <el-tag :type="c.status === 0 ? 'danger' : 'info'" effect="plain">
                {{ c.status === 0 ? '未使用' : c.status === 1 ? '已使用' : '已过期' }}
              </el-tag>
            </div>
            <el-empty v-if="!myCoupons.length" description="还没有优惠券，去领券中心看看吧">
              <el-button type="danger" @click="$router.push('/coupons')">去领券</el-button>
            </el-empty>
          </div>
        </el-tab-pane>

        <el-tab-pane label="修改密码" name="password">
          <div class="pane">
            <el-form ref="passwordRef" :model="passwordForm" :rules="passwordRules" label-width="90px" class="form">
              <el-form-item label="原密码" prop="oldPassword">
                <el-input v-model="passwordForm.oldPassword" type="password" show-password />
              </el-form-item>
              <el-form-item label="新密码" prop="newPassword">
                <el-input v-model="passwordForm.newPassword" type="password" show-password />
              </el-form-item>
              <el-form-item label="确认密码" prop="confirm">
                <el-input v-model="passwordForm.confirm" type="password" show-password />
              </el-form-item>
              <el-form-item>
                <el-button type="danger" :loading="saving" @click="changePassword">确认修改</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="addressVisible" :title="addressForm.id ? '编辑地址' : '新增地址'" width="520px">
      <el-form :model="addressForm" label-width="90px">
        <el-form-item label="收货人"><el-input v-model="addressForm.receiver" maxlength="20" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="addressForm.phone" maxlength="20" /></el-form-item>
        <el-form-item label="所在地区"><el-input v-model="addressForm.region" placeholder="如：浙江省 杭州市 西湖区" /></el-form-item>
        <el-form-item label="详细地址"><el-input v-model="addressForm.detail" type="textarea" :rows="2" maxlength="100" /></el-form-item>
        <el-form-item label="设为默认"><el-switch v-model="addressForm.isDefault" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addressVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="saveAddress">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addressApi, authApi, couponApi, uploadApi } from '../../api'
import { useUserStore } from '../../stores/user'
import { money } from '../../utils/constants'

const userStore = useUserStore()
const tab = ref('profile')
const saving = ref(false)
const profile = reactive({ nickname: '', phone: '', email: '', avatar: '' })
const addresses = ref([])
const myCoupons = ref([])
const addressVisible = ref(false)
const addressForm = reactive({ id: null, receiver: '', phone: '', region: '', detail: '', isDefault: 0 })
const passwordRef = ref()
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6-20 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordForm.newPassword) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function loadProfile() {
  const me = await authApi.me()
  profile.nickname = me.nickname || ''
  profile.phone = me.phone || ''
  profile.email = me.email || ''
  profile.avatar = me.avatar || ''
}

async function saveProfile() {
  saving.value = true
  try {
    const user = await authApi.updateProfile(profile)
    userStore.user = user
    localStorage.setItem('user', JSON.stringify(user))
    ElMessage.success('资料已更新')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function uploadAvatar(option) {
  try {
    const res = await uploadApi.upload(option.file)
    profile.avatar = res.url
    ElMessage.success('头像上传成功，记得点击保存')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function loadAddresses() {
  addresses.value = await addressApi.list()
}

function openAddressDialog(row) {
  Object.assign(addressForm, row || { id: null, receiver: '', phone: '', region: '', detail: '', isDefault: 0 })
  addressVisible.value = true
}

async function saveAddress() {
  saving.value = true
  try {
    if (addressForm.id) {
      await addressApi.update(addressForm.id, addressForm)
    } else {
      await addressApi.save(addressForm)
    }
    addressVisible.value = false
    await loadAddresses()
    ElMessage.success('地址已保存')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function setDefault(row) {
  try {
    await addressApi.setDefault(row.id)
    await loadAddresses()
    ElMessage.success('已设为默认地址')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function removeAddress(row) {
  try {
    await ElMessageBox.confirm('确定删除该收货地址吗？', '删除地址', { type: 'warning' })
    await addressApi.remove(row.id)
    await loadAddresses()
    ElMessage.success('已删除')
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

async function loadCoupons() {
  myCoupons.value = await couponApi.my()
}

async function changePassword() {
  await passwordRef.value.validate()
  saving.value = true
  try {
    await authApi.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码修改成功')
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirm = ''
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  try {
    await Promise.all([loadProfile(), loadAddresses(), loadCoupons()])
  } catch (e) {
    ElMessage.error(e.message)
  }
})
</script>

<style scoped>
.user-panel {
  padding: 10px 20px 30px;
  min-height: 520px;
}

.user-tabs {
  min-height: 460px;
}

.pane {
  padding: 10px 20px;
}

.form {
  max-width: 460px;
}

.upload-tip {
  margin-top: 2px;
  font-size: 12px;
}

.avatar-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.pane-head {
  margin-bottom: 12px;
}

.coupon-row {
  display: flex;
  align-items: center;
  gap: 18px;
  border: 1px dashed #f0c9c4;
  background: #fff8f7;
  border-radius: 10px;
  padding: 14px 18px;
  margin-bottom: 12px;
}

.coupon-amount {
  font-size: 24px;
  font-weight: 700;
  color: #e4393c;
  width: 96px;
}

.coupon-info {
  flex: 1;
}

.coupon-name {
  font-weight: 600;
  margin-bottom: 4px;
}
</style>
