<template>
  <div>
    <div class="page-head">
      <div>
        <h1>成绩管理</h1>
        <p>录入课程成绩，查看分数段分布、及格率与班级排名</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="'Plus'" @click="openCreate">录入成绩</el-button>
      </div>
    </div>

    <el-tabs v-model="tab" class="score-tabs">
      <el-tab-pane label="成绩明细" name="list">
        <div class="filter-card">
          <div class="filter-row">
            <el-input
              v-model="filter.keyword"
              class="filter-item wide"
              clearable
              placeholder="搜索学号 / 姓名 / 课程"
              @keyup.enter="search"
            >
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="filter.courseId" class="filter-item" clearable filterable placeholder="课程">
              <el-option
                v-for="item in courses"
                :key="item.id"
                :label="`${item.courseName}（${item.courseNo}）`"
                :value="item.id"
              />
            </el-select>
            <el-select v-model="filter.classId" class="filter-item" clearable filterable placeholder="班级">
              <el-option v-for="item in classes" :key="item.id" :label="item.className" :value="item.id" />
            </el-select>
            <el-select v-model="filter.semester" class="filter-item" clearable placeholder="学期" style="width: 150px">
              <el-option v-for="item in semesters" :key="item" :label="item" :value="item" />
            </el-select>
            <el-select v-model="filter.band" class="filter-item" clearable placeholder="分数段" style="width: 130px">
              <el-option v-for="item in bands" :key="item.label" :label="item.label" :value="item.label" />
            </el-select>
            <div class="filter-actions">
              <el-button type="primary" :icon="'Search'" @click="search">查询</el-button>
              <el-button :icon="'RefreshLeft'" @click="resetFilter">重置</el-button>
            </div>
          </div>
        </div>

        <div class="table-card">
          <div class="table-toolbar">
            <el-button type="primary" :icon="'Plus'" @click="openCreate">录入成绩</el-button>
            <el-button :icon="'Download'" :loading="exporting" @click="exportExcel">导出成绩</el-button>
            <el-button
              v-if="admin"
              type="danger"
              plain
              :icon="'Delete'"
              :disabled="!selectedIds.length"
              @click="batchRemove"
            >
              批量删除
            </el-button>
            <span class="count">共 {{ total }} 条成绩</span>
          </div>

          <el-table
            v-loading="loading"
            :data="rows"
            row-key="id"
            stripe
            empty-text="暂无成绩数据"
            @selection-change="onSelectionChange"
          >
            <el-table-column v-if="admin" type="selection" width="46" />
            <el-table-column label="学生" min-width="150">
              <template #default="{ row }">
                <div class="cell-user">
                  <div class="cell-avatar">{{ row.studentName?.slice(0, 1) }}</div>
                  <div>
                    <b>{{ row.studentName }}</b>
                    <span class="mono">{{ row.studentNo }}</span>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="班级" min-width="140">
              <template #default="{ row }">{{ row.className || '未分班' }}</template>
            </el-table-column>
            <el-table-column label="课程" min-width="160">
              <template #default="{ row }">
                <div>{{ row.courseName }}</div>
                <div class="mono muted" style="font-size: 10.5px">{{ row.courseNo }}</div>
              </template>
            </el-table-column>
            <el-table-column prop="credit" label="学分" width="68" align="center">
              <template #default="{ row }">{{ Number(row.credit).toFixed(1) }}</template>
            </el-table-column>
            <el-table-column prop="semester" label="学期" width="115" />
            <el-table-column label="成绩" width="78" align="center">
              <template #default="{ row }">
                <span class="grade-pill" :class="gradeClass(row.score)">{{ Number(row.score).toFixed(1) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="等级" width="84" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="gradeTagType(row.score)">{{ row.grade }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="examDate" label="考试日期" width="108" />
            <el-table-column label="操作" width="112" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
                <el-popconfirm
                  v-if="admin"
                  title="确定删除这条成绩吗？"
                  confirm-button-text="删除"
                  cancel-button-text="取消"
                  @confirm="remove(row)"
                >
                  <template #reference>
                    <el-button link type="danger">删除</el-button>
                  </template>
                </el-popconfirm>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="page"
            v-model:page-size="size"
            :total="total"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @current-change="load"
            @size-change="onSizeChange"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane label="统计分析" name="stats">
        <div class="filter-card">
          <div class="filter-row">
            <el-select
              v-model="statsCourseId"
              class="filter-item wide"
              filterable
              placeholder="请选择要分析的课程"
              @change="loadStats"
            >
              <el-option
                v-for="item in courses"
                :key="item.id"
                :label="`${item.courseName}（${item.courseNo} · ${item.semester}）`"
                :value="item.id"
              />
            </el-select>
            <div class="filter-actions">
              <el-button :icon="'Refresh'" @click="loadStats">刷新统计</el-button>
            </div>
          </div>
        </div>

        <div v-loading="statsLoading">
          <template v-if="statsData">
            <div class="score-stats">
              <div class="mini-stat">
                <div class="label">平均分</div>
                <div class="value">{{ Number(statsData.stats.avgScore).toFixed(1) }}<small> 分</small></div>
              </div>
              <div class="mini-stat">
                <div class="label">最高分</div>
                <div class="value">{{ Number(statsData.stats.maxScore).toFixed(1) }}<small> 分</small></div>
              </div>
              <div class="mini-stat">
                <div class="label">最低分</div>
                <div class="value">{{ Number(statsData.stats.minScore).toFixed(1) }}<small> 分</small></div>
              </div>
              <div class="mini-stat">
                <div class="label">及格率</div>
                <div class="value">{{ Number(statsData.stats.passRate).toFixed(1) }}<small> %（{{ statsData.stats.passCount }}/{{ statsData.stats.total }}）</small></div>
              </div>
            </div>

            <div class="chart-grid">
              <div class="panel">
                <div class="panel-head">
                  <el-icon><Histogram /></el-icon>
                  <h3>分数段分布</h3>
                  <span class="sub">{{ statsData.course.courseName }}</span>
                </div>
                <ChartBox :option="distOption" height="300px" />
              </div>
              <div class="panel">
                <div class="panel-head">
                  <el-icon><InfoFilled /></el-icon>
                  <h3>课程信息</h3>
                  <span class="sub">选课与考核概况</span>
                </div>
                <el-descriptions :column="1" border size="small">
                  <el-descriptions-item label="课程名称">{{ statsData.course.courseName }}</el-descriptions-item>
                  <el-descriptions-item label="课程编号">{{ statsData.course.courseNo }}</el-descriptions-item>
                  <el-descriptions-item label="学分 / 学时">
                    {{ Number(statsData.course.credit).toFixed(1) }} 学分 · {{ statsData.course.hours }} 学时
                  </el-descriptions-item>
                  <el-descriptions-item label="任课教师">{{ statsData.course.teacher || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="开课学期">{{ statsData.course.semester }}</el-descriptions-item>
                  <el-descriptions-item label="选课人数">{{ statsData.stats.total }} 人</el-descriptions-item>
                </el-descriptions>
              </div>
            </div>
          </template>
          <el-empty v-else description="请选择课程查看统计" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="成绩排名" name="rank">
        <div class="filter-card">
          <div class="filter-row">
            <el-select v-model="rankClassId" class="filter-item" clearable filterable placeholder="全部班级" style="width: 220px" @change="loadRanking">
              <el-option v-for="item in classes" :key="item.id" :label="item.className" :value="item.id" />
            </el-select>
            <el-select v-model="rankLimit" style="width: 130px" @change="loadRanking">
              <el-option :value="10" label="前 10 名" />
              <el-option :value="20" label="前 20 名" />
              <el-option :value="50" label="前 50 名" />
            </el-select>
            <div class="filter-actions">
              <el-button :icon="'Refresh'" @click="loadRanking">刷新排名</el-button>
            </div>
          </div>
        </div>

        <div class="table-card" v-loading="rankLoading">
          <el-table :data="ranking" stripe empty-text="暂无排名数据">
            <el-table-column label="排名" width="70" align="center">
              <template #default="{ $index }">
                <span class="rank-no" style="display: inline-grid">{{ $index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="name" label="姓名" width="110" />
            <el-table-column prop="className" label="班级" min-width="170" />
            <el-table-column prop="courseCount" label="课程数" width="90" align="center" />
            <el-table-column prop="totalScore" label="总分" width="100" align="center">
              <template #default="{ row }">{{ Number(row.totalScore).toFixed(1) }}</template>
            </el-table-column>
            <el-table-column label="平均分" min-width="180">
              <template #default="{ row }">
                <div style="display: flex; align-items: center; gap: 10px">
                  <el-progress :percentage="Number(row.avgScore)" :stroke-width="7" :show-text="false" style="flex: 1" />
                  <b style="width: 42px; text-align: right">{{ Number(row.avgScore).toFixed(1) }}</b>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="GPA" width="90" align="center">
              <template #default="{ row }">
                <el-tag type="primary" effect="plain">{{ Number(row.gpa).toFixed(2) }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '修改成绩' : '录入成绩'"
      width="560px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="学生" prop="studentId">
          <el-select
            v-model="form.studentId"
            filterable
            remote
            reserve-keyword
            :remote-method="remoteStudents"
            :loading="studentLoading"
            placeholder="输入学号或姓名搜索"
            style="width: 100%"
          >
            <el-option
              v-for="item in studentOptions"
              :key="item.id"
              :label="`${item.name}（${item.studentNo}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="form.courseId" filterable placeholder="请选择课程" style="width: 100%">
            <el-option
              v-for="item in courses"
              :key="item.id"
              :label="`${item.courseName}（${item.courseNo}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="成绩" prop="score">
              <el-input-number v-model="form.score" :min="0" :max="100" :step="1" :precision="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试日期" prop="examDate">
              <el-date-picker
                v-model="form.examDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="300" placeholder="选填，如补考、缓考说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { classApi, courseApi, scoreApi, studentApi } from '../api'
import { isAdmin } from '../store/auth'
import { gradeClass, saveBlobResponse } from '../utils'
import ChartBox from '../components/ChartBox.vue'

const admin = isAdmin()
const tab = ref('list')

const loading = ref(false)
const exporting = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const selectedIds = ref([])

const classes = ref([])
const courses = ref([])
const semesters = ref([])

const bands = [
  { label: '优秀（90-100）', min: 90, max: 100 },
  { label: '良好（80-89）', min: 80, max: 89.9 },
  { label: '中等（70-79）', min: 70, max: 79.9 },
  { label: '及格（60-69）', min: 60, max: 69.9 },
  { label: '不及格（0-59）', min: 0, max: 59.9 }
]

const filter = reactive({ keyword: '', courseId: null, classId: null, semester: '', band: '' })

const statsCourseId = ref(null)
const statsLoading = ref(false)
const statsData = ref(null)

const rankClassId = ref(null)
const rankLimit = ref(10)
const rankLoading = ref(false)
const ranking = ref([])

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref(null)
const studentLoading = ref(false)
const studentOptions = ref([])

const empty = () => ({ studentId: null, courseId: null, score: 80, examDate: '', remark: '' })
const form = reactive(empty())

const rules = {
  studentId: [{ required: true, message: '请选择学生', trigger: 'change' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  score: [{ required: true, message: '请输入成绩', trigger: 'blur' }]
}

const gradeTagType = (score) => {
  const value = Number(score)
  if (value >= 90) return 'success'
  if (value >= 80) return 'primary'
  if (value >= 60) return 'warning'
  return 'danger'
}

const distOption = computed(() => {
  const list = statsData.value?.distribution || []
  const colors = ['#16a34a', '#2f6fed', '#5b95ff', '#f59e0b', '#ef4444']
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 8, right: 16, top: 30, bottom: 4, containLabel: true },
    xAxis: {
      type: 'category',
      data: list.map((item) => item.label),
      axisLine: { lineStyle: { color: '#e3eaf5' } },
      axisTick: { show: false },
      axisLabel: { color: '#8494a8', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#eef3fa' } },
      axisLabel: { color: '#8494a8', fontSize: 11 }
    },
    series: [
      {
        type: 'bar',
        barWidth: 32,
        data: list.map((item, index) => ({
          value: item.total,
          itemStyle: { color: colors[index] || '#2f6fed', borderRadius: [8, 8, 0, 0] }
        })),
        label: { show: true, position: 'top', color: '#62748c', fontSize: 12, fontWeight: 600 }
      }
    ]
  }
})

function params(extra = {}) {
  const band = bands.find((item) => item.label === filter.band)
  return {
    page: page.value,
    size: size.value,
    keyword: filter.keyword || undefined,
    courseId: filter.courseId || undefined,
    classId: filter.classId || undefined,
    semester: filter.semester || undefined,
    minScore: band ? band.min : undefined,
    maxScore: band ? band.max : undefined,
    ...extra
  }
}

async function load() {
  loading.value = true
  try {
    const result = await scoreApi.page(params())
    rows.value = result.data.records || []
    total.value = result.data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function resetFilter() {
  Object.assign(filter, { keyword: '', courseId: null, classId: null, semester: '', band: '' })
  page.value = 1
  load()
}

function onSizeChange() {
  page.value = 1
  load()
}

function onSelectionChange(selection) {
  selectedIds.value = selection.map((item) => item.id)
}

async function remoteStudents(keyword) {
  studentLoading.value = true
  try {
    const result = await studentApi.page({ page: 1, size: 30, keyword })
    studentOptions.value = result.data.records || []
  } finally {
    studentLoading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, empty())
  if (filter.courseId) form.courseId = filter.courseId
  dialogVisible.value = true
  remoteStudents('')
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    studentId: row.studentId,
    courseId: row.courseId,
    score: Number(row.score),
    examDate: row.examDate || '',
    remark: row.remark || ''
  })
  studentOptions.value = [
    { id: row.studentId, name: row.studentName, studentNo: row.studentNo },
    ...studentOptions.value.filter((item) => item.id !== row.studentId)
  ]
  dialogVisible.value = true
}

async function submit() {
  if (!(await formRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    const result = editingId.value
      ? await scoreApi.update(editingId.value, form)
      : await scoreApi.save(form)
    ElMessage.success(result.message || '保存成功')
    dialogVisible.value = false
    load()
    if (statsData.value && statsData.value.course.id === form.courseId) loadStats()
    if (tab.value === 'rank') loadRanking()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  const result = await scoreApi.remove(row.id)
  ElMessage.success(result.message || '删除成功')
  load()
}

async function batchRemove() {
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedIds.value.length} 条成绩吗？`, '批量删除', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  const result = await scoreApi.batchDelete(selectedIds.value)
  ElMessage.success(result.message || '删除成功')
  load()
}

async function exportExcel() {
  exporting.value = true
  try {
    const response = await scoreApi.exportExcel(params({ page: 1, size: 10000 }))
    saveBlobResponse(response, '成绩表.xlsx')
    ElMessage.success('导出成功')
  } finally {
    exporting.value = false
  }
}

async function loadStats() {
  if (!statsCourseId.value) {
    statsData.value = null
    return
  }
  statsLoading.value = true
  try {
    const result = await scoreApi.stats(statsCourseId.value)
    statsData.value = result.data
  } finally {
    statsLoading.value = false
  }
}

async function loadRanking() {
  rankLoading.value = true
  try {
    const result = await scoreApi.ranking({ classId: rankClassId.value || undefined, limit: rankLimit.value })
    ranking.value = result.data || []
  } finally {
    rankLoading.value = false
  }
}

async function bootstrap() {
  const [classResult, courseResult, semesterResult] = await Promise.all([
    classApi.list(),
    courseApi.list(),
    courseApi.semesters()
  ])
  classes.value = classResult.data || []
  courses.value = courseResult.data || []
  semesters.value = semesterResult.data || []
  if (courses.value.length) statsCourseId.value = courses.value[0].id
  await Promise.all([load(), loadStats(), loadRanking()])
}

onMounted(bootstrap)
</script>
