<template>
<div>
  <el-card shadow="never">
    <template #header><div class="card-header"><span>资质审核</span><div class="search-bar"><el-input v-model="query.keyword" clearable placeholder="教师姓名或工号" style="width:180px" @keyup.enter="handleSearch" /><el-select v-model="query.status" placeholder="全部状态" clearable style="width:120px" @change="handleSearch"><el-option label="待审核" :value="0" /><el-option label="通过" :value="1" /><el-option label="不通过" :value="2" /></el-select><el-button type="primary" @click="handleSearch">查询</el-button><el-button @click="resetSearch">重置</el-button></div></div></template>
    <el-table :data="tableData" stripe border v-loading="loading">
      <el-table-column prop="teacherName" label="教师姓名" width="100" /><el-table-column prop="teacherNo" label="工号" width="100" /><el-table-column label="申报专业" width="180"><template #default="{ row }"><div class="major-tags"><el-tag v-for="major in String(row.majorNames || '').split(',').filter(Boolean)" :key="major" size="small" type="info">{{ major }}</el-tag></div></template></el-table-column><el-table-column prop="researchDirection" label="研究方向" show-overflow-tooltip /><el-table-column label="指导情况" width="100"><template #default="{ row }"><el-button link type="primary" @click="openTextView('指导情况', row.guidanceHistory)">查看</el-button></template></el-table-column><el-table-column label="科研成果" width="100"><template #default="{ row }"><el-button link type="primary" @click="openTextView('科研成果', row.researchAchievements)">查看</el-button></template></el-table-column>
      <el-table-column label="附件" width="140"><template #default="{ row }"><div v-if="getAttachmentList(row.attachmentPath).length > 0" class="attachment-list"><div v-for="(file, idx) in getAttachmentList(row.attachmentPath)" :key="idx" class="attachment-item"><span class="file-name">{{ file.name }}</span><div class="attachment-actions"><el-tooltip content="预览"><el-button type="primary" :icon="View" circle size="small" @click="handlePreview(file.path)" /></el-tooltip><el-tooltip content="下载"><el-button type="success" :icon="Download" circle size="small" @click="handleDownload(file.path)" /></el-tooltip></div></div></div><span v-else class="empty">无</span></template></el-table-column>
      <el-table-column prop="status" label="状态" width="90"><template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag></template></el-table-column><el-table-column prop="rejectReason" label="驳回原因" show-overflow-tooltip />
      <el-table-column label="示例文件" width="96"><template #default="{ row }"><el-button v-if="row.rejectAttachmentPath" type="primary" link @click="handlePreview(row.rejectAttachmentPath)">查看</el-button><span v-else class="empty">无</span></template></el-table-column>
      <el-table-column label="操作" width="220" fixed="right"><template #default="{ row }"><div v-for="review in (row.reviewItems || [])" :key="review.id" style="white-space:nowrap"><span style="font-size:12px;margin-right:6px">{{ review.majorName }}</span><el-button v-if="review.status === 0" type="primary" link @click="handleReview(row, 1, review.majorId)">通过</el-button><el-button v-if="review.status === 0" type="danger" link @click="handleReview(row, 2, review.majorId)">不通过</el-button><el-tag v-else :type="statusType(review.status)" size="small">{{ statusText(review.status) }}</el-tag></div><span v-if="!(row.reviewItems || []).length" class="empty">无可审核专业</span></template></el-table-column>
    </el-table>
    <div class="pagination"><el-pagination v-model:current-page="query.current" v-model:page-size="query.size" :page-sizes="[10,20,50,100]" :total="total" layout="total, sizes, prev, pager, next, jumper" @current-change="loadData" @size-change="handleSizeChange" /></div>
  </el-card>
  <el-dialog v-model="reviewVisible" title="资质审核" width="460px"><el-form :model="reviewForm" label-width="80px"><el-form-item label="审核结果"><el-tag :type="reviewForm.status === 1 ? 'success' : 'danger'">{{ reviewForm.status === 1 ? '通过' : '不通过' }}</el-tag></el-form-item><template v-if="reviewForm.status === 2"><el-form-item label="驳回原因"><el-input v-model="reviewForm.reason" type="textarea" :rows="3" placeholder="请填写驳回原因" /></el-form-item><el-form-item label="示例文件"><el-upload action="/api/qualification/upload-review-attachment" :headers="uploadHeaders" :show-file-list="false" accept=".pdf,.doc,.docx,.xls,.xlsx" :before-upload="beforeUpload" :on-success="handleUploadSuccess"><el-button>上传示例文件</el-button></el-upload><span v-if="reviewForm.rejectAttachmentPath" class="uploaded">已上传</span></el-form-item></template></el-form><template #footer><el-button @click="reviewVisible=false">取消</el-button><el-button type="primary" @click="submitReview">确定</el-button></template></el-dialog>
  <el-dialog v-model="textViewVisible" :title="textViewTitle" width="620px"><div class="text-content">{{ textViewContent || '暂无内容' }}</div></el-dialog>
  <FilePreviewDialog v-model="previewVisible" :file-path="previewFilePath" />
</div>
</template>
<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, View } from '@element-plus/icons-vue'
import { getQualificationPage, reviewQualification } from '@/api/qualification'
import FilePreviewDialog from '@/components/FilePreviewDialog.vue'
import request from '@/api/request'
const loading=ref(false), tableData=ref([]), total=ref(0), reviewVisible=ref(false), previewVisible=ref(false), previewFilePath=ref(''), textViewVisible=ref(false), textViewTitle=ref(''), textViewContent=ref('')
const query=reactive({current:1,size:10,status:null,keyword:''}); const reviewForm=reactive({id:null,status:1,reason:'',rejectAttachmentPath:'',majorId:null,majorName:''})
const uploadHeaders=computed(()=>{const token=localStorage.getItem('token');return token?{Authorization:`Bearer ${token}`}:{}})
function statusType(s) { return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info', 4: 'warning' }[s] || 'info' }
function statusText(s) { return { 0: '待审核', 1: '通过', 2: '不通过', 3: '已撤销', 4: '部分通过' }[s] || '未知' }
function getAttachmentList(path) {
  if (!path) return []
  try {
    const arr = JSON.parse(path)
    return Array.isArray(arr) ? arr.map(f => ({ name: f.originalName || f.name || '未知文件', path: f.path || f })) : []
  } catch (e) {
    if (path.startsWith('/')) return [{ name: path.split('/').pop() || '附件', path: path }]
    return []
  }
}
async function loadData(){loading.value=true;try{const res=await getQualificationPage(query);tableData.value=res.records||[];total.value=res.total||0}finally{loading.value=false}}
function handleSearch(){query.current=1;loadData()} function resetSearch(){query.status=null;query.keyword='';handleSearch()} function handleSizeChange(){query.current=1;loadData()} function handleReview(row,status,majorId){Object.assign(reviewForm,{id:row.id,status,reason:'',rejectAttachmentPath:'',majorId});reviewVisible.value=true} function openTextView(title, content){textViewTitle.value=title;textViewContent.value=content||'';textViewVisible.value=true} function handlePreview(path){previewFilePath.value=path;previewVisible.value=true}
function handleDownload(path){request({url:path,method:'get',responseType:'blob'}).then(blob=>{const u=URL.createObjectURL(blob),a=document.createElement('a');a.href=u;a.download=path.split('/').pop()||'附件';a.click();URL.revokeObjectURL(u)})}
function beforeUpload(file){if(file.size>10*1024*1024){ElMessage.error('文件不能超过10MB');return false}return true} function handleUploadSuccess(res){if(res.code===200){reviewForm.rejectAttachmentPath=res.data;ElMessage.success('示例文件上传成功')}else ElMessage.error(res.msg||'上传失败')}
async function submitReview(){if(reviewForm.status===2&&!reviewForm.reason.trim())return ElMessage.warning('请填写驳回原因');await reviewQualification(reviewForm.id,reviewForm.status,reviewForm.reason,reviewForm.rejectAttachmentPath,reviewForm.majorId);ElMessage.success('审核成功');reviewVisible.value=false;loadData()}
onMounted(loadData)
</script><style scoped lang="scss">.card-header{display:flex;justify-content:space-between;align-items:center;font-weight:600;font-size:16px}.search-bar{display:flex;align-items:center;gap:10px}.pagination{display:flex;justify-content:flex-end;margin-top:16px}.attachment-list{display:flex;flex-direction:column;gap:4px}.attachment-item{display:flex;align-items:center;gap:8px}.file-name{font-size:12px;color:#606266;flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.attachment-actions{display:flex;gap:4px}.attachment-actions :deep(.el-button){margin:0}.major-tags{display:flex;flex-wrap:wrap;gap:4px}.text-content{white-space:pre-wrap;line-height:1.8;max-height:420px;overflow:auto}.empty{color:#c0c4cc}.uploaded{margin-left:10px;color:#67c23a;font-size:12px}</style>