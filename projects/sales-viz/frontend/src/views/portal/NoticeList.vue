<template>
  <div class="notice-page">
    <div class="card">
      <h3 class="section-title">公告与活动</h3>
      <div class="notice-item" v-for="n in list" :key="n.id">
        <div class="notice-left">
          <el-tag size="small" :type="typeTag(n.type)" effect="plain">{{ typeText(n.type) }}</el-tag>
          <div class="title">{{ n.title }}</div>
        </div>
        <div class="time">{{ n.publishTime }}</div>
        <el-icon class="arrow"><ArrowRight /></el-icon>
        <div class="content">{{ n.content }}</div>
      </div>
      <el-empty v-if="list.length === 0" description="暂无公告" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getNotices } from '../../api'

const list = ref([])

function typeText(t) {
  return { 1: '系统公告', 2: '促销活动', 3: '帮助中心' }[t] || '公告'
}

function typeTag(t) {
  return { 1: 'primary', 2: 'warning', 3: 'success' }[t] || 'info'
}

onMounted(async () => {
  const res = await getNotices()
  list.value = res.data || []
})
</script>

<style scoped>
.card {
  background: #fff;
  border-radius: 14px;
  padding: 22px 26px;
}

.notice-item {
  display: grid;
  grid-template-columns: 1fr auto 24px;
  align-items: center;
  gap: 16px;
  padding: 16px 0;
  border-bottom: 1px dashed #eef2f6;
  cursor: pointer;
}

.notice-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.title {
  font-size: 15px;
  color: #1f2937;
}

.time {
  font-size: 13px;
  color: #94a3b8;
}

.arrow {
  color: #cbd5e1;
}

.content {
  grid-column: 1 / -1;
  font-size: 13px;
  color: #64748b;
  line-height: 1.9;
  margin-top: 8px;
}
</style>
