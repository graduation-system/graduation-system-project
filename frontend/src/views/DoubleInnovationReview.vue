<template>
<div>
  <el-card shadow="never">
    <template #header><span>双创立项审核</span></template>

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
      <el-table-column label="附件" width="96">
        <template #default="{ row }">
          <div v-if="row.attachmentPath" class="attachment-actions">
            <el-tooltip content="预览" placement="top">
              <el-button type="primary" :icon="View" circle @click="handlePreview(row.attachmentPath)" />
            </el-tooltip>
            <el-tooltip content="下载" placement="top">
              <el-button type="success" :icon="Download" circle @click="handleDownload(row)" />
            </el-tooltip>
          </div>
          <span v-else style="color:#c0c4cc">无</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 0" type="primary" link @click="handleReview(row, 1)">通过</el-button>
          <el-button v-if="row.status === 0" type="danger" link @click="handleReview(row, 2)">不通过</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && tableData.length === 0" description="暂无申请" />
  </el-card>

  <el-dialog v-model="reviewVisible" title="双创立项审核" width="400px">
    <el-form :model="reviewForm" label-width="80px">
      <el-form-item label="审核结果">
        <el-tag :type="reviewForm.status === 1 ? 'success' : 'danger'" size="large">
          {{ reviewForm.status === 1 ? '通过' : '不通过' }}
        </el-tag>
      </el-form-item>
      <el-form-item v-if="reviewForm.status === 2" label="驳回原因">
        <el-input v-model="reviewForm.reason" type="textarea" :rows="3" placeholder="请填写驳回原因" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="reviewVisible = false">取消</el-button>
      <el-button type="primary" @click="submitReview">确定</el-button>
    </template>
  </el-dialog>

  <FilePreviewDialog v-model="previewVisible" :file-path="previewFilePath" />
</div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, View } from '@element-plus/icons-vue'
import { getPendingDoubleInnovations, reviewDoubleInnovation } from '@/api/doubleInnovation'
import FilePreviewDialog from '@/components/FilePreviewDialog.vue'
import request from '@/api/request'

const loading = ref(false)
const tableData = ref([])
const reviewVisible = ref(false)
const previewVisible = ref(false)
const previewFilePath = ref('')
const reviewForm = ref({ id: null, status: 1, reason: '' })

function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger' }[s] || 'info' }
function statusText(s) { return { 0: '待审核', 1: '已通过', 2: '未通过' }[s] || '未知' }

async function loadData() {
  loading.value = true
  try { tableData.value = await getPendingDoubleInnovations() } catch (e) { /* silent */ }
  finally { loading.value = false }
}

function handleReview(row, status) {
  reviewForm.value = { id: row.id, status, reason: '' }
  reviewVisible.value = true
}

function handlePreview(path) {
  if (!path) return
  previewFilePath.value = path
  previewVisible.value = true
}

function handleDownload(row) {
  request({
    url: row.attachmentPath,
    method: 'get',
    responseType: 'blob'
  }).then(res => {
    const url = URL.createObjectURL(new Blob([res]))
    const a = document.createElement('a')
    a.href = url
    a.download = row.attachmentPath.split('/').pop() || '附件'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    URL.revokeObjectURL(url)
  })
}

async function submitReview() {
  if (reviewForm.value.status === 2 && !reviewForm.value.reason) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  try {
    await reviewDoubleInnovation(reviewForm.value.id, reviewForm.value.status, reviewForm.value.reason)
    ElMessage.success('审核成功')
    reviewVisible.value = false
    loadData()
  } catch (e) { /* silent */ }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.attachment-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-width: 0;
}

.attachment-actions :deep(.el-button) {
  margin: 0;
}
</style>
