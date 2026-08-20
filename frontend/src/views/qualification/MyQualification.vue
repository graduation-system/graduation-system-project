<template>
  <el-card shadow="never">
    <template #header><span>我的资质申报</span></template>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="majorNames" label="申报专业" width="150" />
      <el-table-column prop="researchDirection" label="研究方向" show-overflow-tooltip />
      <el-table-column prop="academicYear" label="学年" width="110" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="rejectReason" label="驳回原因" show-overflow-tooltip />
      <el-table-column label="示例文件" width="100">
        <template #default="{ row }">
          <el-button v-if="row.rejectAttachmentPath" type="primary" link @click="handlePreview(row.rejectAttachmentPath)">查看</el-button>
          <span v-else style="color:#c0c4cc">无</span>
        </template>
      </el-table-column>
      <el-table-column prop="reviewTime" label="审核时间" width="170">
        <template #default="{ row }">{{ formatTime(row.reviewTime) }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 0" type="warning" link @click="handleWithdraw(row)">撤销申报</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && tableData.length === 0" description="暂无申报记录" />
  </el-card>
  <FilePreviewDialog v-model="previewVisible" :file-path="previewFilePath" />
</template>

<script setup>
import { ref, onMounted } from 'vue'
import FilePreviewDialog from '@/components/FilePreviewDialog.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyQualifications, withdrawQualification } from '@/api/qualification'

const loading = ref(false)
const tableData = ref([])
const previewVisible = ref(false)
const previewFilePath = ref('')

function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }[s] || 'info' }
function statusText(s) { return { 0: '待审核', 1: '通过', 2: '不通过', 3: '已撤销' }[s] || '未知' }

function handlePreview(path) { previewFilePath.value = path; previewVisible.value = true }

async function handleWithdraw(row) {
  try {
    await ElMessageBox.confirm(`确定撤销待审核的资格申报吗？撤销后不可恢复。`, '提示', { type: 'warning' })
    await withdrawQualification(row.id)
    ElMessage.success('已撤销申报')
    await loadData()
  } catch (e) { /* cancelled or failed */ }
}

async function loadData() {
  loading.value = true
  try { tableData.value = await getMyQualifications() } catch (e) { /* silent */ }
  finally { loading.value = false }
}

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

onMounted(loadData)
</script>
