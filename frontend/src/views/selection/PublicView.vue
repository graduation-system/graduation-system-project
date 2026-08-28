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

    <!-- 搜索表单 -->
    <div class="search-wrapper">
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="学号">
              <el-input v-model="searchForm.studentNo" placeholder="请输入学号" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="学生">
              <el-input v-model="searchForm.studentName" placeholder="请输入学生姓名" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="年级">
              <el-input v-model="searchForm.grade" placeholder="请输入年级" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="班级">
              <el-input v-model="searchForm.className" placeholder="请输入班级" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="课题名称">
              <el-input v-model="searchForm.topicName" placeholder="请输入课题名称" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="面向专业">
              <el-input v-model="searchForm.targetMajorName" placeholder="请输入专业" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="导师">
              <el-input v-model="searchForm.teacherName" placeholder="请输入导师姓名" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="阶段">
              <el-select v-model="searchForm.assignmentPhase" placeholder="请选择阶段" clearable>
                <el-option label="第一阶段" value="PHASE1" />
                <el-option label="第二阶段" value="PHASE2" />
                <el-option label="第三阶段" value="PHASE3" />
                <el-option label="第四阶段" value="PHASE4" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="状态">
              <el-select v-model="searchForm.status" placeholder="请选择状态" clearable>
                <el-option label="待确认" :value="0" />
                <el-option label="已录取" :value="1" />
                <el-option label="已拒绝" :value="2" />
                <el-option label="已调整" :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="排序">
              <el-select v-model="searchForm.sortOrder" placeholder="请选择排序方式" clearable>
                <el-option label="分配时间升序" value="asc" />
                <el-option label="分配时间降序" value="desc" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6" class="search-buttons-col">
            <el-form-item>
              <el-button type="primary" @click="handleSearch">查看</el-button>
              <el-button @click="handleReset">重置</el-button>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </div>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="grade" label="年级" width="80" />
      <el-table-column prop="className" label="班级" width="90" />
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column label="面向专业" width="220">
        <template #default="{ row }">
          <div class="major-tags">
            <el-tag v-for="major in String(row.targetMajorNames || '').split(',').filter(Boolean)" :key="major" size="small" type="info">{{ major }}</el-tag>
            <span v-if="!row.targetMajorNames" class="empty-text">未设置</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="targetGrade" label="面向年级" width="100" />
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
        layout="total, sizes, prev, pager, next"
        @size-change="onSizeChange"
        @current-change="onPageChange"
      />
    </div>

    <el-empty v-if="!loading && tableData.length === 0" description="暂无公示数据" />
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getStudentAssignmentPage } from '@/api/assignment'

const loading = ref(false)
const tableData = ref([])

const pagination = reactive({ current: 1, size: 10, total: 0 })

const searchForm = ref({
  studentNo: '',
  studentName: '',
  grade: '',
  className: '',
  topicName: '',
  targetMajorName: '',
  teacherName: '',
  assignmentPhase: '',
  status: null,
  sortOrder: 'desc'
})

async function loadData() {
  loading.value = true
  try {
    const params = {
      current: pagination.current,
      size: pagination.size,
      studentNo: searchForm.value.studentNo || undefined,
      studentName: searchForm.value.studentName || undefined,
      grade: searchForm.value.grade || undefined,
      className: searchForm.value.className || undefined,
      topicName: searchForm.value.topicName || undefined,
      targetMajorName: searchForm.value.targetMajorName || undefined,
      teacherName: searchForm.value.teacherName || undefined,
      assignmentPhase: searchForm.value.assignmentPhase || undefined,
      status: searchForm.value.status,
      sortField: 'createTime',
      sortOrder: searchForm.value.sortOrder || 'desc'
    }
    const res = await getStudentAssignmentPage(params)
    tableData.value = (res.records || []).filter(r => r.status === 2)
    pagination.total = res.total || 0
  } catch (e) {
    console.error('[PublicView] loadData error:', e)
  } finally { loading.value = false }
}

function handleSearch() {
  pagination.current = 1
  loadData()
}

function handleReset() {
  searchForm.value = {
    studentNo: '',
    studentName: '',
    grade: '',
    className: '',
    topicName: '',
    targetMajorName: '',
    teacherName: '',
    assignmentPhase: '',
    status: null,
    sortOrder: 'desc'
  }
  pagination.current = 1
  loadData()
}

function onSizeChange(size) {
  pagination.size = size
  pagination.current = 1
  loadData()
}

function onPageChange(newPage) {
  pagination.current = newPage
  loadData()
}

function methodText(m) { return { AUTO: '自动', CONFIRM: '确认', MANUAL: '手动' }[m] || m }

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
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

.search-wrapper {
  background: #f5f7fa;
  padding: 16px;
  border-radius: 4px;
  margin-bottom: 16px;
}

.search-form {
  margin-bottom: 0;
}

.search-form .el-form-item {
  margin-bottom: 12px;
  width: 100%;
}

.search-form .el-form-item :deep(.el-form-item__label) {
  width: auto;
  min-width: 90px;
}

.search-form .el-form-item :deep(.el-input),
.search-form .el-form-item :deep(.el-select) {
  width: 100%;
}

.search-buttons {
  display: flex;
  justify-content: flex-end;
  align-items: center;
}

.search-buttons .el-form-item {
  margin-bottom: 12px;
}

.search-buttons-col {
  padding-right: 20px;
}

.search-buttons-col .el-form-item {
  margin-bottom: 12px;
  display: flex;
  margin-left: 50px;
  width: calc(100% - 50px);
  justify-content: flex-start;
}
</style>
