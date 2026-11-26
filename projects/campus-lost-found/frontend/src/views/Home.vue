<template>
  <div class="page">
    <div class="card-box">
      <el-tabs v-model="activeTab" @tab-click="handleTabChange">
        <el-tab-pane label="失物信息" name="lost"></el-tab-pane>
        <el-tab-pane label="招领信息" name="found"></el-tab-pane>
      </el-tabs>

      <el-form :inline="true" class="search-form">
        <el-form-item>
          <el-input v-model="query.keyword" placeholder="按标题 / 描述 / 地点搜索" clearable
                    style="width: 280px" @keyup.enter.native="search"/>
        </el-form-item>
        <el-form-item>
          <el-select v-model="query.category" placeholder="全部类别" clearable style="width: 140px">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c"/>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="search">搜索</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="list" stripe style="width: 100%">
        <el-table-column label="图片" width="140">
          <template slot-scope="{ row }">
            <img v-if="row.image" :src="row.image" class="thumb" alt="物品图片"/>
            <div v-else class="thumb-empty">暂无图片</div>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="170" show-overflow-tooltip/>
        <el-table-column prop="category" label="类别" width="100"/>
        <el-table-column :label="locationLabel" min-width="150" show-overflow-tooltip>
          <template slot-scope="{ row }">
            {{ activeTab === 'lost' ? row.lostLocation : row.foundLocation }}
          </template>
        </el-table-column>
        <el-table-column :label="dateLabel" width="120">
          <template slot-scope="{ row }">
            {{ activeTab === 'lost' ? row.lostDate : row.foundDate }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template slot-scope="{ row }">
            <el-tag :type="row.status === '已认领' ? 'success' : 'warning'" size="small">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template slot-scope="{ row }">
            <el-button type="text" @click="goDetail(row)">查看详情</el-button>
          </template>
        </el-table-column>
        <template slot="empty">
          <div style="padding: 30px; color: #909399">暂无相关{{ activeTab === 'lost' ? '失物' : '招领' }}信息</div>
        </template>
      </el-table>

      <el-pagination background class="pager" layout="total, prev, pager, next"
                     :total="total" :page-size="size" :current-page="page"
                     @current-change="handlePageChange"/>
    </div>
  </div>
</template>

<script>
import { listLost, listFound } from '../api'

export default {
  name: 'Home',
  data() {
    return {
      activeTab: 'lost',
      loading: false,
      list: [],
      total: 0,
      page: 1,
      size: 8,
      query: { keyword: '', category: '' },
      categories: ['证件类', '电子产品', '生活用品', '学习用品', '衣物', '其他']
    }
  },
  computed: {
    locationLabel() {
      return this.activeTab === 'lost' ? '丢失地点' : '拾获地点'
    },
    dateLabel() {
      return this.activeTab === 'lost' ? '丢失时间' : '拾获时间'
    }
  },
  mounted() {
    this.fetchData()
  },
  methods: {
    fetchData() {
      this.loading = true
      const params = {
        page: this.page,
        size: this.size,
        keyword: this.query.keyword || undefined,
        category: this.query.category || undefined
      }
      const request = this.activeTab === 'lost' ? listLost(params) : listFound(params)
      request.then(res => {
        this.list = res.data.records || []
        this.total = res.data.total || 0
      }).finally(() => {
        this.loading = false
      })
    },
    handleTabChange() {
      this.page = 1
      this.list = []
      this.fetchData()
    },
    search() {
      this.page = 1
      this.fetchData()
    },
    reset() {
      this.query.keyword = ''
      this.query.category = ''
      this.page = 1
      this.fetchData()
    },
    handlePageChange(page) {
      this.page = page
      this.fetchData()
    },
    goDetail(row) {
      this.$router.push(`/item/${this.activeTab}/${row.itemId}`)
    }
  }
}
</script>

<style scoped>
.search-form {
  margin-top: 6px;
}

.pager {
  margin-top: 16px;
  text-align: right;
}
</style>
