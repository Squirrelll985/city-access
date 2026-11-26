<template>
  <div class="admin-card">
    <el-tabs v-model="tab">
      <el-tab-pane label="优惠券" name="coupon">
        <div class="toolbar">
          <span class="text-muted">满减券：订单金额达到门槛后抵扣对应金额</span>
          <div class="spacer" />
          <el-button type="danger" @click="openCoupon()">新增优惠券</el-button>
        </div>
        <el-table v-loading="loading" :data="coupons">
          <el-table-column prop="name" label="券名称" min-width="200" />
          <el-table-column label="优惠" width="170">
            <template #default="{ row }">满 {{ money(row.thresholdAmount) }} 减 {{ money(row.discountAmount) }}</template>
          </el-table-column>
          <el-table-column label="领取 / 总量" width="130" align="center">
            <template #default="{ row }">{{ row.received }} / {{ row.total }}</template>
          </el-table-column>
          <el-table-column label="有效期" min-width="220">
            <template #default="{ row }">{{ row.startTime }} ~ {{ row.endTime }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch :model-value="row.status === 1" @change="(value) => switchCoupon(row, value)" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openCoupon(row)">编辑</el-button>
              <el-button link type="danger" @click="removeCoupon(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="首页轮播图" name="banner">
        <div class="toolbar">
          <span class="text-muted">展示在商城首页顶部，建议尺寸 1200×360</span>
          <div class="spacer" />
          <el-button type="danger" @click="openBanner()">新增轮播图</el-button>
        </div>
        <el-table v-loading="loading" :data="banners">
          <el-table-column label="图片" width="220">
            <template #default="{ row }"><img :src="row.image" class="banner-thumb" alt="" /></template>
          </el-table-column>
          <el-table-column prop="title" label="标题" min-width="160" />
          <el-table-column prop="link" label="跳转链接" min-width="160" />
          <el-table-column prop="sort" label="排序" width="80" align="center" />
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch :model-value="row.status === 1" @change="(value) => switchBanner(row, value)" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="130" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openBanner(row)">编辑</el-button>
              <el-button link type="danger" @click="removeBanner(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="系统公告" name="notice">
        <div class="toolbar">
          <span class="text-muted">公告展示在商城首页的公告栏</span>
          <div class="spacer" />
          <el-button type="danger" @click="openNotice()">发布公告</el-button>
        </div>
        <el-table v-loading="loading" :data="notices">
          <el-table-column prop="title" label="标题" min-width="200" />
          <el-table-column prop="content" label="内容" min-width="320" show-overflow-tooltip />
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch :model-value="row.status === 1" @change="(value) => switchNotice(row, value)" />
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="发布时间" width="170" />
          <el-table-column label="操作" width="130" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openNotice(row)">编辑</el-button>
              <el-button link type="danger" @click="removeNotice(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="couponVisible" :title="couponForm.id ? '编辑优惠券' : '新增优惠券'" width="560px">
      <el-form :model="couponForm" label-width="100px">
        <el-form-item label="券名称"><el-input v-model="couponForm.name" maxlength="50" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="使用门槛">
              <el-input-number v-model="couponForm.thresholdAmount" :min="0" :precision="2" :step="50" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="优惠金额">
              <el-input-number v-model="couponForm.discountAmount" :min="0" :precision="2" :step="5" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="发放总量">
              <el-input-number v-model="couponForm.total" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="启用">
              <el-switch v-model="couponForm.status" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="开始时间">
          <el-date-picker v-model="couponForm.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
                          placeholder="选择开始时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker v-model="couponForm.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
                          placeholder="选择结束时间" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="couponVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="saveCoupon">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bannerVisible" :title="bannerForm.id ? '编辑轮播图' : '新增轮播图'" width="520px">
      <el-form :model="bannerForm" label-width="90px">
        <el-form-item label="图片">
          <el-upload :show-file-list="false" :http-request="uploadBanner" accept="image/*">
            <img v-if="bannerForm.image" :src="bannerForm.image" class="upload-img" alt="" />
            <div v-else class="upload-box">
              <el-icon><Plus /></el-icon>
              <span>上传图片</span>
            </div>
          </el-upload>
        </el-form-item>
        <el-form-item label="标题"><el-input v-model="bannerForm.title" maxlength="50" /></el-form-item>
        <el-form-item label="跳转链接">
          <el-input v-model="bannerForm.link" placeholder="如 /、/coupons、/product/1" />
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="bannerForm.sort" :min="0" /></el-form-item>
        <el-form-item label="显示">
          <el-switch v-model="bannerForm.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bannerVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="saveBanner">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="noticeVisible" :title="noticeForm.id ? '编辑公告' : '发布公告'" width="560px">
      <el-form :model="noticeForm" label-width="90px">
        <el-form-item label="标题"><el-input v-model="noticeForm.title" maxlength="50" /></el-form-item>
        <el-form-item label="内容">
          <el-input v-model="noticeForm.content" type="textarea" :rows="5" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="显示">
          <el-switch v-model="noticeForm.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="noticeVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="saveNotice">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bannerApi, couponApi, noticeApi, uploadApi } from '../../api'
import { money } from '../../utils/constants'

const tab = ref('coupon')
const loading = ref(false)
const saving = ref(false)
const coupons = ref([])
const banners = ref([])
const notices = ref([])

const couponVisible = ref(false)
const couponForm = reactive({
  id: null,
  name: '',
  thresholdAmount: 100,
  discountAmount: 10,
  total: 100,
  startTime: '',
  endTime: '',
  status: 1
})

const bannerVisible = ref(false)
const bannerForm = reactive({ id: null, title: '', image: '', link: '', sort: 0, status: 1 })

const noticeVisible = ref(false)
const noticeForm = reactive({ id: null, title: '', content: '', status: 1 })

async function loadAll() {
  loading.value = true
  try {
    const [couponPage, bannerList, noticeList] = await Promise.all([
      couponApi.adminPage({ pageNum: 1, pageSize: 100 }),
      bannerApi.adminList(),
      noticeApi.adminList()
    ])
    coupons.value = couponPage.list
    banners.value = bannerList
    notices.value = noticeList
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function openCoupon(row) {
  Object.assign(couponForm, {
    id: null,
    name: '',
    thresholdAmount: 100,
    discountAmount: 10,
    total: 100,
    startTime: '',
    endTime: '',
    status: 1
  })
  if (row) Object.assign(couponForm, row)
  couponVisible.value = true
}

async function saveCoupon() {
  saving.value = true
  try {
    if (couponForm.id) {
      await couponApi.update(couponForm.id, couponForm)
    } else {
      await couponApi.save(couponForm)
    }
    couponVisible.value = false
    ElMessage.success('优惠券已保存')
    loadAll()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function switchCoupon(row, value) {
  try {
    await couponApi.update(row.id, { ...row, status: value ? 1 : 0 })
    row.status = value ? 1 : 0
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function removeCoupon(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？`, '删除优惠券', { type: 'warning' })
    await couponApi.remove(row.id)
    ElMessage.success('已删除')
    loadAll()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

function openBanner(row) {
  Object.assign(bannerForm, { id: null, title: '', image: '', link: '', sort: 0, status: 1 })
  if (row) Object.assign(bannerForm, row)
  bannerVisible.value = true
}

async function saveBanner() {
  if (!bannerForm.image) return ElMessage.warning('请先上传轮播图')
  saving.value = true
  try {
    if (bannerForm.id) {
      await bannerApi.update(bannerForm.id, bannerForm)
    } else {
      await bannerApi.save(bannerForm)
    }
    bannerVisible.value = false
    ElMessage.success('轮播图已保存')
    loadAll()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function switchBanner(row, value) {
  try {
    await bannerApi.update(row.id, { ...row, status: value ? 1 : 0 })
    row.status = value ? 1 : 0
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function removeBanner(row) {
  try {
    await ElMessageBox.confirm('确定删除该轮播图吗？', '删除轮播图', { type: 'warning' })
    await bannerApi.remove(row.id)
    ElMessage.success('已删除')
    loadAll()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

async function uploadBanner(option) {
  try {
    const res = await uploadApi.upload(option.file)
    bannerForm.image = res.url
    ElMessage.success('图片上传成功')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function openNotice(row) {
  Object.assign(noticeForm, { id: null, title: '', content: '', status: 1 })
  if (row) Object.assign(noticeForm, row)
  noticeVisible.value = true
}

async function saveNotice() {
  if (!noticeForm.title.trim()) return ElMessage.warning('请填写公告标题')
  saving.value = true
  try {
    if (noticeForm.id) {
      await noticeApi.update(noticeForm.id, noticeForm)
    } else {
      await noticeApi.save(noticeForm)
    }
    noticeVisible.value = false
    ElMessage.success('公告已保存')
    loadAll()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function switchNotice(row, value) {
  try {
    await noticeApi.update(row.id, { ...row, status: value ? 1 : 0 })
    row.status = value ? 1 : 0
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function removeNotice(row) {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除公告', { type: 'warning' })
    await noticeApi.remove(row.id)
    ElMessage.success('已删除')
    loadAll()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

onMounted(loadAll)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.spacer {
  flex: 1;
}

.banner-thumb {
  width: 180px;
  height: 54px;
  object-fit: cover;
  border-radius: 6px;
}

.upload-img {
  width: 200px;
  height: 60px;
  border-radius: 8px;
  object-fit: cover;
  border: 1px solid #dcdfe6;
}

.upload-box {
  width: 200px;
  height: 60px;
  border: 1px dashed #c0c4cc;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: #909399;
  font-size: 12px;
}
</style>
