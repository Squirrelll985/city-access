<template>
  <div class="services">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <span>洗护寄养</span>
        </div>
        <div class="hero-main">
          <div class="hero-text">
            <p class="kicker">SERVICE · 洗护与照看</p>
            <h1 class="display">不在家的时候，也有人照看它</h1>
            <p class="hero-desc">
              洗澡、美容、短期寄养和上门喂猫，都由固定的美容师和志愿者完成。
              猫咪不关笼，服务过程会拍照发给你。
            </p>
          </div>
          <div class="hero-side">
            <div class="side-item">
              <b class="mono">12</b>
              <span>位持证美容师</span>
            </div>
            <div class="side-item">
              <b class="mono">3</b>
              <span>公里内可上门</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div class="wrap page-body">
      <div class="type-bar">
        <div class="tabs">
          <button
            v-for="t in types"
            :key="t.value"
            class="tab"
            :class="{ on: activeType === t.value }"
            @click="switchType(t.value)"
          >
            {{ t.label }}
          </button>
        </div>
        <p class="type-note">预约后工作人员会电话确认时间，临时改期请提前一天说明</p>
      </div>

      <div v-loading="loading" class="svc-grid">
        <article v-for="s in list" :key="s.id" class="svc-card card hover-lift">
          <div class="cover">
            <img :src="s.cover" :alt="s.name" loading="lazy" />
            <span class="type-tag">{{ typeName(s.type) }}</span>
          </div>
          <div class="body">
            <h3>{{ s.name }}</h3>
            <p class="intro clamp-2">{{ s.intro }}</p>
            <div class="meta">
              <span class="price"><small>¥</small>{{ Number(s.price).toFixed(0) }}</span>
              <span class="dur">{{ s.duration }}</span>
            </div>
            <button class="btn btn-sm book" @click="openBook(s)">立即预约</button>
          </div>
        </article>
      </div>

      <div v-if="!loading && !list.length" class="empty">
        <div class="icon">🧺</div>
        <p class="empty-title">这个分类暂时没有可预约的服务</p>
        <p class="empty-sub">换一个类型看看，或者直接电话联系我们</p>
        <button class="btn btn-sm btn-ghost" @click="switchType('')">查看全部服务</button>
      </div>
    </div>

    <el-dialog v-model="bookVisible" title="预约服务" width="560px" :close-on-click-modal="false">
      <div v-if="current" class="book-head">
        <img :src="current.cover" :alt="current.name" />
        <div>
          <p class="bh-name">{{ current.name }}</p>
          <p class="bh-meta">{{ current.duration }} · 到店或上门</p>
          <p class="bh-price">¥{{ Number(current.price).toFixed(2) }}</p>
        </div>
      </div>

      <div class="form-grid">
        <label class="field">
          <span>宠物昵称</span>
          <input v-model="form.petName" class="input" placeholder="例如 奶糖" />
        </label>
        <label class="field">
          <span>宠物类型</span>
          <select v-model="form.petType" class="select">
            <option value="猫咪">猫咪</option>
            <option value="狗狗">狗狗</option>
            <option value="其他">其他</option>
          </select>
        </label>
        <label class="field">
          <span>预约日期</span>
          <el-date-picker
            v-model="form.appointDate"
            type="date"
            placeholder="选择日期"
            value-format="YYYY-MM-DD"
            :disabled-date="disabledDate"
            style="width: 100%"
          />
        </label>
        <label class="field">
          <span>预约时段</span>
          <select v-model="form.appointTime" class="select">
            <option value="">请选择时段</option>
            <option v-for="s in slots" :key="s" :value="s">{{ s }}</option>
          </select>
        </label>
        <label class="field field-2">
          <span>联系电话</span>
          <input v-model="form.phone" class="input" maxlength="11" placeholder="方便接听的手机号" />
        </label>
        <label class="field field-2">
          <span>备注</span>
          <textarea
            v-model="form.remark"
            class="textarea"
            rows="3"
            placeholder="猫咪怕吹风、有皮肤问题，或者需要上门的具体地址"
          ></textarea>
        </label>
      </div>

      <p class="book-tip">提交后不扣款，服务完成当天到店支付或线上结算都可以。</p>

      <template #footer>
        <div class="dialog-foot">
          <button class="btn btn-ghost" @click="bookVisible = false">取消</button>
          <button class="btn" :disabled="submitting" @click="submit">
            {{ submitting ? '提交中…' : '确认预约' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createAppointment, getServices } from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const types = [
  { label: '全部服务', value: '' },
  { label: '洗护美容', value: 1 },
  { label: '寄养托养', value: 2 },
  { label: '上门喂养', value: 3 },
  { label: '健康体检', value: 4 }
]

const slots = ['09:00 - 11:00', '11:00 - 13:00', '13:00 - 15:00', '15:00 - 17:00', '17:00 - 19:00', '19:00 - 21:00']

const list = ref([])
const loading = ref(false)
const activeType = ref('')
const bookVisible = ref(false)
const current = ref(null)
const submitting = ref(false)

const form = reactive({
  petName: '',
  petType: '猫咪',
  appointDate: '',
  appointTime: '',
  phone: '',
  remark: ''
})

function typeName(type) {
  return { 1: '洗护美容', 2: '寄养托养', 3: '上门喂养', 4: '健康体检' }[type] || '服务'
}

async function load() {
  loading.value = true
  try {
    const params = {}
    if (activeType.value) params.type = activeType.value
    const res = await getServices(params)
    list.value = res.data || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function switchType(v) {
  activeType.value = v
  load()
}

function openBook(s) {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  current.value = s
  form.petName = ''
  form.petType = '猫咪'
  form.appointDate = ''
  form.appointTime = ''
  form.phone = store.user?.phone || ''
  form.remark = ''
  bookVisible.value = true
}

function disabledDate(d) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return d.getTime() < today.getTime()
}

async function submit() {
  if (!form.petName.trim()) {
    ElMessage.warning('请填写宠物的昵称')
    return
  }
  if (!form.appointDate) {
    ElMessage.warning('请选择预约日期')
    return
  }
  if (!form.appointTime) {
    ElMessage.warning('请选择预约时段')
    return
  }
  if (!/^1\d{10}$/.test(String(form.phone).trim())) {
    ElMessage.warning('请填写正确的 11 位手机号')
    return
  }
  submitting.value = true
  try {
    await createAppointment({
      serviceId: current.value.id,
      petName: form.petName.trim(),
      petType: form.petType,
      appointDate: form.appointDate,
      appointTime: form.appointTime,
      phone: String(form.phone).trim(),
      remark: form.remark.trim()
    })
    ElMessage.success('预约已提交，工作人员会电话与你确认')
    bookVisible.value = false
  } catch (e) {
    /* 预约失败的原因由请求拦截器提示 */
  } finally {
    submitting.value = false
  }
}

load()
</script>

<style scoped>
.hero-band {
  position: relative;
  padding: 30px 0 40px;
  background: linear-gradient(150deg, #fdf8f2 0%, #f6efe5 100%);
  border-bottom: 1px solid var(--line);
  overflow: hidden;
}

.hero-band::before {
  content: '';
  position: absolute;
  right: -80px;
  top: -190px;
  width: 450px;
  height: 450px;
  border-radius: 50%;
  background: #e3ecdd;
  filter: blur(95px);
  opacity: 0.6;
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
  gap: 40px;
  margin-top: 22px;
}

.kicker {
  font-size: 11.5px;
  letter-spacing: 3.2px;
  color: var(--orange);
}

.hero-main h1 {
  font-size: 39px;
  letter-spacing: 1.5px;
  margin-top: 10px;
  max-width: 720px;
}

.hero-desc {
  margin-top: 12px;
  max-width: 600px;
  font-size: 14.5px;
  line-height: 1.9;
  color: var(--ink-2);
}

.hero-side {
  display: flex;
  gap: 30px;
  padding-bottom: 6px;
}

.side-item {
  display: flex;
  flex-direction: column;
}

.side-item b {
  font-size: 30px;
  color: var(--ink);
  line-height: 1.1;
}

.side-item span {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 4px;
}

.page-body {
  padding: 32px 0 80px;
}

.type-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 26px;
}

.tabs {
  display: inline-flex;
  gap: 4px;
  padding: 5px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--line);
  box-shadow: var(--shadow);
}

.tab {
  height: 36px;
  padding: 0 18px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  font-size: 13.5px;
  color: var(--ink-2);
  transition: all 0.2s;
}

.tab:hover {
  color: var(--orange);
}

.tab.on {
  background: var(--orange);
  color: #fff;
  font-weight: 700;
}

.type-note {
  font-size: 12.5px;
  color: var(--ink-3);
}

.svc-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
  min-height: 140px;
}

.svc-card {
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.cover {
  position: relative;
  aspect-ratio: 16 / 10;
  background: var(--cream-2);
  overflow: hidden;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.7s cubic-bezier(0.2, 0.8, 0.3, 1);
}

.svc-card:hover .cover img {
  transform: scale(1.05);
}

.type-tag {
  position: absolute;
  top: 14px;
  left: 14px;
  padding: 3px 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--ink);
  font-size: 11.5px;
}

.body {
  padding: 20px 22px 22px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.body h3 {
  font-family: var(--serif);
  font-size: 20px;
  color: var(--ink);
  letter-spacing: 0.5px;
}

.intro {
  font-size: 12.5px;
  color: var(--ink-3);
  line-height: 1.8;
  margin-top: 8px;
  min-height: 46px;
}

.meta {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}

.meta .price {
  font-size: 23px;
}

.meta .dur {
  font-size: 12px;
  color: var(--ink-3);
}

.book {
  margin-top: 16px;
  width: 100%;
}

.empty-title {
  font-size: 16px;
  color: var(--ink);
  font-weight: 700;
}

.empty-sub {
  font-size: 13px;
  margin: 6px 0 18px;
}

.book-head {
  display: flex;
  gap: 14px;
  padding: 12px;
  border-radius: 14px;
  background: var(--cream);
  margin-bottom: 20px;
}

.book-head img {
  width: 64px;
  height: 64px;
  border-radius: 12px;
  object-fit: cover;
  flex: 0 0 64px;
}

.bh-name {
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink);
}

.bh-meta {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 2px;
}

.bh-price {
  font-family: var(--serif);
  font-size: 17px;
  color: var(--orange-d);
  font-weight: 700;
  margin-top: 2px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.field-2 {
  grid-column: span 2;
}

.book-tip {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 6px;
}

.dialog-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 1080px) {
  .svc-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .type-bar {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
