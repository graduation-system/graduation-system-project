<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>我的学生</span>
        <el-tag type="info" size="small">共 {{ total }} 人申请，已确认 {{ confirmed }} 人</el-tag>
      </div>
    </template>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="studentName" label="学生姓名" width="120" />
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="grade" label="年级" width="80" />
      <el-table-column prop="className" label="班级" width="90" />
      <el-table-column label="双创" width="70">
        <template #default="{ row }">
          <el-tag v-if="row.isDoubleInnovation === 1" type="success" size="small">是</el-tag>
          <span v-else style="color:#c0c4cc">否</span>
        </template>
      </el-table-column>
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="volunteerOrder" label="志愿" width="70" />
      <el-table-column prop="assignmentPhase" label="提交阶段" width="100" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">
            {{ statusText(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 0">
            <el-button type="primary" link @click="handleConfirm(row)">确认录取</el-button>
            <el-button type="danger" link @click="handleReject(row)">拒绝</el-button>
          </template>
          <span v-else style="color:#909399">已处理</span>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && tableData.length === 0" description="暂无申请学生" />
  </el-card>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCandidates, confirmStudent, rejectStudent } from '@/api/selection'

const loading = ref(false)
const tableData = ref([])

const confirmed = computed(() => tableData.value.filter(r => r.status === 1).length)
const total = computed(() => tableData.value.length)

function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }[s] || 'info' }
function statusText(s) { return { 0: '待确认', 1: '已录取', 2: '已拒绝', 3: '已调整' }[s] || '未知' }

async function loadData() {
  loading.value = true
  try { tableData.value = await getCandidates() } catch (e) { /* silent */ }
  finally { loading.value = false }
}

async function handleConfirm(row) {
  try {
    await confirmStudent(row.id)
    ElMessage.success('确认录取成功')
    loadData()
  } catch (e) {
    // 错误消息由 request.js 拦截器统一处理，这里不再重复弹出
  }
}

async function handleReject(row) {
  try {
    await rejectStudent(row.id)
    ElMessage.success('已拒绝')
    loadData()
  } catch (e) {
    // 错误消息由 request.js 拦截器统一处理，这里不再重复弹出
  }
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
