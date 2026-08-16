<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>课题审核</span>
        <el-select v-model="filterStatus" placeholder="全部状态" clearable style="width: 120px;" @change="loadData">
          <el-option label="待审核" :value="0" />
          <el-option label="通过" :value="1" />
          <el-option label="不通过" :value="2" />
        </el-select>
      </div>
    </template>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="teacherName" label="教师" width="90" />
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="primaryTargetMajorName" label="主要面向专业" width="140" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          {{ formatTopicType(row.topicType) }}
        </template>
      </el-table-column>
      <el-table-column prop="isEnterprise" label="校企协同" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.isEnterprise === 1" type="success" size="small">是</el-tag>
          <el-tag v-else type="info" size="small">否</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="abstractContent" label="摘要" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="rejectReason" label="驳回原因" show-overflow-tooltip />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 0" type="primary" link @click="handleReview(row, 1)">通过</el-button>
          <el-button v-if="row.status === 0" type="danger" link @click="handleReview(row, 2)">不通过</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <el-dialog v-model="reviewVisible" title="课题审核" width="400px">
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
</template>

<script setup>
import { formatTopicType } from '@/utils/topicType'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getTopicPage, reviewTopic } from '@/api/topic'

const loading = ref(false)
const tableData = ref([])
const filterStatus = ref(null)
const reviewVisible = ref(false)
const reviewForm = reactive({ id: null, status: 1, reason: '' })

function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }[s] || 'info' }
function statusText(s) { return { 0: '待审核', 1: '通过', 2: '不通过', 3: '已撤销' }[s] || '未知' }

async function loadData() {
  loading.value = true
  try {
    const params = { current: 1, size: 100 }
    if (filterStatus.value !== null) params.status = filterStatus.value
    const res = await getTopicPage(params)
    tableData.value = res.records || []
  } catch (e) { /* silent */ } finally { loading.value = false }
}

function handleReview(row, status) {
  reviewForm.id = row.id
  reviewForm.status = status
  reviewForm.reason = ''
  reviewVisible.value = true
}

async function submitReview() {
  if (reviewForm.status === 2 && !reviewForm.reason) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  try {
    await reviewTopic(reviewForm.id, reviewForm.status, reviewForm.reason)
    ElMessage.success('审核成功')
    reviewVisible.value = false
    loadData()
  } catch (e) { /* silent */ }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  font-size: 16px;
}
</style>
