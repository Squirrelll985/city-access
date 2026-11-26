<template>
  <section class="page-card">
    <header v-if="title || $slots.header || $slots.extra" class="card-head">
      <div class="head-left">
        <span class="bar"></span>
        <h3 class="head-title">{{ title }}</h3>
        <slot name="header" />
      </div>
      <div class="head-right">
        <slot name="extra" />
      </div>
    </header>
    <div class="card-body" :class="{ 'no-padding': !padding }">
      <slot />
    </div>
  </section>
</template>

<script setup>
defineProps({
  title: { type: String, default: '' },
  padding: { type: Boolean, default: true }
})
</script>

<style scoped>
.page-card {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 15px 20px;
  border-bottom: 1px solid var(--border-light);
}

.head-left {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}

.bar {
  display: inline-block;
  width: 3px;
  height: 15px;
  border-radius: 2px;
  background: linear-gradient(180deg, #2f6bff, #6b96ff);
}

.head-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
  white-space: nowrap;
}

.head-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.card-body {
  padding: 20px;
}

.card-body.no-padding {
  padding: 0;
}

@media (max-width: 768px) {
  .card-body {
    padding: 14px;
  }
}
</style>
