<template>
  <div class="dc">
    <el-card shadow="never" class="banner">
      <div class="banner-inner">
        <div class="banner-copy">
          <h1>捐赠中心</h1>
          <p>浏览校园衣物捐赠档案，所有登记记录集中展示。管理员可在此新增、编辑和删除记录。</p>
        </div>
        <div class="banner-actions">
          <span v-if="isAdmin" class="admin-badge">管理员可维护</span>
          <el-button v-if="isAdmin" type="primary" class="add-btn" @click="openCreate">
            <el-icon><Plus /></el-icon>
            <span>新增捐赠</span>
          </el-button>
        </div>
      </div>
    </el-card>

    <div class="search-toolbar">
      <el-input
        v-model="keyword"
        clearable
        :prefix-icon="Search"
        placeholder="搜索衣物名称、捐赠人或记录编号"
        class="search-input"
      />
      <el-select v-model="statusFilter" clearable placeholder="全部状态" class="status-select">
        <el-option label="待审核" value="PENDING" />
        <el-option label="已通过" value="APPROVED" />
        <el-option label="已拒绝" value="REJECTED" />
      </el-select>
      <el-button class="reset-btn" @click="resetFilters">
        <el-icon><RefreshLeft /></el-icon>
        重置
      </el-button>
      <span class="result-count">共 {{ filteredItems.length }} 条记录</span>
    </div>

    <div v-loading="loading" class="grid">
      <el-empty
        v-if="!loading && !filteredItems.length"
        description="没有找到符合条件的捐赠记录"
        class="empty-state"
      >
        <el-button v-if="keyword || statusFilter" size="small" @click="resetFilters">
          清除筛选
        </el-button>
      </el-empty>

      <el-card v-for="row in filteredItems" :key="row.id" class="item" shadow="never">
        <div class="img-wrap">
          <el-image
            v-if="row.photos?.length"
            :src="row.photos[0]"
            fit="cover"
            class="cover"
            :preview-src-list="[row.photos[0]]"
            preview-teleported
          />
          <div v-else class="no-img">暂无图片</div>
          <span class="status-badge" :class="statusClass(row.auditStatus)">
            {{ auditLabel(row.auditStatus) }}
          </span>
        </div>

        <div class="meta">
          <div class="type">{{ row.clothingType }}</div>
          <div class="info">数量 {{ row.quantity }} · {{ row.itemCondition }}</div>
          <div class="donor">{{ row.donorName }} · #{{ row.id }}</div>
          <div class="time">{{ formatTime(row.createTime) }}</div>
        </div>

        <div v-if="isAdmin" class="card-footer">
          <el-button link class="footer-btn" @click="openEdit(row)">
            <el-icon><Edit /></el-icon>
            编辑
          </el-button>
          <el-button link class="footer-btn" @click="openPhotoEdit(row)">
            <el-icon><Picture /></el-icon>
            图片
          </el-button>
          <el-button link class="footer-btn delete" @click="remove(row)">
            <el-icon><Delete /></el-icon>
            删除
          </el-button>
        </div>
      </el-card>
    </div>

    <el-dialog
      v-model="formDlg"
      :title="editingId ? '编辑捐赠' : '新增捐赠'"
      width="620px"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form :model="form" label-width="96px">
        <el-form-item label="捐赠人">
          <el-select v-model="form.donorUserId" filterable placeholder="请选择捐赠用户" class="full">
            <el-option
              v-for="u in userOptions"
              :key="u.id"
              :label="u.realName || u.nickname || u.username || ('用户' + u.id)"
              :value="u.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="捐赠点位">
          <el-select v-model="form.pointId" filterable placeholder="请选择捐赠点位" class="full">
            <el-option v-for="p in pointOptions" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="衣物类型">
          <el-input v-model="form.clothingType" placeholder="例如：秋冬外套" />
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="form.quantity" :min="1" />
        </el-form-item>
        <el-form-item label="新旧程度">
          <el-input v-model="form.itemCondition" placeholder="例如：九成新" />
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="form.auditStatus" class="full">
            <el-option label="待审核" value="PENDING" />
            <el-option label="已通过" value="APPROVED" />
            <el-option label="已拒绝" value="REJECTED" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="图片地址">
          <el-input
            v-model="photoInput"
            type="textarea"
            :rows="3"
            placeholder="每行一个图片 URL，或逗号分隔"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formDlg = false">取消</el-button>
        <el-button type="primary" :loading="formSaving" @click="saveForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dlg" title="编辑展示图片" width="520px" destroy-on-close @closed="editing = null">
      <template v-if="editing">
        <p class="dlg-tip">可上传至服务器，或直接粘贴图片 URL（每行一条或逗号分隔）。保存后将覆盖原图列表。</p>
        <el-upload
          :http-request="uploadFile"
          :show-file-list="false"
          accept="image/*"
          multiple
          class="mb"
        >
          <el-button type="primary" size="small">上传图片</el-button>
        </el-upload>
        <el-input
          v-model="urlInput"
          type="textarea"
          :rows="3"
          placeholder="添加外链示例：https://example.com/a.jpg"
        />
        <el-button class="mt" size="small" @click="appendUrls">解析追加到列表</el-button>
        <div class="chips">
          <el-tag
            v-for="(u, i) in editList"
            :key="i"
            closable
            class="chip"
            @close="editList.splice(i, 1)"
          >
            {{ shortUrl(u) }}
          </el-tag>
          <span v-if="!editList.length" class="muted-sm">暂无图片，请上传或填写 URL</span>
        </div>
        <div class="previews">
          <el-image v-for="(u, i) in editList" :key="'p' + i" :src="u" fit="cover" class="thumb" />
        </div>
      </template>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePhotos">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  Search,
  Plus,
  RefreshLeft,
  Edit,
  Picture,
  Delete,
} from '@element-plus/icons-vue';
import http from '../api/http';
import { useAuthStore } from '../stores/auth';

const auth = useAuthStore();
const isAdmin = computed(() => auth.role === 'ADMIN');

const loading = ref(true);
const items = ref([]);
const keyword = ref('');
const statusFilter = ref('');
const userOptions = ref([]);
const pointOptions = ref([]);

const formDlg = ref(false);
const formSaving = ref(false);
const editingId = ref(null);
const form = reactive({
  donorUserId: null,
  pointId: null,
  clothingType: '',
  quantity: 1,
  itemCondition: '',
  auditStatus: 'PENDING',
  remark: '',
});
const photoInput = ref('');

const dlg = ref(false);
const editing = ref(null);
const editList = ref([]);
const urlInput = ref('');
const saving = ref(false);

const filteredItems = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  return items.value.filter((row) => {
    const text = `${row.clothingType || ''} ${row.donorName || ''} #${row.id}`.toLowerCase();
    const matchKeyword = !kw || text.includes(kw);
    const matchStatus = !statusFilter.value || row.auditStatus === statusFilter.value;
    return matchKeyword && matchStatus;
  });
});

function auditTag(s) {
  if (s === 'PENDING') return 'warning';
  if (s === 'APPROVED') return 'success';
  return 'danger';
}

function auditLabel(s) {
  const m = { PENDING: '待审核', APPROVED: '已通过', REJECTED: '已拒绝' };
  return m[s] || s;
}

function statusClass(s) {
  if (s === 'APPROVED') return 'approved';
  if (s === 'REJECTED') return 'rejected';
  return 'pending';
}

function formatTime(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : '';
}

function shortUrl(u) {
  if (u.length <= 36) return u;
  return u.slice(0, 18) + '…' + u.slice(-12);
}

function resetFilters() {
  keyword.value = '';
  statusFilter.value = '';
}

async function load() {
  loading.value = true;
  try {
    const { data } = await http.get('/api/donation-center/items');
    items.value = data || [];
  } catch (e) {
    ElMessage.error(e.message);
  } finally {
    loading.value = false;
  }
}

async function loadOptions() {
  if (!isAdmin.value) return;
  try {
    const [users, points] = await Promise.all([
      http.get('/api/admin/donation-users'),
      http.get('/api/admin/points'),
    ]);
    userOptions.value = users.data || [];
    pointOptions.value = points.data || [];
  } catch (e) {
    ElMessage.error(e.message || '选项加载失败');
  }
}

function resetForm() {
  editingId.value = null;
  Object.assign(form, {
    donorUserId: null,
    pointId: null,
    clothingType: '',
    quantity: 1,
    itemCondition: '',
    auditStatus: 'PENDING',
    remark: '',
  });
  photoInput.value = '';
}

function openCreate() {
  resetForm();
  formDlg.value = true;
}

function openEdit(row) {
  editingId.value = row.id;
  form.donorUserId = row.donorUserId || null;
  form.pointId = row.pointId || null;
  form.clothingType = row.clothingType || '';
  form.quantity = row.quantity || 1;
  form.itemCondition = row.itemCondition || '';
  form.auditStatus = row.auditStatus || 'PENDING';
  form.remark = row.remark || '';
  photoInput.value = (row.photos || []).join('\n');
  formDlg.value = true;
}

function parsePhotoInput() {
  return photoInput.value
    .split(/[\n,，;\s]+/)
    .map((s) => s.trim())
    .filter(Boolean);
}

async function saveForm() {
  if (!form.donorUserId) {
    ElMessage.warning('请选择捐赠人');
    return;
  }
  if (!form.pointId) {
    ElMessage.warning('请选择捐赠点位');
    return;
  }
  if (!form.clothingType.trim()) {
    ElMessage.warning('请填写衣物类型');
    return;
  }
  formSaving.value = true;
  try {
    const payload = {
      ...form,
      photoUrls: parsePhotoInput(),
    };
    if (editingId.value) {
      await http.put('/api/admin/donations/' + editingId.value, payload);
    } else {
      await http.post('/api/admin/donations', payload);
    }
    ElMessage.success(editingId.value ? '已更新' : '已新增');
    formDlg.value = false;
    await load();
  } catch (e) {
    ElMessage.error(e.message || '保存失败');
  } finally {
    formSaving.value = false;
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      '确认删除这条捐赠记录吗？相关流转、匹配和积分记录也会一并清理。',
      '删除确认',
      {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        confirmButtonClass: 'el-button--danger',
      },
    );
    await http.delete('/api/admin/donations/' + row.id);
    ElMessage.success('已删除');
    await load();
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message || '删除失败');
  }
}

function openPhotoEdit(row) {
  editing.value = row;
  editList.value = [...(row.photos || [])];
  urlInput.value = '';
  dlg.value = true;
}

function appendUrls() {
  const raw = urlInput.value.trim();
  if (!raw) return;
  const parts = raw
    .split(/[\n,，;\s]+/)
    .map((s) => s.trim())
    .filter(Boolean);
  for (const p of parts) {
    if (!editList.value.includes(p)) editList.value.push(p);
  }
  urlInput.value = '';
}

async function uploadFile(opt) {
  try {
    const fd = new FormData();
    const raw = opt.file?.raw ?? opt.file;
    fd.append('file', raw);
    const res = await http.post('/api/upload', fd);
    const url = res.data.url;
    editList.value.push(url);
    opt.onSuccess(res.data);
  } catch (e) {
    opt.onError(e);
    ElMessage.error(e.message || '上传失败');
  }
}

async function savePhotos() {
  if (!editing.value) return;
  saving.value = true;
  try {
    await http.put('/api/admin/donations/' + editing.value.id + '/photos', {
      photoUrls: editList.value,
    });
    ElMessage.success('已保存');
    dlg.value = false;
    await load();
  } catch (e) {
    ElMessage.error(e.message);
  } finally {
    saving.value = false;
  }
}

onMounted(async () => {
  await Promise.all([load(), loadOptions()]);
});
</script>

<style scoped>
.dc {
  min-height: 320px;
}

.banner {
  margin-bottom: 16px;
  border: 1px solid #dfeafb !important;
  border-radius: 16px !important;
  background: linear-gradient(120deg, #f8fbff 0%, #eef6ff 100%) !important;
  box-shadow: 0 4px 14px rgba(40, 70, 110, 0.03) !important;
}

.banner :deep(.el-card__body) {
  padding: 22px 24px;
}

.banner-inner {
  min-height: 52px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.banner-copy h1 {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 700;
  color: #17233d;
}

.banner-copy p {
  max-width: 700px;
  margin: 0;
  color: #7b8a9e;
  font-size: 13px;
  line-height: 1.8;
}

.banner-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.admin-badge {
  padding: 6px 10px;
  border-radius: 999px;
  background: #fff4df;
  color: #d98c16;
  font-size: 12px;
  font-weight: 500;
}

.add-btn {
  height: 38px;
  border-radius: 8px;
  padding: 0 16px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.search-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding: 14px 16px;
  border: 1px solid #e6edf6;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 4px 14px rgba(40, 70, 110, 0.04);
}

.search-input {
  flex: 1;
  min-width: 320px;
}

.search-input :deep(.el-input__wrapper) {
  min-height: 40px;
  border-radius: 10px;
}

.search-input :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px #409eff inset, 0 0 0 3px rgba(64, 158, 255, 0.08) !important;
}

.status-select {
  width: 160px;
  flex-shrink: 0;
}

.status-select :deep(.el-select__wrapper) {
  min-height: 40px;
  border-radius: 10px;
}

.reset-btn {
  height: 40px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.result-count {
  margin-left: 4px;
  color: #8a97aa;
  font-size: 13px;
  white-space: nowrap;
}

.grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 18px;
}

.empty-state {
  grid-column: 1 / -1;
  padding: 48px 0;
}

.item {
  display: flex;
  flex-direction: column;
  border: 1px solid #e8edf4 !important;
  border-radius: 14px !important;
  overflow: hidden;
  box-shadow: 0 5px 18px rgba(41, 72, 110, 0.055) !important;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease !important;
}

.item:hover {
  transform: translateY(-3px);
  border-color: #d8e5f5 !important;
  box-shadow: 0 10px 28px rgba(41, 72, 110, 0.1) !important;
}

.item :deep(.el-card__body) {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 0;
}

.img-wrap {
  position: relative;
  aspect-ratio: 4 / 3;
  width: 100%;
  overflow: hidden;
  background: #f5f6f8;
}

.cover {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.item:hover .cover {
  transform: scale(1.025);
}

.no-img {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9aa6b6;
  font-size: 13px;
}

.status-badge {
  position: absolute;
  top: 12px;
  right: 12px;
  padding: 4px 9px;
  border-radius: 999px;
  font-size: 12px;
  line-height: 1.2;
}

.status-badge.pending {
  background: #fff4df;
  color: #d98c16;
}

.status-badge.approved {
  background: #edf9e9;
  color: #63a83d;
}

.status-badge.rejected {
  background: #fff0f0;
  color: #e45b5b;
}

.meta {
  flex: 1;
  padding: 14px 16px 12px;
  display: flex;
  flex-direction: column;
}

.type {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #17233d;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.4;
}

.info {
  margin-top: 5px;
  color: #58677c;
  font-size: 13px;
}

.donor {
  margin-top: 6px;
  color: #8492a6;
  font-size: 12px;
}

.time {
  margin-top: 3px;
  color: #a0aabc;
  font-size: 12px;
}

.card-footer {
  margin-top: auto;
  padding: 10px 14px;
  border-top: 1px solid #f0f2f5;
  display: flex;
  align-items: center;
  gap: 6px;
}

.footer-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #4775b8;
}

.footer-btn.delete {
  margin-left: auto;
  color: #f56c6c;
}

.full {
  width: 100%;
}

.dlg-tip {
  margin: 0 0 12px;
  color: #64748b;
  font-size: 13px;
  line-height: 1.5;
}

.mb {
  margin-bottom: 12px;
}

.mt {
  margin-top: 8px;
}

.chips {
  margin: 12px 0;
  min-height: 32px;
}

.chip {
  margin: 0 8px 8px 0;
}

.muted-sm {
  color: #94a3b8;
  font-size: 12px;
}

.previews {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.thumb {
  width: 72px;
  height: 72px;
  border-radius: 8px;
}

@media (min-width: 768px) {
  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (min-width: 1100px) {
  .grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (min-width: 1400px) {
  .grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 767px) {
  .banner-inner,
  .search-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .banner-actions {
    justify-content: flex-start;
  }

  .search-input,
  .status-select,
  .reset-btn {
    width: 100%;
    min-width: 0;
  }

  .result-count {
    margin-left: 0;
  }
}
</style>
