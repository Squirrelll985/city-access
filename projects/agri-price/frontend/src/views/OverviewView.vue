<script setup>
import { onMounted, ref, watch } from "vue";

import { fetchIndex, fetchKpi, fetchTrend } from "../api";
import FilterBar from "../components/FilterBar.vue";
import IndexChart from "../components/IndexChart.vue";
import KpiCards from "../components/KpiCards.vue";
import TrendChart from "../components/TrendChart.vue";
import { productsOf, provinceOf } from "../constants";
import { filters } from "../stores/filters";

const kpi = ref(null);
const trend = ref([]);
const indexPoints = ref([]);
const loading = ref(false);
const error = ref("");

async function load() {
  loading.value = true;
  error.value = "";
  try {
    const [kpiData, trendData, indexData] = await Promise.all([
      fetchKpi({ category: filters.category || undefined, market: filters.market || undefined }),
      fetchTrend({
        products: productsOf(filters.category).join(","),
        market: filters.market || undefined,
        days: filters.days,
      }),
      fetchIndex({
        category: filters.category || "蔬菜",
        province: provinceOf(filters.market, filters.category),
        months: filters.days >= 90 ? 12 : 6,
      }),
    ]);
    kpi.value = kpiData;
    trend.value = trendData;
    indexPoints.value = indexData;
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
    <KpiCards :kpi="kpi" :loading="loading" />

    <div class="view-grid">
      <section class="card">
        <header class="card-head">
          <h2>多品种价格走势</h2>
          <span>近 {{ filters.days }} 天 · 元/公斤</span>
        </header>
        <TrendChart :series="trend" />
      </section>

      <section class="card">
        <header class="card-head">
          <h2>价格指数走势</h2>
          <span>基期 = 100</span>
        </header>
        <IndexChart :points="indexPoints" />
      </section>
    </div>
  </div>
</template>
