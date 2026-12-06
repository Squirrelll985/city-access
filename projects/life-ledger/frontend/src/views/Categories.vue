<template>
  <AppLayout title="分类管理">
    <el-card>
      <div class="toolbar"><el-button type="primary" @click="openDialog()">新增分类</el-button></div>
      <el-table :data="rows"><el-table-column prop="name" label="名称" /><el-table-column prop="type" label="类型" /><el-table-column prop="systemDefault" label="系统默认" /><el-table-column label="操作"><template slot-scope="scope"><el-button size="mini" @click="openDialog(scope.row)" :disabled="scope.row.systemDefault">编辑</el-button><el-button size="mini" type="danger" @click="remove(scope.row.id)" :disabled="scope.row.systemDefault">删除</el-button></template></el-table-column></el-table>
    </el-card>
    <el-dialog title="分类" :visible.sync="visible"><el-form :model="form" label-width="80px"><el-form-item label="名称"><el-input v-model="form.name" /></el-form-item><el-form-item label="类型"><el-select v-model="form.type"><el-option label="支出" value="EXPENSE" /><el-option label="收入" value="INCOME" /></el-select></el-form-item><el-form-item label="颜色"><el-color-picker v-model="form.color" /></el-form-item></el-form><span slot="footer"><el-button @click="visible=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></span></el-dialog>
  </AppLayout>
</template>
<script>
import AppLayout from '../components/AppLayout.vue'
import { listCategories, createCategory, updateCategory, deleteCategory } from '../api/categories'
export default { components: { AppLayout }, data() { return { rows: [], visible: false, form: {} } }, created() { this.load() }, methods: { async load() { this.rows = await listCategories() }, openDialog(row) { this.form = row ? { ...row } : { type: 'EXPENSE', color: '#409eff' }; this.visible = true }, async save() { this.form.id ? await updateCategory(this.form.id, this.form) : await createCategory(this.form); this.visible = false; this.load() }, async remove(id) { await deleteCategory(id); this.load() } } }
</script>
