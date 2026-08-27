<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>我的课题</span>
      </div>
    </template>

    <!-- 搜索栏 -->
    <div class="search-bar">
      <el-input v-model="searchForm.topicName" placeholder="课题名称" clearable style="width: 200px;" />
      <el-select v-model="searchForm.primaryTargetMajorId" placeholder="主要面向专业" clearable style="width: 180px;">
        <el-option v-for="item in majors" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="searchForm.topicType" placeholder="类型" clearable style="width: 140px;">
        <el-option label="工程设计" value="DESIGN" />
        <el-option label="理论研究" value="THEORY" />
        <el-option label="应用开发" value="APPLICATION" />
        <el-option label="其他" value="OTHER" />
      </el-select>
      <el-select v-model="searchForm.isEnterprise" placeholder="校企协同" clearable style="width: 120px;">
        <el-option label="是" :value="1" />
        <el-option label="否" :value="0" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <el-table :data="tableData" stripe border v-loading="loading" @sort-change="handleSortChange">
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
      <el-table-column label="课题文件" width="140">
        <template #default="{ row }">
          <div v-if="getAttachmentList(row.attachmentPath).length > 0" class="attachment-list">
            <div v-for="(file, idx) in getAttachmentList(row.attachmentPath)" :key="idx" class="attachment-item">
              <span class="file-name">{{ file.name }}</span>
              <el-button type="primary" link size="small" @click="handleFileAction(file.name, file.path)">查看</el-button>
            </div>
          </div>
          <span v-else style="color:#c0c4cc">无</span>
        </template>
      </el-table-column>
      <el-table-column label="企业文件" width="140">
        <template #default="{ row }">
          <div v-if="row.isEnterprise === 1 && getAttachmentList(row.enterpriseAttachmentPath).length > 0" class="attachment-list">
            <div v-for="(file, idx) in getAttachmentList(row.enterpriseAttachmentPath)" :key="idx" class="attachment-item">
              <span class="file-name">{{ file.name }}</span>
              <el-button type="primary" link size="small" @click="handleFileAction(file.name, file.path)">查看</el-button>
            </div>
          </div>
          <span v-else style="color:#c0c4cc">无</span>
        </template>
      </el-table-column>
      <el-table-column label="示例文件" width="100">
        <template #default="{ row }">
          <el-button v-if="row.rejectAttachmentPath" type="primary" link @click="handleFileAction(row.rejectAttachmentPath.split('/').pop(), row.rejectAttachmentPath)">查看</el-button>
          <span v-else style="color:#c0c4cc">无</span>
        </template>
      </el-table-column>
      <el-table-column prop="selectedCount" label="已选人数" width="90" />
      <el-table-column prop="createTime" label="提交时间" width="170" sortable="custom" />
      <el-table-column prop="reviewTime" label="审核时间" width="170" sortable="custom" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleDetail(row)">查看</el-button>
          <el-button v-if="row.status === 0 || row.status === 2" type="warning" link @click="handleWithdraw(row)">撤销申报</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-model:current-page="pagination.current"
        v-model:page-size="pagination.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>
    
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
import { getMyTopics, withdrawTopic } from '@/api/topic'
import FilePreviewDialog from '@/components/FilePreviewDialog.vue'
import { getMyQualifications } from '@/api/qualification'
import request from '@/api/request'

const loading = ref(false)
const tableData = ref([])
const previewVisible = ref(false)
const previewFilePath = ref('')
const majors = ref([])
const qualifiedMajors = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('课题详情')
const formRef = ref(null)
const isDetail = ref(false)

const searchForm = reactive({
  topicName: '',
  primaryTargetMajorId: null,
  topicType: '',
  isEnterprise: null
})

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const sortParams = reactive({
  sortField: null,
  sortOrder: null
})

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

function getAttachmentList(path) {
  if (!path) return []
  try {
    const arr = JSON.parse(path)
    return Array.isArray(arr) ? arr.map(f => ({ name: f.originalName || f.name || '未知文件', path: f.path || f })) : []
  } catch (e) {
    if (path.startsWith('/')) return [{ name: path.split('/').pop() || '附件', path: path }]
    return []
  }
}

function handlePreview(path) { previewFilePath.value = path; previewVisible.value = true }

function handleFileAction(filename, path) {
  const ext = filename.split('.').pop().toLowerCase()
  if (ext === 'pdf') {
    handlePreview(path)
  } else {
    ElMessageBox.confirm('该文件需要下载查看，是否立即下载？', '提示', {
      confirmButtonText: '下载',
      cancelButtonText: '取消',
      type: 'info'
    }).then(() => {
      downloadFile(path, filename)
    }).catch(() => {})
  }
}

async function downloadFile(path, filename) {
  try {
    const res = await request({ url: path, method: 'get', responseType: 'blob' })
    const url = URL.createObjectURL(res)
    const a = document.createElement('a')
    a.href = url
    a.download = filename
    a.click()
    URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error('下载失败')
  }
}

async function loadData() {
  loading.value = true
  try {
    const params = {
      current: pagination.current,
      size: pagination.size,
      ...searchForm,
      ...sortParams
    }
    const res = await getMyTopics(params)
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (e) { /* silent */ }
  finally { loading.value = false }
}

async function loadMajors() {
  try {
    majors.value = await getMajors()
  } catch (e) { /* silent */ }
}

async function loadQualifiedMajors() {
  try {
    const qualsResult = await getMyQualifications()
    const quals = qualsResult?.records || qualsResult || []
    const approvedNames = new Set(quals.filter(q => q.status === 1).flatMap(q => String(q.majorNames || '').split(',').filter(Boolean)))
    qualifiedMajors.value = (majors.value || []).filter(major => approvedNames.has(major.name))
  } catch (e) { /* silent */ }
}

function handleSearch() {
  pagination.current = 1
  loadData()
}

function handleReset() {
  Object.assign(searchForm, {
    topicName: '',
    primaryTargetMajorId: null,
    topicType: '',
    isEnterprise: null
  })
  sortParams.sortField = null
  sortParams.sortOrder = null
  pagination.current = 1
  loadData()
}

function handleSortChange({ prop, order }) {
  if (order) {
    sortParams.sortField = prop
    sortParams.sortOrder = order === 'ascending' ? 'asc' : 'desc'
  } else {
    sortParams.sortField = null
    sortParams.sortOrder = null
  }
  loadData()
}

function handleSizeChange(size) {
  pagination.size = size
  loadData()
}

function handleCurrentChange(current) {
  pagination.current = current
  loadData()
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

async function handleWithdraw(row) {
  try {
    await ElMessageBox.confirm(`确定撤销课题申报 "${row.topicName}" 吗？撤销后不可恢复。`, '提示', { type: 'warning' })
    await withdrawTopic(row.id)
    ElMessage.success('已撤销申报')
    await loadData()
  } catch (e) { /* cancelled or failed */ }
}

onMounted(() => {
  loadMajors()
  loadQualifiedMajors()
  loadData()
})
</script>

<style scoped lang="scss">
.card-header { display:flex; justify-content:space-between; align-items:center; font-weight:600; font-size:16px; }
.search-bar { display:flex; gap:12px; margin-bottom:16px; flex-wrap:wrap; align-items:center; }
.pagination-container { display:flex; justify-content:center; margin-top:20px; }
.attachment-list { display:flex; flex-direction:column; gap:4px; }
.attachment-item { display:flex; align-items:center; gap:8px; }
.file-name { flex:1; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; font-size:12px; color:#606266; }
</style>
