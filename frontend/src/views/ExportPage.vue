<template>
  <el-card shadow="never">
    <template #header><span>数据导出</span></template>

    <!-- 筛选条件 -->
    <el-form :inline="true" :model="filters" class="filter-bar" v-if="showFilters">
      <el-form-item label="系/专业" v-if="filtersShowDept">
        <el-select v-model="filters.deptCode" placeholder="全部" clearable style="width:180px;">
          <el-option v-for="d in depts" :key="d.id" :label="d.name" :value="d.code" />
        </el-select>
      </el-form-item>
      <el-form-item label="年级" v-if="filtersShowGrade">
        <el-select v-model="filters.grade" placeholder="全部" clearable style="width:120px;">
          <el-option label="2020级" value="2020" />
          <el-option label="2021级" value="2021" />
          <el-option label="2022级" value="2022" />
          <el-option label="2023级" value="2023" />
          <el-option label="2024级" value="2024" />
          <el-option label="2025级" value="2025" />
          <el-option label="2026级" value="2026" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadDepts" v-if="!deptsLoaded">加载筛选</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="20">
      <el-col :span="8" v-for="item in visibleItems" :key="item.key">
        <el-card shadow="hover" class="export-card" @click="handleExport(item.key)">
          <el-icon :size="36" color="#409eff"><Download /></el-icon>
          <h3>{{ item.label }}</h3>
          <p>{{ item.desc }}</p>
        </el-card>
      </el-col>
    </el-row>
  </el-card>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import request from '@/api/request'
import { getDepts } from '@/api/org'

const userStore = useUserStore()
const filters = ref({ deptCode: '', grade: '' })
const depts = ref([])
const deptsLoaded = ref(false)

const filtersShowDept = computed(() => {
  const t = userStore.userType
  return t === 'COLLEGE_ADMIN' || t === 'DEPT_ADMIN' || t === 'TEACHER'
})
const filtersShowGrade = computed(() => {
  const t = userStore.userType
  return t === 'COLLEGE_ADMIN' || t === 'DEPT_ADMIN' || t === 'TEACHER'
})

async function loadDepts() {
  try {
    depts.value = await getDepts()
    deptsLoaded.value = true
  } catch (e) { /* silent */ }
}

const exportItems = [
  // 系管理员、学院管理员
  { key: 'qualification', label: '导师资格申报汇总', desc: '教师姓名、工号、申报专业、审核状态', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'topic', label: '课题申报汇总', desc: '课题编号、名称、教师、所属专业、类型', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'selection', label: '选题结果汇总', desc: '学号、姓名、年级、专业、课题、导师', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'assignment', label: '导师分配汇总', desc: '学号、姓名、专业、课题、导师、阶段', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'teacher-statistics', label: '教师指导情况统计', desc: '教师姓名、工号、指导课题数、已选人数、剩余名额', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'dept-progress', label: '各系选题进度统计', desc: '系名称、专业、学生总数、已选题人数、完成率', roles: ['COLLEGE_ADMIN'] },
  { key: 'enterprise-topic', label: '校企协同课题统计', desc: '课题名称、教师、企业名称、学生、专业', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  // 教师
  { key: 'topic', label: '我的课题汇总', desc: '本人课题编号、名称、类型、审核状态', roles: ['TEACHER'] },
  { key: 'selection', label: '我的选题结果', desc: '本人课题的选题结果', roles: ['TEACHER'] },
  { key: 'assignment', label: '我的分配汇总', desc: '本人指导的分配情况', roles: ['TEACHER'] },
]

const visibleItems = computed(() => {
  const type = userStore.userType
  return exportItems.filter(item => item.roles.includes(type))
})

async function handleExport(type) {
  try {
    const params = {}
    if (filters.value.deptCode) params.deptCode = filters.value.deptCode
    if (filters.value.grade) params.grade = filters.value.grade

    const res = await request({
      url: `/export/${type}`,
      method: 'get',
      params,
      responseType: 'blob'
    })
    const url = window.URL.createObjectURL(new Blob([res]))
    const link = document.createElement('a')
    link.href = url
    const disposition = res.headers?.['content-disposition']
    let filename = `${type}_export.xlsx`
    if (disposition) {
      const match = disposition.match(/filename\*=utf-8''(.+)$/);
      if (match) {
        filename = decodeURIComponent(match[1])
      }
    }
    link.setAttribute('download', filename)
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e) {
    console.error('export error:', e)
    ElMessage.error('导出失败: ' + (e.message || '未知错误'))
  }
}

onMounted(() => {
  if (filtersShowDept.value || filtersShowGrade.value) {
    loadDepts()
  }
})
</script>

<style scoped lang="scss">
.filter-bar {
  margin-bottom: 20px;
}

.export-card {
  text-align: center;
  cursor: pointer;
  transition: transform 0.2s;
  margin-bottom: 4px;

  &:hover {
    transform: translateY(-4px);
  }

  :deep(.el-card__body) {
    padding: 24px 16px;
  }

  h3 {
    margin-top: 12px;
    font-size: 15px;
    color: #303133;
  }

  p {
    margin-top: 8px;
    font-size: 12px;
    color: #909399;
    line-height: 1.5;
  }
}
</style>
