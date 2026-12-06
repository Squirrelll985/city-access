<template>
  <el-card class="report-card">
    <template #header>
      <div class="no-print hdr">
        <span>报告编辑 / 预览</span>
        <el-button style="float:right" type="success" @click="doPrint">导出 PDF（打印）</el-button>
      </div>
    </template>
    <div class="no-print">
      <el-input v-model="form.title" placeholder="标题" style="margin-bottom:12px" />
      <el-input v-model="form.content" type="textarea" :rows="18" placeholder="HTML 内容（支持表格等）" />
      <div style="margin-top:16px">
        <el-button type="primary" @click="save">保存</el-button>
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </div>
    <el-divider class="no-print" />
    <div id="printArea" class="preview print-body">
      <h1 class="report-title">{{ form.title || '实验报告' }}</h1>
      <div v-html="form.content"></div>
    </div>
  </el-card>
</template>

<script setup>
import { reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import http from '@/api/http'
import { ElMessage } from 'element-plus'

const route = useRoute()
const id = route.params.id
const form = reactive({ id: null, title: '', content: '' })

onMounted(async () => {
  const r = await http.get('/reports/' + id)
  Object.assign(form, r)
})

async function save() {
  await http.put('/reports', form)
  ElMessage.success('已保存')
}

function doPrint() {
  window.print()
}
</script>

<style scoped>
.preview {
  border: 1px solid #ebeef5;
  padding: 16px;
  min-height: 200px;
  background: #fff;
}
.report-title {
  text-align: center;
  font-size: 22px;
  margin-bottom: 20px;
}
.hdr::after {
  content: '';
  display: block;
  clear: both;
}
@media print {
  .no-print {
    display: none !important;
  }
  .report-card {
    border: none;
    box-shadow: none;
  }
  .print-body {
    border: none;
    padding: 0;
  }
}
</style>
