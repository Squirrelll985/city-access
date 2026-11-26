<template>
  <div class="comment-item" :class="`is-depth-${Math.min(depth, 2)}`">
    <div class="comment-item__avatar">
      <img v-if="comment.avatar" :src="comment.avatar" :alt="nickname" />
      <span v-else>{{ initial }}</span>
    </div>
    <div class="comment-item__main">
      <div class="comment-item__head">
        <strong>{{ nickname }}</strong>
        <time>{{ timeAgo(comment.createTime) }}</time>
      </div>
      <p class="comment-item__content">{{ comment.content }}</p>
      <div class="comment-item__actions">
        <button v-if="depth < 2" type="button" @click="$emit('reply', comment)">回复</button>
      </div>
      <div v-if="children.length" class="comment-item__children">
        <CommentItem
          v-for="child in children"
          :key="child.commentId"
          :comment="child"
          :depth="depth + 1"
          @reply="$emit('reply', $event)"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { timeAgo } from '@/utils/format'

defineOptions({ name: 'CommentItem' })

const props = defineProps({
  comment: {
    type: Object,
    required: true
  },
  depth: {
    type: Number,
    default: 0
  }
})

defineEmits(['reply'])

const nickname = computed(
  () => props.comment.nickname || props.comment.username || '匿名用户'
)

const initial = computed(() => String(nickname.value).trim().slice(0, 1))

const children = computed(() =>
  Array.isArray(props.comment.children) ? props.comment.children : []
)
</script>

<style scoped>
.comment-item {
  display: flex;
  gap: 12px;
  padding: 16px 0;
}

.comment-item + .comment-item {
  border-top: 1px dashed #eef1f6;
}

.comment-item.is-depth-1 {
  padding: 14px 16px;
  border-radius: 8px;
  background: #f9fbfe;
}

.comment-item.is-depth-2 {
  padding: 12px;
}

.comment-item__avatar {
  display: grid;
  flex: none;
  width: 36px;
  height: 36px;
  overflow: hidden;
  place-items: center;
  border-radius: 50%;
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #7d9cc9, #a9bedb);
}

.comment-item__avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.comment-item__main {
  flex: 1;
  min-width: 0;
}

.comment-item__head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 10px;
}

.comment-item__head strong {
  font-size: 13.5px;
  font-weight: 600;
  color: #33415a;
}

.comment-item__head time {
  font-size: 11.5px;
  color: var(--text-3);
}

.comment-item__content {
  margin-top: 6px;
  font-size: 13.5px;
  line-height: 1.8;
  color: #4b5769;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.comment-item__actions {
  margin-top: 6px;
}

.comment-item__actions button {
  font-size: 12px;
  color: var(--text-3);
  transition: color 0.18s ease;
}

.comment-item__actions button:hover {
  color: var(--brand);
}

.comment-item__children {
  margin-top: 10px;
  padding-left: 2px;
  border-left: 2px solid #eef2f8;
}

.comment-item__children :deep(.comment-item) {
  padding-left: 12px;
  border-top: 0;
}

.comment-item__children :deep(.comment-item + .comment-item) {
  margin-top: 4px;
}

@media (max-width: 600px) {
  .comment-item__avatar {
    width: 32px;
    height: 32px;
    font-size: 13px;
  }
}
</style>
