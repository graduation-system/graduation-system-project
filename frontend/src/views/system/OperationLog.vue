<template>
  <el-card shadow="never">
    <template #header><span>操作日志</span></template>

    <el-form :inline="true" :model="searchForm" class="search-form">
      <el-form-item label="操作人">
        <el-input v-model="searchForm.userName" placeholder="姓名" clearable />
      </el-form-item>
      <el-form-item label="操作类型">
        <el-select v-model="searchForm.operationType" placeholder="全部" clearable style="width: 160px;">
          <el-option label="志愿选择" value="志愿选择" />
          <el-option label="确认录取" value="确认录取" />
          <el-option label="拒绝录取" value="拒绝录取" />
          <el-option label="手动分配" value="手动分配" />
          <el-option label="课题提交" value="课题提交" />
          <el-option label="课题审核" value="课题审核" />
          <el-option label="课题删除" value="课题删除" />
          <el-option label="教师资格提交" value="教师资格提交" />
          <el-option label="教师资格审核" value="教师资格审核" />
          <el-option label="数据导出" value="数据导出" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="userName" label="操作人" width="120" />
      <el-table-column prop="operationType" label="操作类型" width="140" />
      <el-table-column prop="operationDesc" label="操作描述" min-width="260" show-overflow-tooltip />
      <el-table-column prop="targetType" label="目标类型" width="170" />
      <el-table-column prop="targetId" label="目标 ID" width="100" />
      <el-table-column prop="ipAddress" label="IP 地址" width="140" />
      <el-table-column prop="createTime" label="操作时间" width="180" />
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="pagination.current"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="loadData"
      />
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getOperationLogPage } from '@/api/operationLog'

const loading = ref(false)
const tableData = ref([])
const searchForm = reactive({ userName: '', operationType: '' })
const pagination = reactive({ current: 1, size: 10, total: 0 })

async function loadData() {
  loading.value = true
  try {
    const res = await getOperationLogPage({ ...searchForm, ...pagination })
    tableData.value = res.records || []
    pagination.total = res.total || 0
  } catch (e) { /* silent */ } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.current = 1
  loadData()
}

function resetSearch() {
  searchForm.userName = ''
  searchForm.operationType = ''
  pagination.current = 1
  loadData()
}

function handleSizeChange() {
  pagination.current = 1
  loadData()
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.search-form {
  margin-bottom: 16px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
