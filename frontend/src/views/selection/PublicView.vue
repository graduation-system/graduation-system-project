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
      <el-table-column prop="className" label="班级" width="90" />
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="primaryTargetMajorName" label="主要面向专业" width="150" />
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

    <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
      <el-pagination
        :current-page="pagination.current"
        :page-size="pagination.size"
        :total="allPublicized.length"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="onSizeChange"
        @current-change="onPageChange"
      />
    </div>

    <el-empty v-if="!loading && allPublicized.length === 0" description="暂无公示数据" />
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getStudentAssignmentPage } from '@/api/assignment'

const loading = ref(false)
const allPublicized = ref([])
const tableData = ref([])

const pagination = reactive({ current: 1, size: 10 })

let _currentPage = 1

async function loadData() {
  loading.value = true
  try {
    const res = await getStudentAssignmentPage({ current: 1, size: 1000 })
    console.log('[PublicView] raw response:', res)
    console.log('[PublicView] res.records:', res?.records)
    console.log('[PublicView] filtered count:', (res?.records || []).filter(r => r.status === 2).length)
    allPublicized.value = (res.records || []).filter(r => r.status === 2)
    _currentPage = 1
    pagination.current = 1
    applyPagination()
    console.log('[PublicView] after loadData - allPublicized.length:', allPublicized.value.length, 'tableData.length:', tableData.value.length)
  } catch (e) {
    console.error('[PublicView] loadData error:', e)
  } finally { loading.value = false }
}

function applyPagination() {
  const start = (_currentPage - 1) * pagination.size
  const end = start + pagination.size
  console.log('[PublicView] applyPagination: currentPage=', _currentPage, 'current-page prop=', pagination.current, 'size=', pagination.size, 'slice', start, '-', end, 'from total:', allPublicized.value.length)
  tableData.value = allPublicized.value.slice(start, end)
  console.log('[PublicView] tableData now has', tableData.value.length, 'rows')
}

function onSizeChange() {
  console.log('[PublicView] onSizeChange')
  _currentPage = 1
  pagination.current = 1
  applyPagination()
}

function onPageChange(newPage) {
  console.log('[PublicView] onPageChange called with newPage=', newPage, 'old current=', pagination.current)
  _currentPage = newPage
  pagination.current = newPage
  applyPagination()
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
</style>
