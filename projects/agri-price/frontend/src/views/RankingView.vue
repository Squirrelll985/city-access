<script setup>
import { onMounted, ref, watch } from "vue";

import { fetchRanking } from "../api";
import FilterBar from "../components/FilterBar.vue";
import RankingChart from "../components/RankingChart.vue";
import { filters } from "../stores/filters";

const items = ref([]);
const loading = ref(false);
const error = ref("");

async function load() {
  loading.value = true;
  error.value = "";
  try {
    items.value = await fetchRanking({
      category: filters.category || undefined,
      limit: 10,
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
        <h2>涨跌幅排行</h2>
        <span>品类内按日涨跌幅绝对值取前 10</span>
      </header>
      <RankingChart :items="items" />
    </section>

    <section class="card">
      <header class="card-head">
        <h2>排行明细</h2>
        <span>红涨绿跌</span>
      </header>
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>排名</th>
              <th>品类</th>
              <th>品种</th>
              <th>涨跌幅</th>
              <th>方向</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in items" :key="`${item.category}-${item.product}`">
              <td class="num">{{ item.rank_no }}</td>
              <td>{{ item.category }}</td>
              <td>{{ item.product }}</td>
              <td class="num" :class="item.change_pct >= 0 ? 'up' : 'down'">
                {{ item.change_pct > 0 ? "+" : "" }}{{ item.change_pct }}%
              </td>
              <td>{{ item.direction === "up" ? "上涨" : "下跌" }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
