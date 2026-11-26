<template>
  <div class="empty-state" :style="{ padding: compact ? '18px 0' : '46px 0' }">
    <el-empty :image-size="compact ? 70 : 110" :description="description">
      <slot />
    </el-empty>
  </div>
</template>

<script setup>
defineProps({
  description: { type: String, default: '暂无数据' },
  compact: { type: Boolean, default: false }
})
</script>

<style scoped>
.empty-state {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty-state :deep(.el-empty__description p) {
  color: var(--text-muted);
  font-size: 13px;
}
</style>
