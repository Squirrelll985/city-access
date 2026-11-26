import { nextTick, onBeforeUnmount, onMounted, ref, watch } from "vue";

import echarts from "./echarts";

/**
 * ECharts 生命周期封装：挂载时初始化、依赖变化时重绘、窗口缩放时自适应。
 * 图表容器由 v-if 控制，因此重绘前必须等 DOM 更新完成再 init。
 * @param {() => object} buildOption 返回 ECharts option 的函数
 * @param {Array} sources 需要监听的响应式数据源
 */
export function useEcharts(buildOption, sources = []) {
  const el = ref(null);
  let chart = null;

  const render = async () => {
    await nextTick();
    if (!el.value) return;
    // 容器可能因 v-if 重新创建，旧实例需销毁后重建
    if (chart && chart.getDom() !== el.value) {
      chart.dispose();
      chart = null;
    }
    if (!chart) {
      chart = echarts.init(el.value);
    }
    chart.setOption(buildOption(), true);
    chart.resize();
  };

  const handleResize = () => chart && chart.resize();

  onMounted(() => {
    render();
    window.addEventListener("resize", handleResize);
  });

  onBeforeUnmount(() => {
    window.removeEventListener("resize", handleResize);
    if (chart) {
      chart.dispose();
      chart = null;
    }
  });

  watch(sources, render, { deep: true, flush: "post" });

  return { el };
}

export const axisStyle = {
  axisLine: { lineStyle: { color: "#ddd7c9" } },
  axisLabel: { color: "#76786d", fontSize: 11 },
  axisTick: { show: false },
  splitLine: { lineStyle: { color: "#ece7db" } },
};

export const tooltipStyle = {
  backgroundColor: "rgba(255,253,248,0.97)",
  borderColor: "#e4dfd3",
  borderWidth: 1,
  textStyle: { color: "#23261f", fontSize: 12 },
  extraCssText: "box-shadow: 0 8px 24px rgba(35,38,31,0.12); border-radius: 8px;",
};
