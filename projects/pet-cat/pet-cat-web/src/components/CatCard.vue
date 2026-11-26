<template>
  <router-link :to="`/cats/${cat.id}`" class="cat-card card hover-lift">
    <div class="cover">
      <img :src="cat.cover" :alt="cat.name" loading="lazy" />
      <span class="state" :class="stateClass">{{ stateText }}</span>
      <span v-if="cat.gender" class="gender">{{ cat.gender === 1 ? '♂' : '♀' }}</span>
    </div>
    <div class="body">
      <div class="row between">
        <h3 class="name">{{ cat.name }}</h3>
        <span class="views">{{ cat.viewCount || 0 }} 浏览</span>
      </div>
      <p class="meta">
        <span>{{ cat.breedName || '中华田园猫' }}</span>
        <i></i>
        <span>{{ ageText }}</span>
        <i></i>
        <span>{{ cat.city || '天津市' }}</span>
      </p>
      <p class="desc clamp-2">{{ cat.catCharacter || '性格温柔，正在等待一个稳定的家。' }}</p>
      <div class="foot row between">
        <span class="tags">
          <em v-if="cat.vaccinated === 1">已免疫</em>
          <em v-if="cat.sterilized === 1">已绝育</em>
          <em v-if="cat.vaccinated !== 1 && cat.sterilized !== 1">待评估</em>
        </span>
        <span class="go">了解它 →</span>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  cat: { type: Object, required: true }
})

const ageText = computed(() => {
  const m = props.cat.ageMonth || 0
  if (m < 12) return m + ' 个月'
  const y = Math.floor(m / 12)
  const rest = m % 12
  return rest ? `${y} 岁 ${rest} 个月` : `${y} 岁`
})

const stateText = computed(() => {
  const s = props.cat.status
  if (s === 1) return '审核中'
  if (s === 2) return '已领养'
  return '待领养'
})

const stateClass = computed(() => {
  const s = props.cat.status
  if (s === 1) return 'is-audit'
  if (s === 2) return 'is-done'
  return 'is-free'
})
</script>

<style scoped>
.cat-card {
  display: block;
  overflow: hidden;
  background: #fff;
}

.cover {
  position: relative;
  aspect-ratio: 1 / 1;
  overflow: hidden;
  background: var(--cream-2);
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.7s cubic-bezier(0.2, 0.8, 0.3, 1);
}

.cat-card:hover .cover img {
  transform: scale(1.06);
}

.state {
  position: absolute;
  top: 14px;
  left: 14px;
  height: 26px;
  padding: 0 12px;
  border-radius: 999px;
  font-size: 12px;
  line-height: 26px;
  color: #fff;
  backdrop-filter: blur(6px);
}

.state.is-free {
  background: rgba(232, 112, 58, 0.92);
}

.state.is-audit {
  background: rgba(217, 164, 65, 0.94);
}

.state.is-done {
  background: rgba(42, 38, 34, 0.62);
}

.gender {
  position: absolute;
  right: 14px;
  bottom: 14px;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: var(--ink);
  font-size: 14px;
  text-align: center;
  line-height: 28px;
}

.body {
  padding: 18px 20px 20px;
}

.name {
  font-family: var(--serif);
  font-size: 21px;
  color: var(--ink);
  letter-spacing: 1px;
}

.views {
  font-size: 12px;
  color: var(--ink-4);
}

.meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: var(--ink-3);
  margin-top: 6px;
}

.meta i {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: var(--ink-4);
}

.desc {
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.75;
  margin-top: 12px;
  min-height: 44px;
}

.foot {
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}

.tags {
  display: flex;
  gap: 6px;
}

.tags em {
  font-style: normal;
  font-size: 11.5px;
  color: #4c7a58;
  background: var(--sage-l);
  border-radius: 6px;
  padding: 2px 8px;
}

.go {
  font-size: 13px;
  color: var(--orange);
  opacity: 0;
  transform: translateX(-6px);
  transition: all 0.3s;
}

.cat-card:hover .go {
  opacity: 1;
  transform: none;
}
</style>
