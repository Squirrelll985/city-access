<template>
  <footer class="site-foot">
    <div class="wrap">
      <div class="top">
        <div class="col brand-col">
          <div class="brand">
            <span class="mark">🐾</span>
            <strong>喵趣</strong>
          </div>
          <p class="desc">
            喵趣是一个以领养代替购买为出发点的猫咪综合服务平台，把领养、用品、洗护和养猫经验放在同一个地方，
            让每一次相遇都更稳妥一点。
          </p>
          <div class="stat-row">
            <div><b>{{ stat.catCount ?? '—' }}</b><span>待领养</span></div>
            <div><b>{{ stat.adoptedCount ?? '—' }}</b><span>已回家</span></div>
            <div><b>{{ stat.userCount ?? '—' }}</b><span>注册用户</span></div>
          </div>
        </div>

        <div class="col">
          <h4>逛一逛</h4>
          <router-link to="/cats">待领养猫咪</router-link>
          <router-link to="/shop">宠物商城</router-link>
          <router-link to="/services">洗护与寄养</router-link>
          <router-link to="/community">猫咪社区</router-link>
        </div>

        <div class="col">
          <h4>帮助</h4>
          <router-link to="/notices">平台公告</router-link>
          <a href="javascript:;">领养须知</a>
          <a href="javascript:;">售后与退换</a>
          <a href="javascript:;">意见反馈</a>
        </div>

        <div class="col">
          <h4>联系我们</h4>
          <p>天津市西青区张家窝镇</p>
          <p>天津电子信息职业技术学院</p>
          <p class="mono">022-5863 2100</p>
          <p class="mono">09:00 - 21:00</p>
        </div>
      </div>

      <div class="bottom">
        <span>© 2026 喵趣宠物猫综合服务平台 · 天津电子信息职业技术学院人工智能学院</span>
        <span>本站为毕业设计作品，页面图片来源网络，仅用于学习交流</span>
      </div>
    </div>
  </footer>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getHome } from '../api'

const stat = ref({})

onMounted(async () => {
  try {
    const res = await getHome()
    stat.value = res.data.statistics || {}
  } catch (e) {
    /* 统计信息加载失败不影响页面 */
  }
})
</script>

<style scoped>
.site-foot {
  background: var(--ink);
  color: rgba(255, 255, 255, 0.62);
  padding: 64px 0 26px;
  margin-top: 40px;
}

.top {
  display: grid;
  grid-template-columns: 1.6fr 0.8fr 0.8fr 1fr;
  gap: 48px;
  padding-bottom: 44px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
}

.brand .mark {
  font-size: 22px;
}

.brand strong {
  font-family: var(--serif);
  font-size: 24px;
  letter-spacing: 4px;
  color: #fff;
}

.desc {
  font-size: 13.5px;
  line-height: 1.9;
  max-width: 380px;
}

.stat-row {
  display: flex;
  gap: 34px;
  margin-top: 26px;
}

.stat-row div {
  display: flex;
  flex-direction: column;
}

.stat-row b {
  font-family: "Times New Roman", serif;
  font-size: 26px;
  color: #fff;
  font-weight: 700;
  line-height: 1.2;
}

.stat-row span {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.45);
}

.col h4 {
  color: #fff;
  font-size: 15px;
  margin-bottom: 18px;
  letter-spacing: 1px;
  font-weight: 700;
}

.col a,
.col p {
  display: block;
  font-size: 13.5px;
  line-height: 2.1;
  color: rgba(255, 255, 255, 0.58);
  transition: color 0.2s;
}

.col a:hover {
  color: var(--orange);
}

.bottom {
  display: flex;
  justify-content: space-between;
  padding-top: 22px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.38);
}
</style>
