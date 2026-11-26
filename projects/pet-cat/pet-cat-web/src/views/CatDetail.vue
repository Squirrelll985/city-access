<template>
  <div class="cat-detail">
    <section class="detail-hero">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <router-link to="/cats">猫咪领养</router-link>
          <i>/</i>
          <span>{{ cat?.name || '猫咪档案' }}</span>
        </div>

        <div v-if="cat" class="detail-grid fade-up">
          <div class="gallery">
            <div class="main-img">
              <img :src="activeImage" :alt="cat.name" />
              <span class="state" :class="stateClass">{{ stateText }}</span>
              <span v-if="cat.gender" class="gender">{{ cat.gender === 1 ? '♂' : '♀' }}</span>
            </div>
            <div v-if="gallery.length > 1" class="thumbs">
              <button
                v-for="(img, i) in gallery"
                :key="i"
                class="thumb"
                :class="{ on: i === active }"
                @click="active = i"
              >
                <img :src="img" :alt="`${cat.name} 照片 ${i + 1}`" />
              </button>
            </div>
          </div>

          <div class="info">
            <p class="kicker">CAT PROFILE · NO.{{ String(cat.id).padStart(4, '0') }}</p>
            <h1 class="display">{{ cat.name }}</h1>
            <p class="sub-line">
              {{ cat.breedName || '中华田园猫' }} · {{ ageText }} · {{ cat.city || '天津市' }}
            </p>

            <div class="tags">
              <span class="tag tag-sage">{{ cat.vaccinated === 1 ? '已接种疫苗' : '待接种疫苗' }}</span>
              <span class="tag tag-sage">{{ cat.sterilized === 1 ? '已绝育' : '未绝育' }}</span>
              <span v-if="cat.color" class="tag">{{ cat.color }}</span>
              <span class="tag">{{ cat.viewCount || 0 }} 次浏览</span>
            </div>

            <dl class="facts">
              <div>
                <dt>性别</dt>
                <dd>{{ cat.gender === 2 ? '母猫' : '公猫' }}</dd>
              </div>
              <div>
                <dt>月龄</dt>
                <dd>{{ ageText }}</dd>
              </div>
              <div>
                <dt>毛色</dt>
                <dd>{{ cat.color || '待补充' }}</dd>
              </div>
              <div>
                <dt>所在城市</dt>
                <dd>{{ cat.city || '天津市' }}</dd>
              </div>
              <div>
                <dt>登记时间</dt>
                <dd>{{ fmtDate(cat.createTime) }}</dd>
              </div>
              <div>
                <dt>健康状况</dt>
                <dd>{{ cat.healthStatus ? '体检合格' : '待体检' }}</dd>
              </div>
            </dl>

            <p class="character">{{ cat.catCharacter || '性格还在观察中，志愿者会持续补充它的日常。' }}</p>

            <div class="cta">
              <button class="btn" :disabled="cat.status !== 0" @click="openApply">
                {{ cat.status === 1 ? '申请审核中' : cat.status === 2 ? '已经有家了' : '申请领养' }}
              </button>
              <router-link to="/cats" class="btn btn-ghost">再看看别的猫</router-link>
            </div>
            <p class="hint">提交申请后志愿者会在两个工作日内电话联系，请留意陌生来电。</p>
          </div>
        </div>

        <div v-else class="detail-loading" v-loading="loading"></div>
      </div>
    </section>

    <div v-if="cat" class="wrap detail-body">
      <article class="story card">
        <div class="block-head">
          <p class="eyebrow">ITS STORY</p>
          <h2 class="display">它的故事</h2>
        </div>
        <p class="story-text">{{ cat.story || '关于它的过去还在整理，可以联系协会了解更详细的情况。' }}</p>
        <div class="story-quote">
          <span class="q">“</span>
          <p>它不需要一个完美的家，只需要一个愿意长期负责的人。</p>
        </div>
      </article>

      <aside class="health card">
        <div class="block-head">
          <p class="eyebrow">HEALTH</p>
          <h2 class="display">健康状况</h2>
        </div>
        <ul class="health-list">
          <li>
            <span class="label">基础体检</span>
            <span class="value">{{ cat.healthStatus || '已完成，指标正常' }}</span>
          </li>
          <li>
            <span class="label">疫苗接种</span>
            <span class="value" :class="{ ok: cat.vaccinated === 1 }">
              {{ cat.vaccinated === 1 ? '已接种，记录齐全' : '尚未接种，领养后可安排' }}
            </span>
          </li>
          <li>
            <span class="label">绝育情况</span>
            <span class="value" :class="{ ok: cat.sterilized === 1 }">
              {{ cat.sterilized === 1 ? '已绝育' : '未绝育，需签署绝育承诺' }}
            </span>
          </li>
          <li>
            <span class="label">性格观察</span>
            <span class="value">{{ cat.catCharacter || '暂无记录' }}</span>
          </li>
        </ul>
        <div class="health-note">
          领养前建议到合作医院做一次全面检查，协会可提供三个月内的体检报告。
        </div>
      </aside>
    </div>

    <section v-if="others.length" class="wrap recommend">
      <div class="sec-head">
        <div>
          <p class="eyebrow">MORE FRIENDS</p>
          <h2 class="display">也许你也会喜欢</h2>
          <p class="sub">同一批救助进来的猫咪，性格各有不同</p>
        </div>
        <router-link to="/cats" class="sec-more">查看全部猫咪 →</router-link>
      </div>
      <div class="cats-grid">
        <CatCard v-for="c in others" :key="c.id" :cat="c" />
      </div>
    </section>

    <el-dialog
      v-model="applyVisible"
      title="填写领养申请"
      width="660px"
      :close-on-click-modal="false"
      class="apply-dialog"
    >
      <p class="dialog-tip">
        这些信息只用于审核和后续回访，不会对外公开。请尽量填写真实情况，方便我们判断是否合适。
      </p>
      <div class="form-grid">
        <label class="field">
          <span>真实姓名</span>
          <input v-model="form.realName" class="input" placeholder="与身份证一致" />
        </label>
        <label class="field">
          <span>联系电话</span>
          <input v-model="form.phone" class="input" maxlength="11" placeholder="11 位手机号" />
        </label>
        <label class="field">
          <span>年龄</span>
          <input v-model.number="form.age" class="input" type="number" min="18" max="99" placeholder="需年满 18 岁" />
        </label>
        <label class="field">
          <span>职业</span>
          <input v-model="form.occupation" class="input" placeholder="例如 在校学生 / 公司职员" />
        </label>
        <label class="field">
          <span>所在城市</span>
          <input v-model="form.city" class="input" placeholder="例如 天津市西青区" />
        </label>
        <label class="field">
          <span>居住情况</span>
          <select v-model="form.houseType" class="select">
            <option value="自有住房">自有住房</option>
            <option value="整租">整租</option>
            <option value="合租">合租</option>
            <option value="与家人同住">与家人同住</option>
          </select>
        </label>
        <label class="field field-2">
          <span>详细住址</span>
          <input v-model="form.address" class="input" placeholder="街道、小区、门牌号" />
        </label>
        <label class="field">
          <span>是否有养宠经验</span>
          <select v-model.number="form.hasPetExp" class="select">
            <option :value="1">有，现在或以前养过</option>
            <option :value="0">没有，这是第一次</option>
          </select>
        </label>
        <label class="field">
          <span>家中是否有小孩</span>
          <select v-model.number="form.hasChild" class="select">
            <option :value="0">没有</option>
            <option :value="1">有</option>
          </select>
        </label>
        <label class="field field-2">
          <span>领养理由</span>
          <textarea
            v-model="form.reason"
            class="textarea"
            rows="4"
            placeholder="说说你为什么想领养它，家里白天有人吗，出差时怎么安排"
          ></textarea>
        </label>
      </div>
      <template #footer>
        <div class="dialog-foot">
          <button class="btn btn-ghost" @click="applyVisible = false">再想想</button>
          <button class="btn" :disabled="submitting" @click="submitApply">
            {{ submitting ? '提交中…' : '提交申请' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { applyAdoption, getCatDetail, getCats } from '../api'
import { useUserStore } from '../store/user'
import CatCard from '../components/CatCard.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const cat = ref(null)
const others = ref([])
const loading = ref(true)
const active = ref(0)
const applyVisible = ref(false)
const submitting = ref(false)

const gallery = computed(() => {
  if (!cat.value) return []
  const imgs = String(cat.value.images || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
  const all = imgs.length ? imgs : cat.value.cover ? [cat.value.cover] : []
  return all.filter((v, i) => all.indexOf(v) === i)
})

const activeImage = computed(() => gallery.value[active.value] || cat.value?.cover || '/upload/cat/1.jpg')

const ageText = computed(() => {
  const m = cat.value?.ageMonth || 0
  if (m < 12) return `${m} 个月`
  const y = Math.floor(m / 12)
  const rest = m % 12
  return rest ? `${y} 岁 ${rest} 个月` : `${y} 岁`
})

const stateText = computed(() => {
  const s = cat.value?.status
  if (s === 1) return '审核中'
  if (s === 2) return '已领养'
  if (s === 3) return '已下架'
  return '待领养'
})

const stateClass = computed(() => {
  const s = cat.value?.status
  if (s === 1) return 'is-audit'
  if (s === 2 || s === 3) return 'is-done'
  return 'is-free'
})

const form = reactive({
  realName: '',
  phone: '',
  age: '',
  occupation: '',
  city: '',
  address: '',
  hasPetExp: 0,
  hasChild: 0,
  houseType: '整租',
  reason: ''
})

function fmtDate(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 10)
}

async function loadDetail() {
  loading.value = true
  try {
    const res = await getCatDetail(route.params.id)
    cat.value = res.data || null
    active.value = 0
    form.city = cat.value?.city || ''
  } catch (e) {
    cat.value = null
  } finally {
    loading.value = false
  }
}

async function loadOthers() {
  try {
    const res = await getCats({ page: 1, size: 8 })
    const records = res.data?.records || []
    others.value = records.filter((c) => String(c.id) !== String(route.params.id)).slice(0, 3)
  } catch (e) {
    others.value = []
  }
}

function openApply() {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (cat.value?.status !== 0) {
    ElMessage.warning('这只猫咪暂时无法申请')
    return
  }
  form.realName = form.realName || store.user?.nickname || ''
  form.phone = form.phone || store.user?.phone || ''
  applyVisible.value = true
}

async function submitApply() {
  if (!form.realName.trim()) {
    ElMessage.warning('请填写真实姓名')
    return
  }
  if (!/^1\d{10}$/.test(String(form.phone).trim())) {
    ElMessage.warning('请填写正确的 11 位手机号')
    return
  }
  if (!form.age || Number(form.age) < 18) {
    ElMessage.warning('领养人需年满 18 岁')
    return
  }
  if (!form.city.trim()) {
    ElMessage.warning('请填写所在城市')
    return
  }
  if (!form.address.trim()) {
    ElMessage.warning('请填写详细住址')
    return
  }
  if (form.reason.trim().length < 10) {
    ElMessage.warning('领养理由至少写 10 个字，方便我们了解你')
    return
  }
  submitting.value = true
  try {
    await applyAdoption({
      catId: cat.value.id,
      realName: form.realName.trim(),
      phone: String(form.phone).trim(),
      age: Number(form.age),
      occupation: form.occupation.trim(),
      city: form.city.trim(),
      address: form.address.trim(),
      hasPetExp: form.hasPetExp,
      hasChild: form.hasChild,
      houseType: form.houseType,
      reason: form.reason.trim()
    })
    ElMessage.success('申请已提交，志愿者会在两个工作日内联系你')
    applyVisible.value = false
    cat.value.status = 1
  } catch (e) {
    /* 申请失败的原因由请求拦截器提示 */
  } finally {
    submitting.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    if (!route.params.id) return
    loadDetail()
    loadOthers()
  }
)

loadDetail()
loadOthers()
</script>

<style scoped>
.detail-hero {
  position: relative;
  padding: 26px 0 52px;
  background: linear-gradient(155deg, #fdf8f2 0%, #f6ece0 100%);
  overflow: hidden;
}

.detail-hero::before {
  content: '';
  position: absolute;
  right: -100px;
  top: -150px;
  width: 460px;
  height: 460px;
  border-radius: 50%;
  background: #f6d8c3;
  filter: blur(90px);
  opacity: 0.5;
}

.detail-hero .wrap {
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

.detail-grid {
  display: grid;
  grid-template-columns: 1.04fr 0.96fr;
  gap: 52px;
  margin-top: 26px;
  align-items: start;
}

.main-img {
  position: relative;
  aspect-ratio: 1 / 1;
  border-radius: 24px;
  overflow: hidden;
  background: var(--cream-2);
  box-shadow: 0 24px 54px rgba(58, 44, 32, 0.14);
}

.main-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.state {
  position: absolute;
  top: 18px;
  left: 18px;
  height: 28px;
  padding: 0 14px;
  border-radius: 999px;
  font-size: 12.5px;
  line-height: 28px;
  color: #fff;
}

.state.is-free {
  background: rgba(232, 112, 58, 0.94);
}

.state.is-audit {
  background: rgba(217, 164, 65, 0.95);
}

.state.is-done {
  background: rgba(42, 38, 34, 0.68);
}

.gender {
  position: absolute;
  right: 18px;
  bottom: 18px;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.92);
  color: var(--ink);
  text-align: center;
  line-height: 34px;
  font-size: 15px;
}

.thumbs {
  display: flex;
  gap: 12px;
  margin-top: 14px;
}

.thumb {
  width: 82px;
  height: 82px;
  padding: 3px;
  border-radius: 14px;
  border: 1px solid var(--line);
  background: #fff;
  overflow: hidden;
  transition: border-color 0.2s, transform 0.2s;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 10px;
}

.thumb:hover {
  transform: translateY(-2px);
}

.thumb.on {
  border-color: var(--orange);
}

.info {
  padding-top: 4px;
}

.kicker {
  font-size: 11.5px;
  letter-spacing: 3px;
  color: var(--orange);
}

.info h1 {
  font-size: 50px;
  letter-spacing: 3px;
  margin-top: 8px;
}

.sub-line {
  font-size: 14px;
  color: var(--ink-3);
  margin-top: 6px;
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 18px;
}

.facts {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px 12px;
  margin-top: 24px;
  padding: 22px 0;
  border-top: 1px solid rgba(42, 38, 34, 0.1);
  border-bottom: 1px solid rgba(42, 38, 34, 0.1);
}

.facts dt {
  font-size: 11.5px;
  color: var(--ink-3);
  margin-bottom: 4px;
}

.facts dd {
  font-size: 14.5px;
  color: var(--ink);
  font-weight: 700;
}

.character {
  font-size: 14px;
  line-height: 1.9;
  color: var(--ink-2);
  margin-top: 18px;
}

.cta {
  display: flex;
  gap: 12px;
  margin-top: 26px;
}

.hint {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 12px;
}

.detail-loading {
  height: 460px;
  margin-top: 26px;
  border-radius: var(--radius);
  background: #fff;
}

.detail-body {
  display: grid;
  grid-template-columns: 1fr 356px;
  gap: 26px;
  padding: 46px 0 0;
  align-items: start;
}

.story {
  padding: 34px 36px 36px;
}

.block-head .eyebrow {
  font-size: 11.5px;
  letter-spacing: 3px;
  color: var(--orange);
  margin-bottom: 6px;
}

.block-head h2 {
  font-size: 27px;
}

.story-text {
  margin-top: 20px;
  font-size: 15px;
  line-height: 2.05;
  color: var(--ink-2);
  white-space: pre-line;
}

.story-quote {
  position: relative;
  margin-top: 28px;
  padding: 20px 24px 20px 48px;
  border-radius: 16px;
  background: var(--cream);
  color: var(--ink-3);
  font-size: 13.5px;
  line-height: 1.9;
}

.story-quote .q {
  position: absolute;
  left: 18px;
  top: 6px;
  font-family: var(--serif);
  font-size: 40px;
  line-height: 1;
  color: var(--orange);
  opacity: 0.45;
}

.health {
  padding: 30px 28px 26px;
}

.health-list {
  margin-top: 16px;
}

.health-list li {
  padding: 13px 0;
  border-bottom: 1px dashed var(--line);
}

.health-list li:last-child {
  border-bottom: 0;
}

.health-list .label {
  display: block;
  font-size: 11.5px;
  color: var(--ink-3);
  margin-bottom: 3px;
}

.health-list .value {
  font-size: 13.5px;
  color: var(--ink-2);
  line-height: 1.8;
}

.health-list .value.ok {
  color: #4c7a58;
}

.health-note {
  margin-top: 16px;
  padding: 14px 16px;
  border-radius: 12px;
  background: var(--sage-l);
  color: #4c7a58;
  font-size: 12.5px;
  line-height: 1.8;
}

.recommend {
  padding: 64px 0 80px;
}

.cats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 26px;
}

.dialog-tip {
  font-size: 13px;
  color: var(--ink-3);
  line-height: 1.8;
  margin-bottom: 20px;
  padding: 12px 16px;
  border-radius: 12px;
  background: var(--cream);
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.field-2 {
  grid-column: span 2;
}

.dialog-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 1080px) {
  .detail-grid {
    grid-template-columns: 1fr;
    gap: 30px;
  }

  .detail-body {
    grid-template-columns: 1fr;
  }

  .cats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
