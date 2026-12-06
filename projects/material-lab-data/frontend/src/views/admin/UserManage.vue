<template>
  <el-card>
    <template #header>用户管理</template>
    <el-button type="primary" @click="open()">新增用户</el-button>
    <el-table :data="rows" border style="margin-top:12px" v-loading="loading">
      <el-table-column prop="username" label="用户名" width="120" />
      <el-table-column prop="realName" label="姓名" />
      <el-table-column prop="department" label="部门" />
      <el-table-column prop="status" label="状态" width="80" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button link @click="open(row)">编辑</el-button>
          <el-button link type="danger" @click="del(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="page.current" :total="page.total" @current-change="load" />

    <el-dialog v-model="dlg" :title="form.id ? '编辑' : '新增'" width="480px">
      <el-form label-width="80px">
        <el-form-item label="用户名"><el-input v-model="form.username" :disabled="!!form.id" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" type="password" placeholder="不修改可留空" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleIds" multiple style="width:100%">
            <el-option v-for="r in roles" :key="r.id" :label="r.roleName" :value="r.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg=false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import http from '@/api/http'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const rows = ref([])
const roles = ref([])
const page = reactive({ current: 1, size: 10, total: 0 })
const dlg = ref(false)
const form = reactive({ id: null, username: '', password: '', realName: '', roleIds: [] })

async function load() {
  loading.value = true
  try {
    const data = await http.get('/admin/users', { params: { current: page.current, size: page.size } })
    rows.value = data.records
    page.total = data.total
  } finally {
    loading.value = false
  }
}

async function open(row) {
  if (row) {
    form.id = row.id
    form.username = row.username
    form.realName = row.realName
    form.password = ''
    const d = await http.get('/admin/users/' + row.id)
    form.roleIds = d.roleIds || []
  } else {
    form.id = null
    form.username = ''
    form.password = ''
    form.realName = ''
    form.roleIds = []
  }
  dlg.value = true
}

async function save() {
  if (form.id) await http.put('/admin/users', form)
  else await http.post('/admin/users', form)
  ElMessage.success('已保存')
  dlg.value = false
  load()
}

async function del(row) {
  await ElMessageBox.confirm('删除用户？')
  await http.delete('/admin/users/' + row.id)
  load()
}

onMounted(async () => {
  roles.value = await http.get('/admin/roles')
  load()
})
</script>
