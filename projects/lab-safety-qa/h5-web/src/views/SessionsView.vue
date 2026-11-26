<template>
  <div class="page-plain sessions-page">
    <header class="page-head">
      <button class="back" @click="$router.back()"><van-icon name="arrow-left" /></button>
      <div>
        <span>MY CONVERSATIONS</span>
        <h1>我的问答</h1>
      </div>
      <button class="new-btn" @click="newChat"><van-icon name="plus" /></button>
    </header>

    <div class="session-summary">
      <div><strong>{{ sessions.length }}</strong><span>个对话</span></div>
      <p>登录后可随时继续未完成的对话</p>
    </div>

    <van-skeleton v-if="loading" :row="6" style="padding: 18px" />
    <template v-else>
      <div v-if="sessions.length" class="session-list">
        <button v-for="session in sessions" :key="session.id" class="session-card" @click="openSession(session)">
          <div class="session-icon"><van-icon name="chat-o" /></div>
          <div class="session-main">
            <strong>{{ session.title }}</strong>
            <span>{{ session.lastMessage || '暂无消息' }}</span>
            <small>{{ formatTime(session.updatedAt) }} · {{ session.messageCount }} 条消息</small>
          </div>
          <van-icon name="arrow" class="arrow" />
        </button>
      </div>
      <van-empty v-else description="还没有问答记录">
        <van-button round type="primary" size="small" @click="newChat">开始第一次提问</van-button>
      </van-empty>
    </template>

    <div class="history-note">
      <van-icon name="clock-o" />
      <span>对话记录保存在账号下，重新登录后可继续追问，上下文会自动延续。</span>
    </div>

    <TabBar />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast } from 'vant'
import { chatApi } from '../api'
import TabBar from '../components/TabBar.vue'

const router = useRouter()
const sessions = ref([])
const loading = ref(true)

async function load() {
  loading.value = true
  try {
    sessions.value = await chatApi.sessions()
  } catch (error) {
    showFailToast(error.message || '会话加载失败')
  } finally {
    loading.value = false
  }
}

function openSession(session) {
  router.push({ path: '/chat', query: { session: session.id } })
}

function newChat() {
  router.push('/chat')
}

function formatTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(5, 16)
}

onMounted(load)
</script>

<style scoped>
.sessions-page {
  min-height: 100vh;
  padding-bottom: 90px;
  background: #f4f7f4;
}

.page-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 16px;
  color: #eafff7;
  background:
    radial-gradient(circle at 87% 12%, rgba(135, 212, 183, 0.22), transparent 32%),
    linear-gradient(145deg, #123f3c, #0a2d2b);
}

.back,
.new-btn {
  display: grid;
  flex: 0 0 35px;
  width: 35px;
  height: 35px;
  color: #d5f2e7;
  font-size: 16px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(193, 238, 222, 0.15);
  border-radius: 10px;
  place-items: center;
}

.page-head > div {
  flex: 1;
}

.page-head span {
  color: #7fc5ac;
  font-family: "Times New Roman", serif;
  font-size: 7px;
  letter-spacing: 1.5px;
}

.page-head h1 {
  margin: 5px 0 0;
  font-size: 20px;
  font-weight: 600;
}

.session-summary {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding: 20px 18px 10px;
}

.session-summary strong {
  color: #1f6f5f;
  font-family: "Times New Roman", serif;
  font-size: 27px;
  font-weight: 500;
}

.session-summary span {
  margin-left: 5px;
  color: #7d8d85;
  font-size: 10px;
}

.session-summary p {
  margin: 0;
  color: #9aa7a1;
  font-size: 9px;
}

.session-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 6px 16px;
}

.session-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px;
  text-align: left;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e4ece8;
  border-radius: 12px;
}

.session-icon {
  display: grid;
  flex: 0 0 36px;
  width: 36px;
  height: 36px;
  color: #2f7a66;
  background: #eaf5ef;
  border-radius: 10px;
  place-items: center;
}

.session-main {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  gap: 3px;
}

.session-main strong {
  overflow: hidden;
  color: #334b40;
  font-size: 12px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-main span {
  overflow: hidden;
  color: #85968d;
  font-size: 9px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-main small {
  color: #abb6b0;
  font-family: "Times New Roman", serif;
  font-size: 8px;
}

.arrow {
  color: #96a99f;
  font-size: 13px;
}

.history-note {
  display: flex;
  gap: 7px;
  align-items: flex-start;
  margin: 18px 20px;
  padding: 12px;
  color: #8f9e97;
  font-size: 9px;
  line-height: 1.7;
  background: #edf4ef;
  border-radius: 8px;
}

.history-note .van-icon {
  margin-top: 1px;
  color: #749486;
}
</style>
