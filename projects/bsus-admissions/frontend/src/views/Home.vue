<template>
  <div class="home">
    <!-- 顶部导航 -->
    <header class="nav">
      <div class="nav-inner">
        <div class="logo" @click="$router.push('/')">
          <span class="logo-mark">志</span>
          <div class="logo-text">
            <b>BSUS 志愿填报</b>
            <i>学生-高校对接平台</i>
          </div>
        </div>
        <nav class="links">
          <a class="active" @click="$router.push('/')">首页</a>
          <a @click="$router.push('/college')">院校查询</a>
          <a @click="$router.push('/policy')">报考政策</a>
          <a @click="$router.push('/policy/rank')">一分一档</a>
          <a @click="$router.push('/ai')">AI 小志</a>
          <a @click="$router.push('/volunteer')">志愿填报</a>
        </nav>
        <div class="nav-right">
          <el-tooltip :content="theme === 'dark' ? '切换亮色' : '切换暗色'">
            <el-button circle text @click="toggleTheme">
              <el-icon :size="18"><Sunny v-if="theme === 'dark'" /><Moon v-else /></el-icon>
            </el-button>
          </el-tooltip>
          <template v-if="logged">
            <el-dropdown @command="onCommand">
              <span class="user">
                <el-avatar :size="28">{{ (user?.realName || user?.username || 'U').slice(0, 1) }}</el-avatar>
                <span class="user-name">{{ user?.realName || user?.username }}</span>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="dashboard">进入系统</el-dropdown-item>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="openDrawer('login')">登录</el-button>
            <el-button type="primary" round @click="openDrawer('register')">注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <!-- 轮播 -->
    <section class="hero">
      <el-carousel v-if="banners.length" height="400px" :interval="5000" arrow="hover">
        <el-carousel-item v-for="b in banners" :key="b.id">
          <div class="slide" :style="{ backgroundImage: `url(${b.imageUrl})` }">
            <div class="slide-mask"></div>
            <div class="slide-content" :class="{ compact: b.sort === 1 }">
              <h1>{{ b.title }}</h1>
              <p>{{ b.subtitle }}</p>
              <el-button type="primary" round size="large" @click="go(b.linkUrl)">立即查看</el-button>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>

      <!-- 快捷查询 -->
      <div class="quick">
        <div class="quick-title">快捷查询</div>
        <div class="quick-box">
          <el-input v-model="keyword" size="large" placeholder="输入院校名称，查分数线 / 专业 / 宿舍条件"
                    clearable @keyup.enter="searchCollege">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button type="primary" size="large" @click="searchCollege">查询院校</el-button>
        </div>
        <div class="quick-chips">
          <span v-for="c in chips" :key="c.label" @click="go(c.path)">{{ c.label }}</span>
        </div>
      </div>
    </section>

    <!-- 三类人群 -->
    <section class="audience">
      <div class="aud-item" v-for="a in audiences" :key="a.title" @click="openRole(a.role)">
        <div class="aud-art" v-html="a.art"></div>
        <div class="aud-text">
          <h3>{{ a.title }}</h3>
          <p>{{ a.desc }}</p>
        </div>
      </div>
    </section>

    <!-- 热门院校 -->
    <section class="section">
      <div class="section-head">
        <div>
          <h2>2025 年热门院校</h2>
          <p>按最低投档分排序，点击查看专业、分数线与宿舍条件</p>
        </div>
        <el-button link type="primary" @click="$router.push('/college')">查看全部 →</el-button>
      </div>
      <div class="hot-grid">
        <div class="hot-card" v-for="(c, i) in hot" :key="c.universityId" @click="$router.push(`/college/${c.universityId}`)">
          <div class="hot-badge" :class="`b${i + 1}`">{{ i + 1 }}</div>
          <div class="hot-name">{{ c.name }}</div>
          <div class="hot-meta">{{ c.province }} · {{ c.level }}</div>
          <div class="hot-score"><b>{{ c.minScore }}</b> 分<span>位次 {{ c.minRank }}</span></div>
        </div>
      </div>
    </section>

    <!-- 政策 -->
    <section class="section">
      <div class="section-head">
        <div>
          <h2>报考政策</h2>
          <p>31 个省份的填报规则、批次设置与一分一档数据</p>
        </div>
        <el-button link type="primary" @click="$router.push('/policy')">更多政策 →</el-button>
      </div>
      <div class="policy-grid">
        <div class="policy-card" v-for="p in policies" :key="p.id" @click="$router.push(`/policy/${p.id}`)">
          <el-tag size="small" effect="plain">{{ p.category || '政策' }}</el-tag>
          <div class="policy-title">{{ p.title }}</div>
          <div class="policy-meta">{{ p.province || '全国' }} · {{ p.year }}</div>
        </div>
      </div>
    </section>

    <!-- AI 助手入口 -->
    <section class="ai-banner">
      <div class="ai-left">
        <div class="ai-title">AI 志愿助手 · 小志</div>
        <p>不知道位次能报哪里？直接问小志：位次 50000 能上什么学校、选科物理能报什么专业、冲稳保怎么分配。</p>
        <div class="ai-hot">
          <span v-for="w in hotwords.slice(0, 3)" :key="w.id" @click="askAi(w.word)">{{ w.word }}</span>
        </div>
      </div>
      <div class="ai-right">
        <el-button type="primary" round size="large" @click="$router.push('/ai')">
          和小志聊聊 <el-icon class="el-icon--right"><ChatDotRound /></el-icon>
        </el-button>
      </div>
    </section>

    <footer class="footer">
      <div>BSUS 学生-高校对接志愿填报系统 · 仅作志愿填报辅助，不替代考生与家长的判断</div>
      <div class="muted">数据为示例数据，请以各省教育考试院公布信息为准</div>
    </footer>

    <LoginDrawer v-model="drawer" :initial-tab="drawerTab" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  aiHotwords, getSummary, listBanners, pagePolicy
} from '../api'
import { clearAuth, userStore } from '../store/user'
import { theme, toggleTheme } from '../store/theme'
import LoginDrawer from '../components/LoginDrawer.vue'

const router = useRouter()
const banners = ref([])
const hot = ref([])
const policies = ref([])
const hotwords = ref([])
const keyword = ref('')
const drawer = ref(false)
const drawerTab = ref('login')

const logged = computed(() => !!userStore.token)
const user = computed(() => userStore.user)

const chips = [
  { label: '宿舍条件查询', path: '/college' },
  { label: '历年分数线', path: '/college' },
  { label: '一分一档换算', path: '/policy/rank' },
  { label: 'AI 志愿问答', path: '/ai' }
]

const audiences = [
  {
    role: 'student',
    title: '我是考生',
    desc: '按位次生成 96 条冲稳保志愿，一键导出 Word 方案',
    art: `<svg viewBox="0 0 120 120"><circle cx="60" cy="44" r="20" fill="#ffd7a8"/><path d="M40 40c0-12 9-20 20-20s20 8 20 20c0 5-4 6-6 2-2-5-8-8-14-8s-12 3-14 8c-2 4-6 3-6-2z" fill="#3b4a68"/><rect x="36" y="66" width="48" height="42" rx="10" fill="#4f6ef7"/><rect x="52" y="66" width="16" height="16" rx="4" fill="#e8edff"/></svg>`
  },
  {
    role: 'parent',
    title: '我是家长',
    desc: '查院校层次、宿舍条件与就业资讯，和考生一起做决策',
    art: `<svg viewBox="0 0 120 120"><circle cx="46" cy="46" r="18" fill="#ffd7a8"/><path d="M28 42c0-11 8-18 18-18s18 7 18 18c0 4-4 5-5 1-2-4-7-7-13-7s-11 3-13 7c-1 4-5 3-5-1z" fill="#5b4636"/><rect x="24" y="66" width="44" height="40" rx="10" fill="#12b886"/><circle cx="84" cy="62" r="14" fill="#ffd7a8"/><rect x="70" y="80" width="28" height="26" rx="8" fill="#37d39a"/></svg>`
  },
  {
    role: 'teacher',
    title: '我是教师',
    desc: '查看本班学生填报进度，下载指导素材与权威数据',
    art: `<svg viewBox="0 0 120 120"><circle cx="60" cy="42" r="18" fill="#ffd7a8"/><path d="M42 38c0-11 8-18 18-18s18 7 18 18c0 4-4 5-5 1-2-4-7-7-13-7s-11 3-13 7c-1 4-5 3-5-1z" fill="#2f3f7a"/><rect x="34" y="64" width="52" height="44" rx="10" fill="#ff9f43"/><rect x="44" y="76" width="32" height="4" rx="2" fill="#fff5e6"/><rect x="44" y="88" width="22" height="4" rx="2" fill="#fff5e6"/></svg>`
  }
]

function openDrawer(tab) {
  drawerTab.value = tab
  drawer.value = true
}

function go(path) {
  if (path) router.push(path)
}

function searchCollege() {
  router.push({ path: '/college', query: { keyword: keyword.value || undefined } })
}

function openRole(role) {
  if (!logged.value) {
    drawerTab.value = 'login'
    drawer.value = true
    return
  }
  router.push(`/role/${role}`)
}

function askAi(word) {
  router.push({ path: '/ai', query: { q: word } })
}

function onCommand(cmd) {
  if (cmd === 'dashboard') router.push('/dashboard')
  else if (cmd === 'profile') router.push('/profile')
  else if (cmd === 'logout') {
    clearAuth()
    router.push('/')
  }
}

onMounted(async () => {
  const [b, s, p, h] = await Promise.all([
    listBanners(),
    getSummary(),
    pagePolicy({ current: 1, size: 4 }),
    aiHotwords()
  ])
  banners.value = b.data || []
  hot.value = s.data?.hotUniversities || []
  policies.value = p.data?.records || []
  hotwords.value = h.data || []
})
</script>

<style scoped>
.home {
  min-height: 100vh;
  background: var(--bg);
}

/* 导航 */
.nav {
  position: sticky;
  top: 0;
  z-index: 30;
  backdrop-filter: blur(10px);
  background: color-mix(in srgb, var(--panel) 88%, transparent);
  border-bottom: 1px solid var(--border);
}

.nav-inner {
  max-width: 1240px;
  margin: 0 auto;
  height: 64px;
  display: flex;
  align-items: center;
  gap: 28px;
  padding: 0 20px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.logo-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: linear-gradient(135deg, #4f6ef7, #7c5cff);
  color: #fff;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.logo-text b {
  display: block;
  font-size: 15px;
  color: var(--text);
}

.logo-text i {
  font-style: normal;
  font-size: 11px;
  color: var(--text-3);
}

.links {
  display: flex;
  gap: 22px;
  flex: 1;
}

.links a {
  font-size: 14px;
  color: var(--text-2);
  cursor: pointer;
  padding: 6px 0;
  border-bottom: 2px solid transparent;
  transition: color 0.2s;
}

.links a:hover,
.links a.active {
  color: var(--primary);
  border-bottom-color: var(--primary);
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: var(--text);
}

.user-name {
  font-size: 14px;
}

/* 轮播 */
.hero {
  max-width: 1240px;
  margin: 0 auto;
  padding: 20px 20px 0;
}

.slide {
  height: 400px;
  background-size: cover;
  background-position: center;
  position: relative;
  border-radius: 16px;
  overflow: hidden;
}

.slide-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(10, 18, 40, 0.72), rgba(10, 18, 40, 0.15));
}

.slide-content {
  position: relative;
  padding: 96px 60px;
  color: #fff;
  max-width: 620px;
}

.slide-content h1 {
  font-size: 36px;
  margin: 0 0 12px;
  letter-spacing: 1px;
}

/* 第 1 页插画自带标题，页面文字用小号说明，避免与图片文字重叠 */
.slide-content.compact {
  padding-top: 300px;
  max-width: 760px;
}

.slide-content.compact h1 {
  font-size: 17px;
  font-weight: 500;
  letter-spacing: 0;
  margin-bottom: 6px;
}

.slide-content.compact p {
  display: none;
}

.slide-content.compact .el-button {
  transform: scale(0.9);
  transform-origin: left center;
}

.slide-content p {
  font-size: 15px;
  color: rgba(255, 255, 255, 0.85);
  margin: 0 0 24px;
}

:deep(.el-carousel__container) {
  border-radius: 16px;
  overflow: hidden;
}

/* 快捷查询 */
.quick {
  margin: -46px auto 0;
  position: relative;
  z-index: 5;
  background: var(--panel);
  border-radius: 14px;
  padding: 18px 22px;
  box-shadow: 0 12px 30px rgba(31, 45, 61, 0.12);
  max-width: 900px;
}

.quick-title {
  font-size: 13px;
  color: var(--text-3);
  margin-bottom: 10px;
}

.quick-box {
  display: flex;
  gap: 10px;
}

.quick-chips {
  display: flex;
  gap: 16px;
  margin-top: 12px;
  flex-wrap: wrap;
}

.quick-chips span {
  font-size: 13px;
  color: var(--primary);
  cursor: pointer;
}

.quick-chips span:hover {
  text-decoration: underline;
}

/* 人群 */
.audience {
  max-width: 1240px;
  margin: 34px auto 0;
  padding: 0 20px;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.aud-item {
  background: var(--panel);
  border-radius: 14px;
  padding: 18px;
  display: flex;
  gap: 12px;
  align-items: center;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.aud-art {
  width: 72px;
  height: 72px;
  flex: none;
}

.aud-art :deep(svg) {
  width: 100%;
  height: 100%;
}

.aud-text h3 {
  margin: 0 0 4px;
  font-size: 15px;
  color: var(--text);
}

.aud-text p {
  margin: 0;
  font-size: 12px;
  color: var(--text-3);
  line-height: 1.6;
}

/* 通用区块 */
.section {
  max-width: 1240px;
  margin: 34px auto 0;
  padding: 0 20px;
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 14px;
}

.section-head h2 {
  margin: 0 0 4px;
  font-size: 20px;
  color: var(--text);
}

.section-head p {
  margin: 0;
  font-size: 12px;
  color: var(--text-3);
}

/* 热门院校 */
.hot-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 12px;
}

.hot-card {
  background: var(--panel);
  border-radius: 12px;
  padding: 16px;
  cursor: pointer;
  position: relative;
  transition: transform 0.2s, box-shadow 0.2s;
  border: 1px solid var(--border);
}

.hot-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 24px rgba(31, 45, 61, 0.12);
}

.hot-badge {
  position: absolute;
  right: 12px;
  top: 12px;
  width: 22px;
  height: 22px;
  border-radius: 7px;
  background: #eef1f8;
  color: #8492ab;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.hot-badge.b1 { background: #ffe9c7; color: #d98600; }
.hot-badge.b2 { background: #e8ebf3; color: #6b7688; }
.hot-badge.b3 { background: #fbe3d4; color: #c96a2b; }

.hot-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--text);
  margin-bottom: 4px;
}

.hot-meta {
  font-size: 12px;
  color: var(--text-3);
  margin-bottom: 10px;
}

.hot-score b {
  font-size: 20px;
  color: var(--primary);
}

.hot-score {
  font-size: 12px;
  color: var(--text-3);
  display: flex;
  align-items: baseline;
  gap: 6px;
}

/* 政策 */
.policy-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

.policy-card {
  background: var(--panel);
  border-radius: 12px;
  padding: 16px;
  cursor: pointer;
  border: 1px solid var(--border);
  transition: box-shadow 0.2s;
}

.policy-card:hover {
  box-shadow: 0 8px 20px rgba(31, 45, 61, 0.1);
}

.policy-title {
  font-size: 14px;
  color: var(--text);
  margin: 10px 0 8px;
  line-height: 1.5;
  min-height: 42px;
}

.policy-meta {
  font-size: 12px;
  color: var(--text-3);
}

/* AI */
.ai-banner {
  max-width: 1240px;
  margin: 34px auto 0;
  padding: 28px 32px;
  border-radius: 16px;
  background: linear-gradient(120deg, #1d2b53, #3b2f6e 60%, #5b3b8c);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.ai-title {
  font-size: 22px;
  font-weight: 700;
  margin-bottom: 8px;
}

.ai-left p {
  margin: 0 0 14px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.78);
  max-width: 640px;
  line-height: 1.7;
}

.ai-hot {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.ai-hot span {
  font-size: 12px;
  padding: 5px 12px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.14);
  cursor: pointer;
}

.ai-hot span:hover {
  background: rgba(255, 255, 255, 0.24);
}

.footer {
  text-align: center;
  padding: 40px 20px 30px;
  font-size: 12px;
  color: var(--text-3);
  line-height: 1.9;
}

@media (max-width: 1100px) {
  .hot-grid { grid-template-columns: repeat(3, 1fr); }
  .policy-grid { grid-template-columns: repeat(2, 1fr); }
  .audience { grid-template-columns: 1fr; }
  .links { display: none; }
}
</style>
