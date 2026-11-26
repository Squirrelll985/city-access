<template>
  <div class="page">
    <div class="card-box" v-loading="loading">
      <el-page-header content="公告详情" @back="$router.back()"/>
      <template v-if="notice">
        <h2 class="notice-title">{{ notice.title }}</h2>
        <p class="muted">发布时间：{{ notice.createTime }}</p>
        <el-divider/>
        <div class="notice-content">{{ notice.content }}</div>
      </template>
    </div>
  </div>
</template>

<script>
import { getNotice } from '../api'

export default {
  name: 'NoticeDetail',
  data() {
    return {
      loading: false,
      notice: null
    }
  },
  mounted() {
    this.loading = true
    getNotice(this.$route.params.id).then(res => {
      this.notice = res.data
    }).finally(() => {
      this.loading = false
    })
  }
}
</script>

<style scoped>
.notice-title {
  margin: 22px 0 8px;
  font-size: 20px;
  text-align: center;
}

.notice-content {
  white-space: pre-wrap;
  line-height: 2;
  font-size: 15px;
  text-indent: 2em;
}
</style>
