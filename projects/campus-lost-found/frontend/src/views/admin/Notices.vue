<template>
  <div>
    <el-card shadow="never">
      <div class="card-head">
        <span class="card-title">公告管理</span>
        <el-button type="primary" icon="el-icon-plus" @click="openDialog()">发布公告</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="noticeId" label="ID" width="70"/>
        <el-table-column prop="title" label="公告标题" min-width="220"/>
        <el-table-column prop="createTime" label="发布时间" width="170"/>
        <el-table-column label="操作" width="140">
          <template slot-scope="{ row }">
            <el-button type="text" @click="openDialog(row)">编辑</el-button>
            <el-button type="text" style="color: #f56c6c" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination background class="pager" layout="total, prev, pager, next"
                     :total="total" :page-size="size" :current-page="page"
                     @current-change="handlePageChange"/>
    </el-card>

    <el-dialog :title="form.noticeId ? '编辑公告' : '发布公告'" :visible.sync="dialogVisible" width="600px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="form.title" maxlength="100" placeholder="请输入公告标题"/>
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="8" maxlength="2000" show-word-limit
                    placeholder="请输入公告内容"/>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保 存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { listNotices, addNotice, updateNotice, deleteNotice } from '../../api'

export default {
  name: 'AdminNotices',
  data() {
    return {
      loading: false,
      saving: false,
      list: [],
      total: 0,
      page: 1,
      size: 10,
      dialogVisible: false,
      form: { noticeId: null, title: '', content: '' }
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
    openDialog(row) {
      this.form = row
        ? { noticeId: row.noticeId, title: row.title, content: row.content }
        : { noticeId: null, title: '', content: '' }
      this.dialogVisible = true
    },
    save() {
      if (!this.form.title.trim() || !this.form.content.trim()) {
        this.$message.warning('标题和内容不能为空')
        return
      }
      this.saving = true
      const request = this.form.noticeId
        ? updateNotice(this.form.noticeId, this.form)
        : addNotice(this.form)
      request.then(() => {
        this.$message.success('保存成功')
        this.dialogVisible = false
        this.fetchData()
      }).finally(() => {
        this.saving = false
      })
    },
    remove(row) {
      this.$confirm(`确定删除公告「${row.title}」吗？`, '提示', { type: 'warning' }).then(() => {
        deleteNotice(row.noticeId).then(() => {
          this.$message.success('删除成功')
          this.fetchData()
        })
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
}

.pager {
  margin-top: 16px;
  text-align: right;
}
</style>
