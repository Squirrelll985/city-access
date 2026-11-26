<template>
  <div class="stat-card" :style="{ '--accent': palette.gradient, '--tint': palette.tint }">
    <div class="stat-icon">
      <el-icon><component :is="icon" /></el-icon>
    </div>
    <div class="stat-body">
      <div class="stat-value">
        {{ value }}<small v-if="suffix">{{ suffix }}</small>
      </div>
      <div class="stat-label">{{ label }}</div>
      <div v-if="foot" class="stat-foot">{{ foot }}</div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], default: 0 },
  suffix: { type: String, default: '' },
  foot: { type: String, default: '' },
  icon: { type: String, default: 'DataBoard' },
  tone: { type: String, default: 'blue' }
})

const palettes = {
  blue: { gradient: 'linear-gradient(145deg, #2f6fed, #6ba2ff)', tint: '#e7efff' },
  green: { gradient: 'linear-gradient(145deg, #0f9d58, #4fd18b)', tint: '#e5f7ee' },
  amber: { gradient: 'linear-gradient(145deg, #f59e0b, #fbbf24)', tint: '#fff4df' },
  violet: { gradient: 'linear-gradient(145deg, #7c5cff, #a98bff)', tint: '#efeaff' },
  rose: { gradient: 'linear-gradient(145deg, #ec4899, #f973b7)', tint: '#fde9f4' }
}

const palette = computed(() => palettes[props.tone] || palettes.blue)
</script>
