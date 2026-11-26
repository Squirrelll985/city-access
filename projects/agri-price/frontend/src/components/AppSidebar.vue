<script setup>
import { computed } from "vue";

const props = defineProps({
  active: { type: String, required: true },
  role: { type: String, default: "viewer" },
});

const emit = defineEmits(["change"]);

const allItems = [
  {
    key: "overview",
    label: "数据概览",
    en: "Overview",
    icon: "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z",
  },
  {
    key: "trend",
    label: "价格趋势",
    en: "Trend",
    icon: "M3 18l5-6 4 3 5-8 4 5",
  },
  {
    key: "ranking",
    label: "市场排行",
    en: "Ranking",
    icon: "M5 20V11M12 20V4M19 20v-6",
  },
  {
    key: "index",
    label: "价格指数",
    en: "Index",
    icon: "M3 19l5-7 4 3 5-9 4 6v7z",
  },
  {
    key: "users",
    label: "用户管理",
    en: "Users",
    adminOnly: true,
    icon: "M12 11a3.5 3.5 0 100-7 3.5 3.5 0 000 7zM4.5 20a7.5 7.5 0 0115 0",
  },
];

const items = computed(() =>
  allItems.filter((item) => !item.adminOnly || props.role === "admin")
);
</script>

<template>
  <aside class="sidebar">
    <div class="brand">
      <span class="brand-mark">农</span>
      <div class="brand-text">
        <strong>农产品价格分析</strong>
        <small>AGRI DATA PLATFORM</small>
      </div>
    </div>

    <nav>
      <button
        v-for="item in items"
        :key="item.key"
        type="button"
        :class="{ active: active === item.key }"
        @click="emit('change', item.key)"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path :d="item.icon" />
        </svg>
        <span class="nav-label">{{ item.label }}</span>
        <span class="nav-en">{{ item.en }}</span>
      </button>
    </nav>

    <div class="sidebar-foot">
      <p>数据范围</p>
      <strong>2021 — 2025</strong>
      <small>30 品种 · 20 市场 · 110 万行</small>
    </div>
  </aside>
</template>
