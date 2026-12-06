<template>
  <div class="home">
    <div class="welcome">
      <h2>您好，欢迎回到捐赠服务平台</h2>
      <p>查看最新活动公告与校内捐赠点安排。</p>
    </div>
    <el-row :gutter="20">
      <el-col :xs="24" :md="15">
        <el-card class="card-elevated" shadow="never">
          <template #header>
            <span class="h-icon">📢</span>
            校园公益 · 活动与公示
          </template>
          <el-skeleton v-if="loading" :rows="4" animated />
          <div v-else>
            <el-empty v-if="!notices.length" description="暂无公告" />
            <el-timeline v-else>
              <el-timeline-item
                v-for="n in notices"
                :key="n.id"
                :timestamp="formatTime(n.publishTime)"
                placement="top"
                type="primary"
                hollow
              >
                <div class="t">{{ n.title }}</div>
                <div class="c">{{ n.content }}</div>
              </el-timeline-item>
            </el-timeline>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="9">
        <el-card class="card-elevated card-side" shadow="never">
          <template #header>
            <span class="h-icon">📍</span>
            捐赠点一览
          </template>
          <el-skeleton v-if="loading" :rows="3" animated />
          <el-table v-else :data="points" size="small" stripe class="tbl">
            <el-table-column prop="name" label="名称" min-width="100" />
            <el-table-column prop="address" label="地址" show-overflow-tooltip min-width="120" />
            <el-table-column prop="openTime" label="开放时间" show-overflow-tooltip min-width="110" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import http from '../../api/http';

const notices = ref([]);
const points = ref([]);
const loading = ref(true);

function formatTime(t) {
  return t ? String(t).replace('T', ' ') : '';
}

onMounted(async () => {
  try {
    const [n, p] = await Promise.all([http.get('/api/public/notices'), http.get('/api/public/points')]);
    notices.value = n.data || [];
    points.value = p.data || [];
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.home {
  animation: rise 0.35s ease;
}
@keyframes rise {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}
.welcome {
  margin-bottom: 22px;
}
.welcome h2 {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: 0.02em;
}
.welcome p {
  margin: 0;
  font-size: 14px;
  color: #64748b;
}
.card-elevated {
  height: 100%;
  min-height: 320px;
  transition: transform 0.4s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.4s ease !important;
}
.card-elevated:hover {
  transform: translateY(-4px);
  box-shadow: 0 24px 56px -14px rgba(15, 23, 42, 0.14), 0 0 0 1px rgba(37, 99, 235, 0.1) !important;
}
.card-side {
  min-height: 320px;
}
.h-icon {
  margin-right: 8px;
  opacity: 0.9;
}
.t {
  font-weight: 600;
  color: #1e293b;
  font-size: 15px;
}
.c {
  color: #64748b;
  white-space: pre-wrap;
  margin-top: 8px;
  line-height: 1.65;
  font-size: 14px;
}
.tbl {
  border-radius: 10px;
}
</style>
