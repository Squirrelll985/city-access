<template>
  <div v-loading="loading" class="role-page">
    <!-- 顶部 -->
    <div class="role-hero" :style="{ background: hero.bg }">
      <div class="hero-icon" v-html="hero.icon"></div>
      <div class="hero-text">
        <h1>{{ hero.title }}</h1>
        <p>{{ hero.desc }}</p>
      </div>
      <div class="hero-side" v-if="role === 'student' && summary.user">
        <div class="side-num">{{ summary.user.score ?? '--' }}<span>分</span></div>
        <div class="side-sub">位次 {{ summary.user.rankNo ?? '--' }} · {{ summary.user.province || '未填省份' }}</div>
      </div>
      <div class="hero-side" v-else-if="role === 'parent' && child">
        <div class="side-num">{{ child.realName || child.username }}<span></span></div>
        <div class="side-sub">已绑定考生 · 仅可查看</div>
      </div>
      <div class="hero-side" v-else-if="role === 'teacher'">
        <div class="side-num">{{ stats.total ?? 0 }}<span>名学生</span></div>
        <div class="side-sub">填报率 {{ stats.rate ?? 0 }}%</div>
      </div>
    </div>

    <!-- 功能卡片 -->
    <div class="cards">
      <div v-for="c in cards" :key="c.title" class="card" @click="go(c)">
        <div class="card-icon" :style="{ background: c.color }">
          <el-icon :size="20"><component :is="c.icon" /></el-icon>
        </div>
        <div class="card-title">{{ c.title }}</div>
        <div class="card-desc">{{ c.desc }}</div>
        <div class="card-arrow"><el-icon><ArrowRight /></el-icon></div>
      </div>
    </div>

    <!-- 考生：方案 + 测评 -->
    <template v-if="role === 'student'">
      <el-row :gutter="14" style="margin-top: 14px">
        <el-col :xs="24" :md="14">
          <div class="panel">
            <div class="panel-head">
              <span class="panel-title">我的志愿方案</span>
              <el-button link type="primary" @click="$router.push('/volunteer')">去填报</el-button>
            </div>
            <el-table :data="summary.plans || []" size="small" border>
              <el-table-column prop="name" label="方案名称" min-width="160" />
              <el-table-column prop="itemCount" label="志愿数" width="90" />
              <el-table-column prop="updatedAt" label="更新时间" width="170" />
              <el-table-column label="操作" width="90">
                <template #default="{ row }">
                  <el-button link type="primary" @click="$router.push('/volunteer')">查看</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!(summary.plans || []).length" description="还没有志愿方案" :image-size="70" />
          </div>
        </el-col>
        <el-col :xs="24" :md="10">
          <div class="panel">
            <div class="panel-head">
              <span class="panel-title">个性分析</span>
              <el-button link type="primary" @click="$router.push('/assessment')">去测评</el-button>
            </div>
            <template v-if="summary.assessment">
              <div class="type-line">
                <span class="type-code">{{ summary.assessment.typeCode }}</span>
                <span class="type-name">{{ summary.assessment.typeName }}</span>
              </div>
              <div class="type-desc">{{ firstLine(summary.assessment.majorSuggest) }}</div>
            </template>
            <el-empty v-else description="还没做过性格测评" :image-size="70" />
          </div>
        </el-col>
      </el-row>
    </template>

    <!-- 家长：孩子方案 -->
    <template v-if="role === 'parent'">
      <div class="panel" style="margin-top: 14px">
        <div class="panel-head">
          <span class="panel-title">孩子的志愿方案（只读）</span>
        </div>
        <el-empty v-if="!child" description="还没有绑定考生账号" />
        <template v-else>
          <el-table :data="childPlans" size="small" border>
            <el-table-column prop="name" label="方案名称" min-width="180" />
            <el-table-column prop="itemCount" label="志愿数" width="90" />
            <el-table-column prop="score" label="分数" width="90" />
            <el-table-column prop="rankNo" label="位次" width="100" />
            <el-table-column prop="createdAt" label="创建时间" width="170" />
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button link type="primary" @click="viewChildPlan(row)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!childPlans.length" description="考生还没有保存志愿方案" :image-size="70" />
        </template>
        <el-alert style="margin-top: 12px" type="info" :closable="false" show-icon
                  title="家长账号仅可查看，不能修改考生的志愿内容" />
      </div>


      <el-dialog v-model="childPlanVisible" :title="childPlan?.plan?.name" width="900px">
        <el-table :data="childPlan?.items || []" size="small" border max-height="480">
          <el-table-column prop="sortNo" label="序号" width="60" />
          <el-table-column prop="levelTag" label="档次" width="70" />
          <el-table-column prop="collegeName" label="院校" min-width="160" />
          <el-table-column prop="majorName" label="专业" min-width="150" />
          <el-table-column prop="province" label="省份" width="80" />
          <el-table-column prop="level" label="层次" width="80" />
        </el-table>
      </el-dialog>
    </template>

    <!-- 教师：进度 + 统计 -->
    <template v-if="role === 'teacher'">
      <el-row :gutter="14" style="margin-top: 14px">
        <el-col :xs="12" :sm="6" v-for="s in statCards" :key="s.label">
          <div class="stat">
            <div class="stat-value">{{ s.value }}</div>
            <div class="stat-label">{{ s.label }}</div>
          </div>
        </el-col>
      </el-row>
      <div class="panel" style="margin-top: 14px">
        <div class="panel-head">
          <span class="panel-title">学生填报进度</span>
          <span class="muted">共 {{ students.length }} 人</span>
        </div>
        <el-table :data="students" size="small" border>
          <el-table-column prop="name" label="学生" width="120" />
          <el-table-column prop="className" label="班级" width="120" />
          <el-table-column prop="score" label="分数" width="80" />
          <el-table-column prop="rankNo" label="位次" width="100" />
          <el-table-column prop="subjects" label="选科" min-width="130" show-overflow-tooltip />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="row.submitted ? 'success' : 'info'" size="small">
                {{ row.submitted ? '已填报' : '未填报' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="planCount" label="方案数" width="90" />
          <el-table-column prop="lastPlanTime" label="最近提交" width="170" />
          <el-table-column label="操作" width="110">
            <template #default="{ row }">
              <el-button link type="primary" :disabled="!row.submitted" @click="viewStudentPlans(row)">
                查看志愿
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <el-dialog v-model="teacherPlanVisible" :title="teacherPlanTitle" width="900px">
        <el-radio-group v-model="teacherPlanId" size="small" style="margin-bottom: 10px" @change="loadTeacherPlan">
          <el-radio-button v-for="pl in teacherPlans" :key="pl.id" :value="pl.id">{{ pl.name }}</el-radio-button>
        </el-radio-group>
        <el-table :data="teacherPlan?.items || []" size="small" border max-height="460">
          <el-table-column prop="sortNo" label="序号" width="60" />
          <el-table-column prop="levelTag" label="档次" width="70" />
          <el-table-column prop="collegeName" label="院校" min-width="160" />
          <el-table-column prop="majorName" label="专业" min-width="150" />
          <el-table-column prop="province" label="省份" width="80" />
          <el-table-column prop="level" label="层次" width="80" />
        </el-table>
      </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '../api/request'

const route = useRoute()
const router = useRouter()

const role = computed(() => route.meta.role || 'student')
const loading = ref(false)
const summary = ref({})
const child = ref(null)
const childPlans = ref([])
const students = ref([])
const stats = ref({})
const childPlan = ref(null)
const childPlanVisible = ref(false)
const teacherPlan = ref(null)
const teacherPlans = ref([])
const teacherPlanId = ref(null)
const teacherPlanVisible = ref(false)
const teacherPlanTitle = ref('')

const HERO = {
  student: {
    title: '我是考生',
    desc: '填报志愿、查位次、做测评，这里是你的主入口',
    bg: 'linear-gradient(120deg,#1d2b53,#2f3f7a 55%,#43336e)',
    icon: `<svg viewBox="0 0 80 80"><circle cx="40" cy="28" r="16" fill="#ffd7a8"/><path d="M24 24c0-10 7-16 16-16s16 6 16 16c0 4-4 5-5 1-2-4-6-6-11-6s-9 2-11 6c-1 4-5 3-5-1z" fill="#3b4a68"/><rect x="20" y="48" width="40" height="26" rx="8" fill="#4f6ef7"/></svg>`
  },
  parent: {
    title: '我是家长',
    desc: '看政策、比院校、查宿舍，陪孩子一起做决定',
    bg: 'linear-gradient(120deg,#0e5a48,#12b886 60%,#37d39a)',
    icon: `<svg viewBox="0 0 80 80"><circle cx="30" cy="30" r="14" fill="#ffd7a8"/><path d="M18 27c0-8 6-13 12-13s12 5 12 13c0 4-3 4-4 1-2-3-5-5-8-5s-6 2-8 5c-1 3-4 3-4-1z" fill="#5b4636"/><rect x="16" y="46" width="28" height="24" rx="7" fill="#0e7a5f"/><circle cx="56" cy="42" r="11" fill="#ffd7a8"/><rect x="45" y="55" width="22" height="16" rx="6" fill="#37d39a"/></svg>`
  },
  teacher: {
    title: '我是教师',
    desc: '掌握班级填报进度，用数据指导学生',
    bg: 'linear-gradient(120deg,#7a3f0e,#ff9f43 60%,#ffc078)',
    icon: `<svg viewBox="0 0 80 80"><circle cx="40" cy="28" r="15" fill="#ffd7a8"/><path d="M25 24c0-9 7-15 15-15s15 6 15 15c0 4-4 5-5 1-2-4-6-6-10-6s-8 2-10 6c-1 4-5 3-5-1z" fill="#2f3f7a"/><rect x="20" y="48" width="40" height="24" rx="8" fill="#e8892b"/><rect x="28" y="56" width="24" height="3" rx="1.5" fill="#fff3e0"/><rect x="28" y="63" width="16" height="3" rx="1.5" fill="#fff3e0"/></svg>`
  }
}

const hero = computed(() => HERO[role.value] || HERO.student)

const STUDENT_CARDS = [
  { title: '志愿填报', desc: '进入本年志愿填报流程，新增/修改/提交', icon: 'EditPen', color: '#4f6ef7', path: '/volunteer' },
  { title: '一分一档查询', desc: '按分数或位次查一分一档表', icon: 'DataAnalysis', color: '#12b886', path: '/policy/rank' },
  { title: '院校专业检索', desc: '按院校、专业、地区、选科检索', icon: 'School', color: '#5c7cfa', path: '/college' },
  { title: '志愿模拟', desc: '模拟填报与投档，查看模拟结果', icon: 'Monitor', color: '#7c5cff', path: '/volunteer' },
  { title: '冲稳保推荐', desc: '按成绩与位次给出三档推荐', icon: 'MagicStick', color: '#ff9f43', path: '/volunteer' },
  { title: '志愿草稿管理', desc: '草稿保存、编辑、删除与多方案', icon: 'Files', color: '#f56c6c', path: '/volunteer' },
  { title: '成绩位次查询', desc: '查看本人成绩位次并关联推荐', icon: 'TrendCharts', color: '#20c997', path: '/profile' },
  { title: '个性分析测评', desc: '12 题了解性格与适配专业', icon: 'Compass', color: '#845ef7', path: '/assessment' }
]

const PARENT_CARDS = [
  { title: '志愿政策解读', desc: '本年度招生录取政策与批次规则', icon: 'Document', color: '#12b886', path: '/policy' },
  { title: '院校宿舍与就业', desc: '住宿条件、就业去向与质量', icon: 'House', color: '#4f6ef7', path: '/college' },
  { title: '志愿风险提示', desc: '退档、滑档、专业受限风险说明', icon: 'Warning', color: '#f56c6c', path: '/ai' },
  { title: '志愿方案查看', desc: '只读查看孩子的已保存方案', icon: 'View', color: '#ff9f43', action: 'child' },
  { title: '历年分数线查询', desc: '按院校、专业、年份查分数线位次', icon: 'TrendCharts', color: '#7c5cff', path: '/college' }
]

const TEACHER_CARDS = [
  { title: '学生志愿进度', desc: '查看所带学生填报完成情况', icon: 'User', color: '#ff9f43', action: 'scroll-students' },
  { title: '院校投档数据分析', desc: '按院校查看投档分数、位次与计划', icon: 'TrendCharts', color: '#4f6ef7', path: '/college' },
  { title: '批量查看学生志愿', desc: '按班级或名单批量查看填报情况', icon: 'Files', color: '#12b886', action: 'scroll-students' },
  { title: '填报统计报表', desc: '填报率、批次与院校分布统计', icon: 'DataLine', color: '#7c5cff', action: 'scroll-stats' }
]

const cards = computed(() =>
  role.value === 'student' ? STUDENT_CARDS : role.value === 'parent' ? PARENT_CARDS : TEACHER_CARDS
)

const statCards = computed(() => [
  { label: '学生总数', value: stats.value.total ?? 0 },
  { label: '已填报', value: stats.value.submitted ?? 0 },
  { label: '填报率', value: (stats.value.rate ?? 0) + '%' },
  { label: '平均分', value: stats.value.avgScore ?? 0 }
])

function firstLine(t) {
  return String(t || '').split('\n').pop()
}

function go(c) {
  if (c.path) {
    router.push(c.path)
  } else if (c.action === 'child') {
    document.querySelector('.panel')?.scrollIntoView({ behavior: 'smooth' })
  } else {
    document.querySelector('.panel')?.scrollIntoView({ behavior: 'smooth' })
  }
}

async function viewStudentPlans(row) {
  teacherPlans.value = row.plans || []
  if (!teacherPlans.value.length) return
  teacherPlanTitle.value = `${row.name} 的志愿方案`
  teacherPlanId.value = teacherPlans.value[0].id
  await loadTeacherPlan()
  teacherPlanVisible.value = true
}

async function loadTeacherPlan() {
  const res = await request.get('/role/teacher/plan', { params: { planId: teacherPlanId.value } })
  teacherPlan.value = res.data
}

async function viewChildPlan(row) {
  const res = await request.get('/role/parent/plan', { params: { planId: row.id } })
  childPlan.value = res.data
  childPlanVisible.value = true
}

onMounted(async () => {
  loading.value = true
  try {
    if (role.value === 'student') {
      const res = await request.get('/role/student/summary')
      summary.value = res.data || {}
    } else if (role.value === 'parent') {
      const res = await request.get('/role/parent/child')
      child.value = res.data?.child || null
      childPlans.value = res.data?.plans || []
    } else {
      const [s, st] = await Promise.all([
        request.get('/role/teacher/students'),
        request.get('/role/teacher/stats')
      ])
      students.value = s.data || []
      stats.value = st.data || {}
    }
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.role-page {
  max-width: 1200px;
  margin: 0 auto;
}

.role-hero {
  border-radius: 18px;
  padding: 28px 32px;
  color: #fff;
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.hero-icon {
  width: 80px;
  height: 80px;
  flex: none;
}

.hero-text h1 {
  margin: 0 0 6px;
  font-size: 26px;
}

.hero-text p {
  margin: 0;
  color: rgba(255, 255, 255, 0.78);
  font-size: 13px;
}

.hero-side {
  margin-left: auto;
  text-align: right;
}

.side-num {
  font-size: 34px;
  font-weight: 700;
}

.side-num span {
  font-size: 13px;
  font-weight: 400;
  margin-left: 4px;
  color: rgba(255, 255, 255, 0.75);
}

.side-sub {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.72);
}

.cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-top: 16px;
}

.card {
  position: relative;
  background: var(--panel);
  border-radius: 14px;
  padding: 18px 18px 20px;
  cursor: pointer;
  border: 1px solid var(--border);
  transition: transform 0.2s, box-shadow 0.2s;
}

.card:hover {
  transform: translateY(-3px);
  box-shadow: 0 12px 26px rgba(31, 45, 61, 0.12);
}

.card-icon {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 12px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text);
  margin-bottom: 4px;
}

.card-desc {
  font-size: 12px;
  color: var(--text-3);
  line-height: 1.6;
}

.card-arrow {
  position: absolute;
  right: 16px;
  top: 18px;
  color: var(--text-3);
}

.panel {
  background: var(--panel);
  border-radius: 14px;
  padding: 16px 18px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.panel-title {
  font-weight: 600;
  color: var(--text);
}

.type-line {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.type-code {
  background: color-mix(in srgb, var(--primary) 12%, var(--panel));
  color: var(--primary);
  font-weight: 700;
  padding: 4px 10px;
  border-radius: 8px;
  font-size: 13px;
}

.type-name {
  font-weight: 600;
  color: var(--text);
}

.type-desc {
  font-size: 13px;
  color: var(--text-2);
  line-height: 1.7;
}

.stat {
  background: var(--panel);
  border-radius: 14px;
  padding: 18px;
  text-align: center;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  color: var(--primary);
}

.stat-label {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 4px;
}

@media (max-width: 1100px) {
  .cards { grid-template-columns: repeat(2, 1fr); }
}
</style>
