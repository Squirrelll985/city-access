<script setup>
import { filters } from "../stores/filters";
import { CATEGORIES, MARKETS } from "../constants";

defineProps({
  loading: { type: Boolean, default: false },
  error: { type: String, default: "" },
});
</script>

<template>
  <div class="filter-bar">
    <label>
      品类
      <select v-model="filters.category">
        <option value="">全部品类</option>
        <option v-for="item in CATEGORIES" :key="item" :value="item">{{ item }}</option>
      </select>
    </label>
    <label>
      市场
      <select v-model="filters.market">
        <option value="">全部市场</option>
        <option v-for="item in MARKETS" :key="item.name" :value="item.name">
          {{ item.name }}
        </option>
      </select>
    </label>
    <label>
      时间范围
      <select v-model.number="filters.days">
        <option :value="7">近 7 天</option>
        <option :value="30">近 30 天</option>
        <option :value="90">近 90 天</option>
      </select>
    </label>
    <span v-if="loading" class="filter-status">加载中…</span>
    <span v-else-if="error" class="filter-status error">{{ error }}</span>
  </div>
</template>
