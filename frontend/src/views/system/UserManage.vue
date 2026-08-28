<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>用户管理</span>
        <div>
          <el-button type="primary" @click="handleAdd">新增用户</el-button>
          <el-button type="success" @click="importDialogVisible = true">批量导入</el-button>
        </div>
      </div>
    </template>

    <!-- 搜索栏 -->
    <el-form :inline="true" :model="searchForm" class="search-form" @submit.prevent>
      <el-form-item label="关键词"><el-input v-model="searchForm.keyword" placeholder="学号/用户名/姓名" clearable /></el-form-item>
      <el-form-item label="年级"><el-input v-model="searchForm.grade" placeholder="如 2022" clearable /></el-form-item>
      <el-form-item label="班级"><el-input v-model="searchForm.className" placeholder="班级" clearable /></el-form-item>
      <el-form-item label="角色">
        <el-select v-model="searchForm.roleCode" placeholder="全部" clearable style="width: 130px">
          <el-option v-for="(label, role) in roleMap" :key="role" :label="label" :value="role" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="searchForm.status" placeholder="全部" clearable style="width: 110px">
          <el-option label="正常" :value="1" /><el-option label="禁用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="排序">
        <el-select v-model="searchForm.sortField" style="width: 120px"><el-option label="创建时间" value="id" /><el-option label="学号/用户名" value="username" /><el-option label="姓名" value="realName" /><el-option label="年级" value="grade" /><el-option label="班级" value="className" /><el-option label="状态" value="status" /></el-select>
        <el-select v-model="searchForm.sortOrder" style="width: 100px; margin-left: 8px"><el-option label="降序" value="descending" /><el-option label="升序" value="ascending" /></el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" @click="handleSearch">查询</el-button><el-button @click="resetSearch">重置</el-button></el-form-item>
    </el-form>

    <!-- 表格 -->
    <el-table :data="tableData" stripe v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" width="120" />
      <el-table-column prop="realName" label="姓名" width="100" />
      <el-table-column prop="roleCodes" label="角色" width="200">
        <template #default="{ row }">
          <el-tag v-for="role in (row.roleCodes || '').split(',')" :key="role" size="small" style="margin-right: 4px;">
            {{ roleMap[role] || role }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="grade" label="年级" width="70" />
      <el-table-column prop="className" label="班级" width="80" />
      <el-table-column prop="orgName" label="所属机构" min-width="140">
        <template #default="{ row }">
          {{ row.orgName || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="本科导师" min-width="120">
        <template #default="{ row }">
          <span v-if="row.advisorId">{{ row._advisorName || '-' }}</span>
          <span v-else style="color:#c0c4cc;">-</span>
        </template>
      </el-table-column>
      <el-table-column prop="gender" label="性别" width="70" />
      <el-table-column prop="phone" label="手机号" width="130" />
      <el-table-column prop="email" label="邮箱" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
          <el-button :type="row.status === 1 ? 'warning' : 'success'" link
            @click="toggleStatus(row)">
            {{ row.status === 1 ? '禁用' : '启用' }}
          </el-button>
          <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-wrap">
      <el-pagination
        :current-page="pagination.current"
        :page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px" destroy-on-close>
      <el-form ref="formRef" :model="formData" :rules="rules" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="formData.username" :disabled="!!formData.id" />
        </el-form-item>
        <el-form-item v-if="!formData.id" label="密码" prop="password">
          <el-input v-model="formData.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="formData.realName" />
        </el-form-item>
        <el-form-item label="角色" prop="roleCodes">
          <el-checkbox-group v-model="formData.roleCodes">
            <el-checkbox label="学生" value="STUDENT" />
            <el-checkbox label="教师" value="TEACHER" />
            <el-checkbox label="系管理员" value="DEPT_ADMIN" />
            <el-checkbox label="学院管理员" value="COLLEGE_ADMIN" />
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="formData.gender">
            <el-radio label="男">男</el-radio>
            <el-radio label="女">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="formData.phone" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="formData.email" />
        </el-form-item>
        <el-form-item label="年级">
          <el-input v-model="formData.grade" placeholder="如: 2021" />
        </el-form-item>
        <el-form-item label="所属机构">
          <el-tree-select
            v-model="formData.orgId"
            :data="orgTreeData"
            :props="{ label: 'displayName', value: 'id', children: 'children' }"
            check-strictly
            filterable
            filter-placeholder="输入专业或班级名称搜索"
            default-expand-all
            placeholder="请选择所属机构（可输入名称搜索）"
            clearable
            style="width:100%;"
          />
        </el-form-item>
        <!-- 学生班级由所属机构自动带出，避免重复选择。 -->
        <el-form-item v-if="isStudent" label="本科导师">
          <el-select v-model="formData.advisorId" placeholder="不限" clearable style="width:100%;">
            <el-option v-for="t in teachers" :key="t.id" :label="t.realName" :value="t.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 批量导入对话框 -->
    <el-dialog v-model="importDialogVisible" title="批量导入用户" width="600px" destroy-on-close @close="closeImportDialog">
      <div v-if="!importResult">
        <el-form :model="importForm" label-width="80px">
          <el-form-item label="导入角色" required>
            <el-radio-group v-model="importForm.roleType" @change="onRoleChange">
              <el-radio label="STUDENT">学生</el-radio>
              <el-radio label="TEACHER">教师</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="选择文件" required>
            <el-upload
              class="upload-demo"
              drag
              :auto-upload="false"
              :on-change="handleFileChange"
              :show-file-list="true"
              accept=".xlsx,.xls"
            >
              <el-icon class="el-icon--upload"><upload /></el-icon>
              <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
              <template #tip>
                <div class="el-upload__tip">仅支持 .xlsx / .xls 格式的Excel文件</div>
              </template>
            </el-upload>
          </el-form-item>
        </el-form>
        <div style="margin-top: 16px; padding: 12px; background: #f5f7fa; border-radius: 4px;">
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px;">
            <p style="font-weight: 600; margin: 0;">Excel模板说明：</p>
            <el-button type="primary" link size="small" @click="handleDownloadTemplate">
              <el-icon><Download /></el-icon> 下载{{ roleLabel }}模板
            </el-button>
          </div>
          <ul style="margin: 0; padding-left: 20px; font-size: 13px; color: #606266;">
            <li>第一行为表头，数据从第二行开始</li>
            <template v-if="importForm.roleType === 'STUDENT'">
              <li>必填列：学号、姓名、性别、手机号、年级、班级、所属专业</li>
            </template>
            <template v-else>
              <li>必填列：工号、姓名、性别、手机号、所属机构</li>
            </template>
            <template v-if="importForm.roleType === 'STUDENT'">
              <li>可选填：邮箱、导师工号（需为系统中已启用的教师）</li>
              <li>所属专业需对应机构管理中的专业名称</li>
            </template>
            <template v-else>
              <li>可选填：邮箱</li>
              <li>所属机构需对应机构管理中的系或专业名称</li>
            </template>
            <li>默认密码：admin123</li>
          </ul>
        </div>
      </div>

      <div v-else>
        <div v-if="importResult.status === 'PROCESSING'" class="import-progress">
          <el-progress type="spinner" :percentage="0" style="width: 60px; height: 60px; margin: 0 auto;" />
          <p style="text-align: center; margin-top: 16px;">正在导入中，请稍候...</p>
        </div>
        <div v-else>
          <div class="import-result-summary">
            <div class="summary-item">
              <span class="label">总条数</span>
              <span class="value">{{ importResult.totalCount }}</span>
            </div>
            <div class="summary-item success">
              <span class="label">成功</span>
              <span class="value">{{ importResult.successCount }}</span>
            </div>
            <div class="summary-item" v-if="importResult.skippedCount > 0">
              <span class="label">跳过</span>
              <span class="value" style="color:#e6a23c;">{{ importResult.skippedCount }}</span>
            </div>
            <div class="summary-item error">
              <span class="label">失败</span>
              <span class="value">{{ importResult.failedCount }}</span>
            </div>
          </div>
          <div v-if="importResult.failedRows && importResult.failedRows.length > 0" style="margin-top: 16px;">
            <p style="font-weight: 600; margin-bottom: 8px;">失败详情：</p>
            <el-table :data="importResult.failedRows" size="small" border>
              <el-table-column prop="rowNumber" label="行号" width="80" />
              <el-table-column prop="reason" label="失败原因" />
            </el-table>
          </div>
        </div>
      </div>

      <template #footer>
        <template v-if="!importResult">
          <el-button @click="importDialogVisible = false">取消</el-button>
          <el-button type="primary" :disabled="!importForm.file" @click="handleImport">开始导入</el-button>
        </template>
        <template v-else>
          <el-button @click="closeImportDialog">关闭</el-button>
        </template>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import { getUserPage, createUser, updateUser, deleteUser, updateUserStatus, updateAdvisor, getUserList, importUsers, getImportResult, downloadTemplate } from '@/api/user'
import { getOrgTree } from '@/api/org'

const loading = ref(false)
const tableData = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增用户')
const formRef = ref(null)
const teachers = ref([])
const isStudent = ref(false)
const allOrgs = ref([])
const orgTreeData = ref([])

const searchForm = reactive({ keyword: '', className: '', grade: '', roleCode: '', status: null, sortField: 'id', sortOrder: 'descending' })
const pagination = reactive({ current: 1, size: 10, total: 0 })

const formData = reactive({ id: null, username: '', password: '', realName: '', roleCodes: [], gender: '男', phone: '', email: '', grade: '', className: '', advisorId: null, orgId: null })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

const roleMap = { STUDENT: '学生', TEACHER: '教师', DEPT_ADMIN: '系管理员', COLLEGE_ADMIN: '学院管理员' }

const importDialogVisible = ref(false)
const importForm = reactive({ roleType: 'STUDENT', file: null })
const importResult = ref(null)
let pollInterval = null

const roleLabel = computed(() => importForm.roleType === 'STUDENT' ? '学生' : '教师')

function onRoleChange() {
  importResult.value = null
}

async function handleDownloadTemplate() {
  try {
    const blob = await downloadTemplate(importForm.roleType)
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = importForm.roleType === 'STUDENT' ? '学生导入模板.xlsx' : '教师导入模板.xlsx'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error('下载模板失败')
  }
}

function handleFileChange(file) {
  importForm.file = file.raw
}

async function handleImport() {
  if (!importForm.file) {
    ElMessage.warning('请选择要导入的文件')
    return
  }
  try {
    const res = await importUsers(importForm.file, importForm.roleType)
    importResult.value = { status: 'PROCESSING' }
    pollImportResult(res.taskId)
  } catch (e) {
    ElMessage.error('上传失败：' + (e?.response?.data?.msg || '未知错误'))
  }
}

function pollImportResult(taskId) {
  let pollingCount = 0
  const maxPolls = 300 // 10分钟超时 (2000ms * 300)
  pollInterval = setInterval(async () => {
    try {
      pollingCount++
      if (pollingCount >= maxPolls) {
        clearInterval(pollInterval)
        pollInterval = null
        ElMessage.error('导入超时，请稍后刷新页面查看结果')
        importResult.value = null
        return
      }
      const res = await getImportResult(taskId)
      importResult.value = res
      if (res.status !== 'PROCESSING') {
        clearInterval(pollInterval)
        pollInterval = null
        if (res.successCount > 0) {
          ElMessage.success(`导入成功，共导入 ${res.successCount} 条数据`)
        }
        if (res.failedCount > 0) {
          ElMessage.warning(`导入完成，有 ${res.failedCount} 条失败，请查看详情`)
        }
      }
    } catch (e) {
      clearInterval(pollInterval)
      pollInterval = null
      ElMessage.error('获取导入结果失败')
    }
  }, 2000)
}

function closeImportDialog() {
  if (pollInterval) {
    clearInterval(pollInterval)
    pollInterval = null
  }
  importDialogVisible.value = false
  importForm.file = null
  importForm.roleType = 'STUDENT'
  importResult.value = null
  loadData()
}

async function loadTeachers() {
  try { teachers.value = await getUserList({ roleType: 'TEACHER' }) } catch (e) { /* silent */ }
}

async function loadOrgs() {
  try {
    const res = await getOrgTree()
    allOrgs.value = res
    orgTreeData.value = buildOrgTreeData(res)
  } catch (e) { /* silent */ }
}

function buildOrgTreeData(nodes, filterByGrade = isStudent.value) {
  const gradePrefix = String(formData.grade || '').trim().slice(-2)

  return (nodes || []).reduce((result, node) => {
    const children = buildOrgTreeData(node.children || [], filterByGrade)
    const isMajor = node.orgType === 'MAJOR'
    const matchesGrade = !gradePrefix || !node.className || node.className.startsWith(gradePrefix)

    // 学生已填写年级时，仅保留该年级的专业/班级机构；父级机构保留用于树形展示。
    if (filterByGrade && isMajor && !matchesGrade) return result
    if (filterByGrade && !isMajor && node.children?.length && children.length === 0) return result

    result.push({
      ...node,
      // 专业机构可能对应多个班级，展示班级后缀避免出现同名选项。
      displayName: isMajor && node.className
        ? `${node.name}（${node.className}班）`
        : node.name,
      children
    })
    return result
  }, [])
}
function flattenOrg(nodes, list = []) {
  for (const node of nodes) {
    list.push(node)
    if (node.children) flattenOrg(node.children, list)
  }
  return list
}

function buildOrgName(orgId, allOrgs) {
  if (!orgId) return ''
  const flat = flattenOrg(allOrgs)
  const node = flat.find(o => o.id === orgId)
  if (!node) return ''
  // 构建完整路径
  const parts = []
  function findPath(nodes, targetId, currentPath) {
    for (const n of nodes) {
      const path = [...currentPath, n.name]
      if (n.id === targetId) {
        parts.push(path.join(' / '))
        return true
      }
      if (findPath(n.children || [], targetId, path)) {
        // if children also matched, we already captured it above
      }
    }
    return false
  }
  findPath(allOrgs, orgId, [])
  return parts.join(' / ') || node.name
}

// 所属机构已经对应具体班级，学生选择机构后自动写入班级字段。
function syncStudentClassName() {
  if (!isStudent.value || !formData.orgId) {
    if (!isStudent.value) formData.className = ''
    return
  }
  const org = flattenOrg(allOrgs.value).find(item => item.id === formData.orgId)
  if (org?.orgType === 'MAJOR' && org.className) {
    formData.className = org.className
  }
}

// 角色切换后同步显示学生专属字段和机构标签。
watch(() => formData.roleCodes, (roles) => {
  const roleList = Array.isArray(roles) ? roles : String(roles || '').split(',')
  isStudent.value = roleList.includes('STUDENT')
  orgTreeData.value = buildOrgTreeData(allOrgs.value)
  if (isStudent.value && !formData.id) syncStudentClassName()
}, { deep: true })

// 年级变化后同步过滤所属机构，只展示对应年级的专业/班级。
watch(() => formData.grade, () => {
  orgTreeData.value = buildOrgTreeData(allOrgs.value)
})

// 监听 orgId 变化自动刷新班级选项
watch(() => formData.orgId, (newVal, oldVal) => {
  if (newVal === oldVal) return
  syncStudentClassName()
})

async function loadData() {
  loading.value = true
  try {
    await Promise.all([loadTeachers(), loadOrgs()])
    const res = await getUserPage({ ...searchForm, current: pagination.current, size: pagination.size })
    tableData.value = (res.records || []).map(u => {
      const row = { ...u }
      // 加载导师姓名
      if (u.advisorId) {
        const advisor = teachers.value.find(t => t.id === u.advisorId)
        row._advisorName = advisor ? advisor.realName : '-'
      } else {
        row._advisorName = ''
      }
      // 加载机构名称
      row.orgName = buildOrgName(u.orgId, allOrgs.value)
      return row
    })
    pagination.total = res.total || 0
  } catch (e) { /* silent */ } finally { loading.value = false }
}

function handleSearch() {
  pagination.current = 1
  loadData()
}

function resetSearch() {
  Object.assign(searchForm, { keyword: '', className: '', grade: '', roleCode: '', status: null, sortField: 'id', sortOrder: 'descending' })
  pagination.current = 1
  loadData()
}

function handleSizeChange(size) {
  pagination.size = size
  pagination.current = 1
  loadData()
}

function handleCurrentChange(val) {
  pagination.current = val
  loadData()
}

function handleAdd() {
  dialogTitle.value = '新增用户'
  Object.assign(formData, { id: null, username: '', password: '', realName: '', roleCodes: [], gender: '男', phone: '', email: '', grade: '', className: '', advisorId: null, orgId: null })
  isStudent.value = false
  loadTeachers()
  orgTreeData.value = buildOrgTreeData(allOrgs.value)
  dialogVisible.value = true
}

function handleEdit(row) {
  dialogTitle.value = '编辑用户'
  const roles = (row.roleCodes || '').split(',')
  isStudent.value = roles.includes('STUDENT')
  Object.assign(formData, {
    id: row.id, username: row.username, password: '', realName: row.realName,
    roleCodes: roles.filter(Boolean),
    gender: row.gender, phone: row.phone, email: row.email, grade: row.grade,
    className: row.className || '', advisorId: row.advisorId || null, orgId: row.orgId || null
  })
  loadTeachers()
  orgTreeData.value = buildOrgTreeData(allOrgs.value)
  dialogVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  try {
    formData.roleCodes = Array.isArray(formData.roleCodes) ? formData.roleCodes.join(',') : formData.roleCodes
    if (formData.id) {
      const { advisorId, ...userData } = formData
      await updateUser(userData)
      if (isStudent.value) {
        await updateAdvisor(formData.id, formData.advisorId || null)
      }
      ElMessage.success('更新成功')
    } else {
      await createUser(formData)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) { /* silent */ }
}

async function toggleStatus(row) {
  try {
    await updateUserStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success('操作成功')
    loadData()
  } catch (e) { /* silent */ }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除用户 "${row.realName}" 吗？`, '提示', { type: 'warning' })
  try {
    await deleteUser(row.id)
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
.search-form {
  margin-bottom: 16px;
}
.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
.import-result-summary {
  display: flex;
  gap: 24px;
}
.summary-item {
  text-align: center;
  padding: 12px 24px;
  background: #f5f7fa;
  border-radius: 8px;
  .label {
    display: block;
    font-size: 13px;
    color: #909399;
    margin-bottom: 4px;
  }
  .value {
    font-size: 24px;
    font-weight: 700;
    color: #606266;
  }
  &.success .value {
    color: #67c23a;
  }
  &.error .value {
    color: #f56c6c;
  }
}
.import-progress {
  padding: 40px 0;
}
</style>
