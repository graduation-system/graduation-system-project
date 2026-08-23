<template>
  <div class="topic-submit-container">
    <el-card shadow="never" class="submit-card">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-icon class="header-icon"><DocumentAdd /></el-icon>
            <span class="header-title">提交课题申报</span>
          </div>
          <el-button type="primary" @click="handleReset" :disabled="!topicAllowed">
            <el-icon><Refresh /></el-icon>
            <span>重置表单</span>
          </el-button>
        </div>
      </template>

      <el-alert v-if="!topicAllowed" :title="topicTip" type="warning" :closable="false" style="margin-bottom: 20px;" />

      <el-form ref="formRef" :model="formData" :rules="rules" label-width="120px" class="submit-form" :disabled="!topicAllowed">
        <div class="form-section">
          <div class="section-title">基本信息</div>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="课题名称" prop="topicName">
                <el-input v-model="formData.topicName" placeholder="请输入课题名称" maxlength="100" show-word-limit />
              </el-form-item>
            </el-col>
          </el-row>
          
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="面向专业" prop="targetMajorIds">
                <el-select v-model="formData.targetMajorIds" multiple placeholder="请选择已通过资格审核的专业" style="width:100%;" @change="handleTargetMajorsChange">
                  <el-option v-for="item in qualifiedMajors" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="主要面向专业" prop="primaryTargetMajorId">
                <el-select v-model="formData.primaryTargetMajorId" placeholder="请选择已通过资格审核的专业" style="width:100%;" @change="handlePrimaryTargetMajorChange">
                  <el-option v-for="item in qualifiedMajors" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="课题类型" prop="topicType">
                <el-select v-model="formData.topicType" style="width:100%;">
                  <el-option label="工程设计" value="DESIGN" />
                  <el-option label="理论研究" value="THEORY" />
                  <el-option label="应用开发" value="APPLICATION" />
                  <el-option label="其他" value="OTHER" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="是否校企协同">
                <el-switch v-model="formData.isEnterprise" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <div v-if="formData.isEnterprise" class="form-section">
          <div class="section-title">企业信息</div>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="企业名称" prop="enterpriseName">
                <el-input v-model="formData.enterpriseName" placeholder="请输入企业名称" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="企业相关文件">
                <el-upload
                  :action="uploadUrl"
                  :headers="uploadHeaders"
                  :on-success="handleEnterpriseUploadSuccess"
                  :on-error="handleUploadError"
                  :before-upload="beforeUpload"
                  :show-file-list="false"
                  accept=".pdf,.doc,.docx"
                  :disabled="!topicAllowed"
                  multiple
                >
                  <el-button type="primary" :loading="enterpriseUploading">
                    <el-icon><Upload /></el-icon>
                    <span>上传企业文件</span>
                  </el-button>
                </el-upload>
                <div v-if="enterpriseFileList.length > 0" class="file-list">
                  <div v-for="(file, index) in enterpriseFileList" :key="index" class="file-item">
                    <el-icon class="file-icon"><Document /></el-icon>
                    <span class="file-name">{{ file.name }}</span>
                    <el-button type="danger" size="small" text @click="removeEnterpriseFile(index)">
                      <el-icon><Delete /></el-icon>
                    </el-button>
                  </div>
                </div>
                <div class="upload-tip">支持 PDF、Word 文档，最大 30MB，可上传多个文件</div>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <div class="form-section">
          <div class="section-title">课题内容</div>
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="研究内容摘要" prop="abstractContent">
                <el-input v-model="formData.abstractContent" type="textarea" :rows="5" placeholder="不少于200字" maxlength="500" show-word-limit />
              </el-form-item>
            </el-col>
          </el-row>
          
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="技术路线" prop="techRoute">
                <el-input v-model="formData.techRoute" type="textarea" :rows="4" placeholder="请输入技术路线" />
              </el-form-item>
            </el-col>
          </el-row>
          
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="预期成果" prop="expectedResult">
                <el-input v-model="formData.expectedResult" type="textarea" :rows="4" placeholder="请输入预期成果" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="课题文件">
                <el-upload
                  :action="uploadUrl"
                  :headers="uploadHeaders"
                  :on-success="handleTopicUploadSuccess"
                  :on-error="handleUploadError"
                  :before-upload="beforeUpload"
                  :show-file-list="false"
                  accept=".pdf,.doc,.docx"
                  :disabled="!topicAllowed"
                  multiple
                >
                  <el-button type="primary" :loading="topicUploading">
                    <el-icon><Upload /></el-icon>
                    <span>上传课题文件</span>
                  </el-button>
                </el-upload>
                <div v-if="topicFileList.length > 0" class="file-list">
                  <div v-for="(file, index) in topicFileList" :key="index" class="file-item">
                    <el-icon class="file-icon"><Document /></el-icon>
                    <span class="file-name">{{ file.name }}</span>
                    <el-button type="danger" size="small" text @click="removeTopicFile(index)">
                      <el-icon><Delete /></el-icon>
                    </el-button>
                  </div>
                </div>
                <div class="upload-tip">支持 PDF、Word 文档，最大 30MB，可上传多个文件</div>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <div class="form-actions">
          <el-button @click="handleReset" :disabled="!topicAllowed">重置</el-button>
          <el-button type="primary" :loading="submitting" :disabled="!topicAllowed" @click="handleSubmit">
            <el-icon><Check /></el-icon>
            <span>提交申报</span>
          </el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { DocumentAdd, Refresh, Upload, Document, Delete, Check } from '@element-plus/icons-vue'
import { getMajors } from '@/api/org'
import { submitTopic } from '@/api/topic'
import { useUserStore } from '@/stores/user'
import { checkAction } from '@/api/timenode'
import { getMyQualifications } from '@/api/qualification'

const userStore = useUserStore()
const formRef = ref(null)
const submitting = ref(false)
const topicUploading = ref(false)
const enterpriseUploading = ref(false)
const majors = ref([])
const qualifiedMajors = ref([])
const topicAllowed = ref(true)
const topicTip = ref('')

const formData = reactive({
  id: null,
  topicName: '',
  targetMajorIds: [],
  primaryTargetMajorId: null,
  topicType: 'APPLICATION',
  isEnterprise: false,
  enterpriseName: '',
  enterpriseAttachmentPath: '',
  attachmentPath: '',
  abstractContent: '',
  techRoute: '',
  expectedResult: ''
})

const topicFileList = ref([])
const enterpriseFileList = ref([])

const rules = {
  topicName: [{ required: true, message: '请输入课题名称', trigger: 'blur' }],
  targetMajorIds: [{ required: true, type: 'array', min: 1, message: '请至少选择一个面向专业', trigger: 'change' }],
  primaryTargetMajorId: [{ required: true, message: '请选择主要面向专业', trigger: 'change' }],
  topicType: [{ required: true, message: '请选择课题类型', trigger: 'change' }],
  abstractContent: [{ required: true, message: '请输入研究内容摘要', trigger: 'blur' }],
  techRoute: [{ required: true, message: '请输入技术路线', trigger: 'blur' }],
  expectedResult: [{ required: true, message: '请输入预期成果', trigger: 'blur' }]
}

const uploadUrl = '/api/qualification/upload-attachment'
const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { Authorization: `Bearer ${token}` } : {}
})

async function checkTimeNode() {
  try {
    const res = await checkAction('topic_submit')
    topicAllowed.value = !!res.allowed
    topicTip.value = res.allowed ? '' : '课题申报尚未开放'
  } catch (e) {
    topicAllowed.value = true
  }
}

async function loadQualifiedMajors() {
  try {
    const [allMajors, qualsResult] = await Promise.all([getMajors(), getMyQualifications()])
    majors.value = allMajors || []
    const quals = qualsResult?.records || qualsResult || []
    const approvedNames = new Set(quals.filter(q => q.status === 1).flatMap(q => String(q.majorNames || '').split(',').filter(Boolean)))
    qualifiedMajors.value = majors.value.filter(major => approvedNames.has(major.name))
  } catch (e) { /* silent */ }
}

function resetForm() {
  Object.assign(formData, {
    id: null,
    topicName: '',
    targetMajorIds: [],
    primaryTargetMajorId: null,
    topicType: 'APPLICATION',
    isEnterprise: false,
    enterpriseName: '',
    enterpriseAttachmentPath: '',
    attachmentPath: '',
    abstractContent: '',
    techRoute: '',
    expectedResult: ''
  })
  topicFileList.value = []
  enterpriseFileList.value = []
  formRef.value?.clearValidate()
}

function handleReset() {
  if (!topicAllowed.value) {
    ElMessage.warning(topicTip.value)
    return
  }
  resetForm()
}

function handleTargetMajorsChange(ids) {
  if (formData.primaryTargetMajorId && !ids.includes(formData.primaryTargetMajorId)) {
    formData.targetMajorIds = [...ids, formData.primaryTargetMajorId]
    return
  }
  if (!formData.primaryTargetMajorId) {
    formData.primaryTargetMajorId = ids[0] || null
  }
}

function handlePrimaryTargetMajorChange(majorId) {
  if (majorId && !formData.targetMajorIds.includes(majorId)) {
    formData.targetMajorIds = [...formData.targetMajorIds, majorId]
  }
}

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

function handleUploadError() {
  ElMessage.error('上传失败')
}

function handleTopicUploadSuccess(response) {
  if (response.code === 200) {
    const data = response.data
    const parts = data.split('|')
    const fileName = parts[0]
    const filePath = parts[1]
    topicFileList.value.push({ name: fileName, path: filePath })
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
}

function handleEnterpriseUploadSuccess(response) {
  if (response.code === 200) {
    const data = response.data
    const parts = data.split('|')
    const fileName = parts[0]
    const filePath = parts[1]
    enterpriseFileList.value.push({ name: fileName, path: filePath })
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
}

function removeTopicFile(index) {
  topicFileList.value.splice(index, 1)
}

function removeEnterpriseFile(index) {
  enterpriseFileList.value.splice(index, 1)
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  
  // 校企协同时企业名称必填
  if (formData.isEnterprise && !formData.enterpriseName) {
    ElMessage.warning('请输入企业名称')
    return
  }
  
  if (formData.abstractContent.length < 200) {
    ElMessage.warning('研究内容摘要不少于200字')
    return
  }

  // 构建文件路径 JSON
  const topicAttachment = topicFileList.value.length > 0 
    ? JSON.stringify(topicFileList.value.map(f => ({ originalName: f.name, path: f.path })))
    : ''
  
  const enterpriseAttachment = enterpriseFileList.value.length > 0
    ? JSON.stringify(enterpriseFileList.value.map(f => ({ originalName: f.name, path: f.path })))
    : ''

  const payload = {
    ...formData,
    targetMajorIds: formData.targetMajorIds.join(','),
    isEnterprise: formData.isEnterprise ? 1 : 0,
    attachmentPath: topicAttachment,
    enterpriseAttachmentPath: enterpriseAttachment
  }

  try {
    submitting.value = true
    await submitTopic(payload)
    ElMessage.success('提交成功')
    resetForm()
  } catch (e) { /* silent */ }
  finally {
    submitting.value = false
  }
}

onMounted(() => {
  checkTimeNode()
  loadQualifiedMajors()
})
</script>

<style scoped lang="scss">
.topic-submit-container {
  padding: 20px;
  background: #f5f7fa;
  min-height: calc(100vh - 120px);
}

.submit-card {
  max-width: 1200px;
  margin: 0 auto;
  border-radius: 8px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  
  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;
    
    .header-icon {
      font-size: 24px;
      color: #409eff;
    }
    
    .header-title {
      font-size: 18px;
      font-weight: 600;
      color: #303133;
    }
  }
}

.submit-form {
  margin-top: 20px;
}

.form-section {
  margin-bottom: 30px;
  padding: 20px;
  background: #fafbfc;
  border-radius: 6px;
  border: 1px solid #ebeef5;
  
  .section-title {
    font-size: 16px;
    font-weight: 600;
    color: #303133;
    margin-bottom: 20px;
    padding-bottom: 10px;
    border-bottom: 2px solid #409eff;
  }
}

.file-list {
  margin-top: 12px;
  
  .file-item {
    display: flex;
    align-items: center;
    padding: 8px 12px;
    background: #f0f9ff;
    border-radius: 4px;
    margin-bottom: 8px;
    transition: all 0.3s;
    
    &:hover {
      background: #e6f4ff;
    }
    
    .file-icon {
      font-size: 18px;
      color: #67c23a;
      margin-right: 8px;
    }
    
    .file-name {
      flex: 1;
      font-size: 13px;
      color: #606266;
    }
  }
}

.upload-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}

.form-actions {
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}
</style>
