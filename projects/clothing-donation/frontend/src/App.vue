<template>
  <router-view />
</template>

<style>
:root {
  --app-bg: #e8edf5;
  --app-surface: #ffffff;
  --app-text: #0f172a;
  --app-muted: #64748b;
  --app-border: rgba(15, 23, 42, 0.07);
  --app-radius: 16px;
  --app-radius-sm: 12px;
  --lift-shadow: 0 20px 50px -14px rgba(15, 23, 42, 0.12), 0 8px 24px -8px rgba(37, 99, 235, 0.1);
  --lift-shadow-sm: 0 12px 32px -10px rgba(15, 23, 42, 0.1);
  --ease-out-expo: cubic-bezier(0.22, 1, 0.36, 1);
  --transition-card: transform 0.38s var(--ease-out-expo), box-shadow 0.38s ease, border-color 0.28s ease;
  --el-color-primary: #2563eb;
  --el-color-primary-light-3: #5b8def;
  --el-color-primary-light-5: #7dd3fc;
  --el-color-primary-light-7: #bae6fd;
  --el-color-primary-light-9: #e0f2fe;
  --el-color-primary-dark-2: #1d4ed8;
}

html,
body,
#app {
  margin: 0;
  height: 100%;
  font-family: 'Segoe UI', 'PingFang SC', 'Microsoft YaHei', sans-serif;
  background: var(--app-bg);
  color: var(--app-text);
  -webkit-font-smoothing: antialiased;
}

/* 全局卡片与表格：轻微上浮与阴影过渡 */
.el-card {
  border-radius: var(--app-radius) !important;
  border: 1px solid var(--app-border) !important;
  box-shadow: 0 4px 20px rgba(15, 23, 42, 0.045), 0 1px 3px rgba(15, 23, 42, 0.04) !important;
  overflow: hidden;
  transition: var(--transition-card);
  will-change: transform, box-shadow;
}
.el-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--lift-shadow) !important;
  border-color: rgba(37, 99, 235, 0.14) !important;
}

/* 平铺列表内密集卡片：略弱一档，避免过弹 */
.el-card.is-always-shadow:hover,
.el-card.shadow-always:hover {
  transform: translateY(-2px);
}

.el-card__header {
  font-weight: 600;
  color: var(--app-text);
  border-bottom: 1px solid var(--app-border) !important;
  padding: 16px 20px !important;
  background: linear-gradient(180deg, rgba(248, 250, 252, 0.9) 0%, rgba(255, 255, 255, 0.4) 100%);
}

.el-button {
  transition: transform 0.22s var(--ease-out-expo), box-shadow 0.22s ease, background-color 0.2s ease,
    border-color 0.2s ease !important;
}
.el-button--default:hover:not(:disabled),
.el-button.is-plain:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.1);
}
.el-button--primary:hover:not(:disabled),
.el-button--success:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 6px 18px -4px rgba(37, 99, 235, 0.42);
}
.el-button--danger:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 6px 18px -4px rgba(220, 38, 38, 0.35);
}
.el-button--primary {
  --el-button-bg-color: #2563eb;
  --el-button-border-color: #2563eb;
  --el-button-hover-bg-color: #1d4ed8;
  --el-button-hover-border-color: #1d4ed8;
}
.el-button:active:not(:disabled) {
  transform: translateY(0);
}

.el-table {
  --el-table-header-bg-color: #f8fafc;
  --el-table-header-text-color: #475569;
  --el-table-border-color: var(--app-border);
  border-radius: var(--app-radius-sm);
  overflow: hidden;
}

.el-table th.el-table__cell {
  font-weight: 600;
}

.el-table__body tr {
  transition: background-color 0.22s ease;
}
.el-table__body tr:hover > td.el-table__cell {
  background-color: rgba(37, 99, 235, 0.055) !important;
}

.el-dialog {
  border-radius: var(--app-radius) !important;
  overflow: hidden;
  box-shadow: 0 25px 50px -12px rgba(15, 23, 42, 0.2) !important;
}

.el-input__wrapper,
.el-textarea__inner {
  border-radius: 10px !important;
  transition: box-shadow 0.22s ease, border-color 0.2s ease !important;
}
.el-input__wrapper:hover {
  box-shadow: 0 0 0 1px rgba(37, 99, 235, 0.15) inset !important;
}

.el-pagination {
  --el-pagination-button-border-radius: 8px;
}

.el-tag {
  border-radius: 8px;
}

.el-timeline-item__timestamp {
  color: var(--app-muted) !important;
  font-size: 12px !important;
}
</style>
