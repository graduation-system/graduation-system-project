<template>
  <el-dialog v-model="visible" :title="fileName || '文件预览'" width="80%" top="5vh" destroy-on-close>
    <div class="preview-toolbar">
      <span>{{ fileName }}</span>
      <el-button type="primary" size="small" @click="handleDownload">下载</el-button>
    </div>
    
    <div v-if="isImage || isPdf ? !!previewUrl : true" class="preview-container">
      <div v-if="isImage" class="image-preview">
        <img :src="previewUrl" :alt="fileName" class="preview-image" />
      </div>

      <iframe v-else-if="isPdf" :src="previewUrl" class="preview-frame" />

      <div v-else-if="isText" class="text-preview">
        <pre class="text-content">{{ textContent }}</pre>
      </div>

      <div v-else class="unsupported-message">
        <el-icon :size="48" style="color: #909399; margin-bottom: 12px;"><Document /></el-icon>
        <p>当前浏览器不支持在线预览 {{ extension }} 格式文件</p>
        <el-button type="primary" size="small" @click="handleDownload" style="margin-top: 12px;">下载后打开</el-button>
      </div>
    </div>
    
    <el-empty v-else description="文件不存在" />
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch, onBeforeUnmount } from 'vue'
import { Document } from '@element-plus/icons-vue'
import request from '@/api/request'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  filePath: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const textContent = ref('')
const pdfBlobUrl = ref('')
const imageBlobUrl = ref('')

const fileName = computed(() => {
  if (!props.filePath) return ''
  return props.filePath.split('/').pop() || ''
})

// 下载路径（来自后端上传接口返回）
const downloadPath = computed(() => {
  const path = props.filePath || ''
  // 去除可能的域名前缀，只保留 /api/qualification/download/xxx 或 xxx
  return path.replace(/^\/api(?=\/)/, '')
})

const extension = computed(() => {
  const name = fileName.value || ''
  return name.includes('.') ? name.split('.').pop().toLowerCase() : ''
})

const fileType = computed(() => {
  const ext = extension.value
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext)) return 'image'
  if (ext === 'pdf') return 'pdf'
  if (['txt', 'md', 'json', 'xml', 'html', 'htm'].includes(ext)) return 'text'
  if (['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx'].includes(ext)) return 'office'
  return 'other'
})

const isImage = computed(() => fileType.value === 'image')
const isPdf = computed(() => fileType.value === 'pdf')
const isText = computed(() => fileType.value === 'text')
const isOffice = computed(() => fileType.value === 'office')

// 文件预览URL（blob URL）
const previewUrl = computed(() => {
  if (isImage.value) return imageBlobUrl.value
  if (isPdf.value) return pdfBlobUrl.value
  return ''
})

function revokeBlobUrls() {
  if (imageBlobUrl.value) URL.revokeObjectURL(imageBlobUrl.value)
  if (pdfBlobUrl.value) URL.revokeObjectURL(pdfBlobUrl.value)
}

async function fetchBlobFile(url) {
  const res = await request({
    url: url.startsWith('/') ? url : '/' + url,
    method: 'get',
    responseType: 'blob'
  })
  return URL.createObjectURL(res)
}

watch(() => props.modelValue, async (val) => {
  if (val) {
    try {
      if (isImage.value && downloadPath.value) {
        revokeBlobUrls()
        imageBlobUrl.value = await fetchBlobFile(downloadPath.value)
      } else if (isPdf.value && downloadPath.value) {
        revokeBlobUrls()
        pdfBlobUrl.value = await fetchBlobFile(downloadPath.value)
      }
    } catch { /* silent */ }
  } else {
    revokeBlobUrls()
  }
})

onBeforeUnmount(revokeBlobUrls)

async function loadTextContent() {
  if (!isText.value || !downloadPath.value) return
  try {
    const blob = await request({ url: downloadPath.value, method: 'get', responseType: 'blob' })
    textContent.value = await blob.text()
  } catch (e) {
    textContent.value = '无法加载文件内容，请下载查看'
  }
}

watch(() => props.modelValue, async (val) => {
  if (val && isText.value) {
    await loadTextContent()
  }
})

async function handleDownload() {
  if (!downloadPath.value) return
  const blob = await request({ url: downloadPath.value, method: 'get', responseType: 'blob' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = fileName.value
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}
</script>

<style scoped>
.preview-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 4px;
}

.preview-container {
  width: 100%;
  height: 75vh;
}

.preview-frame {
  width: 100%;
  height: 100%;
  border: none;
}

.image-preview {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  overflow: auto;
}

.preview-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.text-preview {
  width: 100%;
  height: 100%;
  background: #fff;
  overflow: auto;
  border: 1px solid #ebeef5;
  border-radius: 4px;
}

.text-content {
  padding: 16px;
  margin: 0;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-all;
}

.office-preview {
  width: 100%;
  height: 100%;
}

.unsupported-message {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #606266;
  font-size: 14px;
}
</style>