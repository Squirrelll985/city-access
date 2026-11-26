<script setup>
const props = defineProps({
  kpi: { type: Object, default: null },
  loading: { type: Boolean, default: false },
});

function fmt(value, digits = 2) {
  return value === null || value === undefined ? "--" : Number(value).toFixed(digits);
}

function momClass(value) {
  if (value === null || value === undefined) return "";
  return value >= 0 ? "up" : "down";
}
</script>

<template>
  <section class="kpi-row">
    <div class="kpi-card">
      <span>监测品种数</span>
      <strong>{{ kpi?.product_count ?? "--" }}<small>个</small></strong>
    </div>
    <div class="kpi-card">
      <span>监测市场数</span>
      <strong>{{ kpi?.market_count ?? "--" }}<small>个</small></strong>
    </div>
    <div class="kpi-card">
      <span>当日均价</span>
      <strong>{{ fmt(props.kpi?.avg_price) }}<small>元/公斤</small></strong>
    </div>
    <div class="kpi-card">
      <span>价格环比</span>
      <strong :class="momClass(props.kpi?.mom)">
        {{ props.kpi?.mom !== null && props.kpi?.mom !== undefined ? `${props.kpi.mom > 0 ? "+" : ""}${fmt(props.kpi.mom)}` : "--" }}<small>%</small>
      </strong>
    </div>
  </section>
</template>
