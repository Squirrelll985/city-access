<template>
  <div class="stat-card" :style="{ '--accent': color, '--accent-soft': softColor }">
    <div class="stat-icon">
      <el-icon><component :is="iconComp" /></el-icon>
    </div>
    <div class="stat-main">
      <div class="stat-label">{{ label }}</div>
      <div class="stat-value">
        <span class="num">{{ displayValue }}</span>
        <small v-if="suffix">{{ suffix }}</small>
      </div>
      <div v-if="tip" class="stat-tip">{{ tip }}</div>
    </div>
    <div class="stat-deco"></div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import * as Icons from '@element-plus/icons-vue'

const props = defineProps({
  label: { type: String, default: '' },
  value: { type: [Number, String], default: 0 },
  suffix: { type: String, default: '' },
  icon: { type: [String, Object], default: 'DataLine' },
  color: { type: String, default: '#2f6bff' },
  tip: { type: String, default: '' }
})

const iconComp = computed(() => {
  if (typeof props.icon === 'string') return Icons[props.icon] || Icons.DataLine
  return props.icon
})

const displayValue = computed(() => {
  const v = props.value
  if (v === null || v === undefined || v === '') return '0'
  return typeof v === 'number' ? v.toLocaleString('zh-CN') : v
})

const softColor = computed(() => {
  const hex = props.color.replace('#', '')
  if (hex.length !== 6) return 'rgba(47,107,255,0.1)'
  const r = parseInt(hex.slice(0, 2), 16)
  const g = parseInt(hex.slice(2, 4), 16)
  const b = parseInt(hex.slice(4, 6), 16)
  return `rgba(${r}, ${g}, ${b}, 0.12)`
})
</script>

<style scoped>
.stat-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 18px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 26px rgba(31, 45, 61, 0.1);
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: var(--accent-soft);
  color: var(--accent);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 23px;
  flex-shrink: 0;
}

.stat-main {
  min-width: 0;
  flex: 1;
}

.stat-label {
  font-size: 13px;
  color: var(--text-sub);
  margin-bottom: 6px;
  white-space: nowrap;
}

.stat-value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  line-height: 1;
}

.num {
  font-size: 26px;
  font-weight: 700;
  color: #17253d;
  letter-spacing: 0.5px;
  font-variant-numeric: tabular-nums;
}

.stat-value small {
  font-size: 12px;
  color: var(--text-muted);
}

.stat-tip {
  margin-top: 6px;
  font-size: 11px;
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stat-deco {
  position: absolute;
  right: -26px;
  bottom: -30px;
  width: 92px;
  height: 92px;
  border-radius: 50%;
  background: var(--accent-soft);
  opacity: 0.6;
}

@media (max-width: 768px) {
  .stat-card {
    padding: 14px;
    gap: 11px;
  }
  .stat-icon {
    width: 42px;
    height: 42px;
    font-size: 20px;
  }
  .num {
    font-size: 22px;
  }
}
</style>
