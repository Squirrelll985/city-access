<script setup>
import { computed, onMounted, ref, watch } from "vue";

import { fetchTrend } from "../api";
import FilterBar from "../components/FilterBar.vue";
import TrendChart from "../components/TrendChart.vue";
import { productsOf } from "../constants";
import { filters } from "../stores/filters";

const series = ref([]);
const loading = ref(false);
const error = ref("");

const rows = computed(() => {
  if (!series.value.length) return [];
  return series.value[0].points.map((point, index) => {
    const row = { dt: point.dt };
    for (const item of series.value) {
      row[item.product] = item.points[index]?.price_avg ?? null;
    }
    return row;
  });
});

const products = computed(() => series.value.map((item) => item.product));

async function load() {
  loading.value = true;
  error.value = "";
  try {
    series.value = await fetchTrend({
      products: productsOf(filters.category).join(","),
      market: filters.market || undefined,
      days: filters.days,
    });
  } catch (err) {
    error.value = err?.message || "数据加载失败";
  } finally {
    loading.value = false;
  }
}

onMounted(load);
watch(filters, load, { deep: true });
</script>

<template>
  <div class="view">
    <FilterBar :loading="loading" :error="error" />

    <section class="card">
      <header class="card-head">
        <h2>多品种价格走势</h2>
        <span>近 {{ filters.days }} 天 · 元/公斤</span>
      </header>
      <TrendChart :series="series" />
    </section>

    <section class="card">
      <header class="card-head">
        <h2>价格明细</h2>
        <span>按日查看各品种均价</span>
      </header>
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>日期</th>
              <th v-for="name in products" :key="name">{{ name }}（元/公斤）</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.dt">
              <td>{{ row.dt }}</td>
              <td v-for="name in products" :key="name" class="num">
                {{ row[name] ?? "--" }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
