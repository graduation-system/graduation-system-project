<template>
  <div>
  <el-card shadow="never">
    <template #header><span>可选课题</span></template>

    <el-alert v-if="!selectionAllowed" :title="selectionTip" type="warning" :closable="false" style="margin-bottom:16px;" />
    <el-alert :title="currentPhaseLabel" type="info" :closable="false" style="margin-bottom:16px;" />
    <el-alert v-if="advisorName" :title="'您的本科导师是 ' + advisorName + '，以下课题中标记 ⭐ 的是其出的题，供您优先参考'" type="success" :closable="false" style="margin-bottom:16px;" />

    <el-form :inline="true" :model="searchForm" class="search-form">
      <el-form-item label="课题名称">
        <el-input v-model="searchForm.topicName" placeholder="请输入课题名称" clearable style="width: 200px" />
      </el-form-item>
      <el-form-item label="类型">
        <el-select v-model="searchForm.topicType" placeholder="全部类型" clearable style="width: 120px">
          <el-option label="工程设计" value="DESIGN" />
          <el-option label="理论研究" value="THEORY" />
          <el-option label="应用开发" value="APPLICATION" />
          <el-option label="其他" value="OTHER" />
        </el-select>
      </el-form-item>
      <el-form-item label="校企">
        <el-select v-model="searchForm.isEnterprise" placeholder="全部" clearable style="width: 100px">
          <el-option label="是" :value="1" />
          <el-option label="否" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="教师">
        <el-input v-model="searchForm.teacherName" placeholder="请输入教师姓名" clearable style="width: 120px" />
      </el-form-item>
      <el-form-item class="search-buttons">
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="topicCode" label="编号" width="130" />
      <el-table-column prop="topicName" label="课题名称" width="180" show-overflow-tooltip />
      <el-table-column label="面向专业" width="220">
        <template #default="{ row }">
          <div class="major-tags"><el-tag v-for="major in String(row.targetMajorNames || '').split(',').filter(Boolean)" :key="major" size="small" type="info">{{ major }}</el-tag><span v-if="!row.targetMajorNames" class="empty-text">未设置</span></div>
        </template>
      </el-table-column>
      <el-table-column prop="targetGrade" label="面向年级" width="100" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          {{ formatTopicType(row.topicType) }}
        </template>
      </el-table-column>
      <el-table-column prop="isEnterprise" label="校企" width="60">
        <template #default="{ row }">
          <el-tag v-if="row.isEnterprise === 1" type="success" size="small">是</el-tag>
          <el-tag v-else type="info" size="small">否</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="企业相关文件" width="130"><template #default="{ row }"><div v-if="row.isEnterprise === 1 && getAttachmentList(row.enterpriseAttachmentPath).length"><el-button v-for="file in getAttachmentList(row.enterpriseAttachmentPath)" :key="file.path" link type="primary" @click="handlePreview(file.path)">查看</el-button></div><span v-else class="empty-text">无</span></template></el-table-column>
      <el-table-column label="教师" width="120" show-overflow-tooltip>
        <template #default="{ row }">
          <div class="teacher-cell">
            <span class="teacher-name">{{ row.teacherName }}</span>
            <el-tag v-if="row.isAdvisorTopic" type="success" size="small">⭐ 本科导师</el-tag>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleSelect(row)" :disabled="!selectionAllowed">选择</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      @size-change="handleSizeChange"
      @current-change="handlePageChange"
      :current-page="pagination.current"
      :page-sizes="[10, 20, 50, 100]"
      :page-size="pagination.size"
      :total="pagination.total"
      layout="total, sizes, prev, pager, next, jumper"
      style="margin-top: 16px; display: flex; justify-content: flex-end;"
    />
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
          <el-select v-model="selectedTopicId" filterable remote reserve-keyword :remote-method="searchVolunteerTopics" placeholder="搜索并添加志愿课题" @change="addVolunteer" clearable style="width:100%;" :disabled="volunteerList.length >= 4 || !selectionAllowed" :loading="volunteerSearching">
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
  <FilePreviewDialog v-model="previewVisible" :file-path="previewFilePath" />
  </div>
</template>

<script setup>
import { formatTopicType } from '@/utils/topicType'
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getAvailableTopicsPage, submitSelection, getMyPhase } from '@/api/selection'
import FilePreviewDialog from '@/components/FilePreviewDialog.vue'

const userStore = useUserStore()
const loading = ref(false)
const tableData = ref([])
const selectVisible = ref(false)
const submitting = ref(false)
const selectedTopic = ref(null)
const selectedTopicId = ref(null)
const volunteerList = ref([])
const availableTopics = ref([])
const volunteerSearching = ref(false)
const selectionAllowed = ref(false)
const selectionTip = ref('')
const currentPhaseLabel = ref('')
const previewVisible = ref(false)
const previewFilePath = ref('')

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const advisorName = computed(() => userStore.advisorName || '')

// 下拉框展示当前专业和年级匹配到的全部课题；已加入志愿的课题保留展示但置灰，避免列表数量看起来少了。
const filteredAvailableTopics = computed(() => availableTopics.value)

function isAlreadyVolunteer(topicId) {
  return volunteerList.value.some(v => v.id === topicId)
}

const searchForm = reactive({ 
  topicName: '', 
  topicType: '',
  isEnterprise: null,
  teacherName: ''
})

async function loadData() {
  loading.value = true
  try {
    const params = {
      page: pagination.current,
      size: pagination.size,
      topicName: searchForm.topicName || undefined,
      topicType: searchForm.topicType || undefined,
      isEnterprise: searchForm.isEnterprise,
      teacherName: searchForm.teacherName || undefined
    }
    const result = await getAvailableTopicsPage(params)
    // 标记本科导师的课题
    const advisorId = userStore.advisorId
    tableData.value = result.records.map(t => ({
      ...t,
      isAdvisorTopic: advisorId && t.teacherId === advisorId
    }))
    pagination.total = result.total
  } catch (e) { /* silent */ } finally { loading.value = false }
}

async function searchVolunteerTopics(keyword = '') {
  if (!selectionAllowed.value || volunteerList.value.length >= 4) return
  volunteerSearching.value = true
  try {
    const result = await getAvailableTopicsPage({
      page: 1,
      size: 20,
      topicName: keyword || undefined,
      topicType: searchForm.topicType || undefined,
      isEnterprise: searchForm.isEnterprise,
      teacherName: searchForm.teacherName || undefined
    })
    availableTopics.value = (result.records || []).map(t => ({
      ...t,
      isAdvisorTopic: userStore.advisorId && t.teacherId === userStore.advisorId
    }))
  } catch (e) {
    availableTopics.value = []
  } finally {
    volunteerSearching.value = false
  }
}

function getAttachmentList(path) {
  if (!path) return []
  try {
    const files = JSON.parse(path)
    return Array.isArray(files) ? files.map(file => ({ name: file.originalName || file.name || '企业文件', path: file.path || file })).filter(file => file.path) : []
  } catch (e) {
    return path.startsWith('/') ? [{ name: path.split('/').pop() || '企业文件', path }] : []
  }
}
function handlePreview(path) { previewFilePath.value = path; previewVisible.value = true }

function handleSearch() {
  pagination.current = 1
  loadData()
}

function handleReset() {
  searchForm.topicName = ''
  searchForm.topicType = ''
  searchForm.isEnterprise = null
  searchForm.teacherName = ''
  pagination.current = 1
  loadData()
}

function handleSizeChange(size) {
  pagination.size = size
  pagination.current = 1
  loadData()
}

function handlePageChange(page) {
  pagination.current = page
  loadData()
}

async function checkSelectionAllowed() {
  try {
    const res = await getMyPhase()
    selectionAllowed.value = res.canSelect === true
    currentPhaseLabel.value = '当前阶段：' + getPhaseLabel(res.phase)
    if (res.reason === 'submitted') {
      selectionTip.value = '您已完成志愿提交，当前不可再次选择'
    } else if (res.reason === 'access') {
      selectionTip.value = '您不符合该阶段的选题条件'
    } else if (res.reason === 'closed') {
      selectionTip.value = '当前选题阶段已结束，暂无法选题'
    } else if (res.reason === 'not_started') {
      selectionTip.value = '当前选题阶段尚未开始，请关注开放时间'
    } else {
      selectionTip.value = ''
    }
  } catch (e) {
    selectionAllowed.value = false
    selectionTip.value = '状态加载异常，请刷新页面重试'
  }
}

function getPhaseLabel(phase) {
  switch (phase) {
    case 'PHASE1': return '第一阶段（双创/有本科导师学生优先选题）'
    case 'PHASE2': return '第二阶段（普通学生自主选题）'
    case 'PHASE3': return '第三阶段（补选）'
    case 'PHASE4': return '第四阶段（手动分配）'
    case 'NO_PHASE': return '当前不在选题阶段'
    default: return '当前阶段未知'
  }
}

function handleSelect(row) {
  if (!selectionAllowed.value) {
    ElMessage.warning(selectionTip.value)
    return
  }
  selectedTopic.value = row
  selectedTopicId.value = null
  // 从列表点击“选择”时，该课题就是第一个志愿，后续下拉框可再添加其他志愿。
  volunteerList.value = [{ id: row.id, topicName: row.topicName }]
  searchVolunteerTopics()
  selectVisible.value = true
}

function addVolunteer(topicId) {
  if (!topicId) return
  if (isAlreadyVolunteer(topicId) || topicId === selectedTopic.value?.id) {
    ElMessage.warning('该课题已选为志愿，请选择其他课题')
    selectedTopicId.value = null
    return
  }
  const topic = availableTopics.value.find(t => t.id === topicId)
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

onMounted(() => { loadData(); checkSelectionAllowed() })
</script>

<style scoped lang="scss">
.search-form {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  margin-bottom: 16px;
}

.search-form .search-buttons {
  margin-left: auto;
}

.major-tags { display: flex; flex-wrap: wrap; gap: 4px; }
.empty-text { color: #c0c4cc; }

.teacher-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}

.teacher-name {
  flex-shrink: 0;
}
</style>
