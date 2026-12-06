<template>
  <AppLayout title="预算管理">
    <el-card>
      <el-alert v-for="item in warningRows" :key="`warning-${item.id}`" :title="warningTitle(item)" :description="warningDescription(item)" :type="tagType(item) === 'danger' ? 'error' : 'warning'" show-icon class="mb" />
      <div class="toolbar"><el-button type="primary" @click="visible=true">新增预算</el-button></div>
      <el-table :data="rows">
        <el-table-column prop="budgetMonth" label="月份" />
        <el-table-column prop="categoryName" label="分类" />
        <el-table-column prop="amount" label="预算" />
        <el-table-column prop="usedAmount" label="已用" />
        <el-table-column prop="alertThreshold" label="预警阈值" />
        <el-table-column label="使用进度" min-width="180">
          <template slot-scope="scope">
            <el-progress :percentage="usagePercent(scope.row)" :status="progressStatus(scope.row)" />
          </template>
        </el-table-column>
        <el-table-column label="状态">
          <template slot-scope="scope">
            <el-tag :type="tagType(scope.row)">{{ statusText(scope.row) }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    <el-dialog title="预算" :visible.sync="visible"><el-form :model="form" label-width="90px"><el-form-item label="月份"><el-date-picker v-model="form.budgetMonth" type="month" value-format="yyyy-MM" /></el-form-item><el-form-item label="分类"><el-select v-model="form.categoryId" clearable><el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" /></el-select></el-form-item><el-form-item label="金额"><el-input-number v-model="form.amount" :min="0" /></el-form-item><el-form-item label="预警阈值"><el-input-number v-model="form.alertThreshold" :min="1" :max="100" /></el-form-item></el-form><span slot="footer"><el-button @click="visible=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></span></el-dialog>
  </AppLayout>
</template>
<script>
import AppLayout from '../components/AppLayout.vue'
import { listBudgets, createBudget } from '../api/budgets'
import { listCategories } from '../api/categories'
export default {
  components: { AppLayout },
  data() { return { rows: [], categories: [], visible: false, form: { alertThreshold: 80 } } },
  computed: {
    warningRows() {
      return this.rows.filter(row => this.statusText(row) !== '正常')
    }
  },
  async created() { this.categories = await listCategories(); this.load() },
  methods: {
    async load() { this.rows = await listBudgets() },
    async save() { await createBudget(this.form); this.visible = false; this.load() },
    usagePercent(row) {
      if (!row.amount || row.amount <= 0) return 0
      return Math.min(100, Number(((Number(row.usedAmount || 0) / Number(row.amount)) * 100).toFixed(2)))
    },
    isOverThreshold(row) {
      return this.usagePercent(row) >= Number(row.alertThreshold || 100)
    },
    progressStatus(row) {
      if (Number(row.usedAmount || 0) >= Number(row.amount || 0) && Number(row.amount || 0) > 0) return 'exception'
      if (this.isOverThreshold(row)) return 'warning'
      return 'success'
    },
    tagType(row) {
      if (Number(row.usedAmount || 0) >= Number(row.amount || 0) && Number(row.amount || 0) > 0) return 'danger'
      if (this.isOverThreshold(row)) return 'warning'
      return 'success'
    },
    statusText(row) {
      if (Number(row.usedAmount || 0) >= Number(row.amount || 0) && Number(row.amount || 0) > 0) return '已超支'
      if (this.isOverThreshold(row)) return '接近上限'
      return '正常'
    },
    warningTitle(row) {
      return `${row.categoryName || '总预算'}${this.statusText(row)}`
    },
    warningDescription(row) {
      return `已用 ¥${row.usedAmount || 0} / ¥${row.amount || 0}，达到 ${this.usagePercent(row)}%，预警阈值 ${row.alertThreshold || 80}%`
    }
  }
}
</script>
