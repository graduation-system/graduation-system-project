<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>我的导师资格申报</span>
        <div class="search-bar">
          <el-select v-model="query.majorId" placeholder="申报专业" clearable style="width: 160px" @change="handleSearch">
            <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
          <el-input v-model="query.researchDirection" clearable placeholder="研究方向" style="width: 160px" @keyup.enter="handleSearch" />
          <el-input v-model="query.academicYear" clearable placeholder="学年" style="width: 120px" @keyup.enter="handleSearch" />
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </div>
      </div>
    </template>

    <el-table :data="tableData" stripe border v-loading="loading" @sort-change="handleSortChange">
      <el-table-column prop="majorNames" label="申报专业" width="150" />
      <el-table-column prop="researchDirection" label="研究方向" show-overflow-tooltip />
      <el-table-column prop="academicYear" label="学年" width="110" sortable="custom" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="专业审核结果" width="190"><template #default="{ row }"><div class="review-tags"><el-button v-if="(row.reviewItems || []).length" link type="primary" size="small" @click="openReviewDetails(row)">详情</el-button><span v-else class="empty-text">暂无审核明细</span></div></template></el-table-column>
      <el-table-column label="附件材料" width="140">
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
      <el-table-column label="示例文件" width="100">
        <template #default="{ row }">
          <el-button v-if="row.rejectAttachmentPath" type="primary" link @click="handleFileAction(row.rejectAttachmentPath.split('/').pop(), row.rejectAttachmentPath)">查看</el-button>
          <span v-else style="color:#c0c4cc">无</span>
        </template>
      </el-table-column>
      <el-table-column prop="reviewTime" label="审核时间" width="170" sortable="custom">
        <template #default="{ row }">{{ formatTime(row.reviewTime) }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="170" sortable="custom">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 0" type="warning" link @click="handleWithdraw(row)">撤销申报</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pagination">
      <el-pagination
        v-model:current-page="query.current"
        v-model:page-size="query.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="loadData"
        @size-change="handleSizeChange"
      />
    </div>
  </el-card>
  <el-dialog v-model="reviewDetailVisible" title="各专业资质审核结果" width="680px"><el-table :data="currentReviewItems" border size="small"><el-table-column prop="majorName" label="申报专业" width="160"/><el-table-column label="审核状态" width="100"><template #default="{row}"><el-tag :type="statusType(row.status)">{{statusText(row.status)}}</el-tag></template></el-table-column><el-table-column prop="rejectReason" label="不通过原因" show-overflow-tooltip/><el-table-column label="示例文件" width="90"><template #default="{row}"><el-button v-if="row.rejectAttachmentPath" link type="primary" @click="handleFileAction(row.rejectAttachmentPath.split('/').pop(),row.rejectAttachmentPath)">查看</el-button><span v-else>无</span></template></el-table-column></el-table></el-dialog>
  <FilePreviewDialog v-model="previewVisible" :file-path="previewFilePath" />
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import FilePreviewDialog from '@/components/FilePreviewDialog.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyQualifications, withdrawQualification } from '@/api/qualification'
import { getMajors } from '@/api/org'
import request from '@/api/request'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const previewVisible = ref(false)
const previewFilePath = ref('')
const reviewDetailVisible = ref(false)
const currentReviewItems = ref([])
const majors = ref([])

const query = reactive({
  current: 1,
  size: 10,
  majorId: null,
  researchDirection: '',
  academicYear: '',
  sortField: null,
  sortOrder: null
})

function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info', 4: 'warning' }[s] || 'info' }
function statusText(s) { return { 0: '待审核', 1: '通过', 2: '不通过', 3: '已撤销', 4: '部分通过' }[s] || '未知' }
function openReviewDetails(row) { currentReviewItems.value = row.reviewItems || []; reviewDetailVisible.value = true }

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

async function handleWithdraw(row) {
  try {
    await ElMessageBox.confirm(`确定撤销待审核的资格申报吗？撤销后不可恢复。`, '提示', { type: 'warning' })
    await withdrawQualification(row.id)
    ElMessage.success('已撤销申报')
    await loadData()
  } catch (e) { /* cancelled or failed */ }
}

async function loadMajors() {
  try {
    majors.value = await getMajors()
  } catch (e) { /* silent */ }
}

async function loadData() {
  loading.value = true
  try {
    const params = {
      current: query.current,
      size: query.size,
      ...(query.majorId && { majorId: query.majorId }),
      ...(query.researchDirection && { researchDirection: query.researchDirection }),
      ...(query.academicYear && { academicYear: query.academicYear }),
      ...(query.sortField && { sortField: query.sortField }),
      ...(query.sortOrder && { sortOrder: query.sortOrder })
    }
    const res = await getMyQualifications(params)
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (e) { /* silent */ }
  finally { loading.value = false }
}

function handleSearch() {
  query.current = 1
  loadData()
}

function resetSearch() {
  query.majorId = null
  query.researchDirection = ''
  query.academicYear = ''
  handleSearch()
}

function handleSizeChange() {
  query.current = 1
  loadData()
}

function handleSortChange({ prop, order }) {
  if (order) {
    query.sortField = prop
    query.sortOrder = order === 'ascending' ? 'asc' : 'desc'
  } else {
    query.sortField = null
    query.sortOrder = null
  }
  loadData()
}

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

onMounted(() => {
  loadMajors()
  loadData()
})
</script>

<style scoped lang="scss">
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  font-size: 16px;
}
.search-bar {
  display: flex;
  align-items: center;
  gap: 10px;
}
.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
.attachment-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.attachment-item {
  display: flex;
  align-items: center;
  gap: 8px;
}
.file-name {
  font-size: 12px;
  color: #606266;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
