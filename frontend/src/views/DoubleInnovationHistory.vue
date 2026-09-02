<template>
  <el-card shadow="never" class="history-card">
    <template #header>
      <div class="page-header">
        <span class="page-title">申请历史</span>
        <el-button @click="goApply">返回申请</el-button>
      </div>
    </template>

    <el-table :data="historyList" v-loading="loading" border stripe empty-text="暂无申请记录">
      <el-table-column prop="createTime" label="申请时间" width="180">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column prop="reason" label="申请说明" min-width="260" show-overflow-tooltip />
      <el-table-column label="审核状态" width="110">
        <template #default="{ row }">
          <el-tag v-if="row.status === 0" type="warning">待审核</el-tag>
          <el-tag v-else-if="row.status === 1" type="success">已通过</el-tag>
          <el-tag v-else type="danger">已拒绝</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="showDetail(row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="detailVisible" title="申请详情" width="720px">
      <el-descriptions v-if="currentDetail" :column="2" border>
        <el-descriptions-item label="申请说明" :span="2">{{ currentDetail.reason || '无' }}</el-descriptions-item>
        <el-descriptions-item label="相关成果" :span="2">{{ currentDetail.achievements || '无' }}</el-descriptions-item>
        <el-descriptions-item label="附件材料" :span="2">
          <div v-if="attachmentList.length">
            <div v-for="file in attachmentList" :key="file.url" class="attachment-item">
              <el-link :href="file.url" target="_blank" type="primary">{{ file.name }}</el-link>
            </div>
          </div>
          <span v-else>无</span>
        </el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ formatTime(currentDetail.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="审核状态">
          <el-tag v-if="currentDetail.status === 0" type="warning">待审核</el-tag>
          <el-tag v-else-if="currentDetail.status === 1" type="success">已通过</el-tag>
          <el-tag v-else type="danger">已拒绝</el-tag>
        </el-descriptions-item>
        <el-descriptions-item v-if="currentDetail.reviewTime" label="审核时间">{{ formatTime(currentDetail.reviewTime) }}</el-descriptions-item>
        <el-descriptions-item v-if="currentDetail.status === 2" label="拒绝原因" :span="2">
          <span class="reject-reason">{{ currentDetail.reviewComment || '审核人员未填写拒绝原因' }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getMyDoubleInnovation } from '@/api/doubleInnovation'

const loading = ref(false)
const historyList = ref([])
const detailVisible = ref(false)
const currentDetail = ref(null)

const attachmentList = computed(() => {
  const path = currentDetail.value?.attachmentPath
  if (!path) return []
  return path.split(',').filter(Boolean).map(url => ({
    url,
    name: url.split('/').pop()
  }))
})

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function showDetail(row) {
  currentDetail.value = row
  detailVisible.value = true
}

function goApply() {
  window.location.href = '/selection/apply-double'
}

async function loadHistory() {
  loading.value = true
  try {
    const result = await getMyDoubleInnovation()
    historyList.value = result ? [result] : []
  } finally {
    loading.value = false
  }
}

onMounted(loadHistory)
</script>

<style scoped>
.history-card {
  border-radius: 8px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
}

.attachment-item {
  margin-bottom: 6px;
}

.reject-reason {
  color: #f56c6c;
}
</style>
