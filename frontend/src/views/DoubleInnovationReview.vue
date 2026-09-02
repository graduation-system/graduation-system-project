<template>
<div>
  <el-card shadow="never">
    <template #header><span>双创立项审核</span></template>

    <div class="toolbar">
      <el-select v-model="query.status" clearable placeholder="全部状态" style="width: 150px" @change="handleSearch">
        <el-option label="待审核" :value="0" />
        <el-option label="已通过" :value="1" />
        <el-option label="未通过" :value="2" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
    </div>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="grade" label="年级" width="80" />
      <el-table-column prop="className" label="班级" width="90" />
      <el-table-column prop="reason" label="申请说明" show-overflow-tooltip />
      <el-table-column prop="achievements" label="相关成果" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reviewTime" label="审核时间" width="170"><template #default="{ row }">{{ formatTime(row.reviewTime) }}</template></el-table-column>
      <el-table-column label="附件" width="96">
        <template #default="{ row }">
          <div v-if="row.attachmentPath" class="attachment-actions">
            <el-tooltip content="预览" placement="top"><el-button type="primary" :icon="View" circle @click="handlePreview(row.attachmentPath)" /></el-tooltip>
            <el-tooltip content="下载" placement="top"><el-button type="success" :icon="Download" circle @click="handleDownload(row)" /></el-tooltip>
          </div>
          <span v-else style="color:#c0c4cc">无</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 0" type="primary" link @click="handleReview(row, 1)">通过</el-button>
          <el-button v-if="row.status === 0" type="danger" link @click="handleReview(row, 2)">不通过</el-button>
          <span v-else style="color:#909399">已审核</span>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && tableData.length === 0" description="暂无申请" />
    <div class="pagination">
      <el-pagination v-model:current-page="query.current" v-model:page-size="query.size" :page-sizes="[10, 20, 50, 100]" layout="total, sizes, prev, pager, next, jumper" :total="total" @size-change="handleSizeChange" @current-change="loadData" />
    </div>
  </el-card>

  <el-dialog v-model="reviewVisible" title="双创立项审核" width="400px">
    <el-form :model="reviewForm" label-width="80px">
      <el-form-item label="审核结果"><el-tag :type="reviewForm.status === 1 ? 'success' : 'danger'" size="large">{{ reviewForm.status === 1 ? '通过' : '不通过' }}</el-tag></el-form-item>
      <el-form-item v-if="reviewForm.status === 2" label="驳回原因"><el-input v-model="reviewForm.reason" type="textarea" :rows="3" placeholder="请填写驳回原因" /></el-form-item>
    </el-form>
    <template #footer><el-button @click="reviewVisible = false">取消</el-button><el-button type="primary" @click="submitReview">确定</el-button></template>
  </el-dialog>
  <FilePreviewDialog v-model="previewVisible" :file-path="previewFilePath" />
</div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, View } from '@element-plus/icons-vue'
import { getDoubleInnovationPage, reviewDoubleInnovation } from '@/api/doubleInnovation'
import FilePreviewDialog from '@/components/FilePreviewDialog.vue'
import request from '@/api/request'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, status: null })
const reviewVisible = ref(false)
const previewVisible = ref(false)
const previewFilePath = ref('')
const reviewForm = ref({ id: null, status: 1, reason: '' })
function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger' }[s] || 'info' }
function statusText(s) { return { 0: '待审核', 1: '已通过', 2: '未通过' }[s] || '未知' }
async function loadData() { loading.value = true; try { const page = await getDoubleInnovationPage(query); tableData.value = page.records || []; total.value = page.total || 0 } finally { loading.value = false } }
function handleSearch() { query.current = 1; loadData() }
function resetSearch() { query.status = null; handleSearch() }
function handleSizeChange() { query.current = 1; loadData() }
function handleReview(row, status) { reviewForm.value = { id: row.id, status, reason: '' }; reviewVisible.value = true }
function handlePreview(path) { previewFilePath.value = path; previewVisible.value = true }
function normalizeFilePath(path) {
  if (!path) return ''
  // 数据库历史数据可能同时保存 /qualification/... 和 /api/qualification/... 两种格式。
  return path.replace(/^https?:\/\/[^/]+/, '').replace(/^\/api(?=\/)/, '')
}
async function handleDownload(row) {
  const filePath = normalizeFilePath(row.attachmentPath)
  if (!filePath) return ElMessage.warning('该申请没有附件')
  try {
    const blob = await request({ url: filePath, method: 'get', responseType: 'blob', skipErrorMessage: true })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = decodeURIComponent(filePath.split('/').pop() || '附件')
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    setTimeout(() => URL.revokeObjectURL(url), 1000)
  } catch (e) {
    // 附件不存在时只提示下载失败，不清除管理员登录状态。
    ElMessage.error('附件不存在或下载失败，请重新上传附件')
  }
}
async function submitReview() { if (reviewForm.value.status === 2 && !reviewForm.value.reason.trim()) return ElMessage.warning('请填写驳回原因'); await reviewDoubleInnovation(reviewForm.value.id, reviewForm.value.status, reviewForm.value.reason); ElMessage.success('审核成功，记录已保留在审核历史中'); reviewVisible.value = false; loadData() }
onMounted(loadData)
</script>

<style scoped lang="scss">
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pagination { display: flex; justify-content: flex-end; margin-top: 16px; }
.attachment-actions { display: flex; flex-wrap: wrap; gap: 6px; min-width: 0; }
.attachment-actions :deep(.el-button) { margin: 0; }
</style>
