<template>
  <div class="notfound">
    <header class="notfound__header">
      <router-link to="/" class="brand">
        <span class="brand-mark">博</span>
        <span class="brand-text">
          <strong>个人博客</strong>
          <small>Personal Blog</small>
        </span>
      </router-link>
      <router-link to="/" class="notfound__back">
        <el-icon><ArrowLeft /></el-icon>返回首页
      </router-link>
    </header>

    <main class="notfound__main">
      <div class="notfound__code">404</div>
      <h1>这个页面走丢了</h1>
      <p>
        你访问的页面不存在，或者已经被移动。可以返回首页继续浏览，
        也可以去归档页按时间翻一翻旧文章。
      </p>
      <div class="notfound__actions">
        <router-link to="/" class="btn-primary">返回首页</router-link>
        <router-link to="/archive" class="btn-ghost">浏览归档</router-link>
      </div>
    </main>

    <footer class="notfound__footer">© {{ year }} 个人博客 · Vue 3 + Vite</footer>
  </div>
</template>

<script setup>
const year = new Date().getFullYear()
</script>

<style scoped>
.notfound {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background:
    radial-gradient(900px 480px at 50% -10%, #e8effa 0%, transparent 62%),
    var(--bg);
}

.notfound__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 76px;
  padding: 0 32px;
}

.notfound__back {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  color: var(--text-3);
}

.notfound__back:hover {
  color: var(--brand);
}

.notfound__main {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 30px 24px 80px;
  text-align: center;
}

.notfound__code {
  font-size: clamp(90px, 18vw, 160px);
  font-weight: 800;
  line-height: 1;
  letter-spacing: -6px;
  color: transparent;
  background: linear-gradient(160deg, #2f5597 10%, #9db6d8 85%);
  -webkit-background-clip: text;
  background-clip: text;
  opacity: 0.9;
}

.notfound__main h1 {
  margin-top: 8px;
  font-size: 25px;
  font-weight: 700;
  color: #16233b;
}

.notfound__main p {
  margin-top: 12px;
  max-width: 440px;
  font-size: 13.5px;
  line-height: 1.9;
  color: var(--text-3);
}

.notfound__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  margin-top: 26px;
}

.notfound__footer {
  padding: 18px;
  font-size: 12px;
  text-align: center;
  color: var(--text-3);
}

@media (max-width: 600px) {
  .notfound__header {
    height: 64px;
    padding: 0 16px;
  }

  .brand-text small {
    display: none;
  }

  .notfound__main {
    padding-bottom: 50px;
  }

  .notfound__main h1 {
    font-size: 21px;
  }
}
</style>
