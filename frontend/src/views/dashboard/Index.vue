<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20">
      <el-col :span="6" v-for="item in statsCards" :key="item.label">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div>
              <div class="stat-value">{{ stats[item.key] || 0 }}</div>
              <div class="stat-label">{{ item.label }}</div>
            </div>
            <el-icon :size="48" :color="item.color">
              <component :is="item.icon" />
            </el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>各课题选题人数</span></template>
          <v-chart :option="barChartOption" autoresize style="height: 360px;" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>选题状态分布</span></template>
          <v-chart :option="pieChartOption" autoresize style="height: 320px;" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>课题类型分布</span></template>
          <v-chart :option="typePieChartOption" autoresize style="height: 320px;" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>各系选题进度</span></template>
          <v-chart :option="deptBarChartOption" autoresize style="height: 320px;" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 最近选题动态 -->
    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>最近选题动态</span>
            </div>
          </template>
          <el-table :data="recentData" stripe style="width: 100%">
            <el-table-column prop="studentName" label="学生姓名" width="120" />
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
            <el-table-column prop="teacherName" label="指导教师" width="100" />
            <el-table-column prop="selectionPhase" label="阶段" width="100" />
            <el-table-column prop="volunteerOrder" label="志愿" width="80" />
            <el-table-column prop="createTime" label="提交时间" width="170">
              <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
          </el-table>
          <el-empty v-if="recentData.length === 0" description="暂无数据" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { formatTopicType } from '@/utils/topicType'
import { ref, computed, onMounted } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, PieChart } from 'echarts/charts'
import { TitleComponent, TooltipComponent, LegendComponent, GridComponent, ToolboxComponent, DataZoomComponent } from 'echarts/components'
import { getDashboardStats, getRecentSelections, getTopicSelection, getSelectionStatus, getTopicType, getDeptProgress } from '@/api/dashboard'

use([CanvasRenderer, BarChart, PieChart, TitleComponent, TooltipComponent, LegendComponent, GridComponent, ToolboxComponent, DataZoomComponent])

const stats = ref({})
const recentData = ref([])
const topicSelectionData = ref([])
const selectionStatusData = ref([])
const topicTypeData = ref([])
const deptProgressData = ref([])

const statsCards = [
  { key: 'totalStudents', label: '学生总数', icon: 'User', color: '#409eff' },
  { key: 'totalTeachers', label: '教师总数', icon: 'UserFilled', color: '#67c23a' },
  { key: 'totalTopics', label: '课题总数', icon: 'DocumentChecked', color: '#e6a23c' },
  { key: 'totalSelected', label: '已选题数', icon: 'Select', color: '#f56c6c' },
  { key: 'totalAssigned', label: '已分配数', icon: 'Document', color: '#909399' }
]

const barChartOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: {
    type: 'category',
    data: topicSelectionData.value.map(i => i.name),
    axisLabel: {
      interval: 0,
      fontSize: 11,
      width: 70,
      overflow: 'breakAll',
      lineHeight: 16,
      margin: 12,
      align: 'center'
    }
  },
  yAxis: { type: 'value' },
  series: [{ type: 'bar', data: topicSelectionData.value.map(i => i.value), itemStyle: { color: '#409eff' } }],
  dataZoom: topicSelectionData.value.length > 7 ? [{ type: 'slider', xAxisIndex: 0, startValue: 0, endValue: 6, bottom: 5 }] : [],
  grid: { left: 45, right: 25, bottom: topicSelectionData.value.length > 7 ? 45 : 20, containLabel: true }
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

const deptBarChartOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { bottom: 0 },
  xAxis: { type: 'category', data: deptProgressData.value.map(i => i.name), axisLabel: { interval: 0, fontSize: 11 } },
  yAxis: { type: 'value' },
  series: [
    { name: '已选题', type: 'bar', data: deptProgressData.value.map(i => i.selected), itemStyle: { color: '#409eff' } },
    { name: '未选题', type: 'bar', data: deptProgressData.value.map(i => i.unselected), itemStyle: { color: '#dcdfe6' } }
  ],
  grid: { bottom: 80 }
}))

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

onMounted(async () => {
  try { stats.value = await getDashboardStats() } catch (e) { /* silent */ }
  try { recentData.value = await getRecentSelections() } catch (e) { /* silent */ }
  try { topicSelectionData.value = await getTopicSelection() } catch (e) { /* silent */ }
  try { selectionStatusData.value = await getSelectionStatus() } catch (e) { /* silent */ }
  try { topicTypeData.value = await getTopicType() } catch (e) { /* silent */ }
  try { deptProgressData.value = await getDeptProgress() } catch (e) { /* silent */ }
})
</script>

<style scoped lang="scss">
.dashboard {
  .stat-card {
    margin-bottom: 4px;

    :deep(.el-card__body) {
      padding: 16px;
    }
  }

  .stat-content {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .stat-value {
    font-size: 28px;
    font-weight: 700;
    color: #303133;
  }

  .stat-label {
    font-size: 13px;
    color: #909399;
    margin-top: 4px;
  }

  .card-header {
    font-weight: 600;
    font-size: 16px;
  }
}
</style>
