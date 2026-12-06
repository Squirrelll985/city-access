<template>
  <el-card shadow="never" class="card">
    <el-tabs v-model="tab">
      <el-tab-pane label="个人资料" name="profile">
        <p class="rule-tip">完善联系方式便于志愿者与您核对捐赠信息，可上传头像作为个人展示。</p>
        <el-form :model="form" label-width="96px" class="form" style="max-width: 560px">
          <el-form-item label="头像">
            <div class="avatar-wrap">
              <el-avatar v-if="form.avatarUrl" :src="form.avatarUrl" :size="64" class="avatar-img" />
              <span v-else class="ava">❤️</span>
              <el-upload :http-request="uploadAvatar" :show-file-list="false" accept="image/*">
                <el-button size="small">上传头像</el-button>
              </el-upload>
            </div>
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="form.nickname" placeholder="展示名称" />
          </el-form-item>
          <el-form-item label="真实姓名">
            <el-input v-model="form.realName" placeholder="可选" />
          </el-form-item>
          <el-form-item label="账号">
            <el-input v-model="form.username" disabled />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" maxlength="11" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" />
          </el-form-item>
          <el-form-item label="性别">
            <el-radio-group v-model="form.gender">
              <el-radio label="男">男</el-radio>
              <el-radio label="女">女</el-radio>
              <el-radio label="未知">未知</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="auth.role === 'RECIPIENT'" label="机构">
            <el-input v-model="form.orgName" disabled />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="saveProfile">保存</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>

      <el-tab-pane v-if="auth.role === 'USER'" label="积分兑换" name="points">
        <el-alert
          v-if="expiring.expiryEnabled && expiring.pointsInRemindWindow > 0"
          type="warning"
          :closable="false"
          show-icon
          class="exp-alert"
        >
          <template #title>
            积分即将到期提醒
          </template>
          您当前有 <b>{{ expiring.pointsInRemindWindow }}</b> 积分将在
          <b>{{ expiring.nearestExpireAt ? String(expiring.nearestExpireAt).slice(0, 10) : '—' }}</b>
          前失效（系统将在失效前约 {{ expiring.remindDays }} 日开始提示）。请尽快兑换礼品，避免积分清零。
        </el-alert>
        <div class="points-hero">
          <div class="bal">
            <div class="lbl">我的公益积分</div>
            <div class="num">{{ pointsBalance }}</div>
          </div>
          <div class="side">
            <div class="rule">
              每成功登记 <b>1 件</b> 衣物并通过管理员审核，可获得
              <b>{{ pointsPerItem }}</b> 积分（按登记件数累计）。积分自发放日起
              <b>{{ pointsValidityMonths }}</b> 个自然月内有效，逾期未兑换使用的部分将按规则自动清零；您可在下方兑换礼品。兑完即止的品以库存为准。
            </div>
          </div>
        </div>

        <h4 class="sec-title">礼品兑换</h4>
        <el-row :gutter="16" v-loading="loadingMall">
          <el-col v-for="it in catalog" :key="it.id" :xs="24" :sm="12" :md="8" class="mb">
            <el-card shadow="hover" class="gift-card">
              <div v-if="it.imageUrl" class="gift-img-wrap">
                <el-image :src="it.imageUrl" fit="cover" class="gift-img" :preview-src-list="[it.imageUrl]" preview-teleported />
              </div>
              <div v-else class="gift-img-wrap placeholder">
                <span class="ph-text">礼品图</span>
              </div>
              <div class="gift-name">{{ it.name }}</div>
              <p class="gift-desc">{{ it.description || '—' }}</p>
              <div class="gift-foot">
                <span class="cost">
                  <b>{{ it.costPoints }}</b> 积分
                </span>
                <span v-if="it.stock != null" class="stock">剩 {{ it.stock }} 份</span>
                <span v-else class="stock muted">不限库存</span>
              </div>
              <el-button
                type="primary"
                class="go"
                :disabled="pointsBalance < it.costPoints || (it.stock != null && it.stock <= 0)"
                @click="doRedeem(it)"
              >
                {{ pointsBalance < it.costPoints ? '积分不足' : '立即兑换' }}
              </el-button>
            </el-card>
          </el-col>
        </el-row>

        <h4 class="sec-title">积分明细</h4>
        <el-table :data="ledger" size="small" border max-height="280">
          <el-table-column prop="summary" label="说明" min-width="160" />
          <el-table-column label="变动" width="100">
            <template #default="{ row }">
              <span :class="row.delta > 0 ? 'up' : 'down'">
                {{ row.delta > 0 ? '+' : '' }}{{ row.delta }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="时间" width="170" />
        </el-table>

        <h4 class="sec-title">兑换记录</h4>
        <el-table :data="redemptions" size="small" border max-height="240">
          <el-table-column prop="itemName" label="礼品" min-width="140" />
          <el-table-column prop="pointsSpent" label="消耗积分" width="100" />
          <el-table-column prop="createTime" label="时间" width="170" />
        </el-table>
      </el-tab-pane>

      <el-tab-pane v-if="auth.role === 'RECIPIENT'" label="积分说明" name="points-hint">
        <el-alert
          type="info"
          :closable="false"
          show-icon
          title="受赠机构账号不参与积分获取与兑换。"
          description="积分活动仅面向参与衣物捐赠的用户。您可在此页维护机构侧联系信息。"
        />
      </el-tab-pane>

      <el-tab-pane label="安全设置" name="security">
        <el-form :model="pwdForm" label-width="110px" style="max-width: 520px">
          <el-form-item label="旧密码">
            <el-input v-model="pwdForm.oldPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="pwdForm.newPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="确认新密码">
            <el-input v-model="pwdForm.confirmPassword" type="password" show-password />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="pwdSaving" @click="changePassword">修改密码</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import http from '../../api/http';
import { useAuthStore } from '../../stores/auth';

const auth = useAuthStore();
const expiring = reactive({
  expiryEnabled: true,
  remindDays: 30,
  pointsInRemindWindow: 0,
  nearestExpireAt: null,
});
const tab = ref('profile');
const saving = ref(false);
const loadingMall = ref(false);
const pwdSaving = ref(false);
const pointsBalance = ref(0);
const pointsPerItem = ref(10);
const pointsValidityMonths = ref(12);
const catalog = ref([]);
const ledger = ref([]);
const redemptions = ref([]);
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
});

const form = reactive({
  username: '',
  nickname: '',
  realName: '',
  phone: '',
  email: '',
  gender: '未知',
  orgName: '',
  avatarUrl: '',
});

async function loadMe() {
  const { data } = await http.get('/api/auth/me');
  if (data) {
    form.username = data.username || '';
    form.nickname = data.nickname || '';
    form.realName = data.realName || '';
    form.phone = data.phone || '';
    form.email = data.email || '';
    form.gender = data.gender || '未知';
    form.orgName = data.orgName || '';
    form.avatarUrl = data.avatarUrl || '';
    if (data.pointsBalance != null) pointsBalance.value = data.pointsBalance;
  }
}

async function loadMall() {
  if (auth.role !== 'USER') return;
  loadingMall.value = true;
  try {
    const [{ data: items }, { data: mine }] = await Promise.all([
      http.get('/api/points/catalog'),
      http.get('/api/points/mine'),
    ]);
    catalog.value = items || [];
    if (mine) {
      pointsBalance.value = mine.pointsBalance ?? 0;
      pointsPerItem.value = mine.pointsPerItem ?? 10;
      pointsValidityMonths.value = mine.pointsValidityMonths ?? 12;
      ledger.value = mine.ledger || [];
      redemptions.value = mine.redemptions || [];
      if (mine.expiring) {
        Object.assign(expiring, mine.expiring);
      }
    }
  } finally {
    loadingMall.value = false;
  }
}

watch(tab, (v) => {
  if (v === 'points') loadMall();
});

onMounted(async () => {
  await loadMe();
  if (auth.role === 'USER') await loadMall();
});

async function saveProfile() {
  saving.value = true;
  try {
    const { data } = await http.patch('/api/auth/profile', {
      realName: form.realName,
      nickname: form.nickname,
      phone: form.phone,
      email: form.email,
      gender: form.gender,
      avatarUrl: form.avatarUrl,
    });
    ElMessage.success('已保存');
    if (data?.pointsBalance != null) pointsBalance.value = data.pointsBalance;
    auth.setSession(auth.token, { ...auth.user, ...data });
  } catch (e) {
    ElMessage.error(e.message || '保存失败');
  } finally {
    saving.value = false;
  }
}

async function doRedeem(it) {
  try {
    await ElMessageBox.confirm(
      `将消耗 ${it.costPoints} 积分兑换「${it.name}」，是否确认？`,
      '确认兑换',
      { type: 'warning' },
    );
    const { data } = await http.post('/api/points/redeem/' + it.id);
    ElMessage.success('兑换成功，请按礼品说明领取或留意邮箱');
    pointsBalance.value = data?.pointsBalance ?? pointsBalance.value;
    await loadMall();
    await loadMe();
    auth.setSession(auth.token, { ...auth.user, pointsBalance: pointsBalance.value });
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '兑换失败');
  }
}

async function uploadAvatar(opt) {
  try {
    const fd = new FormData();
    const raw = opt.file?.raw ?? opt.file;
    fd.append('file', raw);
    const { data } = await http.post('/api/upload', fd);
    const url = data?.url || '';
    if (!url) throw new Error('上传失败');
    form.avatarUrl = url;
    await http.patch('/api/auth/profile', { avatarUrl: url });
    auth.setSession(auth.token, { ...auth.user, avatarUrl: url });
    ElMessage.success('头像已更新');
    opt.onSuccess?.({ url });
  } catch (e) {
    ElMessage.error(e.message || '上传失败');
    opt.onError?.(e);
  }
}

async function changePassword() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword || !pwdForm.confirmPassword) {
    return ElMessage.warning('请填写完整密码信息');
  }
  pwdSaving.value = true;
  try {
    await http.post('/api/auth/password', { ...pwdForm });
    ElMessage.success('密码已修改，请牢记新密码');
    pwdForm.oldPassword = '';
    pwdForm.newPassword = '';
    pwdForm.confirmPassword = '';
  } catch (e) {
    ElMessage.error(e.message || '修改失败');
  } finally {
    pwdSaving.value = false;
  }
}
</script>

<style scoped>
.card {
  border-radius: 12px !important;
}
.rule-tip {
  font-size: 13px;
  color: #64748b;
  margin: 0 0 16px;
}
.form {
  padding-top: 8px;
}
.ava {
  font-size: 32px;
  margin-right: 6px;
  vertical-align: middle;
}
.avatar-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
}
.avatar-img {
  border: 2px solid #e2e8f0;
}
.muted {
  color: #94a3b8;
  font-size: 13px;
}
.points-hero {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  padding: 20px;
  border-radius: 12px;
  background: linear-gradient(120deg, #1677ff 0%, #4096ff 45%, #69b1ff 100%);
  color: #fff;
  margin-bottom: 24px;
  box-shadow: 0 12px 40px -8px rgba(22, 119, 255, 0.45);
  transition: transform 0.4s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.4s ease;
}
.points-hero:hover {
  transform: translateY(-3px);
  box-shadow: 0 20px 50px -8px rgba(22, 119, 255, 0.55);
}
.bal {
  min-width: 160px;
}
.bal .lbl {
  font-size: 13px;
  opacity: 0.9;
}
.bal .num {
  font-size: 36px;
  font-weight: 800;
  letter-spacing: 0.02em;
  line-height: 1.2;
}
.side {
  flex: 1;
  min-width: 220px;
}
.rule {
  font-size: 13px;
  line-height: 1.65;
  opacity: 0.95;
}
.exp-alert {
  margin-bottom: 16px;
}
.sec-title {
  margin: 20px 0 12px;
  font-size: 15px;
  color: #334155;
}
.mb {
  margin-bottom: 16px;
}
.gift-card {
  border-radius: 12px !important;
  height: 100%;
  transition: transform 0.4s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.4s ease,
    border-color 0.3s ease !important;
}
.gift-card :deep(.el-card__body) {
  padding-top: 0;
}
.gift-img-wrap {
  margin: 0 -20px 12px;
  height: 148px;
  border-radius: 12px 12px 0 0;
  overflow: hidden;
  background: #f1f5f9;
}
.gift-img-wrap.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}
.gift-img-wrap .ph-text {
  font-size: 13px;
  color: #94a3b8;
}
.gift-img {
  width: 100%;
  height: 148px;
  display: block;
}
.gift-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 20px 44px -10px rgba(22, 119, 255, 0.25) !important;
  border-color: rgba(22, 119, 255, 0.25) !important;
}
.gift-name {
  font-weight: 700;
  font-size: 15px;
  margin-bottom: 8px;
  color: #0f172a;
}
.gift-desc {
  font-size: 13px;
  color: #64748b;
  min-height: 52px;
  margin: 0 0 12px;
  line-height: 1.5;
}
.gift-foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  font-size: 13px;
}
.cost b {
  color: #1677ff;
  font-size: 16px;
}
.stock {
  color: #94a3b8;
}
.go {
  width: 100%;
}
.up {
  color: #16a34a;
  font-weight: 600;
}
.down {
  color: #dc2626;
  font-weight: 600;
}
</style>
