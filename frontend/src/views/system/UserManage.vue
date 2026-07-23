<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>用户管理</span>
        <el-button type="primary" @click="handleAdd">新增用户</el-button>
      </div>
    </template>

    <!-- 搜索栏 -->
    <el-form :inline="true" :model="searchForm" class="search-form">
      <el-form-item label="关键词">
        <el-input v-model="searchForm.keyword" placeholder="用户名/姓名" clearable />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </el-form-item>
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
            <el-checkbox label="STUDENT" value="STUDENT" />
            <el-checkbox label="TEACHER" value="TEACHER" />
            <el-checkbox label="DEPT_ADMIN" value="DEPT_ADMIN" />
            <el-checkbox label="COLLEGE_ADMIN" value="COLLEGE_ADMIN" />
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
            :props="{ label: 'name', value: 'id', children: 'children' }"
            check-strictly
            placeholder="请选择所属机构"
            clearable
            style="width:100%;"
          />
        </el-form-item>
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
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUserPage, createUser, updateUser, deleteUser, updateUserStatus, updateAdvisor, getUserList } from '@/api/user'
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

const searchForm = reactive({ keyword: '' })
const pagination = reactive({ current: 1, size: 10, total: 0 })

const formData = reactive({ id: null, username: '', password: '', realName: '', roleCodes: [], gender: '男', phone: '', email: '', grade: '', advisorId: null, orgId: null })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

const roleMap = { STUDENT: '学生', TEACHER: '教师', DEPT_ADMIN: '系管理员', COLLEGE_ADMIN: '学院管理员' }

async function loadTeachers() {
  try { teachers.value = await getUserList({ roleType: 'TEACHER' }) } catch (e) { /* silent */ }
}

async function loadOrgs() {
  try {
    const res = await getOrgTree()
    allOrgs.value = res
    orgTreeData.value = res
  } catch (e) { /* silent */ }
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

async function loadData() {
  loading.value = true
  try {
    await Promise.all([loadTeachers(), loadOrgs()])
    const res = await getUserPage({ ...searchForm, ...pagination })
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

function resetSearch() {
  searchForm.keyword = ''
  pagination.current = 1
  loadData()
}

function handleSizeChange() {
  pagination.current = 1
  loadData()
}

function handleCurrentChange(val) {
  pagination.current = val
  loadData()
}

function handleAdd() {
  dialogTitle.value = '新增用户'
  Object.assign(formData, { id: null, username: '', password: '', realName: '', roleCodes: [], gender: '男', phone: '', email: '', grade: '', advisorId: null, orgId: null })
  isStudent.value = false
  loadTeachers()
  orgTreeData.value = allOrgs.value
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
    advisorId: row.advisorId || null, orgId: row.orgId || null
  })
  loadTeachers()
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
</style>
