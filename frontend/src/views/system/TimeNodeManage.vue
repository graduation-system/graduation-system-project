<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>时间节点设置</span>
        <el-button type="primary" @click="handleAdd">新增节点</el-button>
      </div>
    </template>

    <el-form :inline="true" :model="searchForm" class="search-form">
      <el-form-item label="适用年级"><el-input v-model="searchForm.targetGrade" placeholder="如 2022" clearable /></el-form-item>
      <el-form-item label="状态"><el-select v-model="searchForm.status" placeholder="全部" clearable style="width: 110px"><el-option label="开启" :value="1" /><el-option label="关闭" :value="0" /></el-select></el-form-item>
      <el-form-item><el-button type="primary" @click="handleSearch">查询</el-button><el-button @click="resetSearch">重置</el-button></el-form-item>
    </el-form>
    <el-table :data="tableData" stripe v-loading="loading" border>
      <el-table-column prop="nodeCode" label="节点编码" width="130" />
      <el-table-column prop="nodeName" label="节点名称" width="180" />
      <el-table-column label="时间范围" min-width="280">
        <template #default="{ row }">
          {{ formatTime(row.startTime) }} ~ {{ row.endTime ? formatTime(row.endTime) : '长期有效' }}
        </template>
      </el-table-column>
      <el-table-column prop="targetGrade" label="适用年级" width="100" />
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '开启' : '关闭' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="说明" show-overflow-tooltip />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
          <el-button :type="row.status === 1 ? 'warning' : 'success'" link
            @click="toggleStatus(row)">
            {{ row.status === 1 ? '关闭' : '开启' }}
          </el-button>
          <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pagination-wrap"><el-pagination v-model:current-page="pagination.current" v-model:page-size="pagination.size" :total="pagination.total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next, jumper" @size-change="handleSizeChange" @current-change="loadData" /></div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="550px" destroy-on-close>
      <el-form ref="formRef" :model="formData" :rules="rules" label-width="100px">
        <el-form-item label="节点名称" prop="nodeName">
          <el-select v-if="!formData.id" v-model="formData.nodeName" placeholder="请选择节点名称" style="width: 100%;" @change="handleNodeNameChange">
            <el-option label="第一阶段" value="第一阶段" />
            <el-option label="第二阶段" value="第二阶段" />
            <el-option label="第三阶段" value="第三阶段" />
            <el-option label="第四阶段" value="第四阶段" />
            <el-option label="双创立项申请" value="双创立项申请" />
            <el-option label="公示" value="公示" />
            <el-option label="课题申报" value="课题申报" />
            <el-option label="导师资格申报" value="导师资格申报" />
          </el-select>
          <el-input v-else v-model="formData.nodeName" disabled />
          <div class="form-tip">最终节点编码会自动拼接适用年级，例如：SELECTION_P1_2022</div>
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker v-model="formData.startTime" type="datetime" style="width: 100%;" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker v-model="formData.endTime" type="datetime" style="width: 100%;" clearable value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="适用年级" prop="targetGrade">
          <el-input v-model="formData.targetGrade" :placeholder="isSelectionPhase ? '请输入适用年级，如2022' : '留空表示全院'" :disabled="Boolean(formData.id)" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="formData.description" type="textarea" :rows="2" readonly placeholder="自动生成，不可编辑" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTimeNodePage, createTimeNode, updateTimeNode, deleteTimeNode } from '@/api/timenode'

const loading = ref(false)
const tableData = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增节点')
const formRef = ref(null)

const formData = reactive({ id: null, nodeCode: '', nodeName: '', startTime: '', endTime: '', targetGrade: null, description: '', status: 0 })
const searchForm = reactive({ targetGrade: '', status: null })
const pagination = reactive({ current: 1, size: 10, total: 0 })

// 节点名称到说明的映射
const DESCRIPTION_MAP = {
  '第一阶段': '第一阶段:双创/有本科导师学生优先选题',
  '第二阶段': '第二阶段:普通学生自主选题',
  '第三阶段': '第三阶段:补选',
  '第四阶段': '第四阶段:手动分配',
  '双创立项申请': '双创立项申请时间窗口',
  '公示': '选题结果公示时间窗口',
  '课题申报': '课题申报时间窗口',
  '导师资格申报': '导师资格申报时间窗口',
}

function autoFillDescription() {
  if (DESCRIPTION_MAP[formData.nodeName]) {
    formData.description = DESCRIPTION_MAP[formData.nodeName]
  }
}

const isSelectionPhase = computed(() => /^第[一二三四]阶段$/.test(formData.nodeName))

const rules = {
  nodeName: [{ required: true, message: '请选择节点名称', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  targetGrade: [{
    validator: (_rule, value, callback) => {
      if (!formData.id && isSelectionPhase.value && !String(value || '').trim()) {
        callback(new Error('第一至第四阶段必须填写适用年级'))
      } else {
        callback()
      }
    },
    trigger: ['blur', 'change']
  }]
}

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function loadData() {
  loading.value = true
  try {
    const res = await getTimeNodePage({ ...searchForm, current: pagination.current, size: pagination.size })
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (e) { /* silent */ } finally { loading.value = false }
}

function handleSearch() { pagination.current = 1; loadData() }
function resetSearch() { Object.assign(searchForm, { targetGrade: '', status: null }); pagination.current = 1; loadData() }
function handleSizeChange(size) { pagination.size = size; pagination.current = 1; loadData() }

function handleAdd() {
  dialogTitle.value = '新增节点'
  Object.assign(formData, { id: null, nodeCode: '', nodeName: '', startTime: '', endTime: '', targetGrade: null, description: '', status: 0 })
  dialogVisible.value = true
}

function handleEdit(row) {
  dialogTitle.value = '编辑节点'
  Object.assign(formData, {
    id: row.id,
    nodeCode: row.nodeCode,
    nodeName: row.nodeName,
    startTime: row.startTime,
    endTime: row.endTime,
    targetGrade: row.targetGrade ?? '',
    description: row.description,
    status: row.status,
  })
  dialogVisible.value = true
}

function handleNodeNameChange() {
  autoFillDescription()
  formRef.value?.validateField('targetGrade')
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  try {
    if (formData.id) await updateTimeNode(formData)
    else await createTimeNode(formData)
    ElMessage.success('操作成功')
    dialogVisible.value = false
    loadData()
  } catch (e) {
    const msg = e?.response?.data?.msg || e?.response?.data?.message || e?.message || '操作失败'
    ElMessage.error(msg)
  }
}

async function toggleStatus(row) {
  const newStatus = row.status === 1 ? 0 : 1
  // 如果要点"开启"，检查同年级是否还有其他已开启的阶段
  if (newStatus === 1 && /^SELECTION_P\d/.test(row.nodeCode)) {
    const grade = row.targetGrade
    const others = tableData.value.filter(r => r.status === 1 && r.id !== row.id && r.targetGrade === grade)
    if (others.length > 0) {
      const names = others.map(r => r.nodeName).join('、')
      try {
        await ElMessageBox.confirm(
          `同年级已有 ${names} 处于开启状态，是否将它们全部关闭并开启"${row.nodeName}"？`,
          '确认',
          { confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning' }
        )
      } catch { return }
    }
  }
  try {
    await updateTimeNode({ id: row.id, status: newStatus })
    ElMessage.success('操作成功')
    loadData()
  } catch (e) { /* silent */ }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除节点 "${row.nodeName}" 吗？`, '提示', { type: 'warning' })
  try {
    await deleteTimeNode(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) { /* silent */ }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  font-size: 16px;
}

.search-form { margin-bottom: 16px; }
.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }
.form-tip {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 20px;
}
</style>
