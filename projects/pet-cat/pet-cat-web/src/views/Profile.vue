<template>
  <div class="profile">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <span>个人中心</span>
        </div>
        <div class="hero-main">
          <div>
            <p class="kicker">MY ACCOUNT · 个人中心</p>
            <h1 class="display">你好，{{ user?.nickname || '铲屎官' }}</h1>
            <p class="hero-desc">资料、地址、收藏和各种申请都在这里，改完记得点保存。</p>
          </div>
          <div class="hero-quote">
            <span class="q">“</span>
            <p>养猫这件事，认真一点，猫会知道。</p>
          </div>
        </div>
      </div>
    </section>

    <div class="wrap page-body">
      <div class="layout">
        <aside class="side">
          <div class="me card">
            <div class="me-avatar">
              <img :src="user?.avatar || '/upload/avatar/1.jpg'" alt="头像" />
            </div>
            <p class="me-nick">{{ user?.nickname || '铲屎官' }}</p>
            <p class="me-account">@{{ user?.username || '—' }}</p>
            <p class="me-phone">{{ user?.phone || '还没有填写手机号' }}</p>
          </div>

          <nav class="menu card">
            <button
              v-for="(t, i) in tabs"
              :key="t.key"
              class="menu-item"
              :class="{ on: tab === t.key }"
              @click="switchTab(t.key)"
            >
              <span class="idx mono">{{ String(i + 1).padStart(2, '0') }}</span>
              <span class="label">{{ t.label }}</span>
              <span class="arrow">→</span>
            </button>
          </nav>

          <button class="logout" @click="logout">退出登录</button>
        </aside>

        <section class="panel card">
          <div class="panel-head">
            <div>
              <p class="kicker">{{ currentTab.en }}</p>
              <h2 class="display">{{ currentTab.label }}</h2>
              <p class="panel-desc">{{ currentTab.desc }}</p>
            </div>
            <div class="panel-actions">
              <button v-if="tab === 'address'" class="btn btn-sm" @click="openAddress()">新增地址</button>
              <button v-if="tab === 'profile'" class="btn btn-sm" :disabled="saving" @click="saveProfile">
                {{ saving ? '保存中…' : '保存修改' }}
              </button>
            </div>
          </div>

          <div v-loading="panelLoading" class="panel-body">
            <!-- 个人资料 -->
            <div v-if="tab === 'profile'" class="profile-form">
              <div class="avatar-row">
                <img class="avatar-preview" :src="form.avatar || '/upload/avatar/1.jpg'" alt="头像" />
                <div>
                  <p class="ar-title">头像</p>
                  <p class="ar-tip">建议用正方形图片，上传后点右上角保存生效</p>
                  <button class="btn btn-sm btn-ghost" :disabled="avatarUploading" @click="pickAvatar">
                    {{ avatarUploading ? '上传中…' : '更换头像' }}
                  </button>
                  <input ref="avatarInput" type="file" accept="image/*" hidden @change="onAvatar" />
                </div>
              </div>

              <div class="form-grid">
                <label class="field">
                  <span>昵称</span>
                  <input v-model="form.nickname" class="input" maxlength="20" placeholder="社区里显示的名字" />
                </label>
                <label class="field">
                  <span>性别</span>
                  <select v-model.number="form.gender" class="select">
                    <option :value="0">不方便透露</option>
                    <option :value="1">男</option>
                    <option :value="2">女</option>
                  </select>
                </label>
                <label class="field">
                  <span>手机号</span>
                  <input v-model="form.phone" class="input" maxlength="11" placeholder="用于接收预约和回访电话" />
                </label>
                <label class="field">
                  <span>邮箱</span>
                  <input v-model="form.email" class="input" placeholder="选填，用于接收通知" />
                </label>
                <div class="field">
                  <span>登录账号</span>
                  <p class="readonly">{{ user?.username || '—' }}</p>
                </div>
                <div class="field">
                  <span>注册时间</span>
                  <p class="readonly">{{ fmt(user?.createTime).slice(0, 10) }}</p>
                </div>
              </div>

              <p class="form-note">修改手机号后，之前的预约回访会按新号码联系你。</p>
            </div>

            <!-- 收货地址 -->
            <div v-else-if="tab === 'address'">
              <div v-if="addresses.length" class="addr-grid">
                <div v-for="a in addresses" :key="a.id" class="addr">
                  <div class="addr-top">
                    <span class="receiver">{{ a.receiver }}</span>
                    <span class="phone">{{ a.phone }}</span>
                    <span v-if="a.isDefault === 1" class="tag tag-orange">默认</span>
                  </div>
                  <p class="addr-text">{{ a.province }}{{ a.city }}{{ a.district }} {{ a.detail }}</p>
                  <div class="addr-actions">
                    <button @click="openAddress(a)">编辑</button>
                    <button class="danger" @click="removeAddress(a)">删除</button>
                  </div>
                </div>
              </div>
              <div v-else class="empty panel-empty">
                <div class="icon">📍</div>
                <p class="empty-title">还没有收货地址</p>
                <p class="empty-sub">买猫粮之前先把地址填好，下单会快一点</p>
                <button class="btn btn-sm" @click="openAddress()">添加地址</button>
              </div>
            </div>

            <!-- 我的收藏 -->
            <div v-else-if="tab === 'collect'">
              <div class="sub-tabs">
                <button :class="{ on: collectType === 1 }" @click="switchCollect(1)">猫咪</button>
                <button :class="{ on: collectType === 2 }" @click="switchCollect(2)">商品</button>
              </div>

              <div v-if="collects.length" class="collect-grid">
                <div v-for="c in collects" :key="c.collectId" class="collect card-flat">
                  <router-link :to="collectType === 1 ? `/cats/${c.targetId}` : `/shop/${c.targetId}`" class="c-cover">
                    <img :src="c.cover" :alt="c.title" />
                  </router-link>
                  <div class="c-body">
                    <router-link
                      :to="collectType === 1 ? `/cats/${c.targetId}` : `/shop/${c.targetId}`"
                      class="c-title ellipsis"
                    >
                      {{ c.title }}
                    </router-link>
                    <p class="c-desc clamp-2">{{ c.desc || '暂无简介' }}</p>
                    <div class="c-foot">
                      <span v-if="collectType === 2" class="price">¥{{ Number(c.price || 0).toFixed(2) }}</span>
                      <span v-else class="c-state">{{ catState(c.status) }}</span>
                      <button class="c-remove" @click="uncollect(c)">取消收藏</button>
                    </div>
                  </div>
                </div>
              </div>
              <div v-else class="empty panel-empty">
                <div class="icon">♡</div>
                <p class="empty-title">还没有收藏{{ collectType === 1 ? '猫咪' : '商品' }}</p>
                <p class="empty-sub">
                  {{ collectType === 1 ? '看到合眼缘的猫，先收藏起来慢慢比较' : '拿不定主意时先收藏，等发工资再说' }}
                </p>
                <router-link :to="collectType === 1 ? '/cats' : '/shop'" class="btn btn-sm">
                  {{ collectType === 1 ? '去看猫咪' : '去逛商城' }}
                </router-link>
              </div>
            </div>

            <!-- 我的领养 -->
            <div v-else-if="tab === 'adoptions'">
              <div v-if="adoptions.length" class="record-list">
                <div v-for="a in adoptions" :key="a.id" class="record">
                  <img class="r-cover" :src="a.catCover || '/upload/cat/1.jpg'" :alt="a.catName" />
                  <div class="r-main">
                    <div class="r-head">
                      <router-link :to="`/cats/${a.catId}`" class="r-title">{{ a.catName || '领养申请' }}</router-link>
                      <span class="tag" :class="adoptionTag(a.status)">{{ adoptionText(a.status) }}</span>
                    </div>
                    <p class="r-meta">
                      申请于 {{ fmt(a.createTime) }} · {{ a.city || '—' }} · {{ a.occupation || '未填写职业' }}
                    </p>
                    <p class="r-reason clamp-2">{{ a.reason || '没有填写领养理由' }}</p>
                    <p v-if="a.auditRemark" class="r-audit">审核意见：{{ a.auditRemark }}</p>
                  </div>
                  <div class="r-actions">
                    <button
                      v-if="a.status === 0 || a.status === 1"
                      class="btn btn-sm btn-ghost"
                      @click="cancelAdoptionApply(a)"
                    >
                      取消申请
                    </button>
                    <router-link :to="`/cats/${a.catId}`" class="r-link">看猫咪 →</router-link>
                  </div>
                </div>
              </div>
              <div v-else class="empty panel-empty">
                <div class="icon">🐾</div>
                <p class="empty-title">还没有提交过领养申请</p>
                <p class="empty-sub">想清楚了再去填表，志愿者会认真看每一条理由</p>
                <router-link to="/cats" class="btn btn-sm">去看待领养的猫</router-link>
              </div>
            </div>

            <!-- 我的预约 -->
            <div v-else-if="tab === 'appointments'">
              <div v-if="appointments.length" class="record-list">
                <div v-for="a in appointments" :key="a.id" class="record">
                  <img class="r-cover" :src="a.serviceCover || '/upload/service/1.jpg'" :alt="a.serviceName" />
                  <div class="r-main">
                    <div class="r-head">
                      <span class="r-title">{{ a.serviceName || '服务预约' }}</span>
                      <span class="tag" :class="appointTag(a.status)">{{ appointText(a.status) }}</span>
                    </div>
                    <p class="r-meta">
                      {{ a.appointDate }} {{ a.appointTime }} · 宠物 {{ a.petName || '—' }}（{{ a.petType || '猫咪' }}）
                    </p>
                    <p class="r-meta">预约单号 {{ a.orderNo }} · 费用 ¥{{ Number(a.price || 0).toFixed(2) }}</p>
                    <p v-if="a.remark" class="r-reason">备注：{{ a.remark }}</p>
                  </div>
                  <div class="r-actions">
                    <button
                      v-if="a.status === 0 || a.status === 1"
                      class="btn btn-sm btn-ghost"
                      @click="cancelAppointmentApply(a)"
                    >
                      取消预约
                    </button>
                    <router-link to="/services" class="r-link">再约一次 →</router-link>
                  </div>
                </div>
              </div>
              <div v-else class="empty panel-empty">
                <div class="icon">🧺</div>
                <p class="empty-title">还没有预约记录</p>
                <p class="empty-sub">洗澡、寄养、上门喂猫都可以提前约时间</p>
                <router-link to="/services" class="btn btn-sm">去看看服务</router-link>
              </div>
            </div>

            <!-- 我的动态 -->
            <div v-else-if="tab === 'posts'">
              <div v-if="posts.length" class="post-list">
                <div v-for="p in posts" :key="p.id" class="my-post">
                  <div class="mp-head">
                    <span class="mp-time">{{ fmt(p.createTime) }}</span>
                    <span class="mp-right">
                      <span class="tag tag-sage">已发布</span>
                      <span class="mp-stat">♡ {{ p.likeCount || 0 }} · 评论 {{ p.commentCount || 0 }}</span>
                    </span>
                  </div>
                  <p class="mp-content clamp-3">{{ p.content }}</p>
                  <div class="mp-foot">
                    <div class="mp-imgs">
                      <img
                        v-for="(img, i) in (p.imageList || []).slice(0, 3)"
                        :key="i"
                        :src="img"
                        alt=""
                      />
                    </div>
                    <div class="mp-actions">
                      <router-link :to="`/community/${p.id}`" class="r-link">查看</router-link>
                      <button class="mp-del" @click="removePost(p)">删除</button>
                    </div>
                  </div>
                </div>
              </div>
              <div v-else class="empty panel-empty">
                <div class="icon">📓</div>
                <p class="empty-title">还没有发过动态</p>
                <p class="empty-sub">拍一张猫在纸箱里的照片，就是一条好内容</p>
                <router-link to="/community" class="btn btn-sm">去社区发一条</router-link>
              </div>
            </div>
          </div>
        </section>
      </div>
    </div>

    <el-dialog v-model="addrVisible" :title="addrForm.id ? '编辑收货地址' : '新增收货地址'" width="560px" :close-on-click-modal="false">
      <div class="form-grid">
        <label class="field">
          <span>收货人</span>
          <input v-model="addrForm.receiver" class="input" placeholder="真实姓名" />
        </label>
        <label class="field">
          <span>联系电话</span>
          <input v-model="addrForm.phone" class="input" maxlength="11" placeholder="11 位手机号" />
        </label>
        <label class="field">
          <span>省份</span>
          <input v-model="addrForm.province" class="input" placeholder="天津市" />
        </label>
        <label class="field">
          <span>城市</span>
          <input v-model="addrForm.city" class="input" placeholder="天津市" />
        </label>
        <label class="field">
          <span>区县</span>
          <input v-model="addrForm.district" class="input" placeholder="西青区" />
        </label>
        <label class="field">
          <span>详细地址</span>
          <input v-model="addrForm.detail" class="input" placeholder="街道、小区、门牌号" />
        </label>
      </div>
      <label class="default-line" @click="addrForm.isDefault = addrForm.isDefault === 1 ? 0 : 1">
        <span class="check" :class="{ on: addrForm.isDefault === 1 }"></span>
        设为默认地址
      </label>
      <template #footer>
        <div class="dialog-foot">
          <button class="btn btn-ghost" @click="addrVisible = false">取消</button>
          <button class="btn" :disabled="savingAddr" @click="saveAddressForm">
            {{ savingAddr ? '保存中…' : '保存' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cancelAdoption,
  cancelAppointment,
  deleteAddress,
  deletePost,
  getAddressList,
  getCollectList,
  getMyAdoptions,
  getMyAppointments,
  getMyPosts,
  getUserInfo,
  saveAddress,
  toggleCollect,
  updateUserInfo,
  uploadImage
} from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const tabs = [
  { key: 'profile', label: '个人资料', en: 'PROFILE', desc: '昵称、手机号和头像，会用在社区和预约记录里。' },
  { key: 'address', label: '收货地址', en: 'ADDRESS', desc: '商城下单时会默认选择标记为默认的那一个。' },
  { key: 'collect', label: '我的收藏', en: 'FAVORITES', desc: '收藏的猫咪和商品都在这里，可以随时取消。' },
  { key: 'adoptions', label: '我的领养', en: 'ADOPTION', desc: '提交过的领养申请和审核进度。' },
  { key: 'appointments', label: '我的预约', en: 'APPOINTMENT', desc: '洗护、寄养和上门服务的预约记录。' },
  { key: 'posts', label: '我的动态', en: 'MOMENTS', desc: '你在社区里发布过的内容。' }
]

const tab = ref('profile')
const panelLoading = ref(false)
const saving = ref(false)
const avatarUploading = ref(false)
const avatarInput = ref(null)

const user = ref(store.user || null)
const addresses = ref([])
const collects = ref([])
const collectType = ref(1)
const adoptions = ref([])
const appointments = ref([])
const posts = ref([])

const addrVisible = ref(false)
const savingAddr = ref(false)
const addrForm = reactive({
  id: null,
  receiver: '',
  phone: '',
  province: '天津市',
  city: '天津市',
  district: '',
  detail: '',
  isDefault: 0
})

const form = reactive({
  nickname: '',
  phone: '',
  email: '',
  gender: 0,
  avatar: ''
})

const currentTab = computed(() => tabs.find((t) => t.key === tab.value) || tabs[0])

function fmt(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 16)
}

function adoptionText(s) {
  return { 0: '待审核', 1: '已通过', 2: '已驳回', 3: '已取消' }[s] || '待审核'
}

function adoptionTag(s) {
  return { 0: 'tag-orange', 1: 'tag-sage', 2: 'tag-gold', 3: '' }[s] || 'tag-orange'
}

function appointText(s) {
  return { 0: '待确认', 1: '已确认', 2: '已完成', 3: '已取消' }[s] || '待确认'
}

function appointTag(s) {
  return { 0: 'tag-orange', 1: 'tag-sage', 2: 'tag-sage', 3: '' }[s] || 'tag-orange'
}

function catState(s) {
  return { 0: '待领养', 1: '审核中', 2: '已领养', 3: '已下架' }[s] || '待领养'
}

function fillForm(u) {
  form.nickname = u?.nickname || ''
  form.phone = u?.phone || ''
  form.email = u?.email || ''
  form.gender = u?.gender ?? 0
  form.avatar = u?.avatar || ''
}

async function loadProfile() {
  panelLoading.value = true
  try {
    const res = await getUserInfo()
    user.value = res.data || user.value
    fillForm(user.value)
    store.setUser(user.value)
  } catch (e) {
    fillForm(user.value)
  } finally {
    panelLoading.value = false
  }
}

async function saveProfile() {
  if (!form.nickname.trim()) {
    ElMessage.warning('昵称不能为空')
    return
  }
  if (form.phone && !/^1\d{10}$/.test(String(form.phone).trim())) {
    ElMessage.warning('请填写正确的 11 位手机号')
    return
  }
  saving.value = true
  try {
    await updateUserInfo({
      nickname: form.nickname.trim(),
      phone: form.phone.trim(),
      email: form.email.trim(),
      gender: form.gender,
      avatar: form.avatar
    })
    const merged = { ...(store.user || {}), ...form }
    store.setUser(merged)
    user.value = merged
    ElMessage.success('资料已更新')
  } catch (e) {
    /* 保存失败的原因由请求拦截器提示 */
  } finally {
    saving.value = false
  }
}

function pickAvatar() {
  avatarInput.value?.click()
}

async function onAvatar(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  avatarUploading.value = true
  try {
    const fd = new FormData()
    fd.append('file', file)
    const res = await uploadImage(fd)
    if (res.data?.url) {
      form.avatar = res.data.url
      ElMessage.success('头像已上传，点击保存修改后生效')
    }
  } catch (e) {
    /* 上传失败的原因由请求拦截器提示 */
  } finally {
    avatarUploading.value = false
  }
}

async function loadAddresses() {
  panelLoading.value = true
  try {
    const res = await getAddressList()
    addresses.value = res.data || []
  } catch (e) {
    addresses.value = []
  } finally {
    panelLoading.value = false
  }
}

function openAddress(a) {
  addrForm.id = a?.id || null
  addrForm.receiver = a?.receiver || user.value?.nickname || ''
  addrForm.phone = a?.phone || user.value?.phone || ''
  addrForm.province = a?.province || '天津市'
  addrForm.city = a?.city || '天津市'
  addrForm.district = a?.district || ''
  addrForm.detail = a?.detail || ''
  addrForm.isDefault = a?.isDefault ?? (addresses.value.length ? 0 : 1)
  addrVisible.value = true
}

async function saveAddressForm() {
  if (!addrForm.receiver.trim()) {
    ElMessage.warning('请填写收货人姓名')
    return
  }
  if (!/^1\d{10}$/.test(String(addrForm.phone).trim())) {
    ElMessage.warning('请填写正确的 11 位手机号')
    return
  }
  if (!addrForm.district.trim() || !addrForm.detail.trim()) {
    ElMessage.warning('请把区县和详细地址填完整')
    return
  }
  savingAddr.value = true
  try {
    await saveAddress({
      id: addrForm.id || undefined,
      receiver: addrForm.receiver.trim(),
      phone: String(addrForm.phone).trim(),
      province: addrForm.province.trim(),
      city: addrForm.city.trim(),
      district: addrForm.district.trim(),
      detail: addrForm.detail.trim(),
      isDefault: addrForm.isDefault
    })
    ElMessage.success('地址已保存')
    addrVisible.value = false
    await loadAddresses()
  } catch (e) {
    /* 保存失败的原因由请求拦截器提示 */
  } finally {
    savingAddr.value = false
  }
}

async function removeAddress(a) {
  try {
    await ElMessageBox.confirm('删除后下单需要重新填写地址，确定删除吗？', '删除地址', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteAddress(a.id)
    ElMessage.success('已删除')
    loadAddresses()
  } catch (e) {
    /* 删除失败的原因由请求拦截器提示 */
  }
}

async function loadCollect() {
  panelLoading.value = true
  try {
    const res = await getCollectList(collectType.value)
    collects.value = res.data || []
  } catch (e) {
    collects.value = []
  } finally {
    panelLoading.value = false
  }
}

function switchCollect(type) {
  if (collectType.value === type) return
  collectType.value = type
  loadCollect()
}

async function uncollect(item) {
  try {
    await toggleCollect({ targetType: collectType.value, targetId: item.targetId })
    ElMessage.success('已取消收藏')
    loadCollect()
  } catch (e) {
    /* 取消失败的原因由请求拦截器提示 */
  }
}

async function loadAdoptions() {
  panelLoading.value = true
  try {
    const res = await getMyAdoptions({ page: 1, size: 20 })
    adoptions.value = res.data?.records || []
  } catch (e) {
    adoptions.value = []
  } finally {
    panelLoading.value = false
  }
}

async function cancelAdoptionApply(a) {
  try {
    await ElMessageBox.confirm('取消后这只猫会重新开放申请，确定取消吗？', '取消领养申请', {
      confirmButtonText: '取消申请',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await cancelAdoption(a.id)
    ElMessage.success('已取消申请')
    loadAdoptions()
  } catch (e) {
    /* 取消失败的原因由请求拦截器提示 */
  }
}

async function loadAppointments() {
  panelLoading.value = true
  try {
    const res = await getMyAppointments({ page: 1, size: 20 })
    appointments.value = res.data?.records || []
  } catch (e) {
    appointments.value = []
  } finally {
    panelLoading.value = false
  }
}

async function cancelAppointmentApply(a) {
  try {
    await ElMessageBox.confirm('取消后需要重新预约时间，确定取消吗？', '取消预约', {
      confirmButtonText: '取消预约',
      cancelButtonText: '保留',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await cancelAppointment(a.id)
    ElMessage.success('预约已取消')
    loadAppointments()
  } catch (e) {
    /* 取消失败的原因由请求拦截器提示 */
  }
}

async function loadPosts() {
  panelLoading.value = true
  try {
    const res = await getMyPosts()
    posts.value = res.data?.records || []
  } catch (e) {
    posts.value = []
  } finally {
    panelLoading.value = false
  }
}

async function removePost(p) {
  try {
    await ElMessageBox.confirm('删除后这条动态和下面的评论都会消失，确定吗？', '删除动态', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deletePost(p.id)
    ElMessage.success('已删除')
    loadPosts()
  } catch (e) {
    /* 删除失败的原因由请求拦截器提示 */
  }
}

function loadPanel() {
  if (tab.value === 'profile') loadProfile()
  else if (tab.value === 'address') loadAddresses()
  else if (tab.value === 'collect') loadCollect()
  else if (tab.value === 'adoptions') loadAdoptions()
  else if (tab.value === 'appointments') loadAppointments()
  else if (tab.value === 'posts') loadPosts()
}

function switchTab(key) {
  if (tab.value === key) return
  tab.value = key
  router.replace({ path: '/profile', query: key === 'profile' ? {} : { tab: key } })
  loadPanel()
}

function logout() {
  store.logout()
  ElMessage.success('已退出登录')
  router.push('/')
}

onMounted(() => {
  const q = String(route.query.tab || '')
  if (tabs.some((t) => t.key === q)) tab.value = q
  fillForm(user.value)
  loadPanel()
})
</script>

<style scoped>
.hero-band {
  position: relative;
  padding: 28px 0 34px;
  background: linear-gradient(150deg, #fdf8f2 0%, #f6efe5 100%);
  border-bottom: 1px solid var(--line);
  overflow: hidden;
}

.hero-band::before {
  content: '';
  position: absolute;
  right: -80px;
  top: -190px;
  width: 430px;
  height: 430px;
  border-radius: 50%;
  background: #f6d8c3;
  filter: blur(95px);
  opacity: 0.5;
}

.hero-band .wrap {
  position: relative;
  z-index: 1;
}

.crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: var(--ink-3);
}

.crumb a:hover {
  color: var(--orange);
}

.crumb i {
  font-style: normal;
  color: var(--ink-4);
}

.hero-main {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 30px;
  margin-top: 20px;
}

.kicker {
  font-size: 11.5px;
  letter-spacing: 3.2px;
  color: var(--orange);
}

.hero-main h1 {
  font-size: 38px;
  letter-spacing: 2px;
  margin-top: 8px;
}

.hero-desc {
  margin-top: 8px;
  font-size: 13.5px;
  color: var(--ink-3);
}

.hero-quote {
  position: relative;
  max-width: 300px;
  padding: 10px 0 10px 26px;
  border-left: 1px solid rgba(42, 38, 34, 0.12);
  font-family: var(--serif);
  font-size: 14px;
  color: var(--ink-3);
  line-height: 1.9;
}

.hero-quote .q {
  position: absolute;
  left: 6px;
  top: -4px;
  font-size: 30px;
  line-height: 1;
  color: var(--orange);
  opacity: 0.45;
}

.page-body {
  padding: 32px 0 80px;
}

.layout {
  display: grid;
  grid-template-columns: 262px 1fr;
  gap: 26px;
  align-items: start;
}

.side {
  position: sticky;
  top: 130px;
}

.me {
  padding: 28px 24px 24px;
  text-align: center;
}

.me-avatar {
  width: 82px;
  height: 82px;
  border-radius: 50%;
  overflow: hidden;
  margin: 0 auto;
  border: 3px solid #fff;
  box-shadow: 0 8px 22px rgba(58, 44, 32, 0.14);
}

.me-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.me-nick {
  font-family: var(--serif);
  font-size: 20px;
  color: var(--ink);
  margin-top: 14px;
}

.me-account {
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 2px;
}

.me-phone {
  font-size: 12.5px;
  color: var(--ink-3);
  margin-top: 10px;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
}

.menu {
  margin-top: 18px;
  padding: 10px;
}

.menu-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  height: 42px;
  padding: 0 12px;
  border: 0;
  border-radius: 11px;
  background: transparent;
  font-size: 13.5px;
  color: var(--ink-2);
  text-align: left;
  transition: all 0.2s;
}

.menu-item .idx {
  font-size: 10.5px;
  color: var(--ink-4);
  letter-spacing: 1px;
}

.menu-item .label {
  flex: 1;
}

.menu-item .arrow {
  font-size: 13px;
  color: var(--ink-4);
  opacity: 0;
  transform: translateX(-4px);
  transition: all 0.25s;
}

.menu-item:hover {
  background: var(--cream);
  color: var(--ink);
}

.menu-item:hover .arrow {
  opacity: 1;
  transform: none;
}

.menu-item.on {
  background: var(--orange-l);
  color: var(--orange-d);
  font-weight: 700;
}

.menu-item.on .idx {
  color: var(--orange);
}

.menu-item.on .arrow {
  opacity: 1;
  transform: none;
  color: var(--orange);
}

.logout {
  width: 100%;
  margin-top: 14px;
  height: 40px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: transparent;
  font-size: 12.5px;
  color: var(--ink-3);
  transition: all 0.2s;
}

.logout:hover {
  color: var(--orange-d);
  border-color: var(--orange);
}

.panel {
  padding: 30px 32px 34px;
  min-height: 480px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--line);
}

.panel-head h2 {
  font-size: 26px;
  margin-top: 4px;
}

.panel-desc {
  font-size: 12.5px;
  color: var(--ink-3);
  margin-top: 6px;
}

.panel-actions {
  flex: 0 0 auto;
  padding-top: 4px;
}

.panel-body {
  padding-top: 24px;
  min-height: 320px;
}

.avatar-row {
  display: flex;
  align-items: center;
  gap: 18px;
  padding-bottom: 24px;
  margin-bottom: 8px;
  border-bottom: 1px dashed var(--line);
}

.avatar-preview {
  width: 76px;
  height: 76px;
  border-radius: 50%;
  object-fit: cover;
  background: var(--cream-2);
  flex: 0 0 76px;
}

.ar-title {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
}

.ar-tip {
  font-size: 11.5px;
  color: var(--ink-3);
  margin: 3px 0 8px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 20px;
  margin-top: 20px;
}

.readonly {
  height: 44px;
  line-height: 44px;
  padding: 0 16px;
  border-radius: var(--radius-s);
  background: var(--cream);
  font-size: 13.5px;
  color: var(--ink-3);
}

.form-note {
  font-size: 11.5px;
  color: var(--ink-4);
  margin-top: 6px;
}

.addr-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

.addr {
  padding: 18px 20px 14px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fff;
  transition: box-shadow 0.25s, transform 0.25s;
}

.addr:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow);
}

.addr-top {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.receiver {
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink);
}

.phone {
  font-size: 12.5px;
  color: var(--ink-3);
}

.addr-text {
  font-size: 12.5px;
  color: var(--ink-2);
  line-height: 1.8;
  margin-top: 8px;
  min-height: 44px;
}

.addr-actions {
  display: flex;
  gap: 16px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--line);
}

.addr-actions button {
  border: 0;
  background: transparent;
  padding: 0;
  font-size: 12px;
  color: var(--ink-3);
  transition: color 0.2s;
}

.addr-actions button:hover {
  color: var(--orange);
}

.addr-actions button.danger:hover {
  color: var(--orange-d);
}

.sub-tabs {
  display: inline-flex;
  gap: 4px;
  padding: 4px;
  border-radius: 999px;
  background: var(--cream);
  margin-bottom: 20px;
}

.sub-tabs button {
  height: 32px;
  padding: 0 20px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  font-size: 13px;
  color: var(--ink-2);
  transition: all 0.2s;
}

.sub-tabs button.on {
  background: #fff;
  color: var(--orange-d);
  font-weight: 700;
  box-shadow: 0 2px 8px rgba(58, 44, 32, 0.08);
}

.collect-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.collect {
  overflow: hidden;
  background: #fff;
  display: flex;
  flex-direction: column;
}

.c-cover {
  display: block;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  background: var(--cream-2);
}

.c-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.6s ease;
}

.collect:hover .c-cover img {
  transform: scale(1.05);
}

.c-body {
  padding: 12px 14px 14px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.c-title {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
}

.c-desc {
  font-size: 11.5px;
  color: var(--ink-3);
  line-height: 1.75;
  margin-top: 5px;
  min-height: 40px;
}

.c-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 10px;
}

.c-foot .price {
  font-size: 15px;
}

.c-state {
  font-size: 11.5px;
  color: var(--sage);
}

.c-remove {
  border: 0;
  background: transparent;
  padding: 0;
  font-size: 11.5px;
  color: var(--ink-4);
  transition: color 0.2s;
}

.c-remove:hover {
  color: var(--orange-d);
}

.record-list {
  display: flex;
  flex-direction: column;
}

.record {
  display: flex;
  gap: 16px;
  padding: 18px 0;
  border-bottom: 1px dashed var(--line);
}

.record:first-child {
  padding-top: 0;
}

.r-cover {
  width: 76px;
  height: 76px;
  border-radius: 12px;
  object-fit: cover;
  flex: 0 0 76px;
  background: var(--cream-2);
}

.r-main {
  flex: 1;
  min-width: 0;
}

.r-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.r-title {
  font-family: var(--serif);
  font-size: 16px;
  color: var(--ink);
  font-weight: 700;
}

.r-title:hover {
  color: var(--orange);
}

.r-meta {
  font-size: 11.5px;
  color: var(--ink-4);
  margin-top: 4px;
}

.r-reason {
  font-size: 12.5px;
  color: var(--ink-2);
  line-height: 1.8;
  margin-top: 6px;
}

.r-audit {
  font-size: 11.5px;
  color: #966a13;
  background: #fbf0d9;
  border-radius: 8px;
  padding: 4px 10px;
  margin-top: 8px;
  display: inline-block;
}

.r-actions {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  gap: 10px;
}

.r-link {
  font-size: 12px;
  color: var(--orange);
}

.post-list {
  display: flex;
  flex-direction: column;
}

.my-post {
  padding: 16px 0;
  border-bottom: 1px dashed var(--line);
}

.my-post:first-child {
  padding-top: 0;
}

.mp-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11.5px;
  color: var(--ink-4);
}

.mp-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.mp-right .tag {
  height: 22px;
  padding: 0 9px;
  font-size: 11px;
}

.mp-content {
  font-size: 13.5px;
  line-height: 1.85;
  color: var(--ink-2);
  margin-top: 8px;
}

.mp-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 10px;
}

.mp-imgs {
  display: flex;
  gap: 8px;
}

.mp-imgs img {
  width: 58px;
  height: 58px;
  border-radius: 10px;
  object-fit: cover;
  background: var(--cream-2);
}

.mp-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.mp-del {
  border: 0;
  background: transparent;
  padding: 0;
  font-size: 12px;
  color: var(--ink-3);
  transition: color 0.2s;
}

.mp-del:hover {
  color: var(--orange-d);
}

.panel-empty {
  padding: 50px 0 40px;
}

.empty-title {
  font-size: 15.5px;
  color: var(--ink);
  font-weight: 700;
}

.empty-sub {
  font-size: 12.5px;
  margin: 6px 0 18px;
}

.default-line {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 13px;
  color: var(--ink-2);
  cursor: pointer;
  margin-top: 4px;
}

.check {
  width: 18px;
  height: 18px;
  border-radius: 6px;
  border: 1px solid var(--ink-4);
  background: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 18px;
  transition: all 0.18s ease;
}

.check.on {
  background: var(--orange);
  border-color: var(--orange);
}

.check.on::after {
  content: '';
  width: 9px;
  height: 5px;
  border-left: 2px solid #fff;
  border-bottom: 2px solid #fff;
  transform: rotate(-45deg) translate(1px, -1px);
}

.dialog-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 1080px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .side {
    position: static;
  }

  .menu {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
  }

  .collect-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .hero-quote {
    display: none;
  }
}
</style>
