<template>
  <el-card shadow="never">
    <template #header><span>我的结果</span></template>

    <el-alert v-if="!canSelect" :title="selectionTip" type="warning" :closable="false" style="margin-bottom:16px;" />

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="teacherName" label="指导教师" width="100" />
      <el-table-column prop="majorName" label="主要面向专业" width="140" />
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
      <el-table-column prop="createTime" label="提交时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && tableData.length === 0" description="暂无选题记录" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getMySelections, getMyPhase } from '@/api/selection'

const loading = ref(false)
const tableData = ref([])
const canSelect = ref(true)
const selectionTip = ref('')
const currentPhaseLabel = ref('')

function statusText(s) { return { 0: '待确认', 1: '已录取', 2: '已拒绝', 3: '已调整' }[s] || '未知' }
function phaseText(p) { return { PHASE1: '第一阶段', PHASE2: '第二阶段', PHASE3: '第三阶段', PHASE4: '第四阶段' }[p] || p }

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function loadPhase() {
  try {
    const res = await getMyPhase()
    canSelect.value = res.canSelect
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
  } catch (e) { /* silent */ }
}

onMounted(async () => {
  loading.value = true
  try { tableData.value = await getMySelections() } catch (e) { /* silent */ }
  finally { loading.value = false }
  await loadPhase()
})
</script>
