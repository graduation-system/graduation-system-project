<template>
  <el-card shadow="never">
    <template #header><span>手动分配导师</span></template>

    <el-form :inline="true" :model="searchForm" class="search-form">
      <el-form-item label="学生姓名">
        <el-input v-model="searchForm.studentName" placeholder="请输入学生姓名" clearable style="width: 160px;" @keyup.enter="loadData" />
      </el-form-item>
      <el-form-item label="学号">
        <el-input v-model="searchForm.studentNo" placeholder="请输入学号" clearable style="width: 160px;" @keyup.enter="loadData" />
      </el-form-item>
      <el-form-item label="年级">
        <el-select v-model="searchForm.grade" placeholder="全部年级" clearable style="width: 120px;">
          <el-option label="2021" value="2021" />
          <el-option label="2022" value="2022" />
        </el-select>
      </el-form-item>
      <el-form-item label="阶段">
        <el-select v-model="searchForm.phase" placeholder="全部阶段" clearable style="width: 120px;">
          <el-option label="第一阶段" value="PHASE1" />
          <el-option label="第二阶段" value="PHASE2" />
          <el-option label="第三阶段" value="PHASE3" />
          <el-option label="第四阶段" value="PHASE4" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="searchForm.status" placeholder="全部状态" clearable style="width: 120px;">
          <el-option label="未分配" :value="0" />
          <el-option label="已分配" :value="1" />
          <el-option label="已公示" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadData">查询</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="grade" label="年级" width="80" />
      <el-table-column prop="topicName" label="课题" show-overflow-tooltip />
      <el-table-column prop="teacherName" label="导师" width="100" />
      <el-table-column prop="assignmentPhase" label="提交阶段" width="100" />
      <el-table-column prop="currentPhase" label="当前阶段" width="100" />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleAssign(row)">分配</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
      <el-pagination
        :current-page="pagination.current"
        :page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="onSizeChange"
        @current-change="onPageChange"
      />
    </div>

    <el-dialog v-model="assignVisible" title="手动分配" width="500px" destroy-on-close>
      <el-form :model="assignForm" label-width="80px">
        <el-form-item label="学生">
          <el-input :value="assignForm.studentName" disabled />
        </el-form-item>
        <el-form-item label="课题" prop="topicId">
          <el-select v-model="assignForm.topicId" placeholder="请选择课题" style="width: 100%;" @change="onTopicChange">
            <el-option v-for="item in topics" :key="item.id" :label="item.topicName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="导师" prop="teacherId">
          <el-select v-model="assignForm.teacherId" placeholder="请选择导师" style="width: 100%;">
            <el-option v-for="item in teachers" :key="item.id" :label="item.realName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="阶段">
          <el-select v-model="assignForm.phase" style="width: 100%;">
            <el-option label="第一阶段" value="PHASE1" />
            <el-option label="第二阶段" value="PHASE2" />
            <el-option label="第三阶段" value="PHASE3" />
            <el-option label="第四阶段" value="PHASE4" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleConfirm">确认分配</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAssignmentPage, manualAssign } from '@/api/assignment'
import { getApprovedTopics } from '@/api/topic'
import { getUserList } from '@/api/user'

const loading = ref(false)
const tableData = ref([])
const topics = ref([])
const teachers = ref([])
const assignVisible = ref(false)
const submitting = ref(false)

const searchForm = reactive({ grade: '', phase: '', studentName: '', studentNo: '', status: null })

const pagination = reactive({ current: 1, size: 10, total: 0 })

const assignForm = reactive({ studentId: null, studentName: '', oldTopicId: null, topicId: null, teacherId: null, phase: 'PHASE4' })

function statusType(s) {
  if (s === null || s === undefined || s === '' || s === 'null') return 'info'
  const n = Number(s)
  return { 0: 'info', 1: 'primary', 2: 'success', 3: 'success' }[n] || 'info'
}
function statusText(s) {
  if (s === null || s === undefined || s === '' || s === 'null') return '未分配'
  const n = Number(s)
  return { 0: '待分配', 1: '已分配', 2: '已公示', 3: '已完成' }[n] || '未知'
}

async function loadData() {
  loading.value = true
  try {
    const params = { current: pagination.current, size: pagination.size }
    if (searchForm.grade) params.grade = searchForm.grade
    if (searchForm.phase) params.phase = searchForm.phase
    if (searchForm.studentName) params.studentName = searchForm.studentName
    if (searchForm.studentNo) params.studentNo = searchForm.studentNo
    if (searchForm.status !== null) params.status = searchForm.status
    const res = await getAssignmentPage(params)
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (e) { /* silent */ } finally { loading.value = false }
}

function onSizeChange(size) {
  pagination.size = size
  pagination.current = 1
  loadData()
}

function onPageChange(current) {
  pagination.current = current
  loadData()
}

async function loadTopics() {
  try { topics.value = await getApprovedTopics({}) } catch (e) { /* silent */ }
}

async function loadTeachers() {
  try { teachers.value = await getUserList({ roleType: 'TEACHER' }) } catch (e) { /* silent */ }
}

function handleAssign(row) {
  assignForm.studentId = row.studentId
  assignForm.studentName = row.studentName
  assignForm.oldTopicId = row.topicId || null
  assignForm.topicId = row.topicId || null
  assignForm.teacherId = row.teacherId || null
  assignForm.phase = 'PHASE4'
  assignVisible.value = true
}

function onTopicChange() {
  const topic = topics.value.find(t => t.id === assignForm.topicId)
  if (topic) assignForm.teacherId = topic.teacherId
}

async function handleConfirm() {
  if (!assignForm.topicId || !assignForm.teacherId) {
    ElMessage.warning('请选择课题和导师')
    return
  }
  submitting.value = true
  try {
    await manualAssign({
      studentId: assignForm.studentId,
      oldTopicId: assignForm.oldTopicId,
      topicId: assignForm.topicId,
      teacherId: assignForm.teacherId,
      phase: assignForm.phase
    })
    ElMessage.success('分配成功')
    assignVisible.value = false
    loadData()
  } catch (e) { /* silent */ } finally { submitting.value = false }
}

onMounted(() => { loadData(); loadTopics(); loadTeachers() })
</script>

<style scoped lang="scss">
.search-form {
  margin-bottom: 16px;
}
</style>
