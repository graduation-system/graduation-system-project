<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>分配结果</span>
        <el-button type="success" @click="handlePublicize">全部公示</el-button>
      </div>
    </template>

    <el-form :inline="true" class="search-form">
      <el-form-item label="学生姓名">
        <el-input v-model="searchForm.studentName" placeholder="请输入学生姓名" clearable style="width: 160px;" @keyup.enter="loadData" />
      </el-form-item>
      <el-form-item label="学号">
        <el-input v-model="searchForm.studentNo" placeholder="请输入学号" clearable style="width: 160px;" @keyup.enter="loadData" />
      </el-form-item>
      <el-form-item label="年级">
        <el-select v-model="searchForm.grade" placeholder="全部年级" clearable style="width: 120px;">
          <el-option v-for="grade in gradeOptions" :key="grade" :label="grade" :value="grade" />
        </el-select>
      </el-form-item>
      <el-form-item label="导师">
        <el-input v-model="searchForm.teacherName" placeholder="请输入导师姓名" clearable style="width: 150px;" @keyup.enter="handleSearch" />
      </el-form-item>
      <el-form-item label="分配时间">
        <el-date-picker v-model="searchForm.dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 250px;" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="searchForm.status" placeholder="全部状态" clearable style="width: 120px;">
          <el-option label="未分配" :value="0" />
          <el-option label="已分配" :value="1" />
          <el-option label="已公示" :value="2" />
          <el-option label="已生效" :value="3" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="tableData" stripe border v-loading="loading" @sort-change="handleSort">
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="studentName" label="学生" width="100" sortable="custom" />
      <el-table-column prop="grade" label="年级" width="80" />
      <el-table-column prop="className" label="班级" width="90" />
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip sortable="custom" />
      <el-table-column prop="teacherName" label="导师" width="100" sortable="custom" />
      <el-table-column prop="assignmentPhase" label="提交阶段" width="100" />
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
      <el-table-column prop="createTime" label="分配时间" width="170" sortable="custom">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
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
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAssignmentPage, publicize } from '@/api/assignment'
import { getDashboardGrades } from '@/api/dashboard'

const loading = ref(false)
const tableData = ref([])
const gradeOptions = ref([])

async function loadGradeOptions() {
  try { gradeOptions.value = await getDashboardGrades() || [] } catch (e) { gradeOptions.value = [] }
}

const searchForm = reactive({ grade: '', studentName: '', studentNo: '', teacherName: '', dateRange: [], status: null })

const pagination = reactive({ current: 1, size: 10, total: 0, sortField: 'createTime', sortOrder: 'desc' })

function statusType(s) {
  if (s === null || s === undefined || s === '' || s === 'null') return 'info'
  const n = Number(s)
  return { 0: 'info', 1: 'primary', 2: 'success', 3: 'success', 4: 'warning' }[n] || 'info'
}
function statusText(s) {
  if (s === null || s === undefined || s === '' || s === 'null') return '未分配'
  const n = Number(s)
  return { 0: '待分配', 1: '已分配', 2: '已公示', 3: '已生效', 4: '历史失效' }[n] || '未知'
}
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
    const params = { current: pagination.current, size: pagination.size }
    if (searchForm.grade) params.grade = searchForm.grade
    if (searchForm.studentName) params.studentName = searchForm.studentName
    if (searchForm.studentNo) params.studentNo = searchForm.studentNo
    if (searchForm.status !== null) params.status = searchForm.status
    if (searchForm.teacherName) params.teacherName = searchForm.teacherName
    if (searchForm.dateRange?.length === 2) { params.startTime = searchForm.dateRange[0]; params.endTime = searchForm.dateRange[1] }
    params.sortField = pagination.sortField
    params.sortOrder = pagination.sortOrder
    const res = await getAssignmentPage(params)
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (e) { /* silent */ } finally { loading.value = false }
}

function handleSearch() { pagination.current = 1; loadData() }

function handleSort({ prop, order }) { pagination.sortField = prop || 'createTime'; pagination.sortOrder = order === 'ascending' ? 'asc' : 'desc'; handleSearch() }

function onSizeChange(size) {
  pagination.size = size
  pagination.current = 1
  loadData()
}

function onPageChange(val) {
  pagination.current = val
  loadData()
}

async function handlePublicize() {
  await ElMessageBox.confirm('确定公示所有已分配记录？', '提示', { type: 'warning' })
  try {
    await publicize()
    ElMessage.success('公示成功')
    loadData()
  } catch (e) {
    const msg = e?.response?.data?.msg || e?.message || '公示失败'
    ElMessage.error(msg)
  }
}

onMounted(() => { loadData(); loadGradeOptions() })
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
