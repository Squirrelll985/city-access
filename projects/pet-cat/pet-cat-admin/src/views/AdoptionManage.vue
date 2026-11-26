<template>
  <div class="adoption-manage">
    <div class="page-head">
      <h2>领养审核</h2>
      <p>查看领养申请资料，核对居住与养宠条件后给出审核结果</p>
    </div>

    <div class="panel">
      <el-tabs v-model="statusTab" class="tabs-bar" @tab-change="onTabChange">
        <el-tab-pane v-for="tab in tabs" :key="tab.name" :label="tab.label" :name="tab.name" />
      </el-tabs>

      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索申请人姓名或电话"
          clearable
          style="width: 230px"
          :prefix-icon="Search"
          @keyup.enter="search"
          @clear="search"
        />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <div class="grow"></div>
        <span class="toolbar-hint">共 {{ total }} 条申请记录</span>
      </div>

      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="申请猫咪" min-width="176">
          <template #default="{ row }">
            <div class="cat-cell">
              <img v-if="row.catCover" :src="row.catCover" class="cell-thumb" alt="" />
              <div v-else class="thumb-empty">无图</div>
              <div>
                <div class="cell-title">{{ row.catName || '猫咪已删除' }}</div>
                <div class="cell-sub">编号 {{ row.catId }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="申请人" width="130">
          <template #default="{ row }">
            <div class="cell-title">{{ row.realName || '—' }}</div>
            <div class="cell-sub">{{ row.nickname || '平台用户' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="联系电话" width="132">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column label="所在城市" width="100">
          <template #default="{ row }">{{ row.city || '—' }}</template>
        </el-table-column>
        <el-table-column label="居住情况" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ row.houseType || '—' }}</template>
        </el-table-column>
        <el-table-column label="申请时间" width="160">
          <template #default="{ row }">
            <span class="time-text">{{ row.createTime || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="dot-tag" :class="statusClass(row.status)">
              <i></i>{{ statusText(row.status) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看详情</el-button>
            <el-button v-if="row.status === 0" link type="primary" @click="openAudit(row)">审核</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          background
          layout="total, prev, pager, next"
          :page-size="query.size"
          :total="total"
          @current-change="load"
        />
      </div>
    </div>

    <!-- 申请详情 -->
    <el-drawer v-model="detailVisible" title="领养申请详情" size="490px">
      <div v-if="current" class="detail">
        <div class="detail-cat">
          <img v-if="current.catCover" :src="current.catCover" class="detail-cover" alt="" />
          <div v-else class="detail-cover detail-cover-empty">无图</div>
          <div class="detail-cat-text">
            <strong>{{ current.catName || '猫咪已删除' }}</strong>
            <span>申请编号 #{{ current.id }} · {{ current.createTime || '—' }}</span>
          </div>
          <span class="dot-tag" :class="statusClass(current.status)">
            <i></i>{{ statusText(current.status) }}
          </span>
        </div>

        <div class="section">
          <h4>申请人信息</h4>
          <div class="kv-grid">
            <div class="kv">
              <label>姓名</label>
              <span>{{ current.realName || '—' }}</span>
            </div>
            <div class="kv">
              <label>平台昵称</label>
              <span>{{ current.nickname || '—' }}</span>
            </div>
            <div class="kv">
              <label>年龄</label>
              <span>{{ current.age ? current.age + ' 岁' : '—' }}</span>
            </div>
            <div class="kv">
              <label>联系电话</label>
              <span>{{ current.phone || '—' }}</span>
            </div>
            <div class="kv">
              <label>职业</label>
              <span>{{ current.occupation || '—' }}</span>
            </div>
            <div class="kv">
              <label>所在城市</label>
              <span>{{ current.city || '—' }}</span>
            </div>
            <div class="kv wide">
              <label>详细地址</label>
              <span>{{ current.address || '—' }}</span>
            </div>
          </div>
        </div>

        <div class="section">
          <h4>养宠条件</h4>
          <div class="kv-grid">
            <div class="kv">
              <label>居住情况</label>
              <span>{{ current.houseType || '—' }}</span>
            </div>
            <div class="kv">
              <label>养宠经验</label>
              <span>{{ current.hasPetExp === 1 ? '有经验' : '无经验' }}</span>
            </div>
            <div class="kv">
              <label>家中儿童</label>
              <span>{{ current.hasChild === 1 ? '有小孩' : '无小孩' }}</span>
            </div>
          </div>
        </div>

        <div class="section">
          <h4>领养理由</h4>
          <p class="reason">{{ current.reason || '申请人未填写理由' }}</p>
        </div>

        <div v-if="current.auditRemark || current.auditTime" class="section">
          <h4>审核记录</h4>
          <div class="audit-box">
            <p>{{ current.auditRemark || '无审核意见' }}</p>
            <span>审核时间：{{ current.auditTime || '—' }}</span>
          </div>
        </div>

        <div v-if="current.status === 0" class="drawer-actions">
          <el-button type="primary" @click="openAudit(current)">审核申请</el-button>
        </div>
      </div>
    </el-drawer>

    <!-- 审核 -->
    <el-dialog v-model="auditVisible" title="审核领养申请" width="470px" :close-on-click-modal="false">
      <div v-if="auditTarget" class="audit-summary">
        <div class="audit-line">
          <label>申请猫咪</label>
          <span>{{ auditTarget.catName || '—' }}</span>
        </div>
        <div class="audit-line">
          <label>申请人</label>
          <span>{{ auditTarget.realName }} · {{ auditTarget.phone }}</span>
        </div>
      </div>

      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-position="top">
        <el-form-item label="审核意见" prop="auditRemark">
          <el-input
            v-model="auditForm.auditRemark"
            type="textarea"
            :rows="4"
            maxlength="200"
            show-word-limit
            placeholder="通过时可不填；驳回时请说明原因，方便申请人了解结果"
          />
        </el-form-item>
      </el-form>

      <div class="audit-tip">
        <el-icon><InfoFilled /></el-icon>
        <span>审核通过后，该猫咪状态将变更为已领养，同一猫咪的其他待审申请会自动驳回。</span>
      </div>

      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="danger" plain :loading="auditing === 2" @click="submitAudit(2)">驳回申请</el-button>
        <el-button type="primary" :loading="auditing === 1" @click="submitAudit(1)">通过审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { InfoFilled, Search } from '@element-plus/icons-vue'
import { auditAdoption, getAdoptions } from '../api'

defineOptions({ name: 'AdoptionManage' })

const tabs = [
  { label: '全部', name: 'all' },
  { label: '待审核', name: '0' },
  { label: '已通过', name: '1' },
  { label: '已驳回', name: '2' },
  { label: '已取消', name: '3' }
]

const statusTab = ref('all')
const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 8, keyword: '' })

function statusText(status) {
  if (status === 0) return '待审核'
  if (status === 1) return '已通过'
  if (status === 2) return '已驳回'
  if (status === 3) return '已取消'
  return '未知'
}

function statusClass(status) {
  if (status === 0) return 'warn'
  if (status === 1) return 'ok'
  if (status === 2) return 'danger'
  return ''
}

async function load() {
  loading.value = true
  try {
    const res = await getAdoptions({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      status: statusTab.value === 'all' ? undefined : Number(statusTab.value)
    })
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function onTabChange() {
  query.page = 1
  load()
}

function search() {
  query.page = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.page = 1
  load()
}

/* ---------------- 详情 ---------------- */
const detailVisible = ref(false)
const current = ref(null)

function openDetail(row) {
  current.value = row
  detailVisible.value = true
}

/* ---------------- 审核 ---------------- */
const auditVisible = ref(false)
const auditTarget = ref(null)
const auditing = ref(0)
const auditFormRef = ref(null)
const auditForm = reactive({ auditRemark: '', status: 0 })

const auditRules = {
  auditRemark: [
    {
      validator: (rule, value, callback) => {
        if (auditForm.status === 2 && !String(value || '').trim()) {
          callback(new Error('驳回申请时请填写审核意见'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

function openAudit(row) {
  current.value = row
  auditTarget.value = row
  auditForm.auditRemark = ''
  auditForm.status = 0
  auditVisible.value = true
  nextTick(() => auditFormRef.value?.clearValidate())
}

async function submitAudit(status) {
  if (!auditTarget.value) return
  auditForm.status = status
  if (auditFormRef.value) {
    try {
      await auditFormRef.value.validate()
    } catch (e) {
      return
    }
  }
  auditing.value = status
  try {
    await auditAdoption(auditTarget.value.id, {
      status,
      auditRemark: auditForm.auditRemark.trim()
    })
    ElMessage.success(status === 1 ? '已通过该领养申请' : '已驳回该领养申请')
    auditVisible.value = false
    detailVisible.value = false
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    auditing.value = 0
  }
}

onMounted(load)
</script>

<style scoped>
.tabs-bar {
  padding: 4px 20px 0;
}

.tabs-bar :deep(.el-tabs__header) {
  margin-bottom: 0;
}

.tabs-bar :deep(.el-tabs__content) {
  display: none;
}

.toolbar-hint {
  color: var(--ink-4);
  font-size: 12px;
}

.cat-cell {
  display: flex;
  align-items: center;
  gap: 11px;
}

.thumb-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  flex: 0 0 46px;
  border: 1px dashed var(--line);
  border-radius: 9px;
  background: #faf7f2;
  color: var(--ink-4);
  font-size: 11px;
}

.time-text {
  color: var(--ink-3);
  font-size: 12.5px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid var(--line);
}

/* ---------------- 详情 ---------------- */
.detail-cat {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fdfaf5;
}

.detail-cover {
  width: 58px;
  height: 58px;
  flex: 0 0 58px;
  border-radius: 10px;
  object-fit: cover;
  background: #f4efe7;
}

.detail-cover-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-4);
  font-size: 11px;
}

.detail-cat-text {
  display: flex;
  flex-direction: column;
  gap: 5px;
  flex: 1;
  min-width: 0;
}

.detail-cat-text strong {
  color: var(--ink);
  font-size: 14.5px;
}

.detail-cat-text span {
  color: var(--ink-4);
  font-size: 11.5px;
}

.section {
  margin-top: 24px;
}

.section h4 {
  margin: 0 0 12px;
  padding-left: 9px;
  border-left: 3px solid var(--orange);
  color: var(--ink);
  font-size: 13.5px;
  font-weight: 700;
  line-height: 1.2;
}

.kv-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--line);
}

.kv {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 11px 13px;
  background: #fff;
}

.kv.wide {
  grid-column: 1 / -1;
}

.kv label {
  color: var(--ink-4);
  font-size: 11.5px;
}

.kv span {
  color: var(--ink-2);
  font-size: 13px;
  word-break: break-all;
}

.reason {
  margin: 0;
  padding: 14px 16px;
  border-radius: 10px;
  background: #fbf7f0;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.85;
  white-space: pre-wrap;
}

.audit-box {
  padding: 13px 15px;
  border: 1px dashed var(--line);
  border-radius: 10px;
}

.audit-box p {
  margin: 0 0 8px;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.7;
}

.audit-box span {
  color: var(--ink-4);
  font-size: 11.5px;
}

.drawer-actions {
  margin-top: 26px;
}

.drawer-actions :deep(.el-button) {
  width: 100%;
  height: 42px;
}

/* ---------------- 审核弹窗 ---------------- */
.audit-summary {
  padding: 3px 0 16px;
  margin-bottom: 18px;
  border-bottom: 1px dashed var(--line);
}

.audit-line {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
  font-size: 13px;
}

.audit-line:last-child {
  margin-bottom: 0;
}

.audit-line label {
  width: 64px;
  color: var(--ink-3);
  font-size: 12.5px;
}

.audit-line span {
  color: var(--ink);
  font-weight: 600;
}

.audit-tip {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  margin: 4px 0 8px;
  padding: 10px 12px;
  border-radius: 9px;
  background: #fbf7f0;
  color: var(--ink-3);
  font-size: 11.5px;
  line-height: 1.7;
}

.audit-tip .el-icon {
  margin-top: 2px;
  color: var(--gold);
  font-size: 13px;
}
</style>
