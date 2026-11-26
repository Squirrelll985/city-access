<template>
  <div class="page-wrap">
    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">报考政策</span>
        <span class="panel-sub">31 个省份的填报规则、批次设置与加分政策</span>
      </div>
      <div class="filter-bar">
        <el-select v-model="query.province" placeholder="全部省份" clearable filterable
                   style="width: 160px" @change="search">
          <el-option v-for="p in provinces" :key="p" :label="p" :value="p" />
        </el-select>
        <el-select v-model="query.category" placeholder="全部分类" clearable style="width: 150px" @change="search">
          <el-option label="填报规则" value="填报规则" />
          <el-option label="批次设置" value="批次设置" />
          <el-option label="加分政策" value="加分政策" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="标题关键字" clearable style="width: 220px"
                  @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button v-if="isAdmin" type="success" @click="openCreate">新增政策</el-button>
      </div>

      <div v-loading="loading" class="policy-list">
        <div v-for="p in rows" :key="p.id" class="policy-item" @click="openDetail(p)">
          <div class="policy-main">
            <div class="policy-title">
              <el-tag size="small" effect="plain">{{ p.category }}</el-tag>
              {{ p.title }}
            </div>
            <div class="policy-meta">{{ p.province || '全国' }} · {{ p.year }} 年</div>
          </div>
          <el-icon><ArrowRight /></el-icon>
        </div>
        <el-empty v-if="!rows.length" description="暂无政策数据" />
      </div>

      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       v-model:current-page="query.current" v-model:page-size="query.size"
                       @current-change="load" />
      </div>
    </div>

    <el-drawer v-model="detailVisible" :title="current?.title" size="620px">
      <div class="detail-meta">
        <el-tag size="small">{{ current?.category }}</el-tag>
        <span>{{ current?.province || '全国' }}</span>
        <span>{{ current?.year }} 年</span>
      </div>
      <div class="detail-content">{{ current?.content }}</div>
    </el-drawer>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑政策' : '新增政策'" width="680px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-row>
          <el-col :span="8">
            <el-form-item label="省份">
              <el-input v-model="form.province" placeholder="空为全国" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="年份">
              <el-input-number v-model="form.year" :min="2015" :max="2035" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="分类">
              <el-select v-model="form.category" style="width: 100%">
                <el-option label="填报规则" value="填报规则" />
                <el-option label="批次设置" value="批次设置" />
                <el-option label="加分政策" value="加分政策" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="正文">
          <el-input v-model="form.content" type="textarea" :rows="8" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  createPolicy, getPolicy, pagePolicy, policyProvinces, updatePolicy
} from '../api'
import { isAdmin } from '../store/user'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const provinces = ref([])
const query = reactive({ current: 1, size: 10, province: '', category: '', keyword: '' })

const detailVisible = ref(false)
const current = ref(null)
const dialogVisible = ref(false)
const form = reactive({ id: null, title: '', content: '', category: '填报规则', province: '', year: 2026 })

async function load() {
  loading.value = true
  try {
    const res = await pagePolicy({ ...query, province: query.province })
    rows.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}

function search() {
  query.current = 1
  load()
}

async function openDetail(p) {
  const res = await getPolicy(p.id)
  current.value = res.data
  detailVisible.value = true
}

function openCreate() {
  Object.assign(form, { id: null, title: '', content: '', category: '填报规则', province: '', year: 2026 })
  dialogVisible.value = true
}

async function save() {
  if (form.id) await updatePolicy(form.id, { ...form })
  else await createPolicy({ ...form })
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

onMounted(async () => {
  const res = await policyProvinces()
  provinces.value = res.data || []
  await load()
})
</script>

<style scoped>
.page-wrap {
  max-width: 1000px;
  margin: 0 auto;
  padding: 20px;
}

.panel {
  background: var(--panel);
  border-radius: 14px;
  padding: 20px 22px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.06);
}

.panel-head {
  margin-bottom: 14px;
}

.panel-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text);
  margin-right: 10px;
}

.panel-sub {
  font-size: 12px;
  color: var(--text-3);
}

.filter-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.policy-list {
  min-height: 120px;
}

.policy-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 6px;
  border-bottom: 1px dashed var(--border);
  cursor: pointer;
}

.policy-item:hover .policy-title {
  color: var(--primary);
}

.policy-title {
  font-size: 15px;
  color: var(--text);
  display: flex;
  align-items: center;
  gap: 8px;
  transition: color 0.2s;
}

.policy-meta {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 6px;
}

.pager {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}

.detail-meta {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: var(--text-3);
  margin-bottom: 16px;
  align-items: center;
}

.detail-content {
  white-space: pre-wrap;
  line-height: 1.9;
  color: var(--text);
  font-size: 14px;
}
</style>
