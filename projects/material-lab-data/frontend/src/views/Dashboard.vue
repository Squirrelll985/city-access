<template>
  <div class="dash">
    <div class="hero">
      <div class="hero-text">
        <h1>工作台</h1>
        <p>{{ greeting }}，<strong>{{ store.profile?.realName || store.profile?.username }}</strong></p>
        <p class="muted">当前角色：<el-tag type="success" size="small" effect="light">{{ rolesText }}</el-tag></p>
      </div>
      <div class="hero-deco" aria-hidden="true" />
    </div>

    <el-row :gutter="16" class="cards">
      <el-col v-if="store.hasRole('EXPERIMENTER')" :xs="24" :sm="8">
        <el-card class="feature-card" shadow="hover" @click="$router.push('/projects')">
          <el-icon class="fc-icon" color="#0d9488"><FolderOpened /></el-icon>
          <h3>实验项目</h3>
          <p>录入数据、导入 Excel、图表分析与报告</p>
        </el-card>
      </el-col>
      <el-col v-if="store.hasRole('EXPERIMENTER')" :xs="24" :sm="8">
        <el-card class="feature-card" shadow="hover" @click="$router.push('/reports').catch(() => {})">
          <el-icon class="fc-icon" color="#0891b2"><Document /></el-icon>
          <h3>实验报告</h3>
          <p>由数据生成初稿，在线编辑与提交审核</p>
        </el-card>
      </el-col>
      <el-col v-if="store.hasRole('AUDITOR')" :xs="24" :sm="8">
        <el-card class="feature-card" shadow="hover" @click="$router.push('/audit/projects').catch(() => {})">
          <el-icon class="fc-icon" color="#059669"><CircleCheck /></el-icon>
          <h3>待审队列</h3>
          <p>项目与报告审核、异常数据标记</p>
        </el-card>
      </el-col>
      <el-col v-if="store.hasRole('ADMIN')" :xs="24" :sm="8">
        <el-card class="feature-card" shadow="hover" @click="$router.push('/admin/dashboard').catch(() => {})">
          <el-icon class="fc-icon" color="#0d9488"><TrendCharts /></el-icon>
          <h3>数据看板</h3>
          <p>用户与项目报告统计、图表总览</p>
        </el-card>
      </el-col>
      <el-col v-if="store.hasRole('ADMIN')" :xs="24" :sm="8">
        <el-card class="feature-card" shadow="hover" @click="$router.push('/admin/users').catch(() => {})">
          <el-icon class="fc-icon" color="#4f46e5"><Setting /></el-icon>
          <h3>系统管理</h3>
          <p>用户、实验类型、备份与日志</p>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card class="feature-card muted-card" shadow="hover" @click="$router.push('/profile').catch(() => {})">
          <el-icon class="fc-icon" color="#64748b"><User /></el-icon>
          <h3>个人中心</h3>
          <p>资料维护与密码修改</p>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="tips" shadow="never">
      <template #header>
        <span class="tips-head"><el-icon><Opportunity /></el-icon> 演示数据说明</span>
      </template>
      <p class="tip-line"><strong>exp</strong> 账号下已预置若干 <code>DEMO-</code> 开头的项目与实验数据（首次启动自动写入）。可在「实验项目」中打开 <code>DEMO-PRJ-001</code> 等查看。</p>
      <p v-if="store.hasRole('EXPERIMENTER')" class="tip-line">建议流程：项目 → 数据（或分析/报告）→ 提交审核。</p>
      <p v-if="store.hasRole('AUDITOR')" class="tip-line">使用 <strong>audit</strong> 查看待审项目与报告。</p>
    </el-card>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useUserStore } from '@/stores/user'
import { FolderOpened, Document, CircleCheck, Setting, User, Opportunity, TrendCharts } from '@element-plus/icons-vue'

const store = useUserStore()

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 12) return '上午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const rolesText = computed(() => store.roles?.join('、') || '—')
</script>

<style scoped>
.dash {
  padding-bottom: 24px;
}

.hero {
  position: relative;
  border-radius: 16px;
  padding: 28px 32px;
  margin-bottom: 20px;
  background: linear-gradient(120deg, #0f766e 0%, #0e7490 45%, #155e75 100%);
  color: #f8fafc;
  overflow: hidden;
}

.hero h1 {
  margin: 0 0 8px;
  font-size: 1.75rem;
  font-weight: 700;
}

.hero-text p {
  margin: 6px 0;
  font-size: 15px;
  opacity: 0.95;
}

.muted {
  opacity: 0.85 !important;
  font-size: 14px !important;
}

.hero-deco {
  position: absolute;
  right: -40px;
  top: -40px;
  width: 200px;
  height: 200px;
  border-radius: 50%;
  background: rgba(94, 234, 212, 0.15);
  pointer-events: none;
}

.cards {
  margin-bottom: 20px;
}

.feature-card {
  cursor: pointer;
  height: 100%;
  min-height: 140px;
  margin-bottom: 16px;
  border-radius: 14px !important;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.feature-card:hover {
  transform: translateY(-3px);
}

.fc-icon {
  font-size: 32px;
  margin-bottom: 12px;
}

.feature-card h3 {
  margin: 0 0 8px;
  font-size: 16px;
  color: #0f172a;
}

.feature-card p {
  margin: 0;
  font-size: 13px;
  color: #64748b;
  line-height: 1.5;
}

.muted-card {
  border-style: dashed !important;
}

.tips {
  border-radius: 14px !important;
}

.tips-head {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #0f172a;
}

.tip-line {
  margin: 0 0 10px;
  font-size: 14px;
  color: #475569;
  line-height: 1.65;
}

.tip-line:last-child {
  margin-bottom: 0;
}

.tip-line code {
  padding: 2px 8px;
  border-radius: 6px;
  background: rgba(13, 148, 136, 0.12);
  color: #0f766e;
  font-size: 13px;
}
</style>
