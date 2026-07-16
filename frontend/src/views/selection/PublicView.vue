<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>公示查看</span>
        <el-tag :type="tableData.length > 0 ? 'success' : 'info'">
          {{ tableData.length > 0 ? '公示中' : '暂无公示' }}
        </el-tag>
      </div>
    </template>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="grade" label="年级" width="80" />
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="teacherName" label="导师" width="100" />
      <el-table-column prop="assignmentPhase" label="阶段" width="100" />
      <el-table-column prop="assignMethod" label="方式" width="90">
        <template #default="{ row }">
          {{ methodText(row.assignMethod) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default>
          <el-tag type="success" size="small">已公示</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="分配时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && tableData.length === 0" description="暂无公示数据" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAssignmentPage } from '@/api/assignment'

const loading = ref(false)
const tableData = ref([])

function methodText(m) { return { AUTO: '自动', CONFIRM: '确认', MANUAL: '手动' }[m] || m }

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function loadData() {
  loading.value = true
  try {
    const all = await getAssignmentPage({})
    tableData.value = all.filter(r => r.status === 2)
  } catch (e) { /* silent */ }
  finally { loading.value = false }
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
