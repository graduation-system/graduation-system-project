<template>
  <div class="student-dashboard" v-loading="loading">
    <section class="welcome-panel">
      <div>
        <p class="welcome-tip">毕业设计个人工作台</p>
        <h2>{{ userStore.realName || '同学' }}，你好</h2>
        <p>当前阶段：{{ phaseLabel(overview.phase) }}</p>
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
          <template #header>
            <div class="card-header-with-search">
              <span>我的毕业设计进度</span>
              <el-tag :type="progressSummaryType" effect="plain">{{ progressSummary }}</el-tag>
            </div>
          </template>
          <v-chart :option="progressOption" autoresize class="chart" />
          <div class="progress-checklist">
            <div v-for="item in progressItems" :key="item.code" class="progress-checklist-item" :class="{ completed: item.completed }">
              <el-icon :class="item.completed ? 'progress-icon-done' : 'progress-icon-pending'">
                <CircleCheckFilled v-if="item.completed" />
                <Clock v-else />
              </el-icon>
              <span class="progress-item-name">{{ item.name }}</span>
              <el-tag :type="item.completed ? 'success' : 'warning'" size="small" effect="light">{{ item.status }}</el-tag>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="15">
        <el-card shadow="never" class="timeline-card">
          <template #header>
            <div class="card-header-with-search">
              <span>时间安排</span>
              <el-input v-model="timelineSearch" placeholder="搜索事件名称" clearable :prefix-icon="Search" 
                style="width: 200px" @input="searchTimeline" />
            </div>
          </template>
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
          <template #header>
            <div class="card-header-with-search">
              <span>待办与提醒</span>
              <el-input v-model="reminderSearch" placeholder="搜索事件名称" clearable :prefix-icon="Search" 
                style="width: 200px" @input="searchReminders" />
            </div>
          </template>
          <el-empty v-if="reminderList.length === 0" description="暂无待办" :image-size="70" />
          <div v-else>
            <el-alert v-for="(item, index) in reminderList" :key="index" :title="item.content" :type="item.type" :closable="false" show-icon class="reminder">
              <template #default><el-button link :type="item.type === 'error' ? 'danger' : 'primary'" @click="router.push(item.path)">{{ item.actionText }}</el-button></template>
            </el-alert>
            <el-pagination v-if="reminderTotal > 5" v-model:current-page="reminderPage" :page-size="5" :total="reminderTotal"
              layout="prev, pager, next" small background class="pagination" @current-change="loadReminders" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="activity-card">
      <template #header>
        <div class="card-header-with-search">
          <span>我的最新动态</span>
          <el-input v-model="activitySearch" placeholder="搜索关键词" clearable :prefix-icon="Search" 
            style="width: 200px" @input="searchActivities" />
        </div>
      </template>
      <el-empty v-if="activityList.length === 0" description="暂无动态" :image-size="70" />
      <div v-else>
        <el-timeline>
          <el-timeline-item v-for="(item, index) in activityList" :key="index" :timestamp="formatDate(item.time)" placement="top">{{ item.content }}</el-timeline-item>
        </el-timeline>
        <el-pagination v-if="activityTotal > 5" v-model:current-page="activityPage" :page-size="5" :total="activityTotal"
          layout="prev, pager, next" small background class="pagination" @current-change="loadActivities" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getStudentDashboard, getStudentTimeline, getStudentReminders, getStudentActivities } from '@/api/dashboard'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart } from 'echarts/charts'
import { TooltipComponent, LegendComponent, TitleComponent } from 'echarts/components'
import { Avatar, Calendar, CircleCheckFilled, Clock, DocumentChecked, Promotion, UserFilled, Refresh, Search } from '@element-plus/icons-vue'

use([CanvasRenderer, PieChart, TooltipComponent, LegendComponent, TitleComponent])

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const overview = ref({})
const timeline = ref([])
const selectionStatus = ref([])
const reminders = ref([])
const activities = ref([])

// 时间安排搜索
const timelineSearch = ref('')

// 待办与提醒分页
const reminderSearch = ref('')
const reminderPage = ref(1)
const reminderTotal = ref(0)
const reminderList = ref([])

// 我的最新动态分页
const activitySearch = ref('')
const activityPage = ref(1)
const activityTotal = ref(0)
const activityList = ref([])

const summaryCards = computed(() => [
  { label: '选题状态', value: overview.value.selectionStatus || '未提交', icon: DocumentChecked, color: '#409eff' },
  { label: '本科导师', value: overview.value.undergraduateAdvisorName || '暂未确定', icon: Avatar, color: '#67c23a' },
  { label: '选题指导教师', value: overview.value.topicTeacherName || '暂未确定', icon: UserFilled, color: '#36a3a5' },
  { label: '课题名称', value: overview.value.topicName || '暂未确定', icon: Promotion, color: '#e6a23c' },
  { label: '双创申请', value: overview.value.doubleStatus || '未申请', icon: Calendar, color: '#9b6bdf' }
])

const progressItems = computed(() => {
  const items = overview.value.progressItems
  if (Array.isArray(items) && items.length > 0) return items

  // 兼容旧接口数据：后端未返回明细时，按当前进度百分比保留4项提示。
  const completedCount = Math.round(Number(overview.value.progress || 0) / 25)
  return [
    { code: 'doubleApplication', name: '提交双创立项申请', completed: completedCount >= 1, status: completedCount >= 1 ? '已完成' : '待完成' },
    { code: 'submitSelection', name: '提交毕业设计志愿', completed: completedCount >= 2, status: completedCount >= 2 ? '已完成' : '待完成' },
    { code: 'confirmSelection', name: '志愿录取确认', completed: completedCount >= 3, status: completedCount >= 3 ? '已完成' : '待完成' },
    { code: 'mentorAssignment', name: '完成导师分配', completed: completedCount >= 4, status: completedCount >= 4 ? '已完成' : '待完成' }
  ]
})
const completedProgressCount = computed(() => progressItems.value.filter(item => item.completed).length)
const progressSummary = computed(() => `${completedProgressCount.value}/4 项已完成`)
const progressSummaryType = computed(() => completedProgressCount.value === 4 ? 'success' : 'primary')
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

function phaseLabel(phase) {
  return {
    PHASE1: '第一阶段优先选题',
    PHASE2: '第二阶段自主选题',
    PHASE3: '第三阶段补选',
    PHASE4: '第四阶段手动分配',
    NO_PHASE: '当前不在选题阶段'
  }[phase] || '当前阶段未知'
}
function timelineType(status) { return { finished: 'success', current: 'primary', upcoming: 'info' }[status] || 'info' }
function formatDate(value) { return value ? String(value).replace('T', ' ').slice(0, 16) : '未设置' }

// 搜索时间安排
async function searchTimeline() {
  const data = await getStudentTimeline({ eventName: timelineSearch.value })
  timeline.value = data || []
}

// 加载待办与提醒
async function loadReminders() {
  const data = await getStudentReminders({ eventName: reminderSearch.value, current: reminderPage.value, size: 5 })
  reminderList.value = data.records || []
  reminderTotal.value = data.total || 0
}

// 搜索待办与提醒
function searchReminders() {
  reminderPage.value = 1
  loadReminders()
}

// 加载我的最新动态
async function loadActivities() {
  const data = await getStudentActivities({ keyword: activitySearch.value, current: activityPage.value, size: 5 })
  activityList.value = data.records || []
  activityTotal.value = data.total || 0
}

// 搜索我的最新动态
function searchActivities() {
  activityPage.value = 1
  loadActivities()
}

async function loadData() {
  loading.value = true
  try {
    const data = await getStudentDashboard()
    overview.value = data.overview || {}
    timeline.value = data.timeline || []
    selectionStatus.value = data.selectionStatus || []
    reminders.value = data.reminders || []
    activities.value = data.activities || []
    
    // 初始化分页数据
    reminderList.value = reminders.value.slice(0, 5)
    reminderTotal.value = reminders.value.length
    activityList.value = activities.value.slice(0, 5)
    activityTotal.value = activities.value.length
  } finally { loading.value = false }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.student-dashboard { padding-bottom: 20px; }
.welcome-panel { display:flex; justify-content:space-between; align-items:center; padding:22px 26px; margin-bottom:16px; color:#fff; border-radius:8px; background:linear-gradient(120deg,#3d8bfd,#6a5cf6); }
.welcome-panel h2 { margin:4px 0; font-size:24px; }.welcome-panel p { margin:0; opacity:.9; }.welcome-tip { font-size:13px; }.summary-row,.content-row { margin-bottom:16px; }
.summary-card :deep(.el-card__body) { display:flex; align-items:center; gap:14px; min-height:70px; }.summary-card p { margin:0 0 6px; color:#909399; font-size:13px; }.summary-card strong { display:block; max-width:165px; overflow:hidden; color:#303133; font-size:16px; white-space:nowrap; text-overflow:ellipsis; }
.chart-card,.timeline-card,.reminder-card { height:100%; }.chart { height:250px; }
.progress-checklist { margin:0 4px 4px; padding-top:4px; border-top:1px solid #f0f2f5; }
.progress-checklist-item { display:flex; align-items:center; gap:8px; min-height:35px; color:#606266; font-size:13px; }
.progress-checklist-item.completed { color:#303133; }
.progress-checklist-item .el-icon { flex:none; font-size:17px; }
.progress-icon-done { color:#67c23a; }.progress-icon-pending { color:#e6a23c; }
.progress-item-name { flex:1; }
.timeline-card :deep(.el-card__body) { height:290px; overflow:auto; }
.timeline-title { color:#303133; font-weight:600; }.timeline-card p { margin:5px 0; color:#909399; font-size:13px; }.deadline { color:#f56c6c !important; }.node-description { color:#606266 !important; }
.reminder { margin-bottom:12px; }.reminder:last-child { margin-bottom:0; }
.activity-card :deep(.el-card__body) { padding-bottom:6px; }
.card-header-with-search { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.pagination { margin-top: 12px; text-align: center; }
@media (max-width: 768px) { .welcome-panel { align-items:flex-start; gap:15px; flex-direction:column; }.summary-card { margin-bottom:12px; } }
</style>
