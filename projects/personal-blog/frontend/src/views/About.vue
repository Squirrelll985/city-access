<template>
  <div class="about-page">
    <div class="container">
      <section class="about-hero">
        <div class="about-hero__body">
          <span class="about-hero__eyebrow">ABOUT THIS BLOG</span>
          <h1>关于本站</h1>
          <p class="about-hero__lead">
            「个人博客」是一个记录技术实践与生活思考的独立站点。这里没有固定的更新频率，
            只有值得被记录的内容：开发中的踩坑与总结、读书笔记，以及一些日常片段。
            希望这些文字既能帮助到你，也能让我自己走得更远。
          </p>
          <div class="about-hero__actions">
            <router-link to="/archive" class="btn-primary">浏览文章</router-link>
            <router-link to="/tags" class="btn-ghost">看看标签</router-link>
          </div>
        </div>

        <div class="about-hero__card">
          <div class="about-hero__mark">博</div>
          <strong>个人博客</strong>
          <span class="about-hero__en">PERSONAL BLOG</span>
          <ul>
            <li>
              <span>建站时间</span>
              <strong>2026 年</strong>
            </li>
            <li>
              <span>文章数量</span>
              <strong>{{ stats.articles }} 篇</strong>
            </li>
            <li>
              <span>分类 / 标签</span>
              <strong>{{ stats.categories }} / {{ stats.tags }}</strong>
            </li>
          </ul>
        </div>
      </section>

      <div class="about-grid">
        <article class="about-content">
          <section class="about-section">
            <h2>关于这个博客</h2>
            <p>
              开博的初衷很简单：把散落在笔记软件、聊天记录和脑子里的东西整理出来。
              写作迫使我重新审视每一个结论，也让我在几个月后还能找回当时解决问题的思路。
            </p>
            <p>
              站内文章以技术实践为主，涵盖前端工程、接口设计与数据库相关内容，
              同时也会记录一些读书摘要和生活随想。所有文章都按分类与标签整理，
              你可以通过顶部搜索、归档页或标签云快速找到感兴趣的内容。
            </p>
          </section>

          <section class="about-section">
            <h2>功能一览</h2>
            <div class="feature-list">
              <div v-for="feature in features" :key="feature.title" class="feature-item">
                <span class="feature-item__icon">
                  <el-icon><component :is="feature.icon" /></el-icon>
                </span>
                <div>
                  <strong>{{ feature.title }}</strong>
                  <p>{{ feature.desc }}</p>
                </div>
              </div>
            </div>
          </section>

          <section class="about-section">
            <h2>技术栈</h2>
            <div class="stack-list">
              <div v-for="item in stack" :key="item.name" class="stack-item">
                <div class="stack-item__head">
                  <strong>{{ item.name }}</strong>
                  <span>{{ item.version }}</span>
                </div>
                <p>{{ item.desc }}</p>
              </div>
            </div>
          </section>

          <section class="about-section about-section--last">
            <h2>写在最后</h2>
            <p>
              本站为本科毕业设计配套项目，用于演示个人博客管理系统的完整流程：
              访客浏览、用户注册登录、评论互动，以及管理员的内容与数据管理。
              如果你对文章内容有想法，欢迎在文章下方留言交流。
            </p>
          </section>
        </article>

        <aside class="about-aside">
          <div class="aside-card">
            <h3>站点说明</h3>
            <ul class="info-list">
              <li><span>内容主题</span><strong>技术 / 阅读 / 生活</strong></li>
              <li><span>更新方式</span><strong>不定期更新</strong></li>
              <li><span>评论机制</span><strong>审核后展示</strong></li>
              <li><span>阅读模式</span><strong>响应式布局</strong></li>
            </ul>
          </div>

          <div class="aside-card">
            <h3>设计语言</h3>
            <p class="design-desc">
              以 <code>#2F5597</code> 为主色，浅灰背景搭配细边框卡片，
              标题使用较粗字重，保证阅读舒适度与清晰的信息层级。
            </p>
            <div class="palette">
              <span style="background: #2f5597" title="#2F5597"></span>
              <span style="background: #6285b7" title="#6285B7"></span>
              <span style="background: #c1d0e3" title="#C1D0E3"></span>
              <span style="background: #f7f8fa" title="#F7F8FA"></span>
            </div>
          </div>

          <router-link to="/archive" class="aside-cta">
            <span>去看看文章</span>
            <el-icon><ArrowRight /></el-icon>
          </router-link>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive } from 'vue'
import { getArticles } from '@/api/article'
import { getCategories } from '@/api/category'
import { getTags } from '@/api/tag'

const stats = reactive({
  articles: 0,
  categories: 0,
  tags: 0
})

const features = [
  {
    icon: 'Reading',
    title: '文章阅读',
    desc: '支持封面、摘要、正文排版、上一篇 / 下一篇与阅读时长估算。'
  },
  {
    icon: 'CollectionTag',
    title: '分类与标签',
    desc: '通过分类筛选与标签云快速定位内容，归档页按年月梳理全部文章。'
  },
  {
    icon: 'ChatDotRound',
    title: '评论互动',
    desc: '登录用户可发表评论与回复，评论经管理员审核后公开展示。'
  },
  {
    icon: 'EditPen',
    title: '内容创作',
    desc: '后台提供富文本编辑器，支持封面、摘要、置顶与草稿 / 发布状态。'
  },
  {
    icon: 'DataLine',
    title: '数据统计',
    desc: '管理员可查看文章、评论、访问量等指标，以及七日访问趋势图。'
  },
  {
    icon: 'Setting',
    title: '系统管理',
    desc: '集中管理文章、评论、分类与标签，支持发布、下架与审核操作。'
  }
]

const stack = [
  { name: 'Vue 3', version: '3.4', desc: '使用组合式 API 与 <script setup> 组织页面逻辑。' },
  { name: 'Vite', version: '5', desc: '负责开发服务器、模块热更新与生产构建。' },
  { name: 'Vue Router', version: '4', desc: '前台 / 后台路由管理，配合全局守卫做权限校验。' },
  { name: 'Pinia', version: '2', desc: '管理登录态与用户信息，并持久化到 localStorage。' },
  { name: 'Element Plus', version: '2', desc: '提供后台表格、表单、弹窗与消息提示等组件。' },
  { name: 'ECharts', version: '5', desc: '渲染后台访问趋势折线图，支持多系列与响应式缩放。' },
  { name: 'WangEditor', version: '5', desc: '富文本正文编辑，支持图片上传与 HTML 内容保存。' },
  { name: 'Axios', version: '1', desc: '统一请求封装，注入 Token 并解析后端响应结构。' }
]

onMounted(async () => {
  const results = await Promise.allSettled([
    getArticles({ page: 1, size: 1 }, { silent: true }),
    getCategories({ silent: true }),
    getTags({ silent: true })
  ])
  if (results[0].status === 'fulfilled') {
    stats.articles = Number(results[0].value?.total || 0)
  }
  if (results[1].status === 'fulfilled') {
    const list = results[1].value
    stats.categories = Array.isArray(list) ? list.length : list?.records?.length || 0
  }
  if (results[2].status === 'fulfilled') {
    const list = results[2].value
    stats.tags = Array.isArray(list) ? list.length : list?.records?.length || 0
  }
})
</script>

<style scoped>
.about-page {
  animation: fade-in 0.3s ease;
}

@keyframes fade-in {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

.about-hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 26px;
  align-items: stretch;
  margin-bottom: 26px;
}

.about-hero__body {
  padding: 36px 38px;
  background:
    radial-gradient(620px 260px at 100% 0%, #e9f0fb 0%, transparent 62%),
    #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
}

.about-hero__eyebrow {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 2.6px;
  color: var(--brand-600);
}

.about-hero h1 {
  margin-top: 9px;
  font-size: 32px;
  font-weight: 700;
  letter-spacing: -0.6px;
}

.about-hero__lead {
  margin-top: 14px;
  max-width: 620px;
  font-size: 14px;
  line-height: 1.95;
  color: var(--text-2);
}

.about-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 22px;
}

.about-hero__card {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 30px 24px 24px;
  text-align: center;
  color: #fff;
  background: linear-gradient(160deg, #24406f 0%, #2f5597 60%, #3d67a8 100%);
  border-radius: var(--radius);
  box-shadow: 0 16px 36px rgba(27, 52, 98, 0.18);
}

.about-hero__mark {
  display: grid;
  width: 54px;
  height: 54px;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 14px;
  font-size: 24px;
  font-weight: 700;
  background: rgba(255, 255, 255, 0.12);
}

.about-hero__card > strong {
  margin-top: 12px;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.about-hero__en {
  margin-top: 2px;
  font-size: 9px;
  letter-spacing: 2.4px;
  color: rgba(255, 255, 255, 0.5);
}

.about-hero__card ul {
  width: 100%;
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
}

.about-hero__card li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 5px 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.62);
}

.about-hero__card li strong {
  font-size: 12px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.92);
}

/* ---------- 内容区 ---------- */
.about-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 282px;
  align-items: start;
  gap: 26px;
}

.about-content {
  padding: 8px 36px 34px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
}

.about-section {
  padding: 26px 0 24px;
  border-bottom: 1px solid #f0f3f8;
}

.about-section--last {
  border-bottom: 0;
  padding-bottom: 6px;
}

.about-section h2 {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  font-size: 18px;
  font-weight: 700;
}

.about-section h2::before {
  content: '';
  width: 4px;
  height: 16px;
  border-radius: 4px;
  background: var(--brand);
}

.about-section p {
  font-size: 14px;
  line-height: 1.95;
  color: var(--text-2);
}

.about-section p + p {
  margin-top: 10px;
}

.feature-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.feature-item {
  display: flex;
  gap: 12px;
  padding: 14px;
  border: 1px solid #edf1f7;
  border-radius: 9px;
  background: #fbfcfe;
  transition: all 0.2s ease;
}

.feature-item:hover {
  border-color: #d8e3f1;
  background: #f7faff;
}

.feature-item__icon {
  display: grid;
  flex: none;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 8px;
  font-size: 16px;
  color: var(--brand);
  background: var(--brand-100);
}

.feature-item strong {
  display: block;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text);
}

.feature-item p {
  margin-top: 3px;
  font-size: 12px;
  line-height: 1.75;
  color: var(--text-3);
}

.stack-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.stack-item {
  padding: 12px 14px;
  border: 1px solid #edf1f7;
  border-radius: 8px;
}

.stack-item__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.stack-item__head strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--text);
}

.stack-item__head span {
  font-size: 10.5px;
  color: var(--brand-600);
  background: var(--brand-50);
  padding: 1px 6px;
  border-radius: 4px;
}

.stack-item p {
  margin-top: 4px;
  font-size: 11.5px;
  line-height: 1.7;
  color: var(--text-3);
}

/* ---------- 侧栏 ---------- */
.about-aside {
  position: sticky;
  top: calc(var(--header-height) + 22px);
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.about-aside .aside-card {
  padding: 20px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
}

.about-aside h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  font-size: 14px;
  font-weight: 700;
}

.about-aside h3::before {
  content: '';
  width: 3px;
  height: 13px;
  border-radius: 3px;
  background: var(--brand);
}

.info-list li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 6px 0;
  font-size: 12px;
}

.info-list li + li {
  border-top: 1px dashed #f1f4f9;
}

.info-list span {
  color: var(--text-3);
}

.info-list strong {
  font-weight: 500;
  color: var(--text-2);
}

.design-desc {
  font-size: 12px;
  line-height: 1.85;
  color: var(--text-3);
}

.design-desc code {
  padding: 1px 5px;
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--brand);
  background: var(--brand-50);
  border-radius: 4px;
}

.palette {
  display: flex;
  gap: 7px;
  margin-top: 12px;
}

.palette span {
  width: 26px;
  height: 26px;
  border: 1px solid rgba(29, 39, 51, 0.08);
  border-radius: 7px;
}

.aside-cta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 15px 18px;
  border-radius: var(--radius);
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  background: var(--brand);
  box-shadow: 0 10px 22px rgba(47, 85, 151, 0.2);
  transition: all 0.2s ease;
}

.aside-cta:hover {
  background: var(--brand-800);
  transform: translateY(-1px);
}

/* ---------- 响应式 ---------- */
@media (max-width: 1024px) {
  .about-hero {
    grid-template-columns: minmax(0, 1fr);
  }

  .about-hero__card {
    flex-direction: row;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-start;
    gap: 12px;
    text-align: left;
    padding: 22px 24px;
  }

  .about-hero__card > strong {
    margin-top: 0;
  }

  .about-hero__card ul {
    display: flex;
    flex-wrap: wrap;
    gap: 8px 22px;
    width: 100%;
    margin-top: 6px;
    padding-top: 12px;
  }

  .about-hero__card li {
    gap: 8px;
  }

  .about-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .about-aside {
    position: static;
    display: grid;
    grid-template-columns: 1fr 1fr;
  }

  .aside-cta {
    grid-column: span 2;
  }
}

@media (max-width: 768px) {
  .about-hero__body {
    padding: 26px 22px;
  }

  .about-hero h1 {
    font-size: 26px;
  }

  .about-content {
    padding: 4px 22px 26px;
  }

  .feature-list,
  .stack-list {
    grid-template-columns: minmax(0, 1fr);
  }

  .about-aside {
    grid-template-columns: minmax(0, 1fr);
  }

  .aside-cta {
    grid-column: auto;
  }
}
</style>
