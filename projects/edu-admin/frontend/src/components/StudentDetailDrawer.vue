<template>
  <el-drawer v-model="visible" size="680px" :with-header="false" @closed="detail = null">
    <div v-loading="loading" class="detail-wrap">
      <template v-if="detail">
        <div class="detail-head">
          <div class="detail-avatar">{{ detail.student.name?.slice(0, 1) }}</div>
          <div class="detail-title">
            <div class="name-row">
              <h2>{{ detail.student.name }}</h2>
              <el-tag :type="statusType(detail.student.status)" effect="light">
                {{ detail.student.status || '在读' }}
              </el-tag>
            </div>
            <p>
              <span class="mono">{{ detail.student.studentNo }}</span>
              <span class="sep">·</span>
              {{ detail.student.className || '未分班' }}
              <span class="sep">·</span>
              {{ detail.student.major }}
            </p>
          </div>
          <el-button class="ml-auto" :icon="'Edit'" @click="$emit('edit', detail.student)">编辑资料</el-button>
        </div>

        <div class="detail-stats">
          <div class="mini-stat">
            <div class="label">平均绩点 GPA</div>
            <div class="value">{{ Number(detail.gpa || 0).toFixed(2) }}</div>
          </div>
          <div class="mini-stat">
            <div class="label">平均成绩</div>
            <div class="value">{{ Number(detail.avgScore || 0).toFixed(1) }}<small> 分</small></div>
          </div>
          <div class="mini-stat">
            <div class="label">已修学分</div>
            <div class="value">{{ Number(detail.passedCredit || 0).toFixed(1) }}<small> / {{ Number(detail.totalCredit || 0).toFixed(1) }}</small></div>
          </div>
        </div>

        <div class="detail-section">
          <h3>基础信息</h3>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="性别">{{ detail.student.gender || '-' }}</el-descriptions-item>
            <el-descriptions-item label="年龄">{{ detail.student.age ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ detail.student.phone || '-' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">{{ detail.student.email || '-' }}</el-descriptions-item>
            <el-descriptions-item label="入学日期">{{ detail.student.admissionDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="出生日期">{{ detail.student.birthday || '-' }}</el-descriptions-item>
            <el-descriptions-item label="家庭住址" :span="2">{{ detail.student.address || '-' }}</el-descriptions-item>
            <el-descriptions-item label="备注" :span="2">{{ detail.student.remark || '-' }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="detail-section">
          <h3>
            成绩单
            <small>共 {{ detail.courseCount }} 门课程</small>
          </h3>
          <el-table :data="detail.scores" size="small" stripe empty-text="暂无成绩记录">
            <el-table-column prop="courseName" label="课程" min-width="150" />
            <el-table-column prop="credit" label="学分" width="70" align="center" />
            <el-table-column prop="score" label="成绩" width="80" align="center">
              <template #default="{ row }">
                <span class="grade-pill" :class="gradeClass(row.score)">{{ Number(row.score).toFixed(1) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="grade" label="等级" width="86" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="gradeTagType(row.score)">{{ row.grade }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="semester" label="学期" width="120" />
          </el-table>
        </div>
      </template>
    </div>
  </el-drawer>
</template>

<script setup>
import { ref } from 'vue'
import { studentApi } from '../api'
import { gradeClass } from '../utils'

defineEmits(['edit'])

const visible = ref(false)
const loading = ref(false)
const detail = ref(null)

const statusType = (status) =>
  ({ 在读: 'success', 休学: 'warning', 毕业: 'info', 退学: 'danger' })[status] || 'info'

const gradeTagType = (score) => {
  const value = Number(score)
  if (value >= 90) return 'success'
  if (value >= 80) return 'primary'
  if (value >= 60) return 'warning'
  return 'danger'
}

async function open(id) {
  visible.value = true
  loading.value = true
  detail.value = null
  try {
    const result = await studentApi.detail(id)
    detail.value = result.data
  } finally {
    loading.value = false
  }
}

function close() {
  visible.value = false
}

defineExpose({ open, close })
</script>

<style scoped>
.detail-wrap { padding: 4px 6px 20px; }
.detail-head { display: flex; align-items: center; gap: 14px; padding-bottom: 18px; border-bottom: 1px dashed #e8eef7; }
.detail-avatar {
  width: 58px; height: 58px; border-radius: 16px; display: grid; place-items: center;
  color: #fff; font-size: 24px; font-weight: 800;
  background: linear-gradient(145deg, #2f6fed, #6ba2ff);
  box-shadow: 0 10px 22px rgba(47, 111, 237, 0.26);
}
.detail-title h2 { margin: 0; font-size: 21px; }
.name-row { display: flex; align-items: center; gap: 10px; }
.detail-title p { margin: 5px 0 0; color: #7f8fa6; font-size: 12px; }
.sep { margin: 0 6px; color: #c9d4e3; }
.detail-stats { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin: 18px 0; }
.detail-section { margin-top: 20px; }
.detail-section h3 { font-size: 14px; margin: 0 0 12px; font-weight: 700; }
.detail-section h3 small { font-weight: 400; color: #93a2b5; margin-left: 8px; font-size: 11px; }
</style>
