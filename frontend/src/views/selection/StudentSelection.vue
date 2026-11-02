<template>
  <el-card shadow="never">
    <template #header><span>我的结果</span></template>

    <el-alert v-if="!canSelect" :title="selectionTip" type="warning" :closable="false" style="margin-bottom:16px;" />

    <!-- 搜索表单 -->
    <div class="search-wrapper">
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="课题名称">
              <el-input v-model="searchForm.topicName" placeholder="请输入课题名称" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="指导老师">
              <el-input v-model="searchForm.teacherName" placeholder="请输入指导老师" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="专业">
              <el-input v-model="searchForm.majorName" placeholder="请输入专业" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="阶段">
              <el-select v-model="searchForm.selectionPhase" placeholder="请选择阶段" clearable>
                <el-option label="第一阶段" value="PHASE1" />
                <el-option label="第二阶段" value="PHASE2" />
                <el-option label="第三阶段" value="PHASE3" />
                <el-option label="第四阶段" value="PHASE4" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8" :lg="6">
            <el-form-item label="志愿">
              <el-select v-model="searchForm.volunteerOrder" placeholder="请选择志愿" clearable>
                <el-option label="第一志愿" :value="1" />
                <el-option label="第二志愿" :value="2" />
                <el-option label="第三志愿" :value="3" />
                <el-option label="第四志愿" :value="4" />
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
          <el-col :xs="24" :sm="12" :md="8" :lg="6" class="search-buttons">
            <el-form-item>
              <el-button type="primary" @click="handleSearch">查询</el-button>
              <el-button @click="handleReset">重置</el-button>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </div>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="teacherName" label="指导教师" width="100" />
      <el-table-column prop="majorName" label="专业" width="140" />
      <el-table-column prop="selectionPhase" label="阶段" width="100">
        <template #default="{ row }">{{ phaseText(row.selectionPhase) }}</template>
      </el-table-column>
      <el-table-column prop="volunteerOrder" label="志愿" width="70" />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'danger' : row.status === 3 ? 'info' : 'warning'" size="small">
            {{ statusText(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="170" sortable>
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="80" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="handleDetail(row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && tableData.length === 0" description="暂无选题记录" />
    
    <!-- 分页 -->
    <div class="pagination-wrapper">
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
        style="float: right;"
      />
    </div>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="志愿详情" width="600px">
      <el-descriptions :column="2" border v-if="currentDetail">
        <el-descriptions-item label="课题名称" :span="2">{{ currentDetail.topicName }}</el-descriptions-item>
        <el-descriptions-item label="指导教师">{{ currentDetail.teacherName }}</el-descriptions-item>
        <el-descriptions-item label="专业">{{ currentDetail.majorName }}</el-descriptions-item>
        <el-descriptions-item label="阶段">{{ phaseText(currentDetail.selectionPhase) }}</el-descriptions-item>
        <el-descriptions-item label="志愿">{{ currentDetail.volunteerOrder }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="currentDetail.status === 1 ? 'success' : currentDetail.status === 2 ? 'danger' : currentDetail.status === 3 ? 'info' : 'warning'" size="small">
            {{ statusText(currentDetail.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ formatTime(currentDetail.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ formatTime(currentDetail.updateTime) }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ currentDetail.remark || '无' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </el-card>
</template>

<style scoped>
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
  text-align: right;
}

.search-buttons .el-form-item {
  margin-bottom: 12px;
}

.pagination-wrapper {
  margin-top: 16px;
  text-align: right;
  padding: 12px 0;
}
</style>

<script setup>
import { ref, onMounted } from 'vue'
import { getMySelectionsPage, getMyPhase } from '@/api/selection'

const loading = ref(false)
const tableData = ref([])
const canSelect = ref(false)
const selectionTip = ref('')
const currentPhaseLabel = ref('')

const searchForm = ref({
  topicName: '',
  teacherName: '',
  majorName: '',
  selectionPhase: '',
  volunteerOrder: null,
  status: null
})

const pagination = ref({
  page: 1,
  size: 10,
  total: 0
})

const detailVisible = ref(false)
const currentDetail = ref(null)

function statusText(s) { return { 0: '待确认', 1: '已录取', 2: '已拒绝', 3: '已调整', 4: '历史无效' }[s] || '未知' }
function phaseText(p) { return { PHASE1: '第一阶段', PHASE2: '第二阶段', PHASE3: '第三阶段', PHASE4: '第四阶段' }[p] || p }

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function loadData() {
  loading.value = true
  try {
    const params = {
      page: pagination.value.page,
      size: pagination.value.size,
      ...searchForm.value
    }
    const res = await getMySelectionsPage(params)
    tableData.value = res.records || []
    pagination.value.total = res.total || 0
  } catch (e) { /* silent */ }
  finally { loading.value = false }
}

function handleSearch() {
  pagination.value.page = 1
  loadData()
}

function handleReset() {
  searchForm.value = {
    topicName: '',
    teacherName: '',
    majorName: '',
    selectionPhase: '',
    volunteerOrder: null,
    status: null
  }
  pagination.value.page = 1
  loadData()
}

function handleSizeChange() {
  pagination.value.page = 1
  loadData()
}

function handlePageChange() {
  loadData()
}

function handleDetail(row) {
  currentDetail.value = row
  detailVisible.value = true
}

async function loadPhase() {
  try {
    const res = await getMyPhase()
    canSelect.value = res.canSelect === true
    currentPhaseLabel.value = '当前阶段：' + res.phase
    if (res.reason === 'submitted') {
      selectionTip.value = '您已完成志愿提交，当前不可再次选择'
    } else if (res.reason === 'access') {
      selectionTip.value = '您不符合该阶段的选题条件'
    } else if (res.reason === 'closed') {
      selectionTip.value = '当前阶段时间窗口已关闭，暂无法选题'
    } else {
      selectionTip.value = ''
    }
  } catch (e) {
    canSelect.value = false
    selectionTip.value = '状态加载异常，请刷新页面重试'
  }
}

onMounted(async () => {
  await loadData()
  await loadPhase()
})
</script>
