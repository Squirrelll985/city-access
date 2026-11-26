// ECharts 按需初始化辅助：统一处理挂载、resize 与销毁
import * as echarts from 'echarts'
import { onBeforeUnmount, onMounted, shallowRef } from 'vue'

const palette = ['#2f6bff', '#36c5a5', '#f6b73c', '#ff7a7a', '#8b6bff', '#4bb8f0']

export { echarts }

export function useChart(elRef) {
  const instance = shallowRef(null)
  const queue = []
  let observer = null

  onMounted(() => {
    if (!elRef.value) return
    instance.value = echarts.init(elRef.value)
    if (typeof ResizeObserver !== 'undefined') {
      observer = new ResizeObserver(() => {
        if (instance.value) instance.value.resize()
      })
      observer.observe(elRef.value)
    }
    while (queue.length) {
      instance.value.setOption(queue.shift(), true)
    }
  })

  onBeforeUnmount(() => {
    if (observer) observer.disconnect()
    observer = null
    if (instance.value) instance.value.dispose()
    instance.value = null
  })

  function setOption(option) {
    if (instance.value) {
      instance.value.setOption(option, true)
    } else {
      queue.push(option)
    }
  }

  return { instance, setOption }
}

export { palette }

/** 统一的 tooltip / legend / grid 基础配置 */
export function baseOption() {
  return {
    color: palette,
    textStyle: {
      fontFamily: '"Microsoft YaHei", "PingFang SC", sans-serif'
    },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(31,45,61,0.92)',
      borderWidth: 0,
      padding: [8, 12],
      textStyle: { color: '#fff', fontSize: 12 }
    }
  }
}
