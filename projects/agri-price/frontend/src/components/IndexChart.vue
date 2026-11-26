<script setup>
import { axisStyle, tooltipStyle, useEcharts } from "../composables/useEcharts";

const props = defineProps({
  points: { type: Array, default: () => [] },
});

const MONTH_LABELS = (month) => `${Number(month.slice(5, 7))}月`;

function buildOption() {
  const rows = props.points;
  return {
    grid: { left: 52, right: 24, top: 30, bottom: 30 },
    tooltip: {
      trigger: "axis",
      ...tooltipStyle,
      formatter: (params) => {
        const item = rows[params[0].dataIndex];
        const mom = item.mom === null ? "--" : `${item.mom > 0 ? "+" : ""}${item.mom}%`;
        const yoy = item.yoy === null ? "--" : `${item.yoy > 0 ? "+" : ""}${item.yoy}%`;
        return `${item.month} ${item.category} · ${item.province}<br/>指数：${item.price_index}<br/>环比：${mom}　同比：${yoy}`;
      },
    },
    xAxis: {
      type: "category",
      boundaryGap: false,
      data: rows.map((item) => item.month),
      ...axisStyle,
    },
    yAxis: {
      type: "value",
      name: "指数",
      nameTextStyle: { color: "#76786d", fontSize: 11 },
      scale: true,
      ...axisStyle,
    },
    series: [
      {
        name: "价格指数",
        type: "line",
        smooth: true,
        showSymbol: false,
        lineStyle: { width: 2, color: "#1f5c3f" },
        areaStyle: {
          color: {
            type: "linear",
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: "rgba(31,92,63,0.28)" },
              { offset: 1, color: "rgba(31,92,63,0.02)" },
            ],
          },
        },
        data: rows.map((item) => item.price_index),
      },
      {
        name: "月度均价",
        type: "line",
        smooth: true,
        showSymbol: false,
        lineStyle: { width: 1.5, type: "dashed", color: "#c99a2e" },
        data: rows.map((item) => item.price_avg),
      },
    ],
    legend: { top: 0, textStyle: { color: "#76786d", fontSize: 12 } },
  };
}

const { el } = useEcharts(buildOption, [() => props.points]);
</script>

<template>
  <div class="chart-wrap">
    <div v-if="points.length" ref="el" class="chart tall"></div>
    <div v-else class="empty">暂无数据</div>
  </div>
</template>
