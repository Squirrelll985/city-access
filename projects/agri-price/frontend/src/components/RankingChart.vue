<script setup>
import { computed } from "vue";

import { axisStyle, tooltipStyle, useEcharts } from "../composables/useEcharts";

const props = defineProps({
  items: { type: Array, default: () => [] },
});

const ordered = computed(() =>
  [...props.items].sort((left, right) => (left.change_pct ?? 0) - (right.change_pct ?? 0))
);

function buildOption() {
  const rows = ordered.value;
  return {
    grid: { left: 84, right: 56, top: 16, bottom: 24 },
    tooltip: {
      trigger: "axis",
      axisPointer: { type: "shadow" },
      ...tooltipStyle,
      formatter: (params) => {
        const item = rows[params[0].dataIndex];
        const sign = item.change_pct > 0 ? "+" : "";
        return `${item.category} · ${item.product}<br/>涨跌幅：${sign}${item.change_pct}%`;
      },
    },
    xAxis: {
      type: "value",
      name: "%",
      nameTextStyle: { color: "#76786d", fontSize: 11 },
      ...axisStyle,
    },
    yAxis: {
      type: "category",
      data: rows.map((item) => item.product),
      ...axisStyle,
    },
    series: [
      {
        type: "bar",
        barWidth: 12,
        data: rows.map((item) => ({
          value: item.change_pct,
          itemStyle: { color: item.change_pct >= 0 ? "#c0563a" : "#2f7d5a", borderRadius: 3 },
        })),
        label: {
          show: true,
          position: "right",
          color: "#76786d",
          fontSize: 11,
          formatter: ({ value }) => `${value > 0 ? "+" : ""}${value}%`,
        },
      },
    ],
  };
}

const { el } = useEcharts(buildOption, [() => props.items]);
</script>

<template>
  <div class="chart-wrap">
    <div v-if="items.length" ref="el" class="chart"></div>
    <div v-else class="empty">暂无数据</div>
  </div>
</template>
