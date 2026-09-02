<template>
  <el-card shadow="never">
    <template #header><span>操作日志</span></template>

    <el-form :inline="true" :model="searchForm" class="search-form">
      <el-form-item label="操作人"><el-input v-model="searchForm.userName" placeholder="姓名" clearable /></el-form-item>
            <el-form-item label="操作类型">
        <el-select v-model="searchForm.operationType" placeholder="全部" clearable style="width: 160px">
          <el-option v-for="item in operationTypeOptions" :key="item" :label="item" :value="item" />
        </el-select>
      </el-form-item>
      <el-form-item label="目标类型">
        <el-select v-model="searchForm.targetType" placeholder="全部" clearable style="width: 160px">
          <el-option v-for="item in targetTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="目标 ID"><el-input v-model="searchForm.targetId" placeholder="目标编号" clearable /></el-form-item>
      <el-form-item label="关键字"><el-input v-model="searchForm.keyword" placeholder="描述、类型或目标类型" clearable /></el-form-item>
      <el-form-item label="操作时间">
        <el-date-picker v-model="searchForm.timeRange" type="datetimerange" range-separator="至"
          start-placeholder="开始时间" end-placeholder="结束时间" value-format="YYYY-MM-DD HH:mm:ss" style="width: 350px" />
      </el-form-item>
      <el-form-item label="排序">
        <el-select v-model="searchForm.sortBy" style="width: 130px">
          <el-option label="操作时间" value="createTime" /><el-option label="操作人" value="userName" />
          <el-option label="操作类型" value="operationType" /><el-option label="目标类型" value="targetType" />
          <el-option label="日志 ID" value="id" />
        </el-select>
        <el-select v-model="searchForm.sortOrder" style="width: 100px; margin-left: 8px">
          <el-option label="降序" value="desc" /><el-option label="升序" value="asc" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" @click="handleSearch">查询</el-button><el-button @click="resetSearch">重置</el-button></el-form-item>
    </el-form>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="userName" label="操作人" width="120" />
      <el-table-column prop="operationType" label="操作类型" width="140" />
      <el-table-column prop="operationDesc" label="操作描述" min-width="260" show-overflow-tooltip />
      <el-table-column prop="targetType" label="目标类型" width="170">
        <template #default="{ row }">{{ formatTargetType(row.targetType) }}</template>
      </el-table-column>
      <el-table-column prop="targetId" label="目标 ID" width="100" />
      <el-table-column prop="ipAddress" label="IP 地址" width="140" />
      <el-table-column prop="createTime" label="操作时间" width="180"><template #default="{ row }">{{ formatTime(row.createTime) }}</template></el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination v-model:current-page="pagination.current" v-model:page-size="pagination.size" :total="pagination.total"
        :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange" @current-change="loadData" />
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getOperationLogPage } from '@/api/operationLog'

const TARGET_TYPE_MAP = {
  STUDENT_SELECTION: '学生志愿',
  PROJECT_TOPIC: '毕业设计课题',
  TEACHER_QUALIFICATION: '教师资格申请',
  MENTOR_ASSIGNMENT: '导师分配',
  DOUBLE_INNOVATION: '双创立项申请',
  ORGANIZATION: '组织机构',
  TIME_NODE: '时间节点',
  USER: '用户',
  PROFILE: '个人资料',
  AUTHENTICATION: '身份认证',
  EXPORT: '数据导出',
}
const targetTypeOptions = Object.entries(TARGET_TYPE_MAP).map(([value, label]) => ({ value, label }))
const operationTypeOptions = [
  '志愿选择', '确认录取', '拒绝录取',
  '课题提交', '课题审核', '课题撤销',
  '教师资格提交', '教师资格审核', '教师资格撤销',
  '管理员调整分配', '数据导出',
  '新增/提交', '修改', '删除',
]

const loading = ref(false)
const tableData = ref([])
const defaultSearch = () => ({ userName: '', operationType: '', targetType: '', targetId: '', keyword: '', timeRange: [], sortBy: 'createTime', sortOrder: 'desc' })
const searchForm = reactive(defaultSearch())
const pagination = reactive({ current: 1, size: 10, total: 0 })

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function formatTargetType(targetType) {
  return TARGET_TYPE_MAP[targetType] || targetType || '-'
}

async function loadData() {
  loading.value = true
  try {
    const [startTime, endTime] = searchForm.timeRange || []
    const res = await getOperationLogPage({ ...searchForm, startTime, endTime, targetId: searchForm.targetId || undefined, timeRange: undefined, ...pagination })
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (e) { /* silent */ } finally { loading.value = false }
}
function handleSearch() { pagination.current = 1; loadData() }
function resetSearch() { Object.assign(searchForm, defaultSearch()); pagination.current = 1; loadData() }
function handleSizeChange() { pagination.current = 1; loadData() }
onMounted(loadData)
</script>

<style scoped lang="scss">
.search-form { margin-bottom: 16px; }
.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }
</style>


