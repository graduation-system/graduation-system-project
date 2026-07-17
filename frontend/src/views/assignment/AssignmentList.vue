<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>分配结果</span>
        <el-button type="success" @click="handlePublicize">全部公示</el-button>
      </div>
    </template>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="grade" label="年级" width="80" />
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="teacherName" label="导师" width="100" />
      <el-table-column prop="assignmentPhase" label="提交阶段" width="100" />
      <el-table-column prop="currentPhase" label="当前阶段" width="100" />
      <el-table-column prop="assignMethod" label="方式" width="90">
        <template #default="{ row }">
          {{ methodText(row.assignMethod) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAssignmentPage, publicize } from '@/api/assignment'

const loading = ref(false)
const tableData = ref([])

function statusType(s) { return { 0: 'warning', 1: '', 2: 'success', 3: 'primary' }[s] || 'info' }
function statusText(s) { return { 0: '待分配', 1: '已分配', 2: '已公示', 3: '已生效' }[s] || '未知' }
function methodText(m) { return { AUTO: '自动', CONFIRM: '确认', MANUAL: '手动' }[m] || m }

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function loadData() {
  loading.value = true
  try { tableData.value = await getAssignmentPage({}) } catch (e) { /* silent */ }
  finally { loading.value = false }
}

async function handlePublicize() {
  await ElMessageBox.confirm('确定公示所有已分配记录？', '提示', { type: 'warning' })
  try {
    await publicize()
    ElMessage.success('公示成功')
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
