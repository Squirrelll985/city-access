<template>
  <div class="page profile-page">
    <header class="profile-head">
      <div class="head-top">
        <div class="brand-small">
          <div class="mini-logo">
            <svg viewBox="0 0 32 32" aria-hidden="true">
              <path d="M12 4h8v3h-2v6l6.2 10.1A3 3 0 0 1 21.6 28H10.4a3 3 0 0 1-2.6-4.9L14 13V7h-2V4z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" />
            </svg>
          </div>
          <span>LAB SAFETY</span>
        </div>
        <button class="about" @click="about"><van-icon name="info-o" /></button>
      </div>

      <div class="profile-user">
        <div class="avatar">
          <img :src="profile.avatar || '/avatars/default-user.svg'" alt="用户头像" />
        </div>
        <div class="user-copy">
          <h1>{{ profile.nickname || auth.user?.nickname || '同学' }}</h1>
          <p>@{{ profile.username || auth.user?.username || '-' }}</p>
          <span>加入于 {{ formatDate(profile.createdAt) }}</span>
        </div>
      </div>

      <div class="profile-stats">
        <div><strong>{{ profile.sessionCount || 0 }}</strong><span>问答会话</span></div>
        <i></i>
        <div><strong>{{ profile.questionCount || 0 }}</strong><span>累计提问</span></div>
        <i></i>
        <div><strong>{{ daysJoined }}</strong><span>使用天数</span></div>
      </div>
    </header>

    <section class="menu-group">
      <div class="group-title">我的服务</div>
      <van-cell-group inset>
        <van-cell title="我的问答" label="继续未完成的对话" is-link icon="chat-o" @click="$router.push('/sessions')" />
        <van-cell title="修改密码" label="定期更换密码更安全" is-link icon="lock" @click="$router.push('/password')" />
        <van-cell title="知识库说明" label="内容来源与使用边界" is-link icon="bookmark-o" @click="about" />
      </van-cell-group>
    </section>

    <section class="menu-group">
      <div class="group-title">账号与安全</div>
      <van-cell-group inset>
        <van-cell title="登录账号" :value="profile.username || auth.user?.username" icon="user-o" />
        <van-cell title="账号角色" value="普通用户" icon="manager-o" />
      </van-cell-group>
    </section>

    <div class="logout-wrap">
      <van-button block round plain type="danger" @click="logout">退出登录</van-button>
    </div>

    <div class="profile-foot">
      <div>实验室安全规范智能问答系统 v1.0.0</div>
      <div>内容以学校正式发布文件为准</div>
    </div>

    <TabBar />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showFailToast, showToast } from 'vant'
import { authApi } from '../api'
import { useAuthStore } from '../stores/auth'
import TabBar from '../components/TabBar.vue'

const router = useRouter()
const auth = useAuthStore()
const profile = reactive({
  nickname: '',
  username: '',
  avatar: '',
  createdAt: '',
  sessionCount: 0,
  questionCount: 0
})

const daysJoined = computed(() => {
  if (!profile.createdAt) return 1
  const created = new Date(String(profile.createdAt).replace(' ', 'T'))
  const days = Math.floor((Date.now() - created.getTime()) / 86400000) + 1
  return Math.max(1, days)
})

async function load() {
  try {
    const data = await authApi.profile()
    Object.assign(profile, data)
    auth.updateUser({ nickname: data.nickname, avatar: data.avatar })
  } catch (error) {
    showFailToast(error.message || '个人信息加载失败')
  }
}

function formatDate(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 10)
}

async function logout() {
  try {
    await showConfirmDialog({
      title: '退出登录',
      message: '退出后仍可在下次登录继续历史对话，确定退出吗？',
      confirmButtonText: '退出'
    })
    await auth.logout()
    router.replace('/login')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') showFailToast(error.message || '退出失败')
  }
}

function about() {
  showToast({
    message: '知识库覆盖实验室安全制度、危化品管理、仪器设备操作、应急处置与安全培训。AI 回答仅作辅助，紧急情况请先拨打 119 / 120。',
    duration: 6000,
    wordBreak: 'break-word'
  })
}

onMounted(load)
</script>

<style scoped>
.profile-page {
  min-height: 100vh;
  padding-bottom: 88px;
  background: #f4f7f4;
}

.profile-head {
  position: relative;
  padding: 18px 20px 22px;
  color: #effff8;
  background:
    radial-gradient(circle at 86% 8%, rgba(139, 215, 185, 0.24), transparent 33%),
    radial-gradient(circle at 4% 95%, rgba(76, 143, 123, 0.2), transparent 32%),
    linear-gradient(148deg, #123f3c, #0a2c2a);
}

.head-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.brand-small {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #8ecab5;
  font-family: "Times New Roman", serif;
  font-size: 8px;
  letter-spacing: 1.3px;
}

.mini-logo {
  display: grid;
  width: 28px;
  height: 28px;
  border: 1px solid rgba(170, 227, 207, 0.24);
  border-radius: 8px;
  place-items: center;
}

.mini-logo svg {
  width: 18px;
  height: 18px;
}

.about {
  display: grid;
  width: 30px;
  height: 30px;
  color: #bfe8d9;
  font-size: 14px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(194, 239, 223, 0.14);
  border-radius: 8px;
  place-items: center;
}

.profile-user {
  display: flex;
  align-items: center;
  gap: 13px;
  margin-top: 23px;
}

.avatar {
  flex: 0 0 64px;
  width: 64px;
  height: 64px;
  overflow: hidden;
  border: 2px solid rgba(205, 247, 231, 0.52);
  border-radius: 18px;
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.user-copy h1 {
  margin: 0;
  font-size: 21px;
  font-weight: 600;
}

.user-copy p {
  margin: 4px 0 2px;
  color: #91bdae;
  font-family: "Times New Roman", serif;
  font-size: 10px;
}

.user-copy span {
  color: #6f9c8d;
  font-size: 8px;
}

.profile-stats {
  display: flex;
  align-items: center;
  margin-top: 22px;
  padding: 12px 0;
  background: rgba(255, 255, 255, 0.055);
  border: 1px solid rgba(199, 241, 226, 0.11);
  border-radius: 10px;
}

.profile-stats div {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.profile-stats strong {
  font-family: "Times New Roman", serif;
  font-size: 20px;
  font-weight: 500;
}

.profile-stats span {
  color: #80a99a;
  font-size: 8px;
}

.profile-stats i {
  width: 1px;
  height: 22px;
  background: rgba(201, 241, 226, 0.13);
}

.menu-group {
  margin-top: 18px;
}

.group-title {
  padding: 0 22px 8px;
  color: #93a29b;
  font-size: 9px;
  letter-spacing: 0.5px;
}

:deep(.van-cell-group--inset) {
  margin: 0 16px;
  overflow: hidden;
  border: 1px solid #e5ede8;
  border-radius: 12px;
}

:deep(.van-cell) {
  padding: 14px 15px;
}

:deep(.van-cell__title) {
  font-size: 12px;
}

:deep(.van-cell__label) {
  margin-top: 2px;
  color: #9aa8a1;
  font-size: 8px;
}

:deep(.van-cell__left-icon) {
  color: #5f8979;
  font-size: 17px;
}

.logout-wrap {
  padding: 26px 18px 0;
}

:deep(.van-button--danger) {
  height: 42px;
  color: #a85a5a;
  font-size: 12px;
  background: #fff;
  border-color: #ecdcdc;
}

.profile-foot {
  padding: 24px 20px 8px;
  color: #a1aea7;
  font-size: 8px;
  line-height: 1.8;
  text-align: center;
}
</style>
