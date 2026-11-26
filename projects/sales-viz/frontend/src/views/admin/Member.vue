<template>
  <div class="page-card">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="账号 / 姓名 / 手机号"
        style="width: 220px"
        clearable
        @keyup.enter="search"
      />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="search">
        <el-option label="正常" :value="1" />
        <el-option label="已禁用" :value="0" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
      <div class="spacer"></div>
      <el-button type="success" :icon="Plus" @click="openEdit()">新增会员</el-button>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="username" label="账号" width="120" />
      <el-table-column prop="realName" label="姓名" width="100" />
      <el-table-column prop="phone" label="手机号" width="140" />
      <el-table-column label="等级" width="110">
        <template #default="{ row }">
          <el-tag :type="levelType(row.memberLevel)" effect="plain" size="small">{{ row.memberLevel }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="points" label="积分" width="100" align="right" />
      <el-table-column label="性别" width="80">
        <template #default="{ row }">{{ ['保密', '男', '女'][row.gender] || '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" effect="plain" size="small">
            {{ row.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="注册时间" width="170" />
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" size="small" @click="openEdit(row)">编辑</el-button>
          <el-button text type="warning" size="small" @click="resetPwd(row)">重置密码</el-button>
          <el-button text :type="row.status === 1 ? 'danger' : 'success'" size="small" @click="toggle(row)">
            {{ row.status === 1 ? '禁用' : '启用' }}
          </el-button>
          <el-button text type="danger" size="small" @click="del(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="load"
        @size-change="load"
      />
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑会员' : '新增会员'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="账号">
          <el-input v-model="form.username" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码">
          <el-input v-model="form.password" placeholder="默认 123456" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" maxlength="11" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="form.gender">
            <el-radio :value="1">男</el-radio>
            <el-radio :value="2">女</el-radio>
            <el-radio :value="0">保密</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="积分">
          <el-input-number v-model="form.points" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, RefreshLeft, Plus } from '@element-plus/icons-vue'
import { getMemberPage, saveMember, setMemberStatus, resetMemberPassword, deleteMember } from '../../api'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const visible = ref(false)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', role: 'user', status: null })
const form = ref({})

function levelType(level) {
  return { 普通会员: 'info', 银卡会员: 'primary', 金卡会员: 'warning', 钻石会员: 'danger' }[level] || 'info'
}

async function load() {
  loading.value = true
  try {
    const res = await getMemberPage(query)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.keyword = ''
  query.status = null
  search()
}

function openEdit(row) {
  form.value = row ? { ...row } : { username: '', password: '123456', realName: '', phone: '', email: '', gender: 0, points: 0 }
  visible.value = true
}

async function save() {
  await saveMember(form.value)
  ElMessage.success('保存成功')
  visible.value = false
  load()
}

async function toggle(row) {
  await setMemberStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('操作成功')
  load()
}

async function resetPwd(row) {
  await ElMessageBox.confirm('确定将「' + row.username + '」的密码重置为 123456 吗？', '重置密码')
  await resetMemberPassword(row.id)
  ElMessage.success('密码已重置为 123456')
}

async function del(row) {
  await ElMessageBox.confirm('删除后该会员账号将无法登录，确定继续吗？', '删除会员', { type: 'warning' })
  await deleteMember(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.spacer {
  flex: 1;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
