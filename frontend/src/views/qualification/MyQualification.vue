<template>
  <el-card shadow="never">
    <template #header><span>我的资质申报</span></template>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="majorName" label="申报专业" width="150" />
      <el-table-column prop="researchDirection" label="研究方向" show-overflow-tooltip />
      <el-table-column prop="academicYear" label="学年" width="110" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="rejectReason" label="驳回原因" show-overflow-tooltip />
      <el-table-column prop="reviewTime" label="审核时间" width="170">
        <template #default="{ row }">{{ formatTime(row.reviewTime) }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && tableData.length === 0" description="暂无申报记录" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getMyQualifications } from '@/api/qualification'

const loading = ref(false)
const tableData = ref([])

function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger' }[s] || 'info' }
function statusText(s) { return { 0: '待审核', 1: '通过', 2: '不通过' }[s] || '未知' }

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

onMounted(async () => {
  loading.value = true
  try { tableData.value = await getMyQualifications() } catch (e) { /* silent */ }
  finally { loading.value = false }
})
</script>
