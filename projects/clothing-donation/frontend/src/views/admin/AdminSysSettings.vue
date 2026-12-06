<template>
  <div class="wrap" v-loading="loading">
    <el-row :gutter="16" class="mb">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never" class="stat">
          <div class="k">总用户数</div>
          <div class="v">{{ stats.users ?? 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never" class="stat">
          <div class="k">待审核捐赠</div>
          <div class="v">{{ stats.donationsPending ?? 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never" class="stat">
          <div class="k">可匹配衣物</div>
          <div class="v">{{ stats.donationsApproved ?? 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never" class="stat">
          <div class="k">待匹配需求</div>
          <div class="v">{{ stats.demandsPending ?? 0 }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <template #header>系统设置</template>
      <el-form :model="form" label-width="120px" style="max-width: 760px">
        <el-form-item label="系统名称">
          <el-input v-model="form.siteName" placeholder="显示在系统页面中的名称" />
        </el-form-item>
        <el-form-item label="客服手机号">
          <el-input v-model="form.supportPhone" placeholder="例如：138xxxx8888" />
        </el-form-item>
        <el-form-item label="客服邮箱">
          <el-input v-model="form.supportEmail" placeholder="例如：service@example.com" />
        </el-form-item>
        <el-form-item label="首页公告">
          <el-input v-model="form.noticeText" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="审核提示语">
          <el-input v-model="form.donationReviewHint" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="开放注册">
          <el-switch v-model="form.allowRegister" />
        </el-form-item>
        <el-form-item label="启用积分兑换">
          <el-switch v-model="form.enablePointsMall" />
        </el-form-item>
        <el-divider content-position="left">积分有效期策略</el-divider>
        <el-form-item label="启用到期清零">
          <el-switch v-model="form.pointsExpiryEnabled" />
          <span class="hint">关闭后系统仍记录批次，但定时任务不会自动扣减到期积分。</span>
        </el-form-item>
        <el-form-item label="有效期（月）">
          <el-input-number v-model="form.pointsValidityMonths" :min="1" :max="120" :step="1" />
          <span class="hint">自积分发放日起计算，到期未使用部分每日凌晨清零。</span>
        </el-form-item>
        <el-form-item label="到期提醒（天）">
          <el-input-number v-model="form.pointsRemindDaysBefore" :min="1" :max="365" :step="1" />
          <span class="hint">在积分失效前若干天，向用户展示提醒（个人中心积分兑换页）。</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存设置</el-button>
          <el-button @click="load">重新读取</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const loading = ref(true);
const saving = ref(false);
const stats = reactive({});
const form = reactive({
  siteName: '',
  supportPhone: '',
  supportEmail: '',
  noticeText: '',
  donationReviewHint: '',
  allowRegister: true,
  enablePointsMall: true,
  pointsValidityMonths: 12,
  pointsRemindDaysBefore: 30,
  pointsExpiryEnabled: true,
});

async function load() {
  loading.value = true;
  try {
    const [{ data: settingData }, { data: statData }] = await Promise.all([
      http.get('/api/admin/sys-settings'),
      http.get('/api/admin/stats'),
    ]);
    Object.assign(form, settingData || {});
    Object.assign(stats, statData || {});
  } finally {
    loading.value = false;
  }
}

async function save() {
  saving.value = true;
  try {
    const { data } = await http.put('/api/admin/sys-settings', { ...form });
    Object.assign(form, data || {});
    ElMessage.success('系统设置已保存');
  } catch (e) {
    ElMessage.error(e.message || '保存失败');
  } finally {
    saving.value = false;
  }
}

onMounted(load);
</script>

<style scoped>
.wrap {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.mb {
  margin-bottom: 2px;
}
.stat .k {
  color: #94a3b8;
  font-size: 13px;
}
.stat .v {
  margin-top: 6px;
  color: #0f172a;
  font-size: 28px;
  line-height: 1.1;
  font-weight: 700;
}
.hint {
  margin-left: 12px;
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.5;
}
</style>
