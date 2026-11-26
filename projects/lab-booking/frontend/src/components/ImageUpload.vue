<template>
  <div class="image-upload">
    <el-upload
      class="uploader"
      :show-file-list="false"
      :http-request="doUpload"
      :before-upload="beforeUpload"
      accept="image/jpeg,image/jpg,image/png,image/gif,image/webp"
      :disabled="disabled"
    >
      <div v-if="modelValue" class="preview" :class="{ 'is-disabled': disabled }">
        <img :src="resolveFileUrl(modelValue)" alt="已上传图片" />
        <div class="mask">
          <el-icon><UploadFilled /></el-icon>
          <span>点击更换</span>
        </div>
      </div>
      <div v-else class="uploader-empty" v-loading="uploading">
        <el-icon class="plus"><Plus /></el-icon>
        <span class="placeholder">{{ placeholder }}</span>
      </div>
    </el-upload>

    <div class="upload-footer">
      <span class="upload-tip">{{ tip }}</span>
      <el-button
        v-if="modelValue && clearable && !disabled"
        link
        type="danger"
        size="small"
        @click="remove"
      >
        移除图片
      </el-button>
    </div>

    <div v-if="uploading" class="uploading-line"></div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadFile } from '@/api/file'
import { resolveFileUrl } from '@/utils/format'

defineProps({
  modelValue: { type: String, default: '' },
  tip: { type: String, default: '支持 jpg / png / gif / webp，大小不超过 5MB' },
  placeholder: { type: String, default: '点击上传图片' },
  clearable: { type: Boolean, default: true },
  disabled: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'change'])

const uploading = ref(false)

const ALLOWED = ['image/jpeg', 'image/jpg', 'image/png', 'image/gif', 'image/webp']

function beforeUpload(file) {
  if (!ALLOWED.includes(file.type)) {
    ElMessage.error('仅支持 jpg / jpeg / png / gif / webp 格式的图片')
    return false
  }
  if (file.size / 1024 / 1024 > 5) {
    ElMessage.error('图片大小不能超过 5MB')
    return false
  }
  return true
}

async function doUpload(options) {
  uploading.value = true
  try {
    const data = await uploadFile(options.file)
    const url = data?.url || data
    if (!url) {
      ElMessage.error('上传返回数据异常')
      return
    }
    emit('update:modelValue', url)
    emit('change', url)
    ElMessage.success('图片上传成功')
  } catch (e) {
    // 错误提示由 axios 拦截器统一处理
  } finally {
    uploading.value = false
  }
}

function remove() {
  emit('update:modelValue', '')
  emit('change', '')
}
</script>

<style scoped>
.image-upload {
  width: 100%;
  position: relative;
}

.uploader {
  width: 100%;
}

.uploader :deep(.el-upload) {
  width: 100%;
}

.uploader-empty {
  width: 100%;
  height: 132px;
  border: 1px dashed #ccd8ea;
  border-radius: 8px;
  background: #f9fbff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: var(--text-muted);
  cursor: pointer;
  transition: all 0.2s ease;
}

.uploader-empty:hover {
  border-color: var(--brand);
  background: #f3f7ff;
  color: var(--brand);
}

.plus {
  font-size: 22px;
}

.placeholder {
  font-size: 12px;
}

.preview {
  position: relative;
  width: 100%;
  height: 132px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid var(--border);
  cursor: pointer;
}

.preview.is-disabled {
  cursor: not-allowed;
}

.preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.mask {
  position: absolute;
  inset: 0;
  background: rgba(20, 36, 62, 0.5);
  color: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 12px;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.mask .el-icon {
  font-size: 20px;
}

.preview:hover .mask {
  opacity: 1;
}

.preview.is-disabled:hover .mask {
  opacity: 0;
}

.upload-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 4px;
}

.upload-tip {
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.5;
}

.uploading-line {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent, var(--brand), transparent);
  animation: slide 1s linear infinite;
}

@keyframes slide {
  from {
    transform: translateX(-100%);
  }
  to {
    transform: translateX(100%);
  }
}
</style>
