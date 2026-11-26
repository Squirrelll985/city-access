<template>
  <router-view />
</template>

<script setup>
defineOptions({ name: 'AdminApp' })
</script>

<style>
/* 与 admin.css 同一套品牌色，覆盖 Element Plus 的默认蓝 */
:root {
  --el-color-primary: #e8703a;
  --el-color-primary-light-3: #ef9b75;
  --el-color-primary-light-5: #f4b89c;
  --el-color-primary-light-7: #f8d4c4;
  --el-color-primary-light-8: #fae2d8;
  --el-color-primary-light-9: #fdf1eb;
  --el-color-primary-dark-2: #ba5a2e;

  --el-color-success: #6f9c7c;
  --el-color-success-light-3: #9abaa3;
  --el-color-success-light-5: #b7cebe;
  --el-color-success-light-7: #d4e1d8;
  --el-color-success-light-8: #e2ebe5;
  --el-color-success-light-9: #f0f6f2;
  --el-color-success-dark-2: #597d63;

  --el-color-warning: #c9973f;
  --el-color-warning-light-3: #d9b679;
  --el-color-warning-light-5: #e4cb9f;
  --el-color-warning-light-7: #efe0c5;
  --el-color-warning-light-8: #f4ead8;
  --el-color-warning-light-9: #faf5ec;
  --el-color-warning-dark-2: #a17932;

  --el-color-danger: #c9524b;
  --el-color-danger-light-3: #d98681;
  --el-color-danger-light-5: #e4a8a6;
  --el-color-danger-light-7: #efcbc9;
  --el-color-danger-light-8: #f5dddb;
  --el-color-danger-light-9: #faeeed;
  --el-color-danger-dark-2: #a1423c;

  --el-color-error: #c9524b;
  --el-color-error-light-3: #d98681;
  --el-color-error-light-5: #e4a8a6;
  --el-color-error-light-7: #efcbc9;
  --el-color-error-light-8: #f5dddb;
  --el-color-error-light-9: #faeeed;
  --el-color-error-dark-2: #a1423c;

  --el-color-info: #857c70;
  --el-color-info-light-3: #a19a91;
  --el-color-info-light-5: #b8b2af;
  --el-color-info-light-7: #d0cbc8;
  --el-color-info-light-8: #dcd7d4;
  --el-color-info-light-9: #e8e4e2;
  --el-color-info-dark-2: #6a635a;

  --el-border-radius-base: 8px;
  --el-text-color-primary: #4b443c;
  --el-text-color-regular: #4b443c;
}

/* 全局细节：统一表格行距、标签页与抽屉的基础留白 */
.el-table .cell {
  line-height: 1.6;
}

.el-table th.el-table__cell {
  padding: 12px 0;
  font-size: 13px;
}

.el-table td.el-table__cell {
  padding: 13px 0;
}

.el-table__empty-text {
  color: var(--ink-4);
  font-size: 13px;
}

.el-tabs__item {
  font-size: 14px;
}

.el-tabs__nav-wrap::after {
  height: 1px;
  background-color: var(--line);
}

.el-drawer__header {
  margin-bottom: 0;
  padding: 18px 22px;
  border-bottom: 1px solid var(--line);
}

.el-drawer__body {
  padding: 20px 22px;
}

.el-dialog__body {
  padding: 22px 24px 6px;
}

.el-dialog__footer {
  padding: 12px 24px 20px;
  border-top: 1px solid var(--line);
}

.el-scrollbar__wrap::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

.el-scrollbar__wrap::-webkit-scrollbar-thumb {
  background: #d8cfc1;
  border-radius: 4px;
}
</style>
