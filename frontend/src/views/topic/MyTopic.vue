<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>提交课题申报</span>
        <el-button type="primary" @click="handleReset" :disabled="!topicAllowed">{{ topicAllowed ? '新建课题' : topicTip }}</el-button>
      </div>
    </template>

    <el-alert v-if="!topicAllowed" :title="topicTip" type="warning" :closable="false" style="margin-bottom:16px;" />

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="topicCode" label="课题编号" width="130" />
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="primaryTargetMajorName" label="主要面向专业" width="150" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ formatTopicType(row.topicType) }}</template>
      </el-table-column>
      <el-table-column prop="isEnterprise" label="校企协同" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.isEnterprise === 1" type="success" size="small">是</el-tag>
          <el-tag v-else type="info" size="small">否</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="rejectReason" label="驳回原因" show-overflow-tooltip />
      <el-table-column label="示例文件" width="100">
        <template #default="{ row }">
          <el-button v-if="row.rejectAttachmentPath" type="primary" link @click="handlePreview(row.rejectAttachmentPath)">查看</el-button>
          <span v-else style="color:#c0c4cc">无</span>
        </template>
      </el-table-column>
      <el-table-column prop="selectedCount" label="已选人数" width="90" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleDetail(row)">查看</el-button>
          <el-button v-if="row.status === 0 || row.status === 2" type="warning" link @click="handleWithdraw(row)">撤销申报</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && tableData.length === 0" description="暂无课题" />
  </el-card>

  <el-dialog v-model="dialogVisible" :title="dialogTitle" width="700px" destroy-on-close>
    <el-form ref="formRef" :model="formData" :rules="rules" label-width="110px" :disabled="isDetail">
      <el-form-item label="课题名称" prop="topicName"><el-input v-model="formData.topicName" /></el-form-item>
      <el-form-item label="面向专业" prop="targetMajorIds">
        <el-select v-model="formData.targetMajorIds" multiple placeholder="请选择已通过资格审核的专业" style="width:100%;" @change="handleTargetMajorsChange">
          <el-option v-for="item in qualifiedMajors" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="主要面向专业" prop="primaryTargetMajorId">
        <el-select v-model="formData.primaryTargetMajorId" placeholder="请选择已通过资格审核的专业" style="width:100%;" @change="handlePrimaryTargetMajorChange">
          <el-option v-for="item in qualifiedMajors" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="课题类型" prop="topicType">
        <el-select v-model="formData.topicType" style="width:100%;">
          <el-option label="工程设计" value="DESIGN" />
          <el-option label="理论研究" value="THEORY" />
          <el-option label="应用开发" value="APPLICATION" />
          <el-option label="其他" value="OTHER" />
        </el-select>
      </el-form-item>
      <el-form-item label="是否校企协同"><el-switch v-model="formData.isEnterprise" /></el-form-item>
      <el-form-item v-if="formData.isEnterprise" label="企业名称"><el-input v-model="formData.enterpriseName" placeholder="请输入企业名称" /></el-form-item>
      <el-form-item label="研究内容摘要" prop="abstractContent"><el-input v-model="formData.abstractContent" type="textarea" :rows="4" placeholder="不少于200字" /></el-form-item>
      <el-form-item label="技术路线" prop="techRoute"><el-input v-model="formData.techRoute" type="textarea" :rows="3" /></el-form-item>
      <el-form-item label="预期成果" prop="expectedResult"><el-input v-model="formData.expectedResult" type="textarea" :rows="3" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">{{ isDetail ? '关闭' : '取消' }}</el-button>
      <el-button v-if="!isDetail" type="primary" @click="handleSubmit">提交</el-button>
    </template>
  </el-dialog>
  <FilePreviewDialog v-model="previewVisible" :file-path="previewFilePath" />
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { formatTopicType } from '@/utils/topicType'
import { getMajors } from '@/api/org'
import { getMyTopics, submitTopic, withdrawTopic } from '@/api/topic'
import FilePreviewDialog from '@/components/FilePreviewDialog.vue'
import { checkAction } from '@/api/timenode'
import { getMyQualifications } from '@/api/qualification'

const loading = ref(false)
const tableData = ref([])
const previewVisible = ref(false)
const previewFilePath = ref('')
const majors = ref([])
const qualifiedMajors = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新建课题')
const formRef = ref(null)
const topicAllowed = ref(true)
const topicTip = ref('')
const isDetail = ref(false)

const formData = reactive({
  id: null, topicName: '', targetMajorIds: [], primaryTargetMajorId: null,
  topicType: 'APPLICATION', isEnterprise: false, enterpriseName: '',
  abstractContent: '', techRoute: '', expectedResult: ''
})

const rules = {
  topicName: [{ required: true, message: '请输入课题名称', trigger: 'blur' }],
  targetMajorIds: [{ required: true, type: 'array', min: 1, message: '请至少选择一个面向专业', trigger: 'change' }],
  primaryTargetMajorId: [{ required: true, message: '请选择主要面向专业', trigger: 'change' }],
  topicType: [{ required: true, message: '请选择课题类型', trigger: 'change' }],
  abstractContent: [{ required: true, message: '请输入研究内容摘要', trigger: 'blur' }],
  techRoute: [{ required: true, message: '请输入技术路线', trigger: 'blur' }],
  expectedResult: [{ required: true, message: '请输入预期成果', trigger: 'blur' }]
}

function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }[s] || 'info' }
function statusText(s) { return { 0: '待审核', 1: '通过', 2: '不通过', 3: '已撤销' }[s] || '未知' }

async function checkTimeNode() {
  try {
    const res = await checkAction('topic_submit')
    topicAllowed.value = !!res.allowed
    topicTip.value = res.allowed ? '' : '课题申报尚未开放'
  } catch (e) { topicAllowed.value = true }
}
async function loadData() {
  loading.value = true
  try { tableData.value = await getMyTopics() } catch (e) { /* silent */ } finally { loading.value = false }
}
async function loadQualifiedMajors() {
  try {
    const [allMajors, quals] = await Promise.all([getMajors(), getMyQualifications()])
    majors.value = allMajors || []
    const approvedNames = new Set((quals || []).filter(q => q.status === 1).flatMap(q => String(q.majorNames || '').split(',').filter(Boolean)))
    qualifiedMajors.value = majors.value.filter(major => approvedNames.has(major.name))
  } catch (e) { /* silent */ }
}
async function loadAllData() { await Promise.all([loadData(), loadQualifiedMajors(), checkTimeNode()]) }

function resetForm() {
  Object.assign(formData, { id: null, topicName: '', targetMajorIds: [], primaryTargetMajorId: null, topicType: 'APPLICATION', isEnterprise: false, enterpriseName: '', abstractContent: '', techRoute: '', expectedResult: '' })
}
function handleReset() {
  if (!topicAllowed.value) return ElMessage.warning(topicTip.value)
  resetForm()
  isDetail.value = false
  dialogTitle.value = '新建课题'
  dialogVisible.value = true
}
function handleTargetMajorsChange(ids) {
  if (formData.primaryTargetMajorId && !ids.includes(formData.primaryTargetMajorId)) {
    formData.targetMajorIds = [...ids, formData.primaryTargetMajorId]
    return
  }
  if (!formData.primaryTargetMajorId) formData.primaryTargetMajorId = ids[0] || null
}
function handlePrimaryTargetMajorChange(majorId) {
  if (majorId && !formData.targetMajorIds.includes(majorId)) {
    formData.targetMajorIds = [...formData.targetMajorIds, majorId]
  }
}
function handleDetail(row) {
  Object.assign(formData, {
    id: row.id, topicName: row.topicName,
    targetMajorIds: (row.targetMajorIds || '').split(',').filter(Boolean).map(Number),
    primaryTargetMajorId: row.primaryTargetMajorId,
    topicType: row.topicType, isEnterprise: row.isEnterprise === 1,
    enterpriseName: row.enterpriseName || '', abstractContent: row.abstractContent,
    techRoute: row.techRoute || '', expectedResult: row.expectedResult || ''
  })
  isDetail.value = true
  dialogTitle.value = '课题详情'
  dialogVisible.value = true
}
async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (formData.abstractContent.length < 200) return ElMessage.warning('研究内容摘要不少于200字')
  const payload = { ...formData, targetMajorIds: formData.targetMajorIds.join(','), isEnterprise: formData.isEnterprise ? 1 : 0 }
  try {
    await submitTopic(payload)
    ElMessage.success('提交成功')
    dialogVisible.value = false
    await loadData()
  } catch (e) { /* silent */ }
}
function handlePreview(path) {
  previewFilePath.value = path
  previewVisible.value = true
}

async function handleWithdraw(row) {
  try {
    await ElMessageBox.confirm(`确定撤销课题申报 "${row.topicName}" 吗？撤销后不可恢复。`, '提示', { type: 'warning' })
    await withdrawTopic(row.id)
    ElMessage.success('已撤销申报')
    await loadData()
  } catch (e) { /* cancelled or failed */ }
}

onMounted(loadAllData)
</script>

<style scoped lang="scss">
.card-header { display:flex; justify-content:space-between; align-items:center; font-weight:600; font-size:16px; }
</style>
