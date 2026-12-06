<template>
  <el-card>
    <template #header>实验类型与字段模板</template>
    <el-button type="primary" @click="openType()">新增类型</el-button>
    <el-table :data="rows" border style="margin-top:12px">
      <el-table-column prop="typeName" label="名称" />
      <el-table-column prop="typeCode" label="编码" width="140" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button link @click="editTpl(row)">字段模板</el-button>
          <el-button link @click="openType(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dlg" :title="tform.id ? '编辑类型' : '新增类型'" width="520px">
      <el-form label-width="100px">
        <el-form-item label="名称"><el-input v-model="tform.typeName" /></el-form-item>
        <el-form-item label="编码"><el-input v-model="tform.typeCode" :disabled="!!tform.id" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="tform.description" type="textarea" /></el-form-item>
        <el-form-item label="报告模板">
          <el-input v-model="tform.reportTemplate" type="textarea" rows="6" placeholder="占位符 {{projectName}} {{typeName}} {{projectNo}} {{dataTable}}" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg=false">取消</el-button>
        <el-button type="primary" @click="saveType">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="tplDlg" title="字段模板" width="720px">
      <el-button size="small" @click="tpls.push({ fieldName: '', fieldCode: '', fieldType: 'number', unit: '', isRequired: 0, sortOrder: tpls.length })">添加字段</el-button>
      <el-table :data="tpls" border style="margin-top:8px">
        <el-table-column label="字段名"><template #default="{ row }"><el-input v-model="row.fieldName" /></template></el-table-column>
        <el-table-column label="编码" width="120"><template #default="{ row }"><el-input v-model="row.fieldCode" /></template></el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-select v-model="row.fieldType"><el-option label="数字" value="number" /><el-option label="文本" value="text" /></el-select>
          </template>
        </el-table-column>
        <el-table-column label="必填" width="70"><template #default="{ row }"><el-switch v-model="row.isRequired" :active-value="1" :inactive-value="0" /></template></el-table-column>
      </el-table>
      <template #footer>
        <el-button type="primary" @click="saveTpl">保存模板</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import http from '@/api/http'
import { ElMessage } from 'element-plus'

const rows = ref([])
const dlg = ref(false)
const tplDlg = ref(false)
const tform = reactive({ id: null, typeName: '', typeCode: '', description: '', reportTemplate: '' })
const tpls = ref([])
const curTypeId = ref(null)

async function load() {
  const data = await http.get('/admin/experiment-types', { params: { current: 1, size: 100 } })
  rows.value = data.records
}

function openType(row) {
  if (row) Object.assign(tform, row)
  else {
    tform.id = null
    tform.typeName = ''
    tform.typeCode = ''
    tform.description = ''
    tform.reportTemplate = ''
  }
  dlg.value = true
}

async function saveType() {
  await http.post('/admin/experiment-types', tform)
  ElMessage.success('已保存')
  dlg.value = false
  load()
}

async function editTpl(row) {
  curTypeId.value = row.id
  tpls.value = await http.get('/admin/experiment-types/' + row.id + '/templates')
  tplDlg.value = true
}

async function saveTpl() {
  await http.put('/admin/experiment-types/' + curTypeId.value + '/templates', tpls.value)
  ElMessage.success('模板已保存')
  tplDlg.value = false
}

onMounted(load)
</script>
