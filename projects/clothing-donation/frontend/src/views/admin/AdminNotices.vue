<template>
  <el-card>
    <template #header>
      信息公示 / 活动公告
      <el-button type="primary" style="float: right" @click="openCreate">发布</el-button>
    </template>
    <el-table :data="rows" border v-loading="loading">
      <el-table-column prop="id" label="#" width="70" />
      <el-table-column prop="title" label="标题" show-overflow-tooltip />
      <el-table-column prop="publishTime" label="时间" width="170">
        <template #default="{ row }">{{ fmt(row.publishTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="dlg" title="发布公告" width="560px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" />
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" rows="6" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.noticeType">
            <el-option label="活动" value="ACTIVITY" />
            <el-option label="系统" value="SYSTEM" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" @click="save">发布</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import http from '../../api/http';

const rows = ref([]);
const loading = ref(true);
const dlg = ref(false);
const form = reactive({ title: '', content: '', noticeType: 'ACTIVITY' });

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : '';
}

async function load() {
  const { data } = await http.get('/api/public/notices');
  rows.value = data || [];
}

onMounted(async () => {
  try {
    await load();
  } finally {
    loading.value = false;
  }
});

function openCreate() {
  form.title = '';
  form.content = '';
  form.noticeType = 'ACTIVITY';
  dlg.value = true;
}

async function save() {
  try {
    await http.post('/api/admin/notices', { ...form });
    ElMessage.success('已发布');
    dlg.value = false;
    await load();
  } catch (e) {
    ElMessage.error(e.message);
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm('确定删除？');
    await http.delete('/api/admin/notices/' + row.id);
    ElMessage.success('已删除');
    await load();
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message);
  }
}
</script>
