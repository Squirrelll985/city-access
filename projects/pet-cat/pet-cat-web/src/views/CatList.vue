<template>
  <div class="cat-list">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <span>猫咪领养</span>
        </div>
        <div class="hero-main">
          <div class="hero-text">
            <p class="kicker">ADOPTION · 待领养的猫</p>
            <h1 class="display">待领养的猫咪</h1>
            <p class="hero-desc">
              这里的每一只猫都完成了基础体检和驱虫，由志愿者一对一照看。
              先按品种、年龄和城市筛一筛，再去看看它为什么会被送到协会。
            </p>
          </div>
          <div class="hero-side">
            <div class="side-item">
              <b class="mono">{{ total }}</b>
              <span>只正在等待</span>
            </div>
            <div class="side-item">
              <b class="mono">{{ breeds.length }}</b>
              <span>个品种在册</span>
            </div>
            <div class="side-note">
              <b>全程免费</b>
              <span>不收取领养费用</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div class="wrap page-body">
      <section class="filters card">
        <div class="filters-grid">
          <label class="f">
            <span>品种</span>
            <select v-model="filters.breedId" class="select">
              <option value="">全部品种</option>
              <option v-for="b in breeds" :key="b.id" :value="b.id">{{ b.name }}</option>
            </select>
          </label>
          <label class="f">
            <span>性别</span>
            <select v-model="filters.gender" class="select">
              <option value="">不限</option>
              <option :value="1">公猫</option>
              <option :value="2">母猫</option>
            </select>
          </label>
          <label class="f">
            <span>年龄</span>
            <select v-model="filters.ageRange" class="select">
              <option value="">不限</option>
              <option v-for="a in ages" :key="a.value" :value="a.value">{{ a.label }}</option>
            </select>
          </label>
          <label class="f">
            <span>城市</span>
            <input
              v-model="filters.city"
              class="input"
              placeholder="例如 天津市西青区"
              @keyup.enter="search"
            />
          </label>
          <label class="f">
            <span>关键词</span>
            <input
              v-model="filters.keyword"
              class="input"
              placeholder="猫咪名字或性格描述"
              @keyup.enter="search"
            />
          </label>
          <div class="f-actions">
            <button class="btn btn-sm" @click="search">筛选</button>
            <button class="btn btn-sm btn-ghost" @click="reset">重置</button>
          </div>
        </div>
      </section>

      <div class="result-bar">
        <p class="result-tip">
          共 <b class="mono">{{ total }}</b> 只猫咪在等待一个家
          <em v-if="tipText">{{ tipText }}</em>
        </p>
        <router-link to="/notices" class="sec-more">领养前请先看这几件事 →</router-link>
      </div>

      <div v-loading="loading" class="cats-grid">
        <CatCard v-for="c in list" :key="c.id" :cat="c" />
      </div>

      <div v-if="!loading && !list.length" class="empty">
        <div class="icon">🐾</div>
        <p class="empty-title">没有找到符合条件的猫咪</p>
        <p class="empty-sub">换一个城市，或者把年龄范围放宽一点试试</p>
        <button class="btn btn-sm btn-ghost" @click="reset">清空筛选条件</button>
      </div>

      <div v-if="total > size" class="pager">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPage"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { getBreeds, getCats } from '../api'
import CatCard from '../components/CatCard.vue'

const breeds = ref([])
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 9
const loading = ref(false)

const ages = [
  { label: '一岁以内', value: '0-12' },
  { label: '一岁到三岁', value: '12-36' },
  { label: '三岁到六岁', value: '36-72' },
  { label: '六岁以上', value: '72-240' }
]

const filters = reactive({
  breedId: '',
  gender: '',
  ageRange: '',
  city: '',
  keyword: ''
})

const tipText = computed(() => {
  const parts = []
  if (filters.breedId) {
    const b = breeds.value.find((x) => String(x.id) === String(filters.breedId))
    if (b) parts.push(b.name)
  }
  if (filters.gender) parts.push(filters.gender === 1 ? '公猫' : '母猫')
  if (filters.ageRange) parts.push(ages.find((a) => a.value === filters.ageRange)?.label)
  if (filters.city) parts.push(filters.city)
  if (filters.keyword) parts.push('“' + filters.keyword + '”')
  return parts.length ? '当前条件：' + parts.join(' · ') : ''
})

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (filters.breedId) params.breedId = filters.breedId
    if (filters.gender) params.gender = filters.gender
    if (filters.ageRange) params.ageRange = filters.ageRange
    if (filters.city.trim()) params.city = filters.city.trim()
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    const res = await getCats(params)
    const d = res.data || {}
    list.value = d.records || []
    total.value = d.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  filters.breedId = ''
  filters.gender = ''
  filters.ageRange = ''
  filters.city = ''
  filters.keyword = ''
  page.value = 1
  load()
}

function onPage(p) {
  page.value = p
  load()
  window.scrollTo({ top: 220, behavior: 'smooth' })
}

onMounted(async () => {
  load()
  try {
    const res = await getBreeds()
    breeds.value = res.data || []
  } catch (e) {
    breeds.value = []
  }
})
</script>

<style scoped>
.hero-band {
  position: relative;
  padding: 30px 0 40px;
  background: linear-gradient(150deg, #fdf8f2 0%, #f7eee3 100%);
  border-bottom: 1px solid var(--line);
  overflow: hidden;
}

.hero-band::before {
  content: '';
  position: absolute;
  right: -90px;
  top: -190px;
  width: 440px;
  height: 440px;
  border-radius: 50%;
  background: #f6d8c3;
  filter: blur(90px);
  opacity: 0.52;
}

.hero-band::after {
  content: '';
  position: absolute;
  left: 47%;
  bottom: 14px;
  width: 100px;
  height: 100px;
  background-image: radial-gradient(var(--ink-4) 1.2px, transparent 1.2px);
  background-size: 13px 13px;
  opacity: 0.3;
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
  font-size: 42px;
  letter-spacing: 2px;
  margin-top: 10px;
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
  align-items: center;
  gap: 26px;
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

.side-note {
  padding-left: 24px;
  border-left: 1px solid rgba(42, 38, 34, 0.12);
  line-height: 1.7;
}

.side-note b {
  display: block;
  font-size: 13px;
  color: var(--sage);
  letter-spacing: 0.5px;
}

.side-note span {
  font-size: 11px;
  color: var(--ink-3);
}

.page-body {
  padding: 32px 0 78px;
}

.filters {
  padding: 22px 24px 24px;
}

.filters-grid {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr 1.15fr 1.35fr auto;
  gap: 14px;
  align-items: end;
}

.f {
  display: block;
  min-width: 0;
}

.f > span {
  display: block;
  font-size: 12px;
  color: var(--ink-3);
  margin-bottom: 7px;
  letter-spacing: 0.5px;
}

.select {
  appearance: none;
  background-image: linear-gradient(45deg, transparent 50%, var(--ink-3) 50%),
    linear-gradient(135deg, var(--ink-3) 50%, transparent 50%);
  background-position: calc(100% - 18px) 19px, calc(100% - 13px) 19px;
  background-size: 5px 5px, 5px 5px;
  background-repeat: no-repeat;
  padding-right: 34px;
  cursor: pointer;
}

.f-actions {
  display: flex;
  gap: 8px;
  padding-bottom: 1px;
}

.result-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 24px 2px 18px;
}

.result-tip {
  font-size: 13.5px;
  color: var(--ink-2);
}

.result-tip b {
  color: var(--orange-d);
  font-size: 16px;
  margin: 0 1px;
}

.result-tip em {
  font-style: normal;
  color: var(--ink-3);
  font-size: 12.5px;
  margin-left: 10px;
}

.cats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 26px;
  min-height: 120px;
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

.pager {
  display: flex;
  justify-content: center;
  margin-top: 40px;
}

@media (max-width: 1080px) {
  .filters-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .f-actions {
    grid-column: span 3;
  }

  .cats-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .hero-side {
    display: none;
  }
}
</style>
