<template>
  <div class="rich-editor">
    <Toolbar
      class="rich-editor__toolbar"
      :editor="editorRef"
      :default-config="toolbarConfig"
      mode="default"
    />
    <Editor
      v-model="html"
      class="rich-editor__body"
      :style="{ height, overflowY: 'hidden' }"
      :default-config="editorConfig"
      mode="default"
      @onCreated="handleCreated"
    />
  </div>
</template>

<script setup>
import '@wangeditor/editor/dist/css/style.css'
import { onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { ElMessage } from 'element-plus'
import { getToken } from '@/utils/storage'

const props = defineProps({
  modelValue: {
    type: String,
    default: ''
  },
  placeholder: {
    type: String,
    default: '开始写正文…'
  },
  height: {
    type: String,
    default: '440px'
  }
})

const emit = defineEmits(['update:modelValue'])

const editorRef = shallowRef(null)
const html = ref(props.modelValue || '')

const baseURL = String(import.meta.env.VITE_API_BASE || '/api/v1').replace(/\/$/, '')

const toolbarConfig = {
  excludeKeys: ['group-video']
}

const editorConfig = {
  placeholder: props.placeholder,
  scroll: true,
  MENU_CONF: {
    uploadImage: {
      server: `${baseURL}/admin/upload`,
      fieldName: 'file',
      maxFileSize: 5 * 1024 * 1024,
      allowedFileTypes: ['image/*'],
      headers: {
        Authorization: `Bearer ${getToken()}`
      },
      customInsert(res, insertFn) {
        if (res && res.code === 200 && res.data && res.data.url) {
          insertFn(res.data.url, res.data.name || '', res.data.url)
        } else {
          ElMessage.error(res?.message || '图片上传失败')
        }
      }
    }
  }
}

watch(
  () => props.modelValue,
  (value) => {
    if (value !== html.value) {
      html.value = value || ''
    }
  }
)

watch(html, (value) => {
  if (value !== props.modelValue) {
    emit('update:modelValue', value)
  }
})

function handleCreated(editor) {
  editorRef.value = editor
}

onBeforeUnmount(() => {
  const editor = editorRef.value
  if (editor) {
    editor.destroy()
  }
  editorRef.value = null
})
</script>

<style scoped>
.rich-editor {
  width: 100%;
  overflow: hidden;
  background: #fff;
  border: 1px solid var(--el-border-color, #dfe5ef);
  border-radius: 8px;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.rich-editor:focus-within {
  border-color: var(--brand);
  box-shadow: 0 0 0 1px var(--brand) inset;
}

.rich-editor__toolbar {
  border-bottom: 1px solid #eef1f6;
  background: #fbfcfe;
}

.rich-editor :deep(.w-e-toolbar) {
  border-bottom: 0;
  background: transparent;
}

.rich-editor :deep(.w-e-text-container) {
  background: #fff;
}

.rich-editor :deep(.w-e-text-placeholder) {
  font-style: normal;
  color: #a3adbd;
}

.rich-editor :deep(.w-e-text-container [data-slate-editor]) {
  padding: 14px 18px;
  font-size: 14.5px;
  line-height: 1.8;
}

.rich-editor :deep(.w-e-toolbar .w-e-bar-item) {
  padding: 3px 2px;
}
</style>
