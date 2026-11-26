<template>
  <div class="chat-page">
    <header class="chat-head">
      <button class="head-btn" @click="$router.push('/home')"><van-icon name="arrow-left" /></button>
      <div class="chat-title">
        <span>AI SAFETY ASSISTANT</span>
        <h1>{{ currentSession?.title || '智能问答' }}</h1>
      </div>
      <button class="head-btn" @click="openSessions"><van-icon name="bars" /></button>
    </header>

    <div class="ai-strip">
      <span class="pulse"></span>
      <span>本地知识库检索增强</span>
      <i></i>
      <span>回答附带引用来源</span>
      <em v-if="sending">生成中</em>
    </div>

    <main ref="scrollRef" class="messages">
      <section v-if="!messages.length" class="welcome">
        <div class="welcome-orb">
          <svg viewBox="0 0 32 32" aria-hidden="true">
            <path d="M12 4h8v3h-2v6l6.2 10.1A3 3 0 0 1 21.6 28H10.4a3 3 0 0 1-2.6-4.9L14 13V7h-2V4z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" />
            <path d="M11 21h10" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
          </svg>
        </div>
        <div class="welcome-kicker">SAFETY, ANSWERED.</div>
        <h2>实验室安全，先问一句</h2>
        <p>我会检索学校实验室安全知识库，给出带引用来源的回答。涉及紧急情况，请先确保人员安全并拨打 119 / 120。</p>
        <div class="suggestions">
          <button v-for="item in suggestions" :key="item" @click="send(item)">
            <span>{{ item }}</span>
            <van-icon name="arrow" />
          </button>
        </div>
        <div class="welcome-note">
          <van-icon name="shield-o" />
          <span>AI 回答不能替代正式制度与现场安全员判断</span>
        </div>
      </section>

      <template v-for="(message, index) in messages" :key="message.id || `tmp-${index}`">
        <div class="message-row" :class="message.role === 'USER' ? 'user' : 'ai'">
          <div class="msg-avatar" :class="message.role === 'USER' ? 'me' : 'ai'">
            <van-icon v-if="message.role === 'USER'" name="user-o" />
            <span v-else>AI</span>
          </div>
          <div class="msg-main">
            <div class="bubble" :class="{ 'bubble-error': message.error }">
              <span v-if="message.role === 'ASSISTANT' && !message.content && message.streaming" class="typing">
                <i></i><i></i><i></i>
              </span>
              <div v-else class="content-text">{{ message.content }}</div>
              <span v-if="message.streaming && message.content" class="caret"></span>
            </div>

            <div v-if="message.role === 'ASSISTANT' && message.sources?.length" class="sources">
              <button class="sources-toggle" @click="toggleSources(index)">
                <van-icon name="bookmark-o" />
                <span>参考来源 {{ message.sources.length }} 条</span>
                <van-icon :name="sourcesOpen[index] ? 'arrow-up' : 'arrow-down'" />
              </button>
              <div v-show="sourcesOpen[index]" class="source-list">
                <button v-for="(source, sourceIndex) in message.sources" :key="source.id || sourceIndex" class="source-item"
                  @click="openSource(source)">
                  <span class="source-no">{{ source.sourceType === 'WEB' ? '网' : sourceIndex + 1 }}</span>
                  <span class="source-copy">
                    <strong>{{ source.docTitle || '检索资料' }}</strong>
                    <small>{{ source.sectionTitle || (source.sourceType === 'WEB' ? '联网检索结果' : '文档片段') }}</small>
                    <em>{{ source.snippet }}</em>
                  </span>
                  <van-icon :name="source.sourceType === 'WEB' ? 'link-o' : 'arrow'" />
                </button>
              </div>
            </div>

            <div v-if="message.role === 'ASSISTANT' && message.id && !message.streaming" class="msg-actions">
              <button :class="{ active: message.feedback?.rating === 'UP' }" @click="submitFeedback(message, 'UP')">
                <van-icon name="good-job-o" />
                <span>有帮助</span>
              </button>
              <button :class="{ active: message.feedback?.rating === 'DOWN' }" @click="openFeedback(message)">
                <van-icon name="good-job-o" class="down-icon" />
                <span>需改进</span>
              </button>
              <em v-if="message.modelName">{{ modelLabel(message.modelName) }}</em>
            </div>
          </div>
        </div>
      </template>
    </main>

    <div class="composer">
      <div class="input-box">
        <textarea v-model="input" rows="1" maxlength="500" placeholder="输入你的安全问题..."
          @keydown.enter.exact.prevent="send()"></textarea>
        <button class="send-btn" :disabled="!input.trim() || sending" @click="send()">
          <van-icon name="arrow-up" />
        </button>
      </div>
      <div class="composer-hint">
        <span>AI 回答仅供参考，请核对引用来源</span>
        <span>{{ input.length }}/500</span>
      </div>
    </div>

    <van-popup v-model:show="sessionsShow" position="right" :style="{ width: '84%', height: '100%' }" round>
      <div class="session-panel">
        <div class="session-head">
          <div>
            <span>CONVERSATIONS</span>
            <h2>历史对话</h2>
          </div>
          <button class="close-btn" @click="sessionsShow = false"><van-icon name="cross" /></button>
        </div>
        <button class="new-chat" @click="newChat">
          <van-icon name="plus" />
          开始新对话
        </button>
        <div class="session-list">
          <button v-for="session in sessions" :key="session.id" class="session-item"
            :class="{ active: currentSession?.id === session.id }" @click="loadSession(session)">
            <div class="session-main">
              <strong>{{ session.title }}</strong>
              <span>{{ session.lastMessage || '暂无消息' }}</span>
              <small>{{ formatSessionTime(session.updatedAt) }}</small>
            </div>
            <van-icon name="delete-o" class="delete-session" @click.stop="removeSession(session)" />
          </button>
          <div v-if="!sessions.length" class="session-empty">还没有历史对话<br />从一个安全问题开始吧</div>
        </div>
        <div class="session-foot">对话记录仅对当前账号可见，下次登录可继续。</div>
      </div>
    </van-popup>

    <van-popup v-model:show="feedbackShow" position="bottom" round :style="{ paddingBottom: 'env(safe-area-inset-bottom)' }">
      <div class="feedback-panel">
        <div class="feedback-head">
          <h3>这条回答哪里需要改进？</h3>
          <button @click="feedbackShow = false"><van-icon name="cross" /></button>
        </div>
        <van-checkbox-group v-model="feedbackReasons">
          <van-checkbox v-for="reason in feedbackOptions" :key="reason" :name="reason" shape="square" checked-color="#1f6f5f">
            {{ reason }}
          </van-checkbox>
        </van-checkbox-group>
        <van-field v-model="feedbackComment" type="textarea" rows="3" maxlength="200" show-word-limit
          placeholder="补充说明（选填）" class="feedback-input" />
        <van-button block round type="primary" :loading="feedbackLoading" @click="sendFeedback">提交反馈</van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showFailToast, showSuccessToast } from 'vant'
import { chatApi } from '../api'
import { streamAsk } from '../api/chat'

const route = useRoute()
const router = useRouter()
const scrollRef = ref()
const sessions = ref([])
const currentSession = ref(null)
const messages = ref([])
const input = ref('')
const sending = ref(false)
const sessionsShow = ref(false)
const sourcesOpen = reactive({})
const feedbackShow = ref(false)
const feedbackTarget = ref(null)
const feedbackReasons = ref([])
const feedbackComment = ref('')
const feedbackLoading = ref(false)
const feedbackOptions = ['答非所问', '信息过时', '缺少依据', '回答不完整', '其他']

const suggestions = [
  '乙醚应如何存放？',
  '高压灭菌锅异常如何处置？',
  '实验室发生化学品泄漏怎么办？',
  '气瓶使用有哪些安全要求？'
]

async function loadSessions() {
  try {
    sessions.value = await chatApi.sessions()
  } catch (error) {
    showFailToast(error.message || '会话列表加载失败')
  }
}

async function createSession() {
  try {
    const session = await chatApi.createSession()
    currentSession.value = session
    sessions.value.unshift(session)
    return session
  } catch (error) {
    showFailToast(error.message || '创建会话失败')
    throw error
  }
}

async function ensureSession() {
  if (currentSession.value) return currentSession.value
  return createSession()
}

async function loadSession(session) {
  sessionsShow.value = false
  currentSession.value = session
  messages.value = []
  try {
    const data = await chatApi.messages(session.id)
    messages.value = data.map((item) => ({
      ...item,
      streaming: false,
      sources: item.sources || []
    }))
    await nextTick()
    scrollToBottom()
  } catch (error) {
    showFailToast(error.message || '会话加载失败')
  }
}

function newChat() {
  sessionsShow.value = false
  currentSession.value = null
  messages.value = []
  input.value = ''
}

async function removeSession(session) {
  try {
    await showConfirmDialog({
      title: '删除对话',
      message: `确定删除“${session.title}”吗？删除后无法恢复。`,
      confirmButtonText: '删除',
      confirmButtonColor: '#b45656'
    })
    await chatApi.deleteSession(session.id)
    sessions.value = sessions.value.filter((item) => item.id !== session.id)
    if (currentSession.value?.id === session.id) newChat()
    showSuccessToast('对话已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') showFailToast(error.message || '删除失败')
  }
}

async function send(text) {
  const question = (text ?? input.value).trim()
  if (!question || sending.value) return
  if (question.length > 500) {
    showFailToast('单次问题不能超过500字')
    return
  }
  let session
  try {
    session = await ensureSession()
  } catch (error) {
    return
  }
  input.value = ''
  sending.value = true
  const userMessage = {
    id: `u-${Date.now()}`,
    role: 'USER',
    content: question,
    sources: [],
    streaming: false
  }
  const assistant = reactive({
    id: null,
    role: 'ASSISTANT',
    content: '',
    sources: [],
    streaming: true,
    modelName: '',
    feedback: null,
    error: false
  })
  messages.value.push(userMessage, assistant)
  await nextTick()
  scrollToBottom()

  let doneReceived = false
  try {
    await streamAsk(session.id, question, {
      meta: (payload) => {
        userMessage.id = payload.userMessageId
        if (payload.title) {
          currentSession.value = { ...currentSession.value, title: payload.title }
        }
      },
      delta: (payload) => {
        assistant.content += payload.content || ''
        assistant.streaming = true
        scrollToBottom()
      },
      sources: (payload) => {
        assistant.id = payload.messageId
        assistant.sources = payload.sources || []
      },
      done: (payload) => {
        doneReceived = true
        assistant.id = payload.messageId
        assistant.modelName = payload.model
        assistant.latencyMs = payload.latencyMs
        assistant.createdAt = payload.createdAt
        assistant.streaming = false
        if (payload.title) currentSession.value = { ...currentSession.value, title: payload.title }
        scrollToBottom()
        loadSessions()
      },
      error: (payload) => {
        doneReceived = true
        assistant.streaming = false
        assistant.error = true
        if (!assistant.content) assistant.content = payload.message || '回答生成失败，请稍后重试'
        showFailToast(payload.message || '回答生成失败')
      }
    })
    if (!doneReceived) {
      assistant.streaming = false
      if (!assistant.content) assistant.content = '回答生成中断，请重新提问。'
    }
  } catch (error) {
    if (!doneReceived) {
      assistant.streaming = false
      assistant.error = true
      if (!assistant.content) assistant.content = error.message || '网络异常，请稍后重试'
      showFailToast(error.message || '提问失败')
    }
  } finally {
    sending.value = false
    scrollToBottom()
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (scrollRef.value) scrollRef.value.scrollTop = scrollRef.value.scrollHeight
  })
}

function toggleSources(index) {
  sourcesOpen[index] = !sourcesOpen[index]
}

function openSource(source) {
  if (source.sourceType === 'WEB' && source.url) {
    window.open(source.url, '_blank', 'noopener')
    return
  }
  if (source.docId) router.push(`/doc/${source.docId}`)
}

async function submitFeedback(message, rating) {
  if (!message.id) return
  try {
    const feedback = await chatApi.feedback({
      messageId: message.id,
      rating,
      reason: rating === 'UP' ? '回答有帮助' : '',
      comment: ''
    })
    message.feedback = feedback
    showSuccessToast(rating === 'UP' ? '感谢反馈' : '反馈已记录')
  } catch (error) {
    showFailToast(error.message || '反馈提交失败')
  }
}

function openFeedback(message) {
  feedbackTarget.value = message
  feedbackReasons.value = []
  feedbackComment.value = ''
  feedbackShow.value = true
}

async function sendFeedback() {
  if (!feedbackReasons.value.length) {
    showFailToast('请选择需要改进的原因')
    return
  }
  feedbackLoading.value = true
  try {
    const feedback = await chatApi.feedback({
      messageId: feedbackTarget.value.id,
      rating: 'DOWN',
      reason: feedbackReasons.value.join('、'),
      comment: feedbackComment.value
    })
    feedbackTarget.value.feedback = feedback
    feedbackShow.value = false
    showSuccessToast('反馈已提交，感谢你帮助我们改进')
  } catch (error) {
    showFailToast(error.message || '反馈提交失败')
  } finally {
    feedbackLoading.value = false
  }
}

function formatSessionTime(value) {
  if (!value) return ''
  const text = String(value).replace('T', ' ')
  return text.slice(5, 16)
}

function modelLabel(model) {
  if (!model) return ''
  if (model.includes('local')) return '本地演示模型'
  return model
}

function openSessions() {
  sessionsShow.value = true
  loadSessions()
}

onMounted(async () => {
  await loadSessions()
  if (route.query.session) {
    const found = sessions.value.find((item) => String(item.id) === String(route.query.session))
    if (found) await loadSession(found)
  }
  if (route.query.prompt) {
    input.value = String(route.query.prompt)
    showSuccessToast('问题已填入，可直接发送')
  }
})
</script>

<style scoped>
.chat-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
  background: #f4f7f4;
}

.chat-head {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 10px;
  padding: 15px 14px 13px;
  color: #eafff7;
  background:
    radial-gradient(circle at 84% 8%, rgba(132, 210, 181, 0.22), transparent 30%),
    linear-gradient(145deg, #123f3c, #0a2d2b);
}

.head-btn {
  display: grid;
  flex: 0 0 34px;
  width: 34px;
  height: 34px;
  color: #d2f0e5;
  font-size: 16px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(191, 238, 221, 0.14);
  border-radius: 10px;
  place-items: center;
}

.chat-title {
  flex: 1;
  min-width: 0;
}

.chat-title span {
  color: #7fc5ac;
  font-family: "Times New Roman", serif;
  font-size: 7px;
  letter-spacing: 1.5px;
}

.chat-title h1 {
  overflow: hidden;
  margin: 4px 0 0;
  font-size: 15px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ai-strip {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 5px;
  padding: 8px 16px;
  color: #7e9187;
  font-size: 8px;
  background: #eef5f0;
  border-bottom: 1px solid #e3ebe7;
}

.ai-strip i {
  width: 1px;
  height: 8px;
  background: #cedbd5;
}

.ai-strip em {
  margin-left: auto;
  color: #2b7a67;
  font-style: normal;
}

.pulse {
  width: 6px;
  height: 6px;
  background: #4aa684;
  border-radius: 50%;
  box-shadow: 0 0 0 3px rgba(74, 166, 132, 0.14);
}

.messages {
  flex: 1;
  min-height: 0;
  padding: 18px 14px 18px;
  overflow-y: auto;
  scroll-behavior: smooth;
}

.welcome {
  padding: 12px 8px 18px;
  text-align: center;
}

.welcome-orb {
  display: grid;
  width: 62px;
  height: 62px;
  margin: 6px auto 15px;
  color: #a6e3cd;
  background:
    radial-gradient(circle at 34% 26%, rgba(185, 240, 220, 0.2), transparent 44%),
    linear-gradient(145deg, #17483f, #0b2c2a);
  border: 1px solid rgba(161, 220, 199, 0.3);
  border-radius: 19px;
  box-shadow: 0 12px 30px rgba(15, 54, 42, 0.19);
  place-items: center;
}

.welcome-orb svg {
  width: 36px;
  height: 36px;
}

.welcome-kicker {
  color: #9dafa7;
  font-family: "Times New Roman", serif;
  font-size: 7px;
  letter-spacing: 2px;
}

.welcome h2 {
  margin: 8px 0 8px;
  font-size: 21px;
  font-weight: 650;
  letter-spacing: 0.3px;
}

.welcome > p {
  max-width: 330px;
  margin: 0 auto;
  color: #84958c;
  font-size: 10px;
  line-height: 1.8;
}

.suggestions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 22px;
}

.suggestions button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 13px;
  color: #50675c;
  font-size: 11px;
  text-align: left;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e5ede8;
  border-radius: 10px;
}

.suggestions button:active {
  background: #f0f8f4;
}

.suggestions .van-icon {
  color: #85a598;
}

.welcome-note {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  margin-top: 20px;
  color: #9aa9a1;
  font-size: 8px;
}

.welcome-note .van-icon {
  color: #7e9f91;
}

.message-row {
  display: flex;
  gap: 8px;
  margin-bottom: 17px;
}

.message-row.user {
  flex-direction: row-reverse;
}

.msg-avatar {
  display: grid;
  flex: 0 0 30px;
  width: 30px;
  height: 30px;
  margin-top: 2px;
  font-size: 10px;
  border-radius: 9px;
  place-items: center;
}

.msg-avatar.ai {
  color: #c5f1e0;
  font-family: "Times New Roman", serif;
  font-size: 8px;
  letter-spacing: -0.5px;
  background: linear-gradient(145deg, #1c5146, #0d302d);
}

.msg-avatar.me {
  color: #2e765f;
  background: #e1f1e9;
}

.msg-main {
  max-width: calc(100% - 52px);
}

.message-row.user .msg-main {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.bubble {
  padding: 11px 13px;
  color: #3e5348;
  font-size: 12px;
  line-height: 1.85;
  background: #fff;
  border: 1px solid #e5ede8;
  border-radius: 4px 12px 12px 12px;
  box-shadow: 0 4px 14px rgba(27, 56, 45, 0.035);
}

.message-row.user .bubble {
  color: #f1fff9;
  background: #1f6f5f;
  border-color: #1f6f5f;
  border-radius: 12px 4px 12px 12px;
}

.bubble-error {
  color: #a05757;
  background: #fbf3f3;
  border-color: #f0dcdc;
}

.content-text {
  white-space: pre-wrap;
  word-break: break-word;
}

.typing {
  display: flex;
  gap: 4px;
  align-items: center;
  height: 18px;
}

.typing i {
  width: 5px;
  height: 5px;
  background: #84a697;
  border-radius: 50%;
  animation: bounce 1.2s infinite;
}

.typing i:nth-child(2) {
  animation-delay: 0.15s;
}

.typing i:nth-child(3) {
  animation-delay: 0.3s;
}

@keyframes bounce {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.5; }
  30% { transform: translateY(-3px); opacity: 1; }
}

.caret {
  display: inline-block;
  width: 5px;
  height: 13px;
  margin-left: 2px;
  vertical-align: -2px;
  background: #4b967e;
  animation: blink 0.9s steps(2) infinite;
}

@keyframes blink {
  50% { opacity: 0; }
}

.sources {
  margin-top: 7px;
}

.sources-toggle {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 5px 7px;
  color: #6f887c;
  font-size: 9px;
  cursor: pointer;
  background: #eef6f1;
  border: 0;
  border-radius: 6px;
}

.source-list {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-top: 7px;
}

.source-item {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  padding: 9px;
  text-align: left;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e5ede8;
  border-radius: 8px;
}

.source-no {
  display: grid;
  flex: 0 0 18px;
  width: 18px;
  height: 18px;
  color: #2f7a66;
  font-family: "Times New Roman", serif;
  font-size: 9px;
  background: #e8f4ee;
  border-radius: 4px;
  place-items: center;
}

.source-copy {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.source-copy strong {
  overflow: hidden;
  color: #3a5146;
  font-size: 10px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-copy small {
  color: #799287;
  font-size: 8px;
}

.source-copy em {
  display: -webkit-box;
  overflow: hidden;
  margin-top: 2px;
  color: #9aa8a1;
  font-size: 8px;
  font-style: normal;
  line-height: 1.5;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.source-item > .van-icon {
  margin-top: 3px;
  color: #94a89e;
  font-size: 11px;
}

.msg-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 7px;
  padding-left: 2px;
}

.msg-actions button {
  display: flex;
  align-items: center;
  gap: 3px;
  padding: 0;
  color: #9aa8a1;
  font-size: 8px;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.msg-actions button.active {
  color: #2b7a67;
}

.msg-actions .down-icon {
  transform: rotate(180deg);
}

.msg-actions em {
  margin-left: auto;
  color: #b0bbb5;
  font-size: 7px;
  font-style: normal;
}

.composer {
  flex: 0 0 auto;
  padding: 9px 13px calc(8px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.98);
  border-top: 1px solid #e4ece8;
  backdrop-filter: blur(12px);
}

.input-box {
  display: flex;
  align-items: flex-end;
  gap: 7px;
  padding: 8px 8px 8px 12px;
  background: #f4f8f5;
  border: 1px solid #dfeae4;
  border-radius: 13px;
}

.input-box textarea {
  flex: 1;
  min-height: 21px;
  max-height: 88px;
  padding: 3px 0;
  overflow-y: auto;
  color: #33483d;
  font-size: 12px;
  line-height: 1.6;
  resize: none;
  background: transparent;
  border: 0;
  outline: none;
}

.input-box textarea::placeholder {
  color: #a3b0a9;
}

.send-btn {
  display: grid;
  flex: 0 0 32px;
  width: 32px;
  height: 32px;
  color: #effff8;
  font-size: 16px;
  cursor: pointer;
  background: #1f6f5f;
  border: 0;
  border-radius: 9px;
  place-items: center;
}

.send-btn:disabled {
  color: #b8c5bf;
  background: #e6eeea;
}

.composer-hint {
  display: flex;
  justify-content: space-between;
  padding: 5px 3px 0;
  color: #a5b1ab;
  font-size: 7px;
}

.session-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 20px 16px;
  background: #f6f9f7;
}

.session-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.session-head span {
  color: #93a39a;
  font-family: "Times New Roman", serif;
  font-size: 7px;
  letter-spacing: 1.5px;
}

.session-head h2 {
  margin: 5px 0 0;
  font-size: 21px;
}

.close-btn {
  display: grid;
  width: 31px;
  height: 31px;
  color: #6e8278;
  font-size: 15px;
  cursor: pointer;
  background: #eaf2ed;
  border: 0;
  border-radius: 8px;
  place-items: center;
}

.new-chat {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  height: 40px;
  margin: 16px 0 14px;
  color: #eafff7;
  font-size: 11px;
  cursor: pointer;
  background: #1f6f5f;
  border: 0;
  border-radius: 10px;
}

.session-list {
  flex: 1;
  overflow-y: auto;
}

.session-item {
  display: flex;
  align-items: center;
  width: 100%;
  gap: 6px;
  margin-bottom: 8px;
  padding: 11px;
  text-align: left;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e5ede8;
  border-radius: 10px;
}

.session-item.active {
  background: #eaf5ef;
  border-color: #b9d9cb;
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
  font-size: 11px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-main span {
  overflow: hidden;
  color: #92a198;
  font-size: 8px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-main small {
  color: #abb5b0;
  font-family: "Times New Roman", serif;
  font-size: 7px;
}

.delete-session {
  flex: 0 0 auto;
  padding: 6px;
  color: #aab6b0;
  font-size: 13px;
}

.session-empty {
  padding: 40px 10px;
  color: #9eaaa4;
  font-size: 10px;
  line-height: 1.8;
  text-align: center;
}

.session-foot {
  padding-top: 12px;
  color: #a4b0aa;
  font-size: 8px;
  line-height: 1.6;
  text-align: center;
  border-top: 1px solid #e5ece8;
}

.feedback-panel {
  padding: 20px 20px 24px;
}

.feedback-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.feedback-head h3 {
  margin: 0;
  font-size: 17px;
}

.feedback-head button {
  color: #8a9b92;
  font-size: 16px;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.feedback-panel :deep(.van-checkbox) {
  margin-bottom: 13px;
  font-size: 12px;
}

.feedback-input {
  margin: 5px 0 16px;
  padding: 10px 0;
  background: #f5f8f6;
  border-radius: 8px;
}

.feedback-panel :deep(.van-button--primary) {
  height: 43px;
  background: #1f6f5f;
  border: 0;
}
</style>
