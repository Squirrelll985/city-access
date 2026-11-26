<script setup>
import { computed } from "vue";

import { axisStyle, tooltipStyle, useEcharts } from "../composables/useEcharts";

const props = defineProps({
  series: { type: Array, default: () => [] },
});

const colors = ["#1f5c3f", "#c0563a", "#c99a2e", "#4a7fa5", "#8a6db0"];

const dates = computed(() => (props.series[0]?.points || []).map((item) => item.dt));

function buildOption() {
  return {
    color: colors,
    grid: { left: 52, right: 20, top: 36, bottom: 34 },
    tooltip: { trigger: "axis", ...tooltipStyle },
    legend: { top: 0, textStyle: { color: "#76786d", fontSize: 12 } },
    xAxis: {
      type: "category",
      data: dates.value,
      boundaryGap: false,
      ...axisStyle,
    },
    yAxis: {
      type: "value",
      name: "元/公斤",
      nameTextStyle: { color: "#76786d", fontSize: 11 },
      scale: true,
      ...axisStyle,
    },
    series: props.series.map((item, index) => ({
      name: item.product,
      type: "line",
      smooth: true,
      showSymbol: false,
      lineStyle: { width: 2 },
      itemStyle: { color: colors[index % colors.length] },
      data: item.points.map((point) => point.price_avg),
    })),
  };
}

const { el } = useEcharts(buildOption, [() => props.series]);
</script>

<template>
  <div class="chart-wrap">
    <div v-if="series.length" ref="el" class="chart"></div>
    <div v-else class="empty">暂无数据</div>
  </div>
</template>
