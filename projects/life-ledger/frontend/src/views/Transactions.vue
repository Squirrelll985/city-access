<template>
  <AppLayout title="记账核心">
    <el-card>
      <div class="toolbar">
        <el-input v-model="filters.keyword" placeholder="搜索商户或备注" clearable />
        <el-select v-model="filters.type" placeholder="类型" clearable><el-option label="支出" value="EXPENSE" /><el-option label="收入" value="INCOME" /></el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button type="warning" @click="$router.push('/assistant?voice=1')">语音记账</el-button>
        <el-button type="success" @click="openDialog()">新增账单</el-button>
      </div>
      <el-table :data="rows" stripe>
        <el-table-column prop="transactionDate" label="日期" />
        <el-table-column prop="type" label="类型" />
        <el-table-column prop="amount" label="金额" />
        <el-table-column prop="categoryName" label="分类" />
        <el-table-column prop="merchant" label="商户" />
        <el-table-column prop="note" label="备注" />
        <el-table-column label="操作"><template slot-scope="scope"><el-button size="mini" @click="openDialog(scope.row)">编辑</el-button><el-button size="mini" type="danger" @click="remove(scope.row.id)">删除</el-button></template></el-table-column>
      </el-table>
    </el-card>
    <el-dialog title="账单" :visible.sync="visible">
      <el-form :model="form" label-width="80px">
        <el-form-item label="类型"><el-select v-model="form.type"><el-option label="支出" value="EXPENSE" /><el-option label="收入" value="INCOME" /></el-select></el-form-item>
        <el-form-item label="金额"><el-input-number v-model="form.amount" :min="0" /></el-form-item>
        <el-form-item label="日期"><el-date-picker v-model="form.transactionDate" value-format="yyyy-MM-dd" /></el-form-item>
        <el-form-item label="分类"><el-select v-model="form.categoryId"><el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" /></el-select></el-form-item>
        <el-form-item label="商户"><el-input v-model="form.merchant" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.note" /></el-form-item>
        <el-form-item><el-checkbox v-model="form.manualCategory">手动调整分类标签</el-checkbox></el-form-item>
      </el-form>
      <span slot="footer"><el-button @click="visible=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></span>
    </el-dialog>
  </AppLayout>
</template>

<script>
import AppLayout from '../components/AppLayout.vue'
import { listTransactions, createTransaction, updateTransaction, deleteTransaction } from '../api/transactions'
import { listCategories } from '../api/categories'

export default {
  components: { AppLayout },
  data() { return { rows: [], categories: [], filters: {}, visible: false, form: {} } },
  async created() { this.categories = await listCategories(); this.load() },
  methods: {
    async load() { this.rows = await listTransactions(this.filters) },
    openDialog(row) { this.form = row ? { ...row } : { type: 'EXPENSE', amount: 0, transactionDate: new Date().toISOString().slice(0, 10), manualCategory: false }; this.visible = true },
    async save() { this.form.id ? await updateTransaction(this.form.id, this.form) : await createTransaction(this.form); this.visible = false; this.load() },
    async remove(id) { await deleteTransaction(id); this.load() }
  }
}
</script>
