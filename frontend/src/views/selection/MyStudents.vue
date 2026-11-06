<template>
  <div class="my-students-container">
    <!-- 搜索栏 -->
    <el-card class="search-card">
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="学生姓名">
          <el-input v-model="searchForm.studentName" placeholder="请输入学生姓名" clearable />
        </el-form-item>
        <el-form-item label="学号">
          <el-input v-model="searchForm.studentNo" placeholder="请输入学号" clearable />
        </el-form-item>
        <el-form-item label="课题名称">
          <el-input v-model="searchForm.topicName" placeholder="请输入课题名称" clearable />
        </el-form-item>
        <el-form-item label="双创">
          <el-select v-model="searchForm.isDoubleInnovation" placeholder="请选择" clearable>
            <el-option label="是" :value="1" />
            <el-option label="否" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="提交阶段">
          <el-select v-model="searchForm.selectionPhase" placeholder="请选择" clearable>
            <el-option label="第一阶段" value="PHASE1" />
            <el-option label="第二阶段" value="PHASE2" />
            <el-option label="第三阶段" value="PHASE3" />
            <el-option label="第四阶段" value="PHASE4" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 学生列表 -->
    <el-card class="table-card">
      <el-table
        v-loading="loading"
        :data="students"
        border
        stripe
        @sort-change="handleSortChange"
      >
        <el-table-column prop="studentName" label="学生姓名" width="120" />
        <el-table-column prop="studentNo" label="学号" width="150" />
        <el-table-column prop="grade" label="年级" width="100" sortable="custom" />
        <el-table-column prop="className" label="班级" width="120" sortable="custom" />
        <el-table-column prop="topicName" label="课题名称" min-width="200" show-overflow-tooltip />
        <el-table-column prop="volunteerOrder" label="志愿" width="80" sortable="custom">
          <template #default="{ row }">
            第{{ row.volunteerOrder }}志愿
          </template>
        </el-table-column>
        <el-table-column prop="selectionPhase" label="提交阶段" width="120" sortable="custom">
          <template #default="{ row }">
            <el-tag>{{ formatPhase(row.selectionPhase) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" width="170" sortable="custom">
          <template #default="{ row }">{{ row.createTime || '-' }}</template>
        </el-table-column>
        <el-table-column prop="isDoubleInnovation" label="双创" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.isDoubleInnovation === 1" type="success">是</el-tag>
            <el-tag v-else type="info">否</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status === 0" type="warning">待确认</el-tag>
            <el-tag v-else-if="row.status === 1" type="success">已确认</el-tag>
            <el-tag v-else type="info">已拒绝</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 0"
              type="success"
              size="small"
              @click="handleConfirm(row)"
            >确认</el-button>
            <el-button
              v-if="row.status === 0"
              type="danger"
              size="small"
              @click="handleReject(row)"
            >拒绝</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCandidates, confirmStudent, rejectStudent } from '@/api/selection'

const loading = ref(false)
const students = ref([])

const searchForm = reactive({
  studentName: '',
  studentNo: '',
  topicName: '',
  isDoubleInnovation: null,
  selectionPhase: ''
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const sortParams = reactive({
  sortBy: 'createTime',
  sortOrder: 'asc'
})

// 加载学生列表
const loadStudents = async () => {
  loading.value = true
  try {
    const params = {
      ...searchForm,
      page: pagination.page,
      size: pagination.size,
      ...sortParams
    }
    const res = await getCandidates(params)
    students.value = res?.records || res || []
    pagination.total = res?.total ?? students.value.length
  } catch (error) {
    ElMessage.error(error.message || '加载学生列表失败')
  } finally {
    loading.value = false
  }
}

// 查询
const handleSearch = () => {
  pagination.page = 1
  loadStudents()
}

// 重置
const handleReset = () => {
  searchForm.studentName = ''
  searchForm.studentNo = ''
  searchForm.topicName = ''
  searchForm.isDoubleInnovation = null
  searchForm.selectionPhase = ''
  pagination.page = 1
  loadStudents()
}

// 排序
const handleSortChange = ({ prop, order }) => {
  if (order) {
    sortParams.sortBy = prop
    sortParams.sortOrder = order === 'ascending' ? 'asc' : 'desc'
  } else {
    sortParams.sortBy = 'createTime'
    sortParams.sortOrder = 'asc'
  }
  loadStudents()
}

// 分页
const handleSizeChange = () => {
  pagination.page = 1
  loadStudents()
}

const handlePageChange = () => {
  loadStudents()
}

// 确认学生
const handleConfirm = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认录取学生 ${row.studentName} 吗？`,
      '确认录取',
      { type: 'warning' }
    )
    await confirmStudent(row.id)
    ElMessage.success('已确认录取')
    loadStudents()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '操作失败')
    }
  }
}

// 拒绝学生
const handleReject = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定拒绝学生 ${row.studentName} 吗？`,
      '拒绝学生',
      { type: 'warning' }
    )
    await rejectStudent(row.id)
    ElMessage.success('已拒绝')
    loadStudents()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '操作失败')
    }
  }
}

// 格式化阶段
const formatPhase = (phase) => {
  const map = {
    PHASE1: '第一阶段',
    PHASE2: '第二阶段',
    PHASE3: '第三阶段',
    PHASE4: '第四阶段'
  }
  return map[phase] || phase
}

onMounted(() => {
  loadStudents()
})
</script>

<style scoped>
.my-students-container {
  padding: 20px;
}

.search-card {
  margin-bottom: 20px;
}

.search-form {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.table-card {
  margin-bottom: 20px;
}

.el-pagination {
  margin-top: 20px;
  justify-content: flex-end;
}
</style>
