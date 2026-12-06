<template>
  <div class="page-container h-[calc(100vh-120px)]">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="mb-4"
    >
      <h1 class="text-2xl font-bold gradient-text">私信消息</h1>
      <p class="text-gray-500 dark:text-gray-400 mt-1">与社区成员即时沟通</p>
    </div>

    <div class="message-center glass-card flex h-[calc(100%-80px)] overflow-hidden">
      <!-- 会话列表 -->
      <div class="w-80 border-r border-gray-100 dark:border-gray-700 flex flex-col flex-shrink-0">
        <div class="p-4 border-b border-gray-100 dark:border-gray-700">
          <el-input v-model="searchKey" placeholder="搜索联系人..." :prefix-icon="Search" clearable />
        </div>
        <el-scrollbar v-loading="convLoading" class="flex-1">
          <div
            v-for="conv in filteredConversations"
            :key="conv.userId"
            class="conv-item flex items-center gap-3 p-4 cursor-pointer transition-colors"
            :class="{ active: activeUserId === conv.userId }"
            @click="selectConversation(conv)"
          >
            <el-badge :value="conv.unreadCount" :hidden="!conv.unreadCount" :max="99">
              <el-avatar :size="44" :src="conv.avatar" />
            </el-badge>
            <div class="flex-1 min-w-0">
              <div class="flex items-center justify-between">
                <span class="font-medium truncate">{{ conv.nickname }}</span>
                <span class="text-xs text-gray-400 flex-shrink-0">{{ formatTime(conv.lastTime) }}</span>
              </div>
              <p class="text-sm text-gray-400 truncate mt-0.5">{{ conv.lastMessage }}</p>
            </div>
          </div>
          <el-empty v-if="!convLoading && !filteredConversations.length" description="暂无会话" :image-size="60" />
        </el-scrollbar>
      </div>

      <!-- 聊天区域 -->
      <div class="flex-1 flex flex-col min-w-0">
        <template v-if="activeUser">
          <div class="p-4 border-b border-gray-100 dark:border-gray-700 flex items-center gap-3">
            <el-avatar :size="40" :src="activeUser.avatar" />
            <span class="font-semibold">{{ activeUser.nickname }}</span>
          </div>

          <el-scrollbar ref="msgScrollRef" v-loading="msgLoading" class="flex-1 p-4">
            <div class="space-y-4">
              <div
                v-for="msg in messages"
                :key="msg.id"
                class="flex"
                :class="msg.isSelf ? 'justify-end' : 'justify-start'"
              >
                <div class="flex gap-2 max-w-[70%]" :class="msg.isSelf ? 'flex-row-reverse' : ''">
                  <el-avatar :size="32" :src="msg.isSelf ? authStore.user?.avatar : msg.senderAvatar" />
                  <div>
                    <div
                      class="px-4 py-2.5 rounded-2xl text-sm leading-relaxed"
                      :class="msg.isSelf
                        ? 'bg-indigo-500 text-white rounded-tr-sm'
                        : 'bg-gray-100 dark:bg-gray-800 rounded-tl-sm'"
                    >
                      {{ msg.content }}
                    </div>
                    <p class="text-xs text-gray-400 mt-1" :class="msg.isSelf ? 'text-right' : ''">
                      {{ formatTime(msg.createTime) }}
                    </p>
                  </div>
                </div>
              </div>
            </div>
            <el-empty v-if="!msgLoading && !messages.length" description="暂无消息，发送第一条吧" :image-size="60" />
          </el-scrollbar>

          <div class="p-4 border-t border-gray-100 dark:border-gray-700">
            <div class="flex gap-3">
              <el-input
                v-model="inputText"
                placeholder="输入消息..."
                @keyup.enter="handleSend"
              />
              <el-button type="primary" :icon="Promotion" :loading="sending" @click="handleSend">发送</el-button>
            </div>
          </div>
        </template>

        <div v-else class="flex-1 flex items-center justify-center text-gray-400">
          <div class="text-center">
            <el-icon :size="48" class="mb-3 opacity-30"><ChatDotRound /></el-icon>
            <p>选择一个会话开始聊天</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue'
import { Search, Promotion, ChatDotRound } from '@element-plus/icons-vue'
import { getConversations, getConversation, sendMessage } from '@/api/message'
import { useAuthStore } from '@/stores/auth'
import { formatTime } from '@/utils/format'
import type { Conversation, Message } from '@/types'

const authStore = useAuthStore()
const convLoading = ref(false)
const msgLoading = ref(false)
const sending = ref(false)
const conversations = ref<Conversation[]>([])
const messages = ref<Message[]>([])
const activeUserId = ref<number>()
const activeUser = ref<Conversation | null>(null)
const searchKey = ref('')
const inputText = ref('')
const msgScrollRef = ref()

const filteredConversations = computed(() => {
  if (!searchKey.value) return conversations.value
  const key = searchKey.value.toLowerCase()
  return conversations.value.filter((c) => c.nickname.toLowerCase().includes(key))
})

async function loadConversations() {
  convLoading.value = true
  try {
    const res = await getConversations()
    conversations.value = res.data
  } finally {
    convLoading.value = false
  }
}

async function selectConversation(conv: Conversation) {
  activeUserId.value = conv.userId
  activeUser.value = conv
  msgLoading.value = true
  try {
    const res = await getConversation(conv.userId)
    messages.value = res.data
    conv.unreadCount = 0
    await nextTick()
    scrollToBottom()
  } finally {
    msgLoading.value = false
  }
}

function scrollToBottom() {
  const wrap = msgScrollRef.value?.wrapRef
  if (wrap) wrap.scrollTop = wrap.scrollHeight
}

async function handleSend() {
  if (!inputText.value.trim() || !activeUserId.value) return
  sending.value = true
  try {
    await sendMessage({ receiverId: activeUserId.value, content: inputText.value })
    inputText.value = ''
    const res = await getConversation(activeUserId.value)
    messages.value = res.data
    await nextTick()
    scrollToBottom()
  } finally {
    sending.value = false
  }
}

onMounted(loadConversations)
</script>

<style scoped>
.conv-item:hover {
  background: rgba(99, 102, 241, 0.06);
}
.conv-item.active {
  background: rgba(99, 102, 241, 0.12);
  border-right: 3px solid #6366f1;
}
</style>
