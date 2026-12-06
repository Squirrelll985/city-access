<template>
  <el-card>
    <template #header>
      <span>积分礼品管理</span>
      <el-button type="primary" style="float: right" @click="openCreate">新增礼品</el-button>
    </template>
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="id" label="#" width="70" />
      <el-table-column label="图片" width="88">
        <template #default="{ row }">
          <el-image
            v-if="row.imageUrl"
            :src="row.imageUrl"
            fit="cover"
            class="tbl-thumb"
            :preview-src-list="[row.imageUrl]"
            preview-teleported
          />
          <span v-else class="no-img">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column prop="costPoints" label="所需积分" width="100" />
      <el-table-column label="库存" width="100">
        <template #default="{ row }">
          {{ row.stock == null ? '不限' : row.stock }}
        </template>
      </el-table-column>
      <el-table-column label="上架" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '是' : '否' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" width="80" />
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dlg" :title="form.id ? '编辑礼品' : '新增礼品'" width="560px" @closed="reset">
      <el-form :model="form" label-width="100px">
        <el-form-item label="礼品图片">
          <div class="img-row">
            <el-image
              v-if="form.imageUrl"
              :src="form.imageUrl"
              fit="cover"
              class="dlg-preview"
              :preview-src-list="[form.imageUrl]"
              preview-teleported
            />
            <div v-else class="dlg-preview empty">预览</div>
            <div class="img-actions">
              <el-upload :http-request="uploadGiftImage" :show-file-list="false" accept="image/*">
                <el-button size="small" type="primary">上传图片</el-button>
              </el-upload>
              <el-input
                v-model="form.imageUrl"
                placeholder="或粘贴图片 URL（/uploads/… 或 https://…）"
                clearable
                size="small"
                class="url-inp"
              />
              <el-button v-if="form.imageUrl" size="small" link type="danger" @click="form.imageUrl = ''">
                清除图片
              </el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" rows="3" />
        </el-form-item>
        <el-form-item label="所需积分" required>
          <el-input-number v-model="form.costPoints" :min="1" :step="10" />
        </el-form-item>
        <el-form-item label="库存">
          <div class="row">
            <el-checkbox v-model="unlimitedStock">不限库存</el-checkbox>
            <el-input-number v-if="!unlimitedStock" v-model="form.stock" :min="0" class="num" />
          </div>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" />
        </el-form-item>
        <el-form-item label="上架">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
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
const saving = ref(false);
const unlimitedStock = ref(true);
const form = reactive({
  id: null,
  name: '',
  description: '',
  imageUrl: '',
  costPoints: 100,
  stock: null,
  sortOrder: 0,
  enabled: true,
});

async function fetchList() {
  loading.value = true;
  try {
    const { data } = await http.get('/api/admin/redeem-items');
    rows.value = data || [];
  } finally {
    loading.value = false;
  }
}

onMounted(fetchList);

function reset() {
  form.id = null;
  form.name = '';
  form.description = '';
  form.imageUrl = '';
  form.costPoints = 100;
  form.stock = 100;
  form.sortOrder = 0;
  form.enabled = true;
  unlimitedStock.value = true;
}

function openCreate() {
  reset();
  dlg.value = true;
}

function openEdit(row) {
  form.id = row.id;
  form.name = row.name;
  form.description = row.description || '';
  form.imageUrl = row.imageUrl || '';
  form.costPoints = row.costPoints;
  unlimitedStock.value = row.stock == null;
  form.stock = row.stock == null ? 100 : row.stock;
  form.sortOrder = row.sortOrder ?? 0;
  form.enabled = !!row.enabled;
  dlg.value = true;
}

function buildBody() {
  return {
    name: form.name,
    description: form.description,
    imageUrl: form.imageUrl,
    costPoints: form.costPoints,
    stock: unlimitedStock.value ? null : form.stock,
    sortOrder: form.sortOrder,
    enabled: form.enabled,
  };
}

async function save() {
  saving.value = true;
  try {
    const body = buildBody();
    if (form.id) {
      await http.put('/api/admin/redeem-items/' + form.id, body);
    } else {
      await http.post('/api/admin/redeem-items', body);
    }
    ElMessage.success('已保存');
    dlg.value = false;
    await fetchList();
  } catch (e) {
    ElMessage.error(e.message || '失败');
  } finally {
    saving.value = false;
  }
}

async function uploadGiftImage(opt) {
  try {
    const fd = new FormData();
    const raw = opt.file?.raw ?? opt.file;
    fd.append('file', raw);
    const { data } = await http.post('/api/upload', fd);
    const url = data?.url || '';
    if (!url) throw new Error('上传失败');
    form.imageUrl = url;
    if (form.id) {
      await http.put('/api/admin/redeem-items/' + form.id, buildBody());
      ElMessage.success('图片已上传并保存');
      await fetchList();
    } else {
      ElMessage.success('图片已上传，请点击保存写入礼品');
    }
    opt.onSuccess?.({ url });
  } catch (e) {
    ElMessage.error(e.message || '上传失败');
    opt.onError?.(e);
  }
}
</script>

<style scoped>
.row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.num {
  width: 160px;
}
.tbl-thumb {
  width: 56px;
  height: 56px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
}
.no-img {
  color: #94a3b8;
  font-size: 13px;
}
.img-row {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  flex-wrap: wrap;
  width: 100%;
}
.dlg-preview {
  width: 120px;
  height: 120px;
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  flex-shrink: 0;
}
.dlg-preview.empty {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f8fafc;
  color: #94a3b8;
  font-size: 13px;
}
.img-actions {
  flex: 1;
  min-width: 200px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
}
.url-inp {
  width: 100%;
}
</style>
