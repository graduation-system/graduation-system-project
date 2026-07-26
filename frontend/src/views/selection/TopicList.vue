<template>
  <div>
  <el-card shadow="never">
    <template #header><span>可选课题</span></template>

    <el-alert v-if="!selectionAllowed" :title="selectionTip" type="warning" :closable="false" style="margin-bottom:16px;" />
    <el-alert :title="currentPhaseLabel" type="info" :closable="false" style="margin-bottom:16px;" />
    <el-alert v-if="advisorName" :title="'您的本科导师是 ' + advisorName + '，以下课题中标记 ⭐ 的是其出的题，供您优先参考'" type="success" :closable="false" style="margin-bottom:16px;" />

    <el-form :inline="true" :model="searchForm" class="search-form">
      <el-form-item label="专业">
        <el-select v-model="searchForm.majorId" placeholder="全部专业" clearable style="width: 150px;">
          <el-option v-for="item in majors" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="类型">
        <el-select v-model="searchForm.type" placeholder="全部类型" clearable style="width: 120px;">
          <el-option label="工程设计" value="DESIGN" />
          <el-option label="理论研究" value="THEORY" />
          <el-option label="应用开发" value="APPLICATION" />
          <el-option label="其他" value="OTHER" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键词">
        <el-input v-model="searchForm.keyword" placeholder="课题名称" clearable />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadData">查询</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="topicCode" label="编号" width="130" />
      <el-table-column prop="topicName" label="课题名称" show-overflow-tooltip />
      <el-table-column prop="majorName" label="所属专业" width="140" />
      <el-table-column prop="topicType" label="类型" width="100" />
      <el-table-column prop="difficultyLevel" label="难度" width="70">
        <template #default="{ row }">
          <el-tag :type="row.difficultyLevel === 'A' ? 'danger' : row.difficultyLevel === 'B' ? 'warning' : 'info'" size="small">
            {{ row.difficultyLevel }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="isEnterprise" label="校企" width="60">
        <template #default="{ row }">
          <el-tag v-if="row.isEnterprise === 1" type="success" size="small">是</el-tag>
          <el-tag v-else type="info" size="small">否</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="teacherName" label="教师" width="90">
        <template #default="{ row }">
          <span>{{ row.teacherName }}</span>
          <el-tag v-if="row.isAdvisorTopic" type="success" size="small" style="margin-left:4px;">本科导师</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleSelect(row)" :disabled="!selectionAllowed">选择</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <el-dialog v-model="selectVisible" title="选择课题" width="550px" destroy-on-close>
    <el-alert :title="selectedTopic?.topicName" type="info" :closable="false" style="margin-bottom: 16px;" />
    <el-form :model="{}" label-width="80px">
      <el-form-item label="当前阶段">
        <span>{{ currentPhaseLabel }}</span>
      </el-form-item>
      <el-form-item label="志愿">
        <div style="display:flex;flex-direction:column;gap:8px;">
          <div v-for="(topic, index) in volunteerList" :key="index" style="display:flex;align-items:center;gap:8px;">
            <el-tag size="small" type="primary">{{ index + 1 }}志愿</el-tag>
            <span style="flex:1;">{{ topic.topicName }}</span>
            <el-button v-if="volunteerList.length > 1" type="danger" link size="small" @click="removeVolunteer(index)">删除</el-button>
          </div>
          <el-select v-model="selectedTopicId" placeholder="添加志愿课题" @change="addVolunteer" clearable style="width:100%;" :disabled="volunteerList.length >= 4 || !selectionAllowed">
            <el-option v-for="t in filteredAvailableTopics" :key="t.id" :label="`${t.topicName}（${t.teacherName}${t.isAdvisorTopic ? ' [本科导师]' : ''}）`" :value="t.id" :disabled="isAlreadyVolunteer(t.id)" />
          </el-select>
          <div style="font-size: 12px; color: #909399;">已选 {{ volunteerList.length }}/4 个志愿</div>
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="selectVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" :disabled="!selectionAllowed" @click="handleConfirm">确认选择</el-button>
    </template>
  </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getMajors } from '@/api/org'
import { getAvailableTopics, submitSelection, getMyPhase } from '@/api/selection'

const userStore = useUserStore()
const loading = ref(false)
const tableData = ref([])
const majors = ref([])
const selectVisible = ref(false)
const submitting = ref(false)
const selectedTopic = ref(null)
const selectedTopicId = ref(null)
const volunteerList = ref([])
const availableTopics = ref([])
const selectionAllowed = ref(true)
const selectionTip = ref('')
const currentPhaseLabel = ref('')

const advisorName = computed(() => userStore.advisorName || '')

const filteredAvailableTopics = computed(() => {
  return availableTopics.value.filter(t => !isAlreadyVolunteer(t.id))
})

function isAlreadyVolunteer(topicId) {
  return volunteerList.value.some(v => v.id === topicId)
}

const searchForm = reactive({ majorId: null, type: '', keyword: '' })

async function loadData() {
  loading.value = true
  try {
    const params = { majorId: searchForm.majorId, type: searchForm.type, keyword: searchForm.keyword }
    const topics = await getAvailableTopics(params)
    // 标记本科导师的课题，并排到最前面
    const advisorId = userStore.advisorId
    tableData.value = topics.map(t => ({
      ...t,
      isAdvisorTopic: advisorId && t.teacherId === advisorId
    }))
    // 本科导师的题排最前，其余按创建时间倒序
    tableData.value.sort((a, b) => {
      if (a.isAdvisorTopic && !b.isAdvisorTopic) return -1
      if (!a.isAdvisorTopic && b.isAdvisorTopic) return 1
      return new Date(b.createTime || 0).getTime() - new Date(a.createTime || 0).getTime()
    })
    availableTopics.value = tableData.value
  } catch (e) { /* silent */ } finally { loading.value = false }
}

async function loadMajors() {
  try { majors.value = await getMajors() } catch (e) { /* silent */ }
}

async function checkSelectionAllowed() {
  try {
    const res = await getMyPhase()
    selectionAllowed.value = res.canSelect
    currentPhaseLabel.value = '当前阶段：' + getPhaseLabel(res.phase)
    if (res.reason === 'submitted') {
      selectionTip.value = '您已完成志愿提交，当前不可再次选择'
    } else if (res.reason === 'access') {
      selectionTip.value = '您不符合该阶段的选题条件'
    } else if (res.reason === 'closed') {
      selectionTip.value = getPhaseLabel(res.phase) + ' 时间窗口已关闭，暂无法选题'
    } else {
      selectionTip.value = ''
    }
  } catch (e) {
    selectionAllowed.value = true
    selectionTip.value = '状态加载异常，请刷新页面重试'
  }
}

function getPhaseLabel(phase) {
  switch (phase) {
    case 'PHASE1': return '第一阶段（双创/有本科导师学生优先选题）'
    case 'PHASE2': return '第二阶段（普通学生自主选题）'
    case 'PHASE3': return '第三阶段（补选）'
    default: return '第四阶段（手动分配）'
  }
}

function handleSelect(row) {
  if (!selectionAllowed.value) {
    ElMessage.warning(selectionTip.value)
    return
  }
  selectedTopic.value = row
  selectedTopicId.value = null
  volunteerList.value = []
  selectVisible.value = true
}

function addVolunteer(topicId) {
  if (!topicId) return
  if (isAlreadyVolunteer(topicId)) {
    ElMessage.warning('该课题已选为志愿，请选择其他课题')
    selectedTopicId.value = null
    return
  }
  const topic = tableData.value.find(t => t.id === topicId)
  if (topic) {
    volunteerList.value.push({ id: topic.id, topicName: topic.topicName })
  }
  selectedTopicId.value = null
}

function removeVolunteer(index) {
  volunteerList.value.splice(index, 1)
}

async function handleConfirm() {
  if (!selectionAllowed.value) {
    ElMessage.warning(selectionTip.value)
    return
  }
  if (volunteerList.value.length === 0) {
    ElMessage.warning('请至少选择一个志愿课题')
    return
  }
  submitting.value = true
  try {
    const volunteers = volunteerList.value.map((t, i) => ({ topicId: t.id, order: i + 1 }))
    await submitSelection({
      volunteers
    })
    ElMessage.success('选题成功')
    selectVisible.value = false
    loadData()
    checkSelectionAllowed()
  } catch (e) { /* silent */ } finally { submitting.value = false }
}

onMounted(() => { loadData(); loadMajors(); checkSelectionAllowed() })
</script>

<style scoped lang="scss">
.search-form {
  margin-bottom: 16px;
}
</style>
