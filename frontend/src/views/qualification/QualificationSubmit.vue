<template>
  <el-card shadow="never">
    <template #header>
      <span>提交导师资格申报</span>
    </template>

    <el-alert v-if="!qualAllowed" :title="qualTip" type="warning" :closable="false" style="margin-bottom:16px;" />

    <el-form ref="formRef" :model="formData" :rules="rules" label-width="120px" style="max-width: 700px;">
      <el-form-item label="申报教师" prop="teacherName">
        <el-input :value="userStore.realName" disabled />
      </el-form-item>
      <el-form-item label="工号">
        <el-input :value="userStore.username" disabled />
      </el-form-item>
      <el-form-item label="申报专业" prop="majorIds">
        <el-select v-model="formData.majorIds" multiple placeholder="请选择申报专业" style="width: 100%;" :disabled="!qualAllowed">
          <el-option v-for="item in majors" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="研究方向" prop="researchDirection">
        <el-input v-model="formData.researchDirection" type="textarea" :rows="3" placeholder="请输入研究方向" :disabled="!qualAllowed" />
      </el-form-item>
      <el-form-item label="近三年指导毕设">
        <el-input v-model="formData.guidanceHistory" type="textarea" :rows="3" placeholder="请输入近三年指导毕业设计情况" :disabled="!qualAllowed" />
      </el-form-item>
      <el-form-item label="科研成果">
        <el-input v-model="formData.researchAchievements" type="textarea" :rows="3" placeholder="请输入近三年科研成果" :disabled="!qualAllowed" />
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
          :disabled="!qualAllowed"
          multiple
        >
          <el-button type="primary" :loading="uploading">
            上传附件
          </el-button>
        </el-upload>
        <div v-if="fileList.length > 0" style="margin-top: 8px;">
          <div v-for="(file, index) in fileList" :key="index" style="display: flex; align-items: center; margin-bottom: 4px;">
            <el-icon style="margin-right: 4px; color: #67c23a;"><Document /></el-icon>
            <span style="font-size: 13px; color: #606266; flex: 1;">{{ file.name }}</span>
            <el-button type="danger" size="small" text @click="removeFile(index)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </div>
        <div style="font-size: 12px; color: #909399; margin-top: 4px;">
          支持 PDF、Word 文档，最大 30MB，可上传多个文件
        </div>
      </el-form-item>
      <el-form-item label="申报学年">
        <el-input :value="currentAcademicYear" disabled />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="submitting" :disabled="!qualAllowed" @click="handleSubmit">提交申报</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Document, Delete } from '@element-plus/icons-vue'
import { getMajors } from '@/api/org'
import { submitQualification } from '@/api/qualification'
import { useUserStore } from '@/stores/user'
import request from '@/api/request'
import { checkAction } from '@/api/timenode'

const userStore = useUserStore()
const formRef = ref(null)
const submitting = ref(false)
const uploading = ref(false)
const majors = ref([])
const qualAllowed = ref(true)
const qualTip = ref('')
const currentAcademicYear = `${new Date().getFullYear()}-${new Date().getFullYear() + 1}`

const formData = reactive({ majorIds: [], researchDirection: '', guidanceHistory: '', researchAchievements: '', attachmentPath: '' })
const fileList = ref([])

const rules = {
  majorIds: [{ required: true, type: 'array', min: 1, message: '请至少选择一个申报专业', trigger: 'change' }],
  researchDirection: [{ required: true, message: '请输入研究方向', trigger: 'blur' }]
}

const uploadUrl = '/api/qualification/upload-attachment'
const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { Authorization: `Bearer ${token}` } : {}
})

function beforeUpload(file) {
  const maxSize = 30 * 1024 * 1024
  if (file.size > maxSize) {
    ElMessage.error('文件大小不能超过 30MB')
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
    const data = response.data
    const parts = data.split('|')
    if (parts.length === 2) {
      fileList.value.push({
        name: parts[0],
        path: parts[1]
      })
      ElMessage.success('上传成功')
    } else {
      ElMessage.error('上传返回数据格式错误')
    }
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
  uploading.value = false
}

function handleUploadError() {
  ElMessage.error('上传失败，请重试')
  uploading.value = false
}

function removeFile(index) {
  fileList.value.splice(index, 1)
}

async function loadData() {
  try {
    majors.value = await getMajors()
  } catch (e) { /* silent */ }
}

async function checkTimeNode() {
  try {
    const res = await checkAction('qual_submit')
    if (!res.allowed) {
      qualAllowed.value = false
      qualTip.value = '导师资格申报尚未开放'
    }
  } catch (e) {
    qualAllowed.value = true
  }
}


async function handleSubmit() {
  if (!qualAllowed.value) {
    ElMessage.warning(qualTip.value)
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const attachmentData = fileList.value.map(f => ({
      originalName: f.name,
      path: f.path
    }))
    await submitQualification({ 
      ...formData, 
      majorIds: formData.majorIds.join(','),
      attachmentPath: attachmentData.length > 0 ? JSON.stringify(attachmentData) : ''
    })
    ElMessage.success('申报提交成功')
  } catch (e) { /* silent */ } finally { submitting.value = false }
}

onMounted(async () => {
  await Promise.all([loadData(), checkTimeNode()])
})

</script>
