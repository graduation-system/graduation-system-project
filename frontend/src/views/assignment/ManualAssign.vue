<template>
  <el-card shadow="never">
    <template #header><span>手动分配导师</span></template>

    <el-form :inline="true" :model="searchForm" class="search-form">
      <el-form-item label="学生姓名">
        <el-input v-model="searchForm.studentName" placeholder="请输入学生姓名" clearable style="width: 160px;" @keyup.enter="loadData" />
      </el-form-item>
      <el-form-item label="学号">
        <el-input v-model="searchForm.studentNo" placeholder="请输入学号" clearable style="width: 160px;" @keyup.enter="loadData" />
      </el-form-item>
      <el-form-item label="年级">
        <el-select v-model="searchForm.grade" placeholder="全部年级" clearable style="width: 120px;">
          <el-option v-for="grade in gradeOptions" :key="grade" :label="grade" :value="grade" />
        </el-select>
      </el-form-item>
      <el-form-item label="阶段">
        <el-select v-model="searchForm.phase" placeholder="全部阶段" clearable style="width: 120px;">
          <el-option label="第一阶段" value="PHASE1" />
          <el-option label="第二阶段" value="PHASE2" />
          <el-option label="第三阶段" value="PHASE3" />
          <el-option label="第四阶段" value="PHASE4" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="searchForm.status" placeholder="全部状态" clearable style="width: 120px;">
          <el-option label="未分配" :value="0" />
          <el-option label="已分配" :value="1" />
          <el-option label="已公示" :value="2" />
          <el-option label="已生效" :value="3" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadData">查询</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="grade" label="年级" width="80" />
      <el-table-column prop="className" label="班级" width="90" />
      <el-table-column prop="topicName" label="课题" show-overflow-tooltip />
      <el-table-column prop="teacherName" label="导师" width="100" />
      <el-table-column prop="assignmentPhase" label="提交阶段" width="100" />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleAssign(row)">分配</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
      <el-pagination
        :current-page="pagination.current"
        :page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="onSizeChange"
        @current-change="onPageChange"
      />
    </div>

    <el-dialog v-model="assignVisible" title="手动分配" width="620px" destroy-on-close>
      <el-form :model="assignForm" label-width="90px">
        <el-form-item label="学生">
          <el-input :value="assignForm.studentName" disabled />
        </el-form-item>
        <el-form-item label="指导导师">
          <el-select
            v-model="assignForm.teacherId"
            filterable
            clearable
            placeholder="请先选择导师"
            style="width: 100%;"
            @change="onTeacherChange"
          >
            <el-option v-for="item in teachers" :key="item.id" :label="item.realName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="导师课题">
          <el-select
            v-model="assignForm.topicId"
            filterable
            clearable
            :loading="topicLoading"
            :disabled="!assignForm.teacherId"
            :placeholder="assignForm.teacherId ? '请选择该导师名下的已通过课题' : '请先选择导师'"
            popper-class="manual-topic-select-popper"
            style="width: 100%;"
          >
            <el-option v-for="item in topics" :key="item.id" :label="topicLabel(item)" :value="item.id">
              <div class="topic-option">
                <span>{{ item.topicCode || '未编号' }} · {{ item.topicName }}</span>
                <small class="topic-major-tags">
              <el-tag v-for="major in String(item.targetMajorNames || '').split(',').filter(Boolean)" :key="major" size="small" type="info">{{ major }}</el-tag>
              <span v-if="!item.targetMajorNames">未设置专业</span>
            </small>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item v-if="teacherCapacity" label="导师名额">
          <el-alert
            :title="`当前已分配 ${teacherCapacity.assignedCount} / ${teacherCapacity.maximum} 名学生，剩余 ${teacherCapacity.remaining} 个名额`"
            :type="isCapacityExhausted ? 'warning' : 'success'"
            :closable="false"
            show-icon
          />
        </el-form-item>
        <el-form-item label="调整原因">
          <el-input
            v-model="assignForm.adjustReason"
            type="textarea"
            :rows="3"
            maxlength="300"
            show-word-limit
            placeholder="请填写本次管理员手动分配或调整的原因"
          />
        </el-form-item>
        <el-form-item label="阶段">
          <el-input value="第四阶段（手动分配）" disabled />
        </el-form-item>
        <el-form-item v-if="assignForm.teacherId && !topicLoading && topics.length === 0" label="提示">
          <el-alert title="该导师当前没有已审核通过的课题，请更换导师。" type="warning" :closable="false" />
        </el-form-item>
        <el-form-item v-if="selectedTopic" label="确认预览">
          <el-alert class="assignment-preview" :title="`确认分配：${assignForm.studentName} → ${selectedTeacherName} → ${selectedTopic.topicName}`" type="success" :closable="false" show-icon />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" :disabled="isTeacherFull" @click="handleConfirm">确认分配</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { computed, ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAssignmentPage, getTeacherCapacity, manualAssign } from '@/api/assignment'
import { getApprovedTopicsByTeacher } from '@/api/topic'
import { getUserList } from '@/api/user'
import { getDashboardGrades } from '@/api/dashboard'

const loading = ref(false)
const tableData = ref([])
const topics = ref([])
const teachers = ref([])
const assignVisible = ref(false)
const submitting = ref(false)
const topicLoading = ref(false)
const teacherCapacity = ref(null)
const gradeOptions = ref([])

async function loadGradeOptions() {
  try { gradeOptions.value = await getDashboardGrades() || [] } catch (e) { gradeOptions.value = [] }
}

const searchForm = reactive({ grade: '', phase: '', studentName: '', studentNo: '', status: null })

const pagination = reactive({ current: 1, size: 10, total: 0 })

const assignForm = reactive({ studentId: null, studentName: '', oldTopicId: null, topicId: null, teacherId: null, originalTeacherId: null, adjustReason: '', phase: 'PHASE4' })

const selectedTopic = computed(() => topics.value.find(item => item.id === assignForm.topicId) || null)
const selectedTeacherName = computed(() => teachers.value.find(item => item.id === assignForm.teacherId)?.realName || '未选择导师')
const isCapacityExhausted = computed(() => teacherCapacity.value && teacherCapacity.value.remaining <= 0)
const isTeacherFull = computed(() => isCapacityExhausted.value
  && assignForm.teacherId !== assignForm.originalTeacherId)

function statusType(s) {
  if (s === null || s === undefined || s === '' || s === 'null') return 'info'
  const n = Number(s)
  return { 0: 'info', 1: 'primary', 2: 'success', 3: 'success', 4: 'warning' }[n] || 'info'
}
function statusText(s) {
  if (s === null || s === undefined || s === '' || s === 'null') return '未分配'
  const n = Number(s)
  return { 0: '待分配', 1: '已分配', 2: '已公示', 3: '已生效', 4: '历史失效' }[n] || '未知'
}

async function loadData() {
  loading.value = true
  try {
    const params = { current: pagination.current, size: pagination.size }
    if (searchForm.grade) params.grade = searchForm.grade
    if (searchForm.phase) params.phase = searchForm.phase
    if (searchForm.studentName) params.studentName = searchForm.studentName
    if (searchForm.studentNo) params.studentNo = searchForm.studentNo
    if (searchForm.status !== null) params.status = searchForm.status
    const res = await getAssignmentPage(params)
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (e) { /* silent */ } finally { loading.value = false }
}

function onSizeChange(size) {
  pagination.size = size
  pagination.current = 1
  loadData()
}

function onPageChange(current) {
  pagination.current = current
  loadData()
}

async function loadTopics(teacherId) {
  if (!teacherId) {
    topics.value = []
    return
  }
  topicLoading.value = true
  try {
    topics.value = await getApprovedTopicsByTeacher(teacherId, undefined, assignForm.studentId)
  } catch (e) {
    topics.value = []
  } finally {
    topicLoading.value = false
  }
}

async function loadTeacherCapacity(teacherId) {
  if (!teacherId) {
    teacherCapacity.value = null
    return
  }
  try {
    teacherCapacity.value = await getTeacherCapacity(teacherId)
  } catch (e) {
    teacherCapacity.value = null
  }
}

async function loadTeachers() {
  try { teachers.value = await getUserList({ roleType: 'TEACHER' }) } catch (e) { /* silent */ }
}

async function handleAssign(row) {
  assignForm.studentId = row.studentId
  assignForm.studentName = row.studentName
  assignForm.oldTopicId = row.topicId || null
  assignForm.teacherId = row.teacherId || null
  assignForm.originalTeacherId = row.teacherId || null
  assignForm.topicId = null
  assignForm.adjustReason = ''
  assignForm.phase = 'PHASE4'
  assignVisible.value = true
  await Promise.all([loadTopics(assignForm.teacherId), loadTeacherCapacity(assignForm.teacherId)])
  if (topics.value.some(item => item.id === row.topicId)) {
    assignForm.topicId = row.topicId
  }
}

function onTeacherChange(teacherId) {
  assignForm.topicId = null
  loadTopics(teacherId)
  loadTeacherCapacity(teacherId)
}

function topicLabel(topic) {
  return `${topic.topicCode || '未编号'} · ${topic.topicName}`
}

async function handleConfirm() {
  if (!assignForm.teacherId) {
    ElMessage.warning('请选择指导导师')
    return
  }
  if (!assignForm.topicId) {
    ElMessage.warning('请选择导师名下已通过的课题')
    return
  }
  if (!assignForm.adjustReason.trim()) {
    ElMessage.warning('请填写本次手动分配或调整的原因')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认将“${assignForm.studentName}”分配至“${selectedTeacherName.value} / ${selectedTopic.value?.topicName}”吗？`,
      '确认管理员调整',
      { confirmButtonText: '确认调整', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  submitting.value = true
  try {
    await manualAssign({
      studentId: assignForm.studentId,
      oldTopicId: assignForm.oldTopicId,
      topicId: assignForm.topicId,
      teacherId: assignForm.teacherId,
      phase: assignForm.phase,
      adjustReason: assignForm.adjustReason.trim()
    })
    ElMessage.success('分配成功')
    assignVisible.value = false
    loadData()
  } catch (e) { /* silent */ } finally { submitting.value = false }
}

onMounted(() => { loadData(); loadTeachers(); loadGradeOptions() })
</script>

<style scoped lang="scss">
.search-form {
  margin-bottom: 16px;
}

.topic-option {
  display: flex;
  flex-direction: column;
  line-height: 20px;
}

.topic-option small {
  color: #909399;
}

:global(.manual-topic-select-popper .el-select-dropdown__item) {
  height: auto;
  min-height: 52px;
  padding-top: 6px;
  padding-bottom: 6px;
  line-height: normal;
}

.assignment-preview {
  width: 100%;
}
</style>
