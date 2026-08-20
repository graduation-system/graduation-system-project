<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20">
      <el-col :xs="24" :sm="12" :lg="6" v-for="item in statsCards" :key="item.label">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div>
              <div class="stat-value">{{ stats[item.key] || 0 }}</div>
              <div class="stat-label">{{ item.label }}</div>
            </div>
            <el-icon :size="48" :color="item.color"><component :is="item.icon" /></el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :xs="24" :lg="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header"><span>各课题选题人数（前 10）</span><el-button link type="primary" @click="openTopicDetail">查看详情</el-button></div>
          </template>
          <v-chart :option="barChartOption" autoresize style="height: 360px;" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card shadow="hover">
          <template #header><span>选题状态分布</span></template>
          <v-chart :option="pieChartOption" autoresize style="height: 320px;" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :xs="24" :lg="12">
        <el-card shadow="hover">
          <template #header><span>课题类型分布</span></template>
          <v-chart :option="typePieChartOption" autoresize style="height: 320px;" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card shadow="hover">
          <template #header><span>各系选题进度</span></template>
          <v-chart :option="deptBarChartOption" autoresize style="height: 360px;" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 最近选题动态 -->
    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header><div class="card-header"><span>最近选题动态</span></div></template>
          <el-table v-if="recentData.length" :data="recentData" stripe style="width: 100%" v-loading="recentLoading">
            <el-table-column prop="studentName" label="学生姓名" width="120" />
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
            <el-table-column prop="teacherName" label="指导教师" width="100" />
            <el-table-column prop="selectionPhase" label="阶段" width="120" />
            <el-table-column prop="volunteerOrder" label="志愿" width="80" />
            <el-table-column prop="createTime" label="提交时间" width="170">
              <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
          </el-table>
          <el-empty v-else v-loading="recentLoading" description="暂无数据" />
          <div v-if="recentPagination.total" class="pagination-wrap">
            <el-pagination
              v-model:current-page="recentPagination.current"
              v-model:page-size="recentPagination.size"
              :total="recentPagination.total"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next, jumper"
              @size-change="handleRecentSizeChange"
              @current-change="loadRecentSelections"
            />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="topicDetailVisible" title="各课题选题人数详情" width="min(900px, 92vw)" destroy-on-close>
      <div class="topic-toolbar">
        <el-input v-model="topicKeyword" clearable placeholder="搜索课题名称" style="max-width: 280px" />
        <span class="topic-total">共 {{ filteredTopicSelectionData.length }} 个课题</span>
      </div>
      <el-table :data="filteredTopicSelectionData" stripe max-height="460" @sort-change="handleTopicSortChange">
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="name" label="课题名称" min-width="360" show-overflow-tooltip sortable="custom" />
        <el-table-column prop="value" label="已选人数" width="140" align="right" sortable="custom" />
      </el-table>
      <el-empty v-if="!topicDetailLoading && filteredTopicSelectionData.length === 0" description="未找到匹配课题" />
      <div v-if="topicDetailLoading" class="dialog-loading"><el-icon class="is-loading"><Loading /></el-icon>正在加载...</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { formatTopicType } from '@/utils/topicType'
import { ref, computed, onMounted } from 'vue'
import { Loading } from '@element-plus/icons-vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, PieChart } from 'echarts/charts'
import { TitleComponent, TooltipComponent, LegendComponent, GridComponent, DataZoomComponent } from 'echarts/components'
import { getDashboardStats, getRecentSelections, getTopicSelection, getTopicSelectionDetails, getSelectionStatus, getTopicType, getDeptProgress } from '@/api/dashboard'

use([CanvasRenderer, BarChart, PieChart, TitleComponent, TooltipComponent, LegendComponent, GridComponent, DataZoomComponent])

const stats = ref({})
const recentData = ref([])
const recentLoading = ref(false)
const recentPagination = ref({ current: 1, size: 10, total: 0 })
const topicSelectionData = ref([])
const selectionStatusData = ref([])
const topicTypeData = ref([])
const deptProgressData = ref([])
const topicDetailVisible = ref(false)
const topicDetailLoading = ref(false)
const topicDetailData = ref([])
const topicKeyword = ref('')
const topicSort = ref({ prop: 'value', order: 'descending' })

const statsCards = [
  { key: 'totalStudents', label: '学生总数', icon: 'User', color: '#409eff' },
  { key: 'totalTeachers', label: '教师总数', icon: 'UserFilled', color: '#67c23a' },
  { key: 'totalTopics', label: '课题总数', icon: 'DocumentChecked', color: '#e6a23c' },
  { key: 'totalSelected', label: '已选题数', icon: 'Select', color: '#f56c6c' },
  { key: 'totalAssigned', label: '已分配数', icon: 'Document', color: '#909399' }
]

const filteredTopicSelectionData = computed(() => {
  const keyword = topicKeyword.value.trim().toLowerCase()
  const rows = topicDetailData.value.filter(item => !keyword || String(item.name || '').toLowerCase().includes(keyword))
  const { prop, order } = topicSort.value
  if (!order) return rows
  return [...rows].sort((a, b) => {
    const result = prop === 'value'
      ? Number(a.value || 0) - Number(b.value || 0)
      : String(a.name || '').localeCompare(String(b.name || ''), 'zh-CN')
    return order === 'ascending' ? result : -result
  })
})

const barChartOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  xAxis: { type: 'value', minInterval: 1 },
  yAxis: {
    type: 'category',
    inverse: true,
    data: topicSelectionData.value.map(item => item.name),
    axisLabel: { width: 145, overflow: 'truncate', fontSize: 11 }
  },
  series: [{
    name: '已选人数', type: 'bar', barMaxWidth: 28,
    data: topicSelectionData.value.map(item => item.value),
    itemStyle: { color: '#409eff' },
    label: { show: true, position: 'right' }
  }],
  grid: { left: 165, right: 45, top: 18, bottom: 20, containLabel: false }
}))

const pieChartOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{ type: 'pie', radius: ['40%', '70%'], avoidLabelOverlap: false, data: selectionStatusData.value.map(i => ({ name: i.name, value: i.value })) }]
}))

const typePieChartOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{ type: 'pie', radius: '60%', data: topicTypeData.value.map(i => ({ name: formatTopicType(i.name), value: i.value })) }]
}))

const deptBarChartOption = computed(() => {
  const data = deptProgressData.value
  const hasManyDepts = data.length > 6
  return {
    tooltip: {
      trigger: 'axis', axisPointer: { type: 'shadow' },
      formatter: params => {
        const item = data[params[0]?.dataIndex] || {}
        const total = Number(item.selected || 0) + Number(item.unselected || 0)
        const rate = total ? ((Number(item.selected || 0) / total) * 100).toFixed(1) : '0.0'
        return `${item.name || ''}<br/>已选题：${item.selected || 0}<br/>未选题：${item.unselected || 0}<br/>选题进度：${rate}%`
      }
    },
    legend: { bottom: 0 },
    xAxis: { type: 'value', minInterval: 1 },
    yAxis: {
      type: 'category', inverse: true, data: data.map(item => item.name),
      axisLabel: { width: 135, overflow: 'truncate', fontSize: 11 }
    },
    series: [
      { name: '已选题', type: 'bar', stack: 'total', data: data.map(item => item.selected), itemStyle: { color: '#409eff' } },
      { name: '未选题', type: 'bar', stack: 'total', data: data.map(item => item.unselected), itemStyle: { color: '#dcdfe6' } }
    ],
    dataZoom: hasManyDepts ? [{ type: 'inside', yAxisIndex: 0 }, { type: 'slider', yAxisIndex: 0, orient: 'vertical', right: 5, startValue: 0, endValue: 5 }] : [],
    grid: { left: 155, right: hasManyDepts ? 45 : 25, top: 20, bottom: 45, containLabel: false }
  }
})

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function loadRecentSelections() {
  recentLoading.value = true
  try {
    const page = await getRecentSelections({ current: recentPagination.value.current, size: recentPagination.value.size })
    recentData.value = page.records || []
    recentPagination.value.total = page.total || 0
  } catch (e) { /* 请求错误已由拦截器提示 */ } finally { recentLoading.value = false }
}

function handleRecentSizeChange() {
  recentPagination.value.current = 1
  loadRecentSelections()
}

async function openTopicDetail() {
  topicDetailVisible.value = true
  topicKeyword.value = ''
  if (topicDetailData.value.length) return
  topicDetailLoading.value = true
  try { topicDetailData.value = await getTopicSelectionDetails() } catch (e) { /* 请求错误已由拦截器提示 */ } finally { topicDetailLoading.value = false }
}

function handleTopicSortChange({ prop, order }) {
  topicSort.value = { prop: prop || 'value', order }
}

onMounted(async () => {
  loadRecentSelections()
  try { stats.value = await getDashboardStats() } catch (e) { /* silent */ }
  try { topicSelectionData.value = await getTopicSelection() } catch (e) { /* silent */ }
  try { selectionStatusData.value = await getSelectionStatus() } catch (e) { /* silent */ }
  try { topicTypeData.value = await getTopicType() } catch (e) { /* silent */ }
  try { deptProgressData.value = await getDeptProgress() } catch (e) { /* silent */ }
})
</script>

<style scoped lang="scss">
.dashboard {
  .stat-card { margin-bottom: 4px; :deep(.el-card__body) { padding: 16px; } }
  .stat-content { display: flex; align-items: center; justify-content: space-between; }
  .stat-value { font-size: 28px; font-weight: 700; color: #303133; }
  .stat-label { font-size: 13px; color: #909399; margin-top: 4px; }
  .card-header { display: flex; align-items: center; justify-content: space-between; font-weight: 600; font-size: 16px; }
  .pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }
  .topic-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 16px; }
  .topic-total { color: #909399; font-size: 13px; white-space: nowrap; }
  .dialog-loading { display: flex; justify-content: center; align-items: center; gap: 8px; min-height: 100px; color: #909399; }
  @media (max-width: 768px) { .topic-toolbar { align-items: flex-start; flex-direction: column; } }
}
</style>
