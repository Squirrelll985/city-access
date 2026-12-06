<template>
  <el-card>
    <template #header>{{ id ? '编辑项目' : '新建项目' }}</template>
    <el-form :model="form" label-width="100px" style="max-width:560px">
      <el-form-item label="项目名称" required>
        <el-input v-model="form.projectName" />
      </el-form-item>
      <el-form-item label="实验类型" required>
        <el-select v-model="form.experimentTypeId" placeholder="选择类型" style="width:100%">
          <el-option v-for="t in types" :key="t.id" :label="t.typeName" :value="t.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="描述">
        <el-input v-model="form.description" type="textarea" rows="4" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="save">保存</el-button>
        <el-button @click="$router.back()">返回</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import http from '@/api/http'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const id = ref(route.query.id ? Number(route.query.id) : null)
const types = ref([])
const form = reactive({
  id: null,
  projectName: '',
  experimentTypeId: null,
  description: ''
})

onMounted(async () => {
  types.value = await http.get('/experiment-types/enabled')
  if (id.value) {
    const p = await http.get('/projects/' + id.value)
    Object.assign(form, p)
    form.id = p.id
  }
})

async function save() {
  if (!form.projectName || !form.experimentTypeId) {
    ElMessage.warning('请填写名称与类型')
    return
  }
  if (form.id) {
    await http.put('/projects', form)
  } else {
    await http.post('/projects', form)
  }
  ElMessage.success('已保存')
  router.push('/projects')
}
</script>
