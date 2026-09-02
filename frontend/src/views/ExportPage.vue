<template>
  <el-card shadow="never">
    <template #header><span>数据导出</span></template>
    <el-alert type="info" :closable="false" show-icon class="scope-tip">
      <template #title>{{ scopeTip }} 点击报表即可导出全部可见数据。</template>
    </el-alert>

    <el-row :gutter="20">
      <el-col :span="8" v-for="item in visibleItems" :key="item.key">
        <el-card shadow="hover" class="export-card" @click="handleExport(item.key)">
          <el-icon :size="36" color="#409eff"><Download /></el-icon>
          <h3>{{ item.label }}</h3>
          <p>{{ item.desc }}</p>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="progressDialogVisible" title="导出各系选题进度" width="420px" :close-on-click-modal="false">
      <el-radio-group v-model="progressCurrentOnly" class="progress-options">
        <el-radio :label="false">全部历史年级</el-radio>
        <el-radio :label="true">当前正在进行毕业选题的年级</el-radio>
      </el-radio-group>
      <template #footer>
        <el-button @click="progressDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmProgressExport">导出</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import request from '@/api/request'

const userStore = useUserStore()
const progressDialogVisible = ref(false)
const progressCurrentOnly = ref(false)
const exportItems = [
  { key: 'qualification', label: '导师资格申报汇总', desc: '导出全部资格申报、审核状态和本系审核明细', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'topic', label: '课题申报汇总', desc: '导出全部课题申报、审核状态和录取情况', roles: ['TEACHER', 'DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'selection', label: '选题结果汇总', desc: '导出全部当前最终有效选题结果', roles: ['TEACHER', 'DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'assignment', label: '导师分配汇总', desc: '导出全部当前有效导师分配结果', roles: ['TEACHER', 'DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'teacher-statistics', label: '教师指导情况统计', desc: '导出资格、课题、指导人数和总体剩余名额', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] },
  { key: 'dept-progress', label: '各系选题进度统计', desc: '可选择导出全部历史年级或当前进行中年级', roles: ['COLLEGE_ADMIN'] },
  { key: 'enterprise-topic', label: '校企协同课题统计', desc: '导出全部校企课题及全局录取状态', roles: ['DEPT_ADMIN', 'COLLEGE_ADMIN'] }
]
const visibleItems = computed(() => exportItems.filter(item => item.roles.includes(userStore.userType)))
const scopeTip = computed(() => {
  if (userStore.userType === 'TEACHER') return '教师仅导出本人课题及本人最终指导学生的数据。'
  if (userStore.userType === 'DEPT_ADMIN') return '系管理员自动导出本系专业审核范围及本系学生最终分配数据。'
  return '学院管理员自动导出全院数据。'
})

async function errorMessage (error) {
  const blob = error.response?.data
  if (blob instanceof Blob) {
    try { return JSON.parse(await blob.text()).message || '导出失败' } catch { return '导出失败' }
  }
  return error.message || '导出失败'
}
async function download (type, params = {}) {
  try {
    const response = await request({ url: `/export/${type}`, method: 'get', params, responseType: 'blob', rawResponse: true, skipErrorMessage: true })
    const url = URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = url
    const match = response.headers?.['content-disposition']?.match(/filename\*=utf-8''(.+)$/)
    link.download = match ? decodeURIComponent(match[1]) : `${type}_export.xlsx`
    document.body.appendChild(link); link.click(); document.body.removeChild(link); URL.revokeObjectURL(url)
    ElMessage.success(response.headers?.['x-export-empty'] === 'true' ? '暂无符合条件的数据，已下载空表头文件' : '导出成功')
  } catch (error) { ElMessage.error(await errorMessage(error)) }
}
function handleExport (type) {
  if (type === 'dept-progress') { progressCurrentOnly.value = false; progressDialogVisible.value = true; return }
  download(type)
}
function confirmProgressExport () {
  progressDialogVisible.value = false
  download('dept-progress', { currentOnly: progressCurrentOnly.value })
}
</script>

<style scoped lang="scss">
.scope-tip { margin-bottom: 20px; }
.progress-options { display: flex; flex-direction: column; gap: 16px; }
.export-card { text-align: center; cursor: pointer; transition: transform .2s; margin-bottom: 4px;
  &:hover { transform: translateY(-4px); }
  :deep(.el-card__body) { padding: 24px 16px; }
  h3 { margin-top: 12px; font-size: 15px; color: #303133; }
  p { margin-top: 8px; font-size: 12px; color: #909399; line-height: 1.5; }
}
</style>
