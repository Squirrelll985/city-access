<script setup>
import { onMounted, ref, watch } from "vue";

import { fetchIndex } from "../api";
import FilterBar from "../components/FilterBar.vue";
import IndexChart from "../components/IndexChart.vue";
import { provinceOf } from "../constants";
import { filters } from "../stores/filters";

const points = ref([]);
const loading = ref(false);
const error = ref("");

const province = () => provinceOf(filters.market, filters.category);

async function load() {
  loading.value = true;
  error.value = "";
  try {
    points.value = await fetchIndex({
      category: filters.category || "蔬菜",
      province: province(),
      months: filters.days >= 90 ? 12 : 6,
    });
  } catch (err) {
    error.value = err?.message || "数据加载失败";
  } finally {
    loading.value = false;
  }
}

function fmt(value, suffix = "") {
  if (value === null || value === undefined) return "--";
  const sign = value > 0 ? "+" : "";
  return `${sign}${value}${suffix}`;
}

onMounted(load);
watch(filters, load, { deep: true });
</script>

<template>
  <div class="view">
    <FilterBar :loading="loading" :error="error" />

    <section class="card">
      <header class="card-head">
        <h2>价格指数走势</h2>
        <span>{{ filters.category || "蔬菜" }} · {{ province() }} · 基期 = 100</span>
      </header>
      <IndexChart :points="points" />
    </section>

    <section class="card">
      <header class="card-head">
        <h2>指数明细</h2>
        <span>成交量加权均价与同环比</span>
      </header>
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>月份</th>
              <th>品类</th>
              <th>省份</th>
              <th>月均价</th>
              <th>价格指数</th>
              <th>环比</th>
              <th>同比</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in points" :key="item.month">
              <td>{{ item.month }}</td>
              <td>{{ item.category }}</td>
              <td>{{ item.province }}</td>
              <td class="num">{{ item.price_avg ?? "--" }}</td>
              <td class="num">{{ item.price_index ?? "--" }}</td>
              <td class="num" :class="item.mom > 0 ? 'up' : item.mom < 0 ? 'down' : ''">
                {{ fmt(item.mom, "%") }}
              </td>
              <td class="num" :class="item.yoy > 0 ? 'up' : item.yoy < 0 ? 'down' : ''">
                {{ fmt(item.yoy, "%") }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
