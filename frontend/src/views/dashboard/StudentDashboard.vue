<template>
  <div class="student-dashboard" v-loading="loading">
    <section class="welcome-panel">
      <div>
        <p class="welcome-tip">毕业设计个人工作台</p>
        <h2>{{ userStore.realName || '同学' }}，你好</h2>
        <p>当前阶段：{{ overview.phase || '暂未开启' }}</p>
      </div>
      <el-button type="primary" :icon="Refresh" plain @click="loadData">刷新数据</el-button>
    </section>

    <el-row :gutter="16" class="summary-row">
      <el-col v-for="item in summaryCards" :key="item.label" :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="summary-card">
          <el-icon :size="30" :color="item.color"><component :is="item.icon" /></el-icon>
          <div><p>{{ item.label }}</p><strong>{{ item.value }}</strong></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="9">
        <el-card shadow="never" class="chart-card">
          <template #header><span>我的毕业设计进度</span></template>
          <v-chart :option="progressOption" autoresize class="chart" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="15">
        <el-card shadow="never" class="timeline-card">
          <template #header><span>时间安排</span></template>
          <el-empty v-if="timeline.length === 0" description="暂未配置适用于本年级的时间节点" :image-size="80" />
          <el-timeline v-else>
            <el-timeline-item v-for="node in timeline" :key="node.code" :type="timelineType(node.status)" :hollow="node.status === 'upcoming'">
              <div class="timeline-title">{{ node.name }} <el-tag v-if="node.status === 'current'" type="primary" size="small">进行中</el-tag></div>
              <p>{{ formatDate(node.startTime) }} 至 {{ formatDate(node.endTime) }}</p>
              <p v-if="node.status === 'current' && node.daysRemaining !== null" class="deadline">距截止还有 {{ node.daysRemaining }} 天</p>
              <p v-if="node.description" class="node-description">{{ node.description }}</p>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="content-row">
      <el-col :xs="24" :lg="10">
        <el-card shadow="never" class="chart-card">
          <template #header><span>我的志愿处理情况</span></template>
          <v-chart v-if="hasSelectionData" :option="selectionOption" autoresize class="chart" />
          <el-empty v-else description="尚未提交志愿" :image-size="90">
            <el-button type="primary" @click="router.push('/selection/available')">去选择课题</el-button>
          </el-empty>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="14">
        <el-card shadow="never" class="reminder-card">
          <template #header><span>待办与提醒</span></template>
          <el-alert v-for="(item, index) in reminders" :key="index" :title="item.content" :type="item.type" :closable="false" show-icon class="reminder">
            <template #default><el-button link :type="item.type === 'error' ? 'danger' : 'primary'" @click="router.push(item.path)">{{ item.actionText }}</el-button></template>
          </el-alert>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="activity-card">
      <template #header><span>我的最新动态</span></template>
      <el-empty v-if="activities.length === 0" description="暂无动态" :image-size="70" />
      <el-timeline v-else>
        <el-timeline-item v-for="(item, index) in activities" :key="index" :timestamp="formatDate(item.time)" placement="top">{{ item.content }}</el-timeline-item>
      </el-timeline>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getStudentDashboard } from '@/api/dashboard'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart } from 'echarts/charts'
import { TooltipComponent, LegendComponent, TitleComponent } from 'echarts/components'
import { Calendar, DocumentChecked, Promotion, UserFilled, Refresh } from '@element-plus/icons-vue'

use([CanvasRenderer, PieChart, TooltipComponent, LegendComponent, TitleComponent])

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const overview = ref({})
const timeline = ref([])
const selectionStatus = ref([])
const reminders = ref([])
const activities = ref([])

const summaryCards = computed(() => [
  { label: '选题状态', value: overview.value.selectionStatus || '未提交', icon: DocumentChecked, color: '#409eff' },
  { label: '指导教师', value: overview.value.advisorName || '暂未确定', icon: UserFilled, color: '#67c23a' },
  { label: '课题名称', value: overview.value.topicName || '暂未确定', icon: Promotion, color: '#e6a23c' },
  { label: '双创申请', value: overview.value.doubleStatus || '未申请', icon: Calendar, color: '#9b6bdf' }
])

const hasSelectionData = computed(() => selectionStatus.value.some(item => Number(item.value) > 0))
const progressOption = computed(() => ({
  title: { text: `${overview.value.progress || 0}%`, subtext: '已完成进度', left: 'center', top: '40%', textStyle: { fontSize: 28, fontWeight: 'bold' } },
  tooltip: { trigger: 'item' },
  series: [{ type: 'pie', radius: ['64%', '82%'], label: { show: false }, data: [
    { value: overview.value.progress || 0, name: '已完成', itemStyle: { color: '#409eff' } },
    { value: 100 - (overview.value.progress || 0), name: '待完成', itemStyle: { color: '#edf2f7' } }
  ] }]
}))
const selectionOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 4 },
  series: [{ type: 'pie', radius: ['42%', '70%'], data: selectionStatus.value.map((item, index) => ({ ...item, itemStyle: { color: ['#e6a23c', '#67c23a', '#f56c6c', '#909399'][index] } })) }]
}))

function timelineType(status) { return { finished: 'success', current: 'primary', upcoming: 'info' }[status] || 'info' }
function formatDate(value) { return value ? String(value).replace('T', ' ').slice(0, 16) : '未设置' }
async function loadData() {
  loading.value = true
  try {
    const data = await getStudentDashboard()
    overview.value = data.overview || {}
    timeline.value = data.timeline || []
    selectionStatus.value = data.selectionStatus || []
    reminders.value = data.reminders || []
    activities.value = data.activities || []
  } finally { loading.value = false }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.student-dashboard { padding-bottom: 20px; }
.welcome-panel { display:flex; justify-content:space-between; align-items:center; padding:22px 26px; margin-bottom:16px; color:#fff; border-radius:8px; background:linear-gradient(120deg,#3d8bfd,#6a5cf6); }
.welcome-panel h2 { margin:4px 0; font-size:24px; }.welcome-panel p { margin:0; opacity:.9; }.welcome-tip { font-size:13px; }.summary-row,.content-row { margin-bottom:16px; }
.summary-card :deep(.el-card__body) { display:flex; align-items:center; gap:14px; min-height:70px; }.summary-card p { margin:0 0 6px; color:#909399; font-size:13px; }.summary-card strong { display:block; max-width:165px; overflow:hidden; color:#303133; font-size:16px; white-space:nowrap; text-overflow:ellipsis; }
.chart-card,.timeline-card,.reminder-card { height:100%; }.chart { height:290px; }.timeline-card :deep(.el-card__body) { height:290px; overflow:auto; }.timeline-title { color:#303133; font-weight:600; }.timeline-card p { margin:5px 0; color:#909399; font-size:13px; }.deadline { color:#f56c6c !important; }.node-description { color:#606266 !important; }.reminder { margin-bottom:12px; }.reminder:last-child { margin-bottom:0; }.activity-card :deep(.el-card__body) { padding-bottom:6px; }
@media (max-width: 768px) { .welcome-panel { align-items:flex-start; gap:15px; flex-direction:column; }.summary-card { margin-bottom:12px; } }
</style>
