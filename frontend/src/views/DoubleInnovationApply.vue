<template>
  <el-card shadow="never">
    <template #header><span>申请双创立项</span></template>

    <el-alert v-if="hasApplied" :title="appliedMsg" :type="appliedType" :closable="false" style="margin-bottom: 20px;" />
    <el-alert v-if="!doubleAllowed" :title="doubleTip" type="warning" :closable="false" style="margin-bottom: 20px;" />

    <el-form ref="formRef" :model="formData" :rules="rules" label-width="100px" style="max-width: 700px;">
      <el-form-item label="申请说明" prop="reason">
        <el-input v-model="formData.reason" type="textarea" :rows="4" placeholder="请说明申请双创立项的理由" :disabled="!doubleAllowed || hasApplied" />
      </el-form-item>
      <el-form-item label="相关成果" prop="achievements">
        <el-input v-model="formData.achievements" type="textarea" :rows="3" placeholder="如有相关竞赛获奖、科研项目等成果请在此说明" :disabled="!doubleAllowed || hasApplied" />
      </el-form-item>
      <el-form-item label="附件材料">
        <el-upload
          :action="uploadUrl"
          :headers="uploadHeaders"
          :on-success="handleUploadSuccess"
          :on-error="handleUploadError"
          :before-upload="beforeUpload"
          :show-file-list="false"
          accept=".pdf,.doc,.docx"
          :disabled="!doubleAllowed"
        >
          <el-button type="primary" :loading="uploading">
            {{ formData.attachmentPath ? '重新上传' : '上传附件' }}
          </el-button>
        </el-upload>
        <div v-if="formData.attachmentPath" style="font-size: 12px; color: #67c23a; margin-top: 4px;">
          已上传附件
        </div>
        <div style="font-size: 12px; color: #909399; margin-top: 4px;">
          支持 PDF、Word 文档，最大 10MB
        </div>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="submitting" :disabled="!doubleAllowed || hasApplied" @click="handleSubmit">提交申请</el-button>
      </el-form-item>
    </el-form>
  </el-card>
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
const appliedMsg = ref('')
const appliedType = ref('info')
const doubleAllowed = ref(true)
const doubleTip = ref('')

const formData = reactive({ reason: '', achievements: '', attachmentPath: '' })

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
  return true
}

function handleUploadSuccess(response) {
  if (response.code === 200) {
    formData.attachmentPath = response.data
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

async function checkStatus() {
  try {
    const res = await getMyDoubleInnovation()
    if (res) {
      hasApplied.value = res.status === 0 || res.status === 1
      if (res.status === 0) appliedMsg.value = '您的双创立项申请正在审核中'
      else if (res.status === 1) appliedMsg.value = '您的双创立项申请已通过'
      else if (res.status === 2) appliedMsg.value = '您的双创立项申请未通过，您可以修改材料后重新提交。'
      appliedType.value = res.status === 1 ? 'success' : res.status === 2 ? 'error' : 'warning'
    }
  } catch (e) { /* silent */ }
}

async function checkTimeNode() {
  try {
    const res = await checkAction('double_apply')
    if (!res.allowed) {
      doubleAllowed.value = false
      doubleTip.value = '双创立项申请尚未开放'
    }
  } catch (e) {
    doubleAllowed.value = true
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
