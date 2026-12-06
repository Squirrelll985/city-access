<template>
  <el-card shadow="never">
    <template #header>捐赠反馈管理</template>
    <el-table :data="rows" border v-loading="loading" max-height="560">
      <el-table-column prop="id" label="#" width="70" />
      <el-table-column prop="username" label="用户" width="120" />
      <el-table-column prop="realName" label="姓名" width="100" />
      <el-table-column prop="donationId" label="关联捐赠单" width="110" />
      <el-table-column prop="title" label="反馈标题" min-width="140" show-overflow-tooltip />
      <el-table-column prop="rating" label="评分" width="80">
        <template #default="{ row }">
          <span v-if="row.rating">{{ row.rating }} 星</span>
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column prop="content" label="反馈内容" min-width="200" show-overflow-tooltip />
      <el-table-column label="反馈图片" width="100">
        <template #default="{ row }">
          <el-image v-if="row.imageUrl" :src="row.imageUrl" fit="cover" class="thumb" :preview-src-list="[row.imageUrl]" />
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column prop="adminReply" label="管理员回复" min-width="160" show-overflow-tooltip />
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="openReply(row)">回复</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dlg" title="回复反馈" width="520px" destroy-on-close>
      <el-input v-model="replyText" type="textarea" rows="5" placeholder="填写对用户的回复" />
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveReply">提交</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const rows = ref([]);
const loading = ref(true);
const dlg = ref(false);
const cur = ref(null);
const replyText = ref('');
const saving = ref(false);

async function load() {
  const { data } = await http.get('/api/admin/feedback');
  rows.value = data || [];
}

onMounted(async () => {
  try {
    await load();
  } finally {
    loading.value = false;
  }
});

function openReply(row) {
  cur.value = row;
  replyText.value = row.adminReply || '';
  dlg.value = true;
}

async function saveReply() {
  if (!cur.value) return;
  saving.value = true;
  try {
    await http.put('/api/admin/feedback/' + cur.value.id + '/reply', { reply: replyText.value });
    ElMessage.success('已回复');
    dlg.value = false;
    await load();
  } catch (e) {
    ElMessage.error(e.message);
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.thumb {
  width: 48px;
  height: 48px;
  border-radius: 6px;
}
</style>
