<template>
  <div class="double-apply-page">
    <el-card shadow="never" class="apply-card">
      <template #header>
        <div class="page-header">
          <div>
            <div class="page-title">申请双创立项</div>
            <div class="page-subtitle">请填写申请说明并上传相关证明材料</div>
          </div>
          <el-button type="primary" plain @click="goHistory">申请历史</el-button>
        </div>
      </template>

      <el-alert v-if="!doubleAllowed" :title="doubleTip" type="warning" :closable="false" class="status-alert" />
      <el-alert v-else-if="hasApplied" :title="applicationTip" type="info" :closable="false" class="status-alert" />
      <el-alert v-else-if="applicationTip" :title="applicationTip" type="success" :closable="false" class="status-alert" />

      <el-form ref="formRef" :model="formData" :rules="rules" label-position="top" class="apply-form">
        <el-form-item label="申请说明" prop="reason">
          <el-input v-model="formData.reason" type="textarea" :rows="5" placeholder="请详细说明申请双创立项的理由" :disabled="!doubleAllowed || hasApplied" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="相关成果" prop="achievements">
          <el-input v-model="formData.achievements" type="textarea" :rows="4" placeholder="如有相关竞赛获奖、科研项目等成果请在此说明" :disabled="!doubleAllowed || hasApplied" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="附件材料">
          <div class="upload-panel">
            <el-upload :action="uploadUrl" :headers="uploadHeaders" :on-success="handleUploadSuccess" :on-error="handleUploadError" :before-upload="beforeUpload" :file-list="fileList" :on-remove="handleRemove" accept=".pdf,.doc,.docx" :disabled="!doubleAllowed || hasApplied" multiple>
              <el-button type="primary" plain :loading="uploading" :disabled="!doubleAllowed || hasApplied">上传附件</el-button>
            </el-upload>
            <div class="upload-tip">支持 PDF、Word 文档，单个文件最大 10MB，可上传多个文件</div>
          </div>
        </el-form-item>
        <el-form-item class="form-actions">
          <el-button type="primary" size="large" :loading="submitting" :disabled="!doubleAllowed || hasApplied" @click="handleSubmit">提交申请</el-button>
          <el-button size="large" @click="resetForm" :disabled="hasApplied">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { applyDoubleInnovation, getMyDoubleInnovation } from '@/api/doubleInnovation'
import request from '@/api/request'
import { checkAction } from '@/api/timenode'

const formRef = ref(null)
const submitting = ref(false)
const uploading = ref(false)
const hasApplied = ref(false)
const doubleAllowed = ref(true)
const doubleTip = ref('')
const applicationTip = ref('')

const formData = reactive({ reason: '', achievements: '', attachmentPath: '' })
const fileList = ref([])

const rules = {
  reason: [{ required: true, message: '请输入申请说明', trigger: 'blur' }]
}

const uploadUrl = '/api/qualification/upload-attachment'
const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { Authorization: `Bearer ${token}` } : {}
})

function beforeUpload(file) {
  const maxSize = 10 * 1024 * 1024
  if (file.size > maxSize) {
    ElMessage.error('文件大小不能超过 10MB')
    return false
  }
  const allowed = ['.pdf', '.doc', '.docx']
  const ext = '.' + file.name.split('.').pop().toLowerCase()
  if (!allowed.includes(ext)) {
    ElMessage.error('只支持 PDF 和 Word 文档')
    return false
  }
  uploading.value = true
  return true
}

function handleUploadSuccess(response, file) {
  if (response.code === 200) {
    const newPath = response.data
    if (formData.attachmentPath) {
      formData.attachmentPath = formData.attachmentPath + ',' + newPath
    } else {
      formData.attachmentPath = newPath
    }
    fileList.value.push({
      name: file.name,
      url: newPath
    })
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
  uploading.value = false
}

function handleUploadError() {
  ElMessage.error('上传失败，请重试')
  uploading.value = false
}

function handleRemove(file) {
  const index = fileList.value.findIndex(f => f.url === file.url)
  if (index !== -1) {
    fileList.value.splice(index, 1)
  }
  const paths = formData.attachmentPath.split(',').filter(p => p.trim() && p !== file.url)
  formData.attachmentPath = paths.join(',')
}

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function formatMessageTime(message) {
  return String(message || '').replace(/(\d{4}-\d{2}-\d{2})T(\d{2}:\d{2}(?::\d{2})?)/g, '$1 $2')
}

function goHistory() {
  window.location.href = '/selection/double-history'
}

function resetForm() {
  formRef.value?.resetFields()
  formData.attachmentPath = ''
  fileList.value = []
}

async function checkStatus() {
  try {
    const res = await getMyDoubleInnovation()
    const status = res?.status
    if (status === 0) {
      hasApplied.value = true
      applicationTip.value = '您已有一条待审核的双创立项申请，审核完成前不能重复提交。'
    } else if (status === 1) {
      hasApplied.value = true
      applicationTip.value = '您的双创立项申请已通过，无需重复提交。'
    } else if (status === 2) {
      // 被拒绝的申请允许重新提交，并明确告知学生当前限制状态。
      hasApplied.value = false
      applicationTip.value = '您上一次双创立项申请未通过，可以重新提交申请。'
    } else {
      hasApplied.value = false
      applicationTip.value = ''
    }
  } catch (e) { /* silent */ }
}

async function checkTimeNode() {
  try {
    const res = await checkAction('double_apply')
    doubleAllowed.value = !!res.allowed
    doubleTip.value = res.allowed ? '' : formatMessageTime(res.tip || '双创立项申请当前不可申请')
  } catch (e) {
    doubleAllowed.value = false
    doubleTip.value = '申请开放状态检查失败，请刷新页面重试或联系管理员'
  }
}

async function handleSubmit() {
  if (!doubleAllowed.value) {
    ElMessage.warning(doubleTip.value)
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await applyDoubleInnovation(formData)
    ElMessage.success('申请提交成功')
    checkStatus()
  } catch (e) { /* silent */ } finally { submitting.value = false }
}

onMounted(() => { checkStatus(); checkTimeNode() })
</script>

<style scoped>
.double-apply-page {
  max-width: 960px;
  margin: 0 auto;
}

.apply-card {
  border-radius: 8px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.page-subtitle {
  margin-top: 6px;
  color: #909399;
  font-size: 13px;
}

.status-alert {
  margin-bottom: 20px;
}

.apply-form {
  max-width: 760px;
  margin: 0 auto;
}

.upload-panel {
  padding: 16px 18px;
  border: 1px dashed #c0c4cc;
  border-radius: 6px;
  background: #fafafa;
}

.upload-tip {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
}

.form-actions {
  margin-top: 28px;
}
</style>
