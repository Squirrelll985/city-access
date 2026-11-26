<template>
  <div class="page">
    <div class="card-box">
      <h3 class="title">系统公告</h3>
      <div v-loading="loading">
        <div v-for="n in list" :key="n.noticeId" class="notice-item" @click="goDetail(n)">
          <div class="notice-title">{{ n.title }}</div>
          <div class="muted">{{ n.createTime }}</div>
        </div>
        <div v-if="!loading && !list.length" class="muted" style="padding: 20px 0">暂无公告</div>
      </div>
      <el-pagination background class="pager" layout="total, prev, pager, next"
                     :total="total" :page-size="size" :current-page="page"
                     @current-change="handlePageChange"/>
    </div>
  </div>
</template>

<script>
import { listNotices } from '../api'

export default {
  name: 'Notices',
  data() {
    return {
      loading: false,
      list: [],
      total: 0,
      page: 1,
      size: 10
    }
  },
  mounted() {
    this.fetchData()
  },
  methods: {
    fetchData() {
      this.loading = true
      listNotices({ page: this.page, size: this.size }).then(res => {
        this.list = res.data.records || []
        this.total = res.data.total || 0
      }).finally(() => {
        this.loading = false
      })
    },
    handlePageChange(page) {
      this.page = page
      this.fetchData()
    },
    goDetail(notice) {
      this.$router.push(`/notices/${notice.noticeId}`)
    }
  }
}
</script>

<style scoped>
.notice-item {
  padding: 14px 4px;
  border-bottom: 1px solid #f0f2f5;
  cursor: pointer;
}

.notice-item:hover .notice-title {
  color: #1f6feb;
}

.notice-title {
  font-size: 15px;
  margin-bottom: 6px;
}

.pager {
  margin-top: 16px;
  text-align: right;
}
</style>
