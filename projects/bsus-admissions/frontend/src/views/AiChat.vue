<template>
  <div class="ai-page">
    <div class="chat-panel">
      <div class="chat-head">
        <div class="avatar">志</div>
        <div>
          <div class="name">AI 志愿助手 · 小志</div>
          <div class="sub">
            基于位次与院校数据的志愿问答，可问位次、专业、冲稳保、宿舍
            <el-tag size="small" type="success" effect="plain" style="margin-left: 6px">DeepSeek 驱动</el-tag>
          </div>
        </div>
      </div>

      <div ref="scrollEl" class="messages">
        <div class="msg bot">
          <div class="bubble">
            你好，我是小志 👋<br />
            可以直接问我：位次 50000 能报哪些学校、选科物理能报什么专业、冲稳保怎么分配，
            或者某所学校的分数线和宿舍情况。
          </div>
        </div>

        <div v-for="(m, i) in messages" :key="i" class="msg" :class="m.role">
          <div class="bubble" v-html="m.role === 'bot' ? format(m.text) : m.text"></div>
        </div>

        <div v-if="loading" class="msg bot">
          <div class="bubble typing"><span></span><span></span><span></span></div>
        </div>
      </div>

      <div class="hotwords">
        <span v-for="w in hotwords" :key="w.id" @click="ask(w.word)">{{ w.word }}</span>
      </div>

      <div class="input-bar">
        <el-input v-model="question" size="large" placeholder="输入你的问题，回车发送"
                  @keyup.enter="ask(question)" />
        <el-button type="primary" size="large" :loading="loading" @click="ask(question)">发送</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { aiChat, aiHotwords, clickHotword } from '../api'

const route = useRoute()
const messages = ref([])
const question = ref('')
const loading = ref(false)
const hotwords = ref([])
const scrollEl = ref(null)

function format(text) {
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/\n/g, '<br/>')
}

async function scrollToBottom() {
  await nextTick()
  if (scrollEl.value) {
    scrollEl.value.scrollTop = scrollEl.value.scrollHeight
  }
}

async function ask(text) {
  const q = (text || '').trim()
  if (!q || loading.value) return
  question.value = ''
  messages.value.push({ role: 'user', text: q })
  loading.value = true
  scrollToBottom()
  try {
    const res = await aiChat(q)
    messages.value.push({ role: 'bot', text: res.data.answer })
  } catch (e) {
    messages.value.push({ role: 'bot', text: '抱歉，我暂时回答不了，请稍后再试。' })
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

onMounted(async () => {
  const res = await aiHotwords()
  hotwords.value = res.data || []
  if (route.query.q) {
    ask(String(route.query.q))
  }
})
</script>

<style scoped>
.ai-page {
  max-width: 900px;
  margin: 0 auto;
  padding: 20px;
}

.chat-panel {
  background: var(--panel);
  border-radius: 16px;
  box-shadow: 0 4px 18px rgba(31, 45, 61, 0.08);
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px);
  min-height: 560px;
  overflow: hidden;
}

.chat-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  border-bottom: 1px solid var(--border);
}

.avatar {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: linear-gradient(135deg, #4f6ef7, #7c5cff);
  color: #fff;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

.name {
  font-weight: 600;
  color: var(--text);
}

.sub {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 2px;
}

.messages {
  flex: 1;
  overflow-y: auto;
  padding: 18px 20px;
  background: color-mix(in srgb, var(--bg) 60%, var(--panel));
}

.msg {
  display: flex;
  margin-bottom: 14px;
}

.msg.user {
  justify-content: flex-end;
}

.bubble {
  max-width: 78%;
  padding: 12px 16px;
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.8;
  white-space: normal;
  word-break: break-word;
}

.msg.bot .bubble {
  background: var(--panel);
  color: var(--text);
  border: 1px solid var(--border);
  border-top-left-radius: 4px;
}

.msg.user .bubble {
  background: linear-gradient(135deg, #4f6ef7, #7c5cff);
  color: #fff;
  border-top-right-radius: 4px;
}

.typing span {
  display: inline-block;
  width: 6px;
  height: 6px;
  margin-right: 4px;
  border-radius: 50%;
  background: var(--text-3);
  animation: blink 1.2s infinite;
}

.typing span:nth-child(2) { animation-delay: 0.2s; }
.typing span:nth-child(3) { animation-delay: 0.4s; }

@keyframes blink {
  0%, 100% { opacity: 0.3; }
  50% { opacity: 1; }
}

.hotwords {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding: 10px 20px;
  border-top: 1px solid var(--border);
}

.hotwords span {
  font-size: 12px;
  padding: 5px 12px;
  border-radius: 16px;
  background: color-mix(in srgb, var(--primary) 10%, var(--panel));
  color: var(--primary);
  cursor: pointer;
}

.hotwords span:hover {
  background: color-mix(in srgb, var(--primary) 18%, var(--panel));
}

.input-bar {
  display: flex;
  gap: 10px;
  padding: 14px 20px 18px;
  border-top: 1px solid var(--border);
}
</style>
