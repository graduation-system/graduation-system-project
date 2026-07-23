<template>
  <el-card shadow="never">
    <template #header><span>我的结果</span></template>

    <el-alert v-if="!canSelect" :title="selectionTip" type="warning" :closable="false" style="margin-bottom:16px;" />

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="teacherName" label="指导教师" width="100" />
      <el-table-column prop="majorName" label="所属专业" width="140" />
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

function statusText(s) { return { 0: '待确认', 1: '已录取', 2: '已拒绝' }[s] || '未知' }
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
    canSelect.value = res.data.canSelect
    if (res.data.reason === 'submitted') {
      selectionTip.value = '您已完成志愿提交，当前不可再次选择'
    } else {
      selectionTip.value = res.data.tip || ''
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
