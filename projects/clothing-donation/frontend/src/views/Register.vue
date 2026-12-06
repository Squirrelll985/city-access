<template>
  <div class="page">
    <aside class="panel-left" aria-label="注册说明">
      <div class="brand-inner">
        <router-link class="back-top" to="/login">
          <span class="back-ico">‹</span>
          返回登录
        </router-link>
        <div class="badge">新用户注册</div>
        <h1>加入衣物捐赠平台</h1>
        <p class="lead">
          注册后，用户可在线登记捐赠与查看去向；受赠机构可发布需求并确认收货。同一手机号请勿重复注册多个账号。
        </p>
        <ul class="features">
          <li><span class="dot" />用户：个人中心、捐赠登记、进度追踪</li>
          <li><span class="dot" />机构：需求发布、匹配结果、签收反馈</li>
        </ul>
      </div>
    </aside>

    <main class="panel-right">
      <div class="card">
        <header class="card-head">
          <h2>填写注册信息</h2>
          <p class="hint">带 <em>*</em> 为必填；身份提交后不可在此页修改，请谨慎选择。</p>
        </header>

        <div class="role-wrap">
          <span class="lbl">注册身份</span>
          <el-segmented
            v-model="form.role"
            block
            class="seg"
            :options="roleOptions"
          />
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          require-asterisk-position="right"
          class="form"
          @submit.prevent="submit"
        >
          <div class="section">
            <div class="sec-title">
              <span class="sec-num">1</span>
              账号与安全
            </div>
            <el-row :gutter="16">
              <el-col :xs="24" :sm="12">
                <el-form-item label="用户名" prop="username">
                  <el-input
                    v-model="form.username"
                    placeholder="学号、工号或自定义登录名"
                    clearable
                    maxlength="32"
                    show-word-limit
                  />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12">
                <el-form-item label="登录密码" prop="password">
                  <el-input
                    v-model="form.password"
                    type="password"
                    show-password
                    placeholder="至少 6 位"
                    maxlength="64"
                  />
                </el-form-item>
              </el-col>
            </el-row>
          </div>

          <div class="section">
            <div class="sec-title">
              <span class="sec-num">2</span>
              基本资料
            </div>
            <el-row :gutter="16">
              <el-col :xs="24" :sm="12">
                <el-form-item label="姓名 / 称呼" prop="realName">
                  <el-input v-model="form.realName" placeholder="真实姓名或常用称呼" clearable />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12">
                <el-form-item label="手机号码" prop="phone">
                  <el-input v-model="form.phone" placeholder="选填，便于联系" clearable maxlength="11" />
                </el-form-item>
              </el-col>
            </el-row>
          </div>

          <transition name="slide">
            <div v-if="form.role === 'RECIPIENT'" class="section section-org">
              <div class="sec-title">
                <span class="sec-num">3</span>
                机构信息
              </div>
              <el-alert
                class="org-tip"
                type="info"
                :closable="false"
                show-icon
                title="受赠机构需填写对外公示名称，便于管理员审核与公示。"
              />
              <el-form-item label="机构全称" prop="orgName">
                <el-input
                  v-model="form.orgName"
                  placeholder="如：××市慈善协会、××镇敬老院"
                  clearable
                  maxlength="128"
                />
              </el-form-item>
            </div>
          </transition>

          <div class="actions">
            <el-button type="primary" size="large" class="submit-btn" :loading="saving" native-type="submit">
              提交注册
            </el-button>
            <p class="fine">
              点击即表示您已阅读并同意平台用于公益捐赠管理的账号使用规范。
            </p>
          </div>
        </el-form>
      </div>
    </main>
  </div>
</template>

<script setup>
import { reactive, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import http from '../api/http';

const router = useRouter();
const saving = ref(false);
const formRef = ref(null);

const roleOptions = [
  { label: '用户', value: 'USER' },
  { label: '受赠机构', value: 'RECIPIENT' },
];

const form = reactive({
  username: '',
  password: '',
  role: 'USER',
  realName: '',
  phone: '',
  email: '',
  orgName: '',
});

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 32, message: '长度 2～32 个字符', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' },
  ],
  orgName: [
    {
      validator: (_, val, cb) => {
        if (form.role === 'RECIPIENT' && (!val || !String(val).trim())) {
          cb(new Error('请填写机构全称'));
        } else {
          cb();
        }
      },
      trigger: 'blur',
    },
  ],
};

watch(
  () => form.role,
  () => {
    formRef.value?.clearValidate(['orgName']);
  }
);

async function submit() {
  const ok = await formRef.value?.validate().catch(() => false);
  if (!ok) return;
  saving.value = true;
  try {
    await http.post('/api/auth/register', { ...form });
    ElMessage.success('注册成功，请在登录页选择对应入口登录');
    router.push('/login');
  } catch (e) {
    ElMessage.error(e.message);
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  display: flex;
  flex-wrap: wrap;
  background: linear-gradient(165deg, #e8edf5 0%, #f1f5f9 40%, #eef2f7 100%);
}

.panel-left {
  flex: 1 1 380px;
  min-height: 100vh;
  min-width: 280px;
  padding: 40px 48px 48px;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  background: linear-gradient(155deg, #0c1929 0%, #1a365d 42%, #1d4ed8 100%);
  color: #fff;
  position: relative;
  overflow: hidden;
}
.panel-left::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse 65% 45% at 70% 15%, rgba(56, 189, 248, 0.22), transparent 55%);
  pointer-events: none;
}
.brand-inner {
  position: relative;
  z-index: 1;
  max-width: 400px;
}
.back-top {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.75);
  text-decoration: none;
  margin-bottom: 28px;
  transition: color 0.2s;
}
.back-top:hover {
  color: #fff;
}
.back-ico {
  font-size: 20px;
  line-height: 1;
  opacity: 0.9;
}
.badge {
  display: inline-block;
  font-size: 12px;
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.2);
  margin-bottom: 18px;
  letter-spacing: 0.06em;
}
h1 {
  margin: 0 0 16px;
  font-size: clamp(26px, 4vw, 34px);
  line-height: 1.2;
  font-weight: 800;
  letter-spacing: 0.02em;
}
.lead {
  margin: 0 0 24px;
  font-size: 15px;
  line-height: 1.75;
  opacity: 0.88;
}
.features {
  margin: 0;
  padding: 0;
  list-style: none;
  font-size: 14px;
  line-height: 1.85;
  opacity: 0.9;
}
.features li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 10px;
}
.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #38bdf8;
  margin-top: 8px;
  flex-shrink: 0;
  box-shadow: 0 0 8px rgba(56, 189, 248, 0.6);
}

.panel-right {
  flex: 1 1 420px;
  min-width: 280px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 24px 48px;
  box-sizing: border-box;
}
.card {
  width: 100%;
  max-width: 520px;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(14px);
  border-radius: 22px;
  padding: 32px 32px 28px;
  border: 1px solid rgba(255, 255, 255, 0.85);
  box-shadow: 0 24px 48px -12px rgba(15, 23, 42, 0.14), 0 0 0 1px rgba(15, 23, 42, 0.04);
  transition: transform 0.45s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.45s ease, border-color 0.35s ease;
}
.card:hover {
  transform: translateY(-4px);
  box-shadow: 0 32px 56px -14px rgba(15, 23, 42, 0.18), 0 0 0 1px rgba(37, 99, 235, 0.1);
  border-color: rgba(147, 197, 253, 0.45);
}
.card-head {
  margin-bottom: 22px;
}
.card-head h2 {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 700;
  color: #0f172a;
  letter-spacing: 0.02em;
}
.hint {
  margin: 0;
  font-size: 13px;
  color: #64748b;
  line-height: 1.55;
}
.hint em {
  color: #ef4444;
  font-style: normal;
  font-weight: 700;
}

.role-wrap {
  margin-bottom: 24px;
}
.lbl {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #475569;
  margin-bottom: 10px;
}
.seg {
  width: 100%;
}
.seg :deep(.el-segmented) {
  width: 100%;
  --el-border-radius-base: 12px;
  padding: 4px;
  background: #f1f5f9;
}

.form :deep(.el-form-item) {
  margin-bottom: 18px;
}
.form :deep(.el-form-item__label) {
  font-weight: 600;
  color: #334155 !important;
  font-size: 13px !important;
  line-height: 1.4 !important;
  margin-bottom: 6px !important;
}

.section {
  margin-bottom: 8px;
}
.section-org {
  padding-top: 4px;
}
.sec-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
  margin: 22px 0 14px;
  padding-bottom: 10px;
  border-bottom: 1px solid rgba(15, 23, 42, 0.06);
}
.sec-title:first-of-type {
  margin-top: 0;
}
.sec-num {
  width: 24px;
  height: 24px;
  border-radius: 8px;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  color: #fff;
  font-size: 12px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.org-tip {
  margin-bottom: 16px;
  border-radius: 12px;
}
.org-tip :deep(.el-alert__title) {
  font-size: 13px;
  line-height: 1.5;
}

.actions {
  margin-top: 28px;
  padding-top: 8px;
}
.submit-btn {
  width: 100%;
  height: 46px;
  font-size: 15px;
  font-weight: 700;
  border-radius: 12px;
  letter-spacing: 0.08em;
}
.fine {
  margin: 14px 0 0;
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.55;
  text-align: center;
}

.slide-enter-active,
.slide-leave-active {
  transition: all 0.22s ease;
}
.slide-enter-from,
.slide-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

@media (max-width: 900px) {
  .page {
    flex-direction: column;
  }
  .panel-left {
    min-height: auto;
    padding: 28px 24px 32px;
  }
  .panel-right {
    padding-top: 0;
  }
}
</style>
