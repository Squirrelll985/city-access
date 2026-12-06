<template>
  <el-card>
    <template #header>
      捐赠点配置
      <el-button type="primary" style="float: right" @click="openEdit()">新增</el-button>
    </template>
    <el-table :data="rows" border v-loading="loading">
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="address" label="地址" show-overflow-tooltip />
      <el-table-column prop="openTime" label="开放时间" min-width="120" show-overflow-tooltip />
      <el-table-column prop="enabled" label="启用" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '是' : '否' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="dlg" :title="form.id ? '编辑捐赠点' : '新增捐赠点'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="form.address" />
        </el-form-item>
        <el-form-item label="开放时间">
          <el-input v-model="form.openTime" placeholder="如：工作日 10:00-18:00、每周六 14:00-17:00" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" rows="2" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const rows = ref([]);
const loading = ref(true);
const dlg = ref(false);
const form = reactive({
  id: null,
  name: '',
  address: '',
  openTime: '',
  description: '',
  enabled: true,
});

async function load() {
  const { data } = await http.get('/api/admin/points');
  rows.value = data || [];
}

onMounted(async () => {
  try {
    await load();
  } finally {
    loading.value = false;
  }
});

function openEdit(row) {
  if (row) {
    form.id = row.id;
    form.name = row.name;
    form.address = row.address || '';
    form.openTime = row.openTime || '';
    form.description = row.description || '';
    form.enabled = !!row.enabled;
  } else {
    form.id = null;
    form.name = '';
    form.address = '';
    form.openTime = '';
    form.description = '';
    form.enabled = true;
  }
  dlg.value = true;
}

async function save() {
  try {
    if (form.id) {
      await http.put('/api/admin/points/' + form.id, {
        name: form.name,
        address: form.address,
        openTime: form.openTime,
        description: form.description,
        enabled: form.enabled,
      });
    } else {
      await http.post('/api/admin/points', {
        name: form.name,
        address: form.address,
        openTime: form.openTime,
        description: form.description,
        enabled: form.enabled,
      });
    }
    ElMessage.success('已保存');
    dlg.value = false;
    await load();
  } catch (e) {
    ElMessage.error(e.message);
  }
}
</script>
