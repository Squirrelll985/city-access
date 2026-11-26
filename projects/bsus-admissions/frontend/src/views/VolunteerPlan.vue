<template>
  <div class="volunteer-page">
    <!-- 参数表单 -->
    <div class="panel">
      <div class="panel-head">
        <div>
          <div class="panel-title">个性化志愿填报</div>
          <div class="panel-sub">填写分数与位次，系统按往年投档位次生成最多 96 条冲稳保志愿</div>
        </div>
        <div class="plan-actions" v-if="logged">
          <el-select v-model="currentPlanId" placeholder="我的方案" clearable style="width: 180px"
                     @change="onPlanChange">
            <el-option v-for="p in plans" :key="p.id" :label="`${p.name}（${p.itemCount}条）`" :value="p.id" />
          </el-select>
          <el-button @click="newPlan">新建方案</el-button>
        </div>
      </div>

      <el-form :model="form" label-width="90px" class="param-form">
        <el-row :gutter="14">
          <el-col :span="6">
            <el-form-item label="高考省份">
              <el-select v-model="form.province" filterable style="width: 100%">
                <el-option v-for="p in provinces" :key="p" :label="p" :value="p" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="5">
            <el-form-item label="分数">
              <el-input-number v-model="form.score" :min="0" :max="750" style="width: 100%"
                               controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="5">
            <el-form-item label="省位次">
              <el-input-number v-model="form.rankNo" :min="1" style="width: 100%"
                               controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="选科">
              <el-checkbox-group v-model="form.subjects">
                <el-checkbox value="物理">物理</el-checkbox>
                <el-checkbox value="化学">化学</el-checkbox>
                <el-checkbox value="生物">生物</el-checkbox>
                <el-checkbox value="政治">政治</el-checkbox>
                <el-checkbox value="历史">历史</el-checkbox>
                <el-checkbox value="地理">地理</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="8">
            <el-form-item label="院校等级">
              <el-select v-model="form.levelPref" multiple collapse-tags style="width: 100%">
                <el-option v-for="l in levelOptions" :key="l" :label="l" :value="l" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="专业偏好">
              <el-select v-model="form.majorPref" multiple collapse-tags style="width: 100%">
                <el-option v-for="m in majorOptions" :key="m" :label="m" :value="m" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="城市偏好">
              <el-select v-model="form.cityPref" multiple collapse-tags filterable style="width: 100%">
                <el-option v-for="c in provinces" :key="c" :label="c" :value="c" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <div class="form-foot">
          <el-button type="primary" size="large" :loading="generating" @click="generate">
            <el-icon><MagicStick /></el-icon> 一键生成推荐志愿
          </el-button>
          <el-button size="large" :disabled="!items.length" @click="addCustom">新增自定义志愿</el-button>
          <span class="muted" v-if="!logged">游客可预览生成结果，保存与导出 Word 需要先登录</span>
        </div>
      </el-form>
    </div>

    <!-- 风险评估卡片 -->
    <div v-if="items.length" class="panel risk-panel">
      <div class="risk-head">
        <div>
          <div class="panel-title">志愿风险评估</div>
          <div class="panel-sub">冲稳保比例、风险等级与提示，可一并写入导出的 Word</div>
        </div>
        <el-tag :type="riskTagType" effect="dark" size="large">风险 {{ riskLevel }}</el-tag>
      </div>
      <div class="risk-body">
        <div class="risk-bars">
          <div class="bar-row" v-for="b in riskBars" :key="b.key">
            <span class="bar-label" :style="{ color: b.color }">{{ b.key }}</span>
            <div class="bar-track">
              <div class="bar-fill" :style="{ width: b.percent + '%', background: b.color }"></div>
            </div>
            <span class="bar-value">{{ b.count }} 条 / {{ b.percent }}%</span>
          </div>
        </div>
        <div class="risk-tips">
          <div v-for="(t, i) in riskTips" :key="i" class="tip-line">
            <el-icon><WarningFilled v-if="riskLevel !== '低'" /><CircleCheckFilled v-else /></el-icon>
            {{ t }}
          </div>
        </div>
      </div>
    </div>

    <!-- 志愿列表 -->
    <div class="panel">
      <div class="list-head">
        <div>
          <span class="panel-title">志愿清单</span>
          <span class="panel-sub">共 {{ items.length }} 条 · 拖动行首手柄可调整顺序</span>
        </div>
        <div class="list-actions">
          <el-button :disabled="!items.length || !logged" @click="saveCurrent">
            保存方案
          </el-button>
          <el-button type="primary" :disabled="!items.length" @click="exportWord">
            <el-icon><Download /></el-icon> 导出 Word
          </el-button>
        </div>
      </div>

      <el-empty v-if="!items.length" description="填写位次后点击「一键生成推荐志愿」" />

      <div v-else class="vlist">
        <div class="vhead">
          <span class="col-sort">序号</span>
          <span class="col-tag">档次</span>
          <span class="col-college">院校 / 专业</span>
          <span class="col-province">省份</span>
          <span class="col-score">近三年最低分</span>
          <span class="col-rank">最低位次</span>
          <span class="col-prob">概率</span>
          <span class="col-op">操作</span>
        </div>

        <div v-for="(item, index) in items" :key="item.key"
             class="vrow" :class="{ dragging: dragIndex === index }"
             draggable="true"
             @dragstart="onDragStart(index)"
             @dragover.prevent="onDragOver(index)"
             @dragend="onDragEnd">
          <span class="col-sort">
            <el-icon class="handle"><Rank /></el-icon>{{ index + 1 }}
          </span>
          <span class="col-tag">
            <el-tag :type="tagType(item.levelTag)" effect="dark" size="small">{{ item.levelTag }}</el-tag>
          </span>
          <span class="col-college">
            <a class="cname" @click="$router.push(`/college/${item.collegeId}`)">{{ item.collegeName }}</a>
            <span class="mname">{{ item.majorName }}</span>
          </span>
          <span class="col-province">{{ item.province }}</span>
          <span class="col-score">{{ item.scoreHistory || item.lastMinScore || '-' }}</span>
          <span class="col-rank">{{ item.rankHistory || item.lastMinRank || '-' }}</span>
          <span class="col-prob">
            <el-progress :percentage="item.probability || 0" :stroke-width="6"
                         :color="probColor(item.probability)" :show-text="false" style="width: 60px" />
            <em>{{ item.probability || 0 }}%</em>
          </span>
          <span class="col-op">
            <el-button link type="primary" :disabled="index === 0" @click="move(index, -1)">上移</el-button>
            <el-button link type="danger" @click="removeItem(index)">删除</el-button>
          </span>
        </div>
      </div>
    </div>

    <el-dialog v-model="saveDialog" title="保存志愿方案" width="420px">
      <el-input v-model="planName" placeholder="方案名称，如：浙江660分冲稳保方案" />
      <template #footer>
        <el-button @click="saveDialog = false">取消</el-button>
        <el-button type="primary" @click="doSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deletePlan, exportCurrent, generateVolunteer, getPlanDetail, listPlans,
  rankOptions, savePlan, savePlanItems, universityOptions
} from '../api'
import { userStore } from '../store/user'

const router = useRouter()
const logged = computed(() => !!userStore.token)

const provinces = ref([])
const generating = ref(false)
const items = ref([])
const plans = ref([])
const currentPlanId = ref(null)
const saveDialog = ref(false)
const planName = ref('')

const levelOptions = ['985', '211', '双一流', '公办', '民办', '本科', '专科']
const majorOptions = ['工学', '理学', '医学', '经济学', '管理学', '文学', '法学', '教育学', '农学', '艺术学']

const form = reactive({
  province: '浙江',
  score: userStore.user?.score || 600,
  rankNo: userStore.user?.rankNo || 20000,
  subjects: (userStore.user?.subjects || '物理,化学,生物').split(',').filter(Boolean),
  levelPref: [],
  majorPref: [],
  cityPref: []
})

const riskLevel = computed(() => {
  const total = items.value.length || 1
  const rush = items.value.filter((i) => i.levelTag === '冲').length
  const safe = items.value.filter((i) => i.levelTag === '保').length
  const score = (rush / total) * 1.2 + (safe === 0 ? 0.3 : 0)
  return score >= 0.75 ? '高' : score >= 0.4 ? '中' : '低'
})

const riskTagType = computed(() => (riskLevel.value === '高' ? 'danger' : riskLevel.value === '中' ? 'warning' : 'success'))

const riskBars = computed(() => {
  const total = items.value.length || 1
  return [
    { key: '冲', count: items.value.filter((i) => i.levelTag === '冲').length, color: '#f56c6c' },
    { key: '稳', count: items.value.filter((i) => i.levelTag === '稳').length, color: '#12b886' },
    { key: '保', count: items.value.filter((i) => i.levelTag === '保').length, color: '#4f6ef7' }
  ].map((b) => ({ ...b, percent: Math.round((b.count / total) * 100) }))
})

const riskTips = computed(() => {
  const tips = []
  if (!items.value.length) return ['还没有生成志愿。']
  const total = items.value.length
  const rush = riskBars.value[0]
  const safe = riskBars.value[2]
  if (rush.percent > 45) tips.push(`冲刺志愿占比 ${rush.percent}%，偏高，建议增加稳妥与保底院校，降低滑档风险。`)
  if (safe.count === 0) tips.push('没有保底志愿，一旦前面全部落空会直接滑档，建议至少保留 20% 保底名额。')
  else if (safe.percent < 15) tips.push('保底志愿偏少，建议增加到总志愿数的 20% 以上。')
  if (total < 96) tips.push(`当前 ${total} 条，建议填满 96 条以提高录取机会。`)
  if (!tips.length) tips.push('冲稳保比例合理，梯度较为平滑。')
  return tips
})

function tagType(tag) {
  return tag === '冲' ? 'danger' : tag === '稳' ? 'success' : 'primary'
}

function probColor(p) {
  if (p >= 70) return '#12b886'
  if (p >= 40) return '#ff9f43'
  return '#f56c6c'
}

async function generate() {
  if (!form.rankNo) {
    ElMessage.warning('请填写省位次')
    return
  }
  generating.value = true
  try {
    const res = await generateVolunteer({
      province: form.province,
      score: form.score,
      rankNo: form.rankNo,
      subjects: form.subjects.join(','),
      levelPref: form.levelPref.join(','),
      majorPref: form.majorPref.join(','),
      cityPref: form.cityPref.join(','),
      limit: 96
    })
    items.value = (res.data.items || []).map((it, i) => ({ ...it, key: `${it.collegeId}-${it.majorId}-${i}` }))
    currentPlanId.value = null
    ElMessage.success(`已生成 ${items.value.length} 条志愿`)
  } finally {
    generating.value = false
  }
}

// ------- 拖拽排序 -------
const dragIndex = ref(-1)
const overIndex = ref(-1)

function onDragStart(index) {
  dragIndex.value = index
}

function onDragOver(index) {
  overIndex.value = index
  if (dragIndex.value === -1 || dragIndex.value === index) return
  const [moved] = items.value.splice(dragIndex.value, 1)
  items.value.splice(index, 0, moved)
  dragIndex.value = index
}

function onDragEnd() {
  dragIndex.value = -1
  overIndex.value = -1
}

function move(index, delta) {
  const target = index + delta
  if (target < 0 || target >= items.value.length) return
  const [moved] = items.value.splice(index, 1)
  items.value.splice(target, 0, moved)
}

function removeItem(index) {
  items.value.splice(index, 1)
}

async function addCustom() {
  const res = await universityOptions()
  const colleges = res.data || []
  if (!colleges.length) return
  ElMessageBox.prompt('输入院校名称（需在院校库中）', '新增自定义志愿', { inputPlaceholder: '如：浙江大学' })
    .then(({ value }) => {
      const found = colleges.find((c) => c.name.includes(value.trim()))
      if (!found) {
        ElMessage.warning('没有找到该院校')
        return
      }
      items.value.push({
        key: `custom-${Date.now()}`,
        collegeId: found.id,
        collegeName: found.name,
        majorName: '（自行选择专业）',
        levelTag: '稳',
        province: '-',
        probability: 50
      })
      ElMessage.success('已添加，可在院校详情确认专业')
    })
    .catch(() => {})
}

// ------- 保存 / 方案 -------
function saveCurrent() {
  if (!logged.value) {
    ElMessage.warning('请先登录后再保存')
    return
  }
  planName.value = planName.value || `志愿方案 ${new Date().toLocaleDateString()}`
  saveDialog.value = true
}

async function doSave() {
  const planRes = await savePlan({
    id: currentPlanId.value || undefined,
    name: planName.value,
    province: form.province,
    score: form.score,
    rankNo: form.rankNo,
    subjects: form.subjects.join(','),
    levelPref: form.levelPref.join(','),
    majorPref: form.majorPref.join(','),
    cityPref: form.cityPref.join(',')
  })
  const planId = planRes.data.id
  await savePlanItems(
    planId,
    items.value.map((it, i) => ({
      collegeId: it.collegeId,
      majorId: it.majorId,
      sortNo: i + 1,
      levelTag: it.levelTag,
      checked: 1
    }))
  )
  currentPlanId.value = planId
  saveDialog.value = false
  ElMessage.success('方案已保存')
  await loadPlans()
}

async function loadPlans() {
  if (!logged.value) return
  const res = await listPlans()
  plans.value = res.data || []
}

async function onPlanChange(id) {
  if (!id) return
  const res = await getPlanDetail(id)
  const plan = res.data.plan
  Object.assign(form, {
    province: plan.province || '浙江',
    score: plan.score,
    rankNo: plan.rankNo,
    subjects: (plan.subjects || '').split(',').filter(Boolean),
    levelPref: (plan.levelPref || '').split(',').filter(Boolean),
    majorPref: (plan.majorPref || '').split(',').filter(Boolean),
    cityPref: (plan.cityPref || '').split(',').filter(Boolean)
  })
  planName.value = plan.name
  items.value = (res.data.items || []).map((it, i) => ({ ...it, key: `saved-${it.id || i}` }))
  ElMessage.success(`已加载方案「${plan.name}」`)
}

function newPlan() {
  currentPlanId.value = null
  items.value = []
  planName.value = ''
}

async function removePlan() {
  if (!currentPlanId.value) return
  await deletePlan(currentPlanId.value)
  currentPlanId.value = null
  await loadPlans()
}

// ------- 导出 -------
async function exportWord() {
  if (!items.value.length) return
  if (!logged.value) {
    ElMessage.warning('导出 Word 需要先登录')
    router.push({ path: '/', query: { login: '1' } })
    return
  }
  try {
    const blob = await exportCurrent({
      name: planName.value || '志愿方案',
      province: form.province,
      score: form.score,
      rankNo: form.rankNo,
      subjects: form.subjects.join(','),
      levelPref: form.levelPref.join(','),
      majorPref: form.majorPref.join(','),
      cityPref: form.cityPref.join(','),
      items: items.value
    })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `志愿方案-${planName.value || '未命名'}.docx`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('Word 已导出')
  } catch (e) {
    ElMessage.error('导出失败，请重试')
  }
}

onMounted(async () => {
  const res = await rankOptions()
  provinces.value = res.data?.provinces || []
  await loadPlans()
})
</script>

<style scoped>
.volunteer-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.panel {
  background: var(--panel);
  border-radius: 14px;
  padding: 18px 20px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.06);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
  gap: 12px;
  flex-wrap: wrap;
}

.panel-title {
  font-size: 17px;
  font-weight: 600;
  color: var(--text);
  margin-right: 10px;
}

.panel-sub {
  font-size: 12px;
  color: var(--text-3);
}

.plan-actions {
  display: flex;
  gap: 10px;
}

.form-foot {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 4px;
}

/* 风险 */
.risk-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}

.risk-body {
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  gap: 24px;
}

.bar-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.bar-label {
  width: 24px;
  font-weight: 700;
}

.bar-track {
  flex: 1;
  height: 10px;
  border-radius: 6px;
  background: color-mix(in srgb, var(--border) 80%, transparent);
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 6px;
  transition: width 0.4s;
}

.bar-value {
  width: 96px;
  font-size: 12px;
  color: var(--text-3);
  text-align: right;
}

.tip-line {
  display: flex;
  gap: 8px;
  font-size: 13px;
  color: var(--text-2);
  line-height: 1.7;
  margin-bottom: 8px;
}

.tip-line .el-icon {
  color: #ff9f43;
  margin-top: 3px;
  flex: none;
}

/* 列表 */
.list-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  gap: 12px;
  flex-wrap: wrap;
}

.list-actions {
  display: flex;
  gap: 10px;
}

.vlist {
  border: 1px solid var(--border);
  border-radius: 10px;
  overflow: hidden;
}

.vhead,
.vrow {
  display: grid;
  grid-template-columns: 76px 70px 1fr 80px 150px 130px 110px 130px;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  font-size: 13px;
}

.vhead {
  background: color-mix(in srgb, var(--bg) 60%, var(--panel));
  color: var(--text-3);
  font-size: 12px;
}

.vrow {
  border-top: 1px solid var(--border);
  cursor: grab;
  transition: background 0.15s;
}

.vrow:hover {
  background: color-mix(in srgb, var(--primary) 6%, var(--panel));
}

.vrow.dragging {
  opacity: 0.5;
}

.col-sort {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--text-2);
}

.handle {
  color: var(--text-3);
  cursor: grab;
}

.col-college {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.cname {
  color: var(--primary);
  cursor: pointer;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mname {
  font-size: 12px;
  color: var(--text-3);
}

.col-province,
.col-score,
.col-rank {
  color: var(--text-2);
  font-size: 12px;
}

.col-prob {
  display: flex;
  align-items: center;
  gap: 6px;
}

.col-prob em {
  font-style: normal;
  font-size: 12px;
  color: var(--text-2);
}

.col-op {
  display: flex;
  gap: 4px;
}

@media (max-width: 1200px) {
  .risk-body { grid-template-columns: 1fr; }
  .vhead, .vrow { grid-template-columns: 60px 60px 1fr 70px 70px 70px; }
  .col-score, .col-rank, .col-province { display: none; }
}
</style>
