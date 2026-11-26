<template>
  <article class="doc-card" :class="{ 'list-mode': mode === 'list' }" @click="$emit('open', doc)">
    <div class="cover">
      <img :src="doc.coverUrl || '/covers/default.svg'" :alt="doc.title" loading="lazy" @error="onError" />
      <span class="cat">{{ doc.categoryName }}</span>
    </div>
    <div class="copy">
      <h3>{{ doc.title }}</h3>
      <p>{{ doc.summary || '暂无摘要' }}</p>
      <div class="meta">
        <span>{{ formatDate(doc.updatedAt) }}</span>
        <van-icon name="arrow" />
      </div>
    </div>
  </article>
</template>

<script setup>
defineProps({
  doc: { type: Object, required: true },
  mode: { type: String, default: 'card' }
})
defineEmits(['open'])

function formatDate(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(5, 10).replace('-', '/')
}

function onError(event) {
  event.target.src = '/covers/default.svg'
}
</script>

<style scoped>
.doc-card {
  overflow: hidden;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e4ece8;
  border-radius: 14px;
  box-shadow: 0 7px 18px rgba(27, 56, 45, 0.045);
}

.cover {
  position: relative;
  height: 116px;
  overflow: hidden;
  background: #e8f0ec;
}

.cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover::after {
  position: absolute;
  inset: 0;
  content: "";
  background: linear-gradient(180deg, rgba(11, 37, 31, 0) 45%, rgba(11, 37, 31, 0.5));
}

.cat {
  position: absolute;
  right: 8px;
  bottom: 8px;
  z-index: 1;
  padding: 3px 7px;
  color: #ecfff7;
  font-size: 9px;
  background: rgba(10, 42, 34, 0.46);
  border: 1px solid rgba(220, 255, 241, 0.22);
  border-radius: 4px;
  backdrop-filter: blur(4px);
}

.copy {
  padding: 11px 12px 10px;
}

h3 {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  font-size: 13px;
  font-weight: 600;
  line-height: 1.5;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

p {
  display: -webkit-box;
  overflow: hidden;
  height: 28px;
  margin: 6px 0 8px;
  color: #8a9992;
  font-size: 10px;
  line-height: 1.4;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #a0ada6;
  font-size: 9px;
}

.meta .van-icon {
  color: #6d8d80;
  font-size: 12px;
}

.list-mode {
  display: flex;
  gap: 12px;
  padding: 10px;
}

.list-mode .cover {
  flex: 0 0 106px;
  width: 106px;
  height: 78px;
  border-radius: 9px;
}

.list-mode .cover::after {
  display: none;
}

.list-mode .cat {
  right: 5px;
  bottom: 5px;
  font-size: 8px;
}

.list-mode .copy {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  padding: 1px 0 0;
}

.list-mode h3 {
  font-size: 14px;
}

.list-mode p {
  flex: 1;
  height: auto;
  margin: 4px 0;
  -webkit-line-clamp: 2;
}

.list-mode .meta {
  margin-top: auto;
}
</style>
