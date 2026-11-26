<template>
  <div class="assess-page">
    <!-- 未开始 -->
    <div v-if="stage === 'intro'" class="intro-card">
      <div class="intro-left">
        <div class="badge">性格 · 兴趣测评</div>
        <h1>考生个性分析</h1>
        <p>
          通过 12 道单选题了解你的性格倾向与做事风格，并给出适配的专业方向参考。
          测评不涉及分数与位次，只关注你是谁、喜欢什么。
        </p>
        <ul class="points">
          <li><el-icon><Timer /></el-icon> 约 3 分钟，12 道单选题</li>
          <li><el-icon><Compass /></el-icon> 四个维度：能量来源、信息获取、决策方式、生活态度</li>
          <li><el-icon><Opportunity /></el-icon> 生成性格报告 + 专业方向推荐</li>
        </ul>
        <el-button type="primary" size="large" round @click="start">
          开始测评 <el-icon class="el-icon--right"><ArrowRight /></el-icon>
        </el-button>
        <div v-if="!logged" class="tip">开始测评需要先登录，用于保存你的答题记录与报告</div>
      </div>
      <div class="intro-art" v-html="art"></div>
    </div>

    <!-- 答题 -->
    <div v-else-if="stage === 'quiz'" class="quiz">
      <div class="quiz-head">
        <div>
          <div class="quiz-title">第 {{ answeredCount }} / {{ questions.length }} 题已作答</div>
          <div class="quiz-sub">请根据第一感觉选择，没有对错之分</div>
        </div>
        <el-progress :percentage="Math.round(answeredCount * 100 / questions.length)" :stroke-width="8"
                     style="width: 260px" />
      </div>

      <div v-for="(q, idx) in questions" :key="q.id" class="q-card" :class="{ done: answers[q.questionNo] }">
        <div class="q-title"><span class="q-no">{{ idx + 1 }}</span>{{ q.content }}</div>
        <div class="q-options">
          <div v-for="(opt, i) in q.optionList" :key="opt" class="q-option"
               :class="{ active: answers[q.questionNo] === letters[i] }"
               @click="answers[q.questionNo] = letters[i]">
            <span class="letter">{{ letters[i] }}</span>
            <span class="text">{{ opt.replace(/^[A-E]\s*/, '') }}</span>
          </div>
        </div>
      </div>

      <div class="quiz-foot">
        <el-button size="large" @click="stage = 'intro'">返回</el-button>
        <el-button type="primary" size="large" :loading="submitting"
                   :disabled="answeredCount < questions.length" @click="submit">
          提交并生成报告
        </el-button>
      </div>
    </div>

    <!-- 报告 -->
    <div v-else class="report">
      <div class="report-head">
        <div class="type-code">{{ result.typeCode }}</div>
        <div>
          <div class="type-name">{{ result.typeName }}</div>
          <div class="type-sub">测评时间：{{ result.createdAt }} · 仅作性格兴趣参考</div>
        </div>
        <el-button class="re-btn" @click="restart">重新测评</el-button>
      </div>

      <div class="dims">
        <div v-for="d in dimRows" :key="d.key" class="dim">
          <div class="dim-head">
            <span :class="{ active: d.pole === d.left }">{{ d.left }}</span>
            <b>{{ d.pole }}</b>
            <span :class="{ active: d.pole === d.right }">{{ d.right }}</span>
          </div>
          <div class="dim-track">
            <div class="dim-fill" :style="{ width: d.percent + '%', background: d.color }"></div>
          </div>
        </div>
      </div>

      <div class="blocks">
        <div class="block">
          <div class="block-title"><el-icon><User /></el-icon> 性格类型总结</div>
          <div class="block-body" v-html="nl2br(result.traitSummary)"></div>
        </div>
        <div class="block">
          <div class="block-title"><el-icon><Star /></el-icon> 个人偏好总结</div>
          <div class="block-body" v-html="nl2br(result.prefSummary)"></div>
        </div>
        <div class="block">
          <div class="block-title"><el-icon><Reading /></el-icon> 适配专业推荐</div>
          <div class="block-body" v-html="nl2br(result.majorSuggest)"></div>
        </div>
      </div>

      <el-alert type="warning" :closable="false" show-icon
                title="本测评仅为性格兴趣参考，志愿填报还需要结合院校信息、选科要求与分数位次综合考虑。" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '../api/request'
import { userStore } from '../store/user'

const router = useRouter()
const letters = ['A', 'B', 'C', 'D', 'E']

const stage = ref('intro')
const questions = ref([])
const answers = reactive({})
const submitting = ref(false)
const result = ref(null)
const history = ref([])

const logged = computed(() => !!userStore.token)
const answeredCount = computed(() => Object.keys(answers).length)

const art = `<svg viewBox="0 0 220 220">
  <circle cx="110" cy="110" r="96" fill="#eef2ff"/>
  <circle cx="110" cy="86" r="30" fill="#ffd7a8"/>
  <path d="M78 80c0-18 14-30 32-30s32 12 32 30c0 7-6 8-8 2-4-8-13-12-24-12s-20 4-24 12c-2 6-8 5-8-2z" fill="#2f3f7a"/>
  <rect x="72" y="122" width="76" height="60" rx="16" fill="#4f6ef7"/>
  <circle cx="164" cy="64" r="16" fill="#ffd04b"/>
  <text x="164" y="70" font-size="16" text-anchor="middle" fill="#5b3b00">?</text>
</svg>`

const dimRows = computed(() => {
  if (!result.value?.dimScores) return []
  const map = Object.fromEntries(result.value.dimScores.split(',').map((s) => s.split(':')))
  const meta = {
    EI: { left: '外倾', right: '内倾', max: 4, color: '#4f6ef7' },
    SN: { left: '实感', right: '直觉', max: 6, color: '#12b886' },
    TF: { left: '思考', right: '情感', max: 8, color: '#ff9f43' },
    JP: { left: '感知', right: '判断', max: 6, color: '#7c5cff' }
  }
  return Object.keys(meta).map((k) => {
    const score = Number(map[k] || 0)
    const m = meta[k]
    return {
      key: k,
      left: m.left,
      right: m.right,
      color: m.color,
      pole: score > 0 ? m.right : score < 0 ? m.left : '中性',
      percent: Math.min(100, Math.round(Math.abs(score) / m.max * 100))
    }
  })
})

function nl2br(t) {
  return String(t || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/\n/g, '<br/>')
}

async function loadQuestions() {
  const res = await request.get('/assessment/questions')
  questions.value = res.data || []
}

function start() {
  if (!logged.value) {
    ElMessage.warning('请先登录后再开始测评')
    router.push({ path: '/', query: { login: '1', redirect: '/assessment' } })
    return
  }
  Object.keys(answers).forEach((k) => delete answers[k])
  stage.value = 'quiz'
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function submit() {
  if (answeredCount.value < questions.value.length) {
    ElMessage.warning('还有题目没有作答')
    return
  }
  submitting.value = true
  try {
    const res = await request.post('/assessment/submit', { answers: { ...answers } })
    result.value = res.data
    stage.value = 'report'
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } finally {
    submitting.value = false
  }
}

function restart() {
  Object.keys(answers).forEach((k) => delete answers[k])
  stage.value = 'quiz'
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(async () => {
  await loadQuestions()
  if (logged.value) {
    const res = await request.get('/assessment/latest').catch(() => ({ data: null }))
    if (res.data) {
      result.value = res.data
      stage.value = 'report'
    }
  }
})
</script>

<style scoped>
.assess-page {
  max-width: 1000px;
  margin: 0 auto;
  padding: 20px;
}

/* 介绍 */
.intro-card {
  display: flex;
  gap: 30px;
  align-items: center;
  background: var(--panel);
  border-radius: 18px;
  padding: 36px 40px;
  box-shadow: 0 8px 30px rgba(31, 45, 61, 0.08);
}

.intro-left {
  flex: 1;
}

.badge {
  display: inline-block;
  font-size: 12px;
  color: var(--primary);
  background: color-mix(in srgb, var(--primary) 12%, var(--panel));
  padding: 4px 12px;
  border-radius: 20px;
  margin-bottom: 14px;
}

.intro-left h1 {
  font-size: 28px;
  margin: 0 0 12px;
  color: var(--text);
}

.intro-left p {
  color: var(--text-2);
  line-height: 1.9;
  font-size: 14px;
  margin: 0 0 18px;
}

.points {
  list-style: none;
  padding: 0;
  margin: 0 0 24px;
}

.points li {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--text-2);
  margin-bottom: 10px;
}

.points .el-icon {
  color: var(--primary);
}

.tip {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 10px;
}

.intro-art {
  width: 220px;
  flex: none;
}

/* 答题 */
.quiz-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: var(--panel);
  border-radius: 14px;
  padding: 16px 20px;
  margin-bottom: 14px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.quiz-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
}

.quiz-sub {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 2px;
}

.q-card {
  background: var(--panel);
  border-radius: 14px;
  padding: 18px 22px;
  margin-bottom: 12px;
  border: 1px solid var(--border);
  transition: border-color 0.2s;
}

.q-card.done {
  border-color: color-mix(in srgb, var(--primary) 40%, var(--border));
}

.q-title {
  font-size: 15px;
  color: var(--text);
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
  line-height: 1.6;
}

.q-no {
  width: 24px;
  height: 24px;
  flex: none;
  border-radius: 8px;
  background: color-mix(in srgb, var(--primary) 12%, var(--panel));
  color: var(--primary);
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.q-options {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.q-option {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: 10px;
  border: 1px solid var(--border);
  cursor: pointer;
  font-size: 13px;
  color: var(--text-2);
  transition: all 0.15s;
  background: var(--panel);
}

.q-option:hover {
  border-color: var(--primary);
}

.q-option.active {
  border-color: var(--primary);
  background: color-mix(in srgb, var(--primary) 10%, var(--panel));
  color: var(--primary);
}

.letter {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: color-mix(in srgb, var(--border) 80%, transparent);
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.q-option.active .letter {
  background: var(--primary);
  color: #fff;
}

.quiz-foot {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 10px 0 30px;
}

/* 报告 */
.report-head {
  background: linear-gradient(120deg, #1d2b53, #3b2f6e);
  border-radius: 18px;
  padding: 28px 32px;
  color: #fff;
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 16px;
}

.type-code {
  width: 92px;
  height: 92px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.16);
  font-size: 24px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  letter-spacing: 1px;
}

.type-name {
  font-size: 24px;
  font-weight: 700;
}

.type-sub {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
  margin-top: 6px;
}

.re-btn {
  margin-left: auto;
  background: rgba(255, 255, 255, 0.9);
  border: none;
  color: #2b3a67;
}

.dims {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
  margin-bottom: 16px;
}

.dim {
  background: var(--panel);
  border-radius: 12px;
  padding: 14px 18px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.dim-head {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-3);
  margin-bottom: 8px;
}

.dim-head b {
  color: var(--text);
  font-size: 12px;
  background: color-mix(in srgb, var(--primary) 12%, var(--panel));
  color: var(--primary);
  padding: 1px 10px;
  border-radius: 10px;
}

.dim-head .active {
  color: var(--text);
  font-weight: 600;
}

.dim-track {
  height: 8px;
  border-radius: 5px;
  background: color-mix(in srgb, var(--border) 80%, transparent);
  overflow: hidden;
}

.dim-fill {
  height: 100%;
  border-radius: 5px;
}

.blocks {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.block {
  background: var(--panel);
  border-radius: 14px;
  padding: 18px 22px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.block-title {
  font-weight: 600;
  color: var(--text);
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
}

.block-title .el-icon {
  color: var(--primary);
}

.block-body {
  font-size: 13px;
  line-height: 2;
  color: var(--text-2);
}

@media (max-width: 900px) {
  .intro-card { flex-direction: column; }
  .intro-art { width: 160px; }
  .dims { grid-template-columns: 1fr; }
}
</style>
