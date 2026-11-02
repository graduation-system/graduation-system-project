<template>
  <el-card shadow="never">
    <template #header>
      <div class="card-header">
        <span>组织架构管理</span>
        <el-button type="primary" @click="handleAdd">新增机构</el-button>
      </div>
    </template>

    <el-form :inline="true" :model="searchForm" class="search-form" @submit.prevent>
      <el-form-item label="名称"><el-input v-model="searchForm.keyword" placeholder="机构名称" clearable /></el-form-item>
      <el-form-item label="类型"><el-select v-model="searchForm.orgType" placeholder="全部" clearable style="width: 120px"><el-option label="学院" value="COLLEGE" /><el-option label="系" value="DEPT" /><el-option label="专业" value="MAJOR" /></el-select></el-form-item>
      <el-form-item><el-button type="primary" @click="handleSearch">查询</el-button><el-button @click="resetSearch">重置</el-button></el-form-item>
    </el-form>

    <el-table :data="tableData" border v-loading="loading" row-key="id">
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="orgType" label="类型" width="100">
        <template #default="{ row }">
          {{ typeMap[row.orgType] || row.orgType }}
        </template>
      </el-table-column>
      <el-table-column prop="className" label="班级" width="110">
        <template #default="{ row }">{{ row.className || '-' }}</template>
      </el-table-column>
      <el-table-column prop="code" label="编码" width="140" />
      <el-table-column prop="sortOrder" label="排序" width="80" />
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
          <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pagination-wrap">
      <el-pagination :current-page="pagination.current" :page-size="pagination.size" :total="pagination.total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next, jumper" @size-change="handleSizeChange" @current-change="handleCurrentChange" />
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="450px" destroy-on-close>
      <el-form ref="formRef" :model="formData" :rules="rules" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="formData.name" />
        </el-form-item>
        <el-form-item label="类型" prop="orgType">
          <el-select v-model="formData.orgType" :disabled="!!formData.id" style="width: 100%;" @change="onTypeChange">
            <el-option label="学院" value="COLLEGE" />
            <el-option label="系" value="DEPT" />
            <el-option label="专业" value="MAJOR" />
          </el-select>
        </el-form-item>
        <el-form-item label="父机构" v-if="formData.orgType !== 'COLLEGE'">
          <el-tree-select
            v-model="formData.parentId"
            :data="parentTreeData"
            :props="{ label: 'name', value: 'id', children: 'children', disabled: 'disabled' }"
            check-strictly
            placeholder="请选择"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item v-if="formData.orgType === 'MAJOR'" label="班级">
          <el-input v-model="formData.className" placeholder="如: 2401" maxlength="50" />
        </el-form-item>
        <el-form-item label="编码">
          <el-input
            :model-value="formData.code"
            disabled
            placeholder="创建后由系统自动生成"
          />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="formData.sortOrder" :min="0" />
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
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrgTree, getOrgPage, createOrg, updateOrg, deleteOrg } from '@/api/org'

const loading = ref(false)
const tableData = ref([])
const treeData = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增机构')
const formRef = ref(null)
const searchForm = reactive({ keyword: '', orgType: '' })
const pagination = reactive({ current: 1, size: 10, total: 0 })

const formData = reactive({ id: null, name: '', orgType: 'DEPT', className: '', parentId: null, code: '', sortOrder: 0 })

const rules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  orgType: [{ required: true, message: '请选择类型', trigger: 'change' }]
}

const typeMap = { COLLEGE: '学院', DEPT: '系', MAJOR: '专业' }

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function flattenTree(nodes, list = []) {
  for (const node of nodes) {
    list.push(node)
    if (node.children) flattenTree(node.children, list)
  }
  return list
}

// 由扁平机构列表构建树结构（依据 parentId 关联父子关系）
function buildTree(list) {
  const nodeMap = new Map()
  const roots = []
  list.forEach(o => nodeMap.set(o.id, { ...o, children: [] }))
  list.forEach(o => {
    const node = nodeMap.get(o.id)
    if (o.parentId && nodeMap.has(o.parentId)) {
      nodeMap.get(o.parentId).children.push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}

// 根据当前选择的机构类型，筛选可作为“父机构”的候选列表
//  - 学院(COLLEGE)：无上级，父机构选择器隐藏
//  - 系(DEPT)：父机构只能是“院”层级(COLLEGE)
//  - 专业(MAJOR)：父机构只能是“系”层级(DEPT)，院仅作分组展示且不可选；
//                  系下面的“专业”节点展示出来但置灰禁用，避免被误选为父机构
const parentTreeData = computed(() => {
  const all = treeData.value || []
  if (formData.orgType === 'COLLEGE') return []
  if (formData.orgType === 'DEPT') {
    return buildTree(all)
      .filter(n => n.orgType === 'COLLEGE')
      .map(n => { const { children, ...rest } = n; return rest })
  }
  if (formData.orgType === 'MAJOR') {
    return buildTree(all)
      .filter(n => n.orgType === 'COLLEGE')
      .map(college => ({
        ...college,
        disabled: true,
        children: (college.children || [])
          .filter(c => c.orgType === 'DEPT')
          .map(dept => ({
            ...dept,
            children: (dept.children || [])
              .filter(m => m.orgType === 'MAJOR')
              .map(m => ({ ...m, disabled: true }))
          }))
      }))
      .filter(college => (college.children || []).length > 0)
  }
  return all
})

// 切换机构类型后，之前选择的父机构可能已不符合层级要求，清空重选
function onTypeChange() {
  formData.parentId = null
}

async function loadData() {
  loading.value = true
  try {
    const [page, tree] = await Promise.all([
      getOrgPage({ ...searchForm, current: pagination.current, size: pagination.size }),
      getOrgTree()
    ])
    tableData.value = page.records || []
    pagination.total = page.total || 0
    treeData.value = tree || []
  } catch (e) { /* 请求错误已由拦截器提示 */ } finally { loading.value = false }
}

function handleSearch() {
  pagination.current = 1
  loadData()
}

function resetSearch() {
  Object.assign(searchForm, { keyword: '', orgType: '' })
  pagination.current = 1
  loadData()
}

function handleSizeChange(size) {
  pagination.size = size
  pagination.current = 1
  loadData()
}

function handleCurrentChange(current) {
  pagination.current = current
  loadData()
}

function handleAdd() {
  dialogTitle.value = '新增机构'
  Object.assign(formData, { id: null, name: '', orgType: 'DEPT', className: '', parentId: null, code: '', sortOrder: 0 })
  dialogVisible.value = true
}

function handleEdit(row) {
  dialogTitle.value = '编辑机构'
  Object.assign(formData, {
    id: row.id, name: row.name, orgType: row.orgType, className: row.className || '',
    parentId: row.parentId, code: row.code, sortOrder: row.sortOrder
  })
  dialogVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  try {
    if (formData.orgType !== 'MAJOR') formData.className = ''
    if (formData.id) await updateOrg(formData)
    else await createOrg(formData)
    ElMessage.success('操作成功')
    dialogVisible.value = false
    loadData()
  } catch (e) { /* silent */ }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除 "${row.name}" 吗？`, '提示', { type: 'warning' })
  try {
    await deleteOrg(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) { /* silent */ }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.search-form { margin-bottom: 16px; }
.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  font-size: 16px;
}
</style>
