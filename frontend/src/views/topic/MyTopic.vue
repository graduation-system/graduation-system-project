<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>提交课题申报</span>
        <el-button type="primary" @click="handleReset" :disabled="!topicAllowed">{{ topicAllowed ? '新建课题' : topicTip }}</el-button>
      </div>
    </template>

    <el-alert v-if="!topicAllowed" :title="topicTip" type="warning" :closable="false" style="margin-bottom:16px;" />

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="topicCode" label="课题编号" width="130" />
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
      <el-table-column prop="isEnterprise" label="校企协同" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.isEnterprise === 1" type="success" size="small">是</el-tag>
          <el-tag v-else type="info" size="small">否</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="rejectReason" label="驳回原因" show-overflow-tooltip />
      <el-table-column prop="selectedCount" label="已选人数" width="90" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleDetail(row)">查看</el-button>
          <el-button type="danger" link :disabled="row.status !== 0" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && tableData.length === 0" description="暂无课题" />
  </el-card>

  <el-dialog v-model="dialogVisible" :title="dialogTitle" width="700px" destroy-on-close>
    <el-form ref="formRef" :model="formData" :rules="rules" label-width="110px">
      <el-form-item label="课题名称" prop="topicName">
        <el-input v-model="formData.topicName" />
      </el-form-item>
      <el-form-item label="所属专业" prop="majorId">
        <el-select v-model="formData.majorId" placeholder="请选择" style="width: 100%;" @change="handleMajorChange">
          <el-option v-for="item in qualifiedMajors" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="面向专业">
        <el-select v-model="formData.targetMajorIds" multiple placeholder="可选全院专业" style="width: 100%;">
          <el-option v-for="item in majors" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="课题类型" prop="topicType">
        <el-select v-model="formData.topicType" style="width: 100%;">
          <el-option label="工程设计" value="DESIGN" />
          <el-option label="理论研究" value="THEORY" />
          <el-option label="应用开发" value="APPLICATION" />
          <el-option label="其他" value="OTHER" />
        </el-select>
      </el-form-item>
      <el-form-item label="难度等级" prop="difficultyLevel">
        <el-select v-model="formData.difficultyLevel" style="width: 100%;">
          <el-option label="A (难)" value="A" />
          <el-option label="B (中)" value="B" />
          <el-option label="C (易)" value="C" />
        </el-select>
      </el-form-item>
      <el-form-item label="是否校企协同">
        <el-switch v-model="formData.isEnterprise" />
      </el-form-item>
      <el-form-item v-if="formData.isEnterprise" label="企业名称">
        <el-input v-model="formData.enterpriseName" placeholder="请输入企业名称" />
      </el-form-item>
      <el-form-item label="研究内容摘要" prop="abstractContent">
        <el-input v-model="formData.abstractContent" type="textarea" :rows="4" placeholder="不少于200字" />
      </el-form-item>
      <el-form-item label="技术路线" prop="techRoute">
        <el-input v-model="formData.techRoute" type="textarea" :rows="3" />
      </el-form-item>
      <el-form-item label="预期成果" prop="expectedResult">
        <el-input v-model="formData.expectedResult" type="textarea" :rows="3" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleSubmit">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMajors } from '@/api/org'
import { getMyTopics, submitTopic, deleteTopic } from '@/api/topic'
import { checkAction } from '@/api/timenode'
import { getMyQualifications } from '@/api/qualification'

const loading = ref(false)
const tableData = ref([])
const majors = ref([])
const qualifiedMajors = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新建课题')
const formRef = ref(null)
const topicAllowed = ref(true)
const topicTip = ref('')

const formData = reactive({
  id: null, topicName: '', majorId: null, majorName: '', targetMajorIds: [],
  topicType: 'APPLICATION', isEnterprise: false, enterpriseName: '',
  abstractContent: '', techRoute: '', expectedResult: '', difficultyLevel: 'B'
})

const rules = {
  topicName: [{ required: true, message: '请输入课题名称', trigger: 'blur' }],
  majorId: [{ required: true, message: '请选择所属专业', trigger: 'change' }],
  topicType: [{ required: true, message: '请选择课题类型', trigger: 'change' }],
  difficultyLevel: [{ required: true, message: '请选择难度等级', trigger: 'change' }],
  abstractContent: [{ required: true, message: '请输入研究内容摘要', trigger: 'blur' }],
  techRoute: [{ required: true, message: '请输入技术路线', trigger: 'blur' }],
  expectedResult: [{ required: true, message: '请输入预期成果', trigger: 'blur' }]
}

function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info', 4: 'info' }[s] || 'info' }
function statusText(s) { return { 0: '待审核', 1: '通过', 2: '不通过', 3: '已选用', 4: '已停用' }[s] || '未知' }

async function checkTimeNode() {
  try {
    const res = await checkAction('topic_submit')
    if (!res.allowed) {
      topicAllowed.value = false
      topicTip.value = '课题申报尚未开放'
    } else {
      topicAllowed.value = true
      topicTip.value = ''
    }
  } catch (e) {
    topicAllowed.value = true
  }
}

async function loadData() {
  loading.value = true
  try { tableData.value = await getMyTopics() } catch (e) { /* silent */ }
  finally { loading.value = false }
}

async function loadMajors() {
  try { majors.value = await getMajors() } catch (e) { /* silent */ }
}

async function loadQualifiedMajors() {
  try {
    const quals = await getMyQualifications()
    const approvedSet = new Set()
    for (const q of quals || []) {
      if (q.status === 1 && q.majorId) approvedSet.add(q.majorId)
    }
    qualifiedMajors.value = majors.value.filter(m => approvedSet.has(m.id))
  } catch (e) { /* silent */ }
}

// 确保 majors 加载完后才过滤 qualifiedMajors
async function loadAllData() {
  await Promise.all([loadData(), loadMajors()])
  await loadQualifiedMajors()
  await checkTimeNode()
}

function handleReset() {
  if (!topicAllowed.value) {
    ElMessage.warning(topicTip.value)
    return
  }
  dialogTitle.value = '新建课题'
  Object.assign(formData, { id: null, topicName: '', majorId: null, majorName: '', targetMajorIds: [], topicType: 'APPLICATION', isEnterprise: false, enterpriseName: '', abstractContent: '', techRoute: '', expectedResult: '', difficultyLevel: 'B' })
  dialogVisible.value = true
}

function handleMajorChange() {
  const major = qualifiedMajors.value.find(m => m.id === formData.majorId)
  formData.majorName = major ? major.name : ''
}

function handleDetail(row) {
  Object.assign(formData, {
    id: row.id, topicName: row.topicName, majorId: row.majorId, majorName: row.majorName,
    targetMajorIds: (row.targetMajorIds || '').split(',').filter(Boolean).map(Number),
    topicType: row.topicType, isEnterprise: row.isEnterprise === 1,
    enterpriseName: row.enterpriseName || '', abstractContent: row.abstractContent,
    techRoute: row.techRoute || '', expectedResult: row.expectedResult || '',
    difficultyLevel: row.difficultyLevel
  })
  dialogTitle.value = '课题详情'
  dialogVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (formData.abstractContent.length < 200) {
    ElMessage.warning('研究内容摘要不少于200字')
    return
  }
  formData.targetMajorIds = formData.targetMajorIds.join(',')
  formData.isEnterprise = formData.isEnterprise ? 1 : 0
  try {
    await submitTopic(formData)
    ElMessage.success('提交成功')
    dialogVisible.value = false
    loadData()
  } catch (e) { /* silent */ }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除课题 "${row.topicName}" 吗？`, '提示', { type: 'warning' })
  try {
    await deleteTopic(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) { /* silent */ }
}

onMounted(loadAllData)
</script>

<style scoped lang="scss">
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  font-size: 16px;
}
</style>
