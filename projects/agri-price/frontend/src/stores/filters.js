import { reactive } from "vue";

/** 全局筛选条件：各页面共享，切换页面时保持。 */
export const filters = reactive({
  category: "",
  market: "",
  days: 30,
});
