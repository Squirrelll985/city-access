<template>
  <div class="tabbar-wrap">
    <van-tabbar :model-value="active" active-color="#1f6f5f" inactive-color="#93a29b" route>
      <van-tabbar-item replace to="/home" icon="wap-home-o">首页</van-tabbar-item>
      <van-tabbar-item replace to="/chat" icon="chat-o">智能问答</van-tabbar-item>
      <van-tabbar-item replace to="/profile" icon="user-o">我的</van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const active = computed(() => {
  if (route.path.startsWith('/profile') || route.path.startsWith('/sessions')) return 2
  if (route.path.startsWith('/chat')) return 1
  return 0
})
</script>
