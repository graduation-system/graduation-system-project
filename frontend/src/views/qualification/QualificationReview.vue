<template>
<div>
  <el-card shadow="never">
    <template #header><div class="card-header"><div class="header-left"><span>资质审核</span><el-button type="success" size="small" :disabled="batchItems.length===0" @click="openBatch(1)">批量通过</el-button><el-button type="danger" size="small" :disabled="batchItems.length===0" @click="openBatch(2)">批量不通过</el-button><span v-if="selectedRows.length" class="selected-tip">已选 {{selectedRows.length}} 条 / {{batchItems.length}} 个待审专业</span></div><div class="search-bar"><el-input v-model="query.keyword" clearable placeholder="教师姓名或工号" style="width:180px" @keyup.enter="handleSearch" /><el-select v-model="query.status" placeholder="全部状态" clearable style="width:120px" @change="handleSearch"><el-option label="待审核" :value="0" /><el-option label="通过" :value="1" /><el-option label="不通过" :value="2" /></el-select><el-button type="primary" @click="handleSearch">查询</el-button><el-button @click="resetSearch">重置</el-button></div></div></template>
    <el-table ref="tableRef" :data="tableData" stripe border v-loading="loading" @selection-change="onSelectionChange"><el-table-column type="selection" width="50" />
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
  <el-dialog v-model="batchVisible" :title="batchForm.status===1?'批量通过':'批量不通过'" width="560px">
    <el-alert :title="'本次将审核 ' + checkedKeys.length + ' / ' + batchItems.length + ' 个待审核专业（可取消勾选不想审核的系或专业）'" type="info" :closable="false" show-icon style="margin-bottom:14px" />
    <div style="display:flex;align-items:center;gap:14px;margin-bottom:12px"><el-button link type="primary" size="small" @click="toggleAllCheck(true)">全选</el-button><el-button link size="small" @click="toggleAllCheck(false)">清空</el-button></div>
    <el-checkbox-group v-model="checkedKeys" class="batch-major-list">
      <div v-for="g in batchGroups" :key="g.dept" class="batch-group">
        <div class="batch-group-title">{{ deptLabel(g.dept) }}</div>
        <el-checkbox v-for="it in g.items" :key="it.key" :value="it.key" class="batch-major-item">{{ it.owner }} — {{ it.majorName }}</el-checkbox>
      </div>
    </el-checkbox-group>
    <el-form :model="batchForm" label-width="80px" style="margin-top:12px">
      <template v-if="batchForm.status===2">
        <el-form-item label="驳回原因"><el-input v-model="batchForm.reason" type="textarea" :rows="3" placeholder="请填写驳回原因（整批共用）" /></el-form-item>
        <el-form-item label="示例文件"><el-upload action="/api/qualification/upload-review-attachment" :headers="uploadHeaders" :show-file-list="false" accept=".pdf,.doc,.docx,.xls,.xlsx" :before-upload="beforeUpload" :on-success="batchUploadSuccess"><el-button>上传示例文件</el-button></el-upload><span v-if="batchForm.rejectAttachmentPath" class="uploaded">已上传</span></el-form-item>
      </template>
    </el-form>
    <template #footer><el-button @click="batchVisible=false">取消</el-button><el-button type="primary" :loading="batchSubmitting" @click="submitBatch">确定</el-button></template>
  </el-dialog>
</div>
</template>
<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, View } from '@element-plus/icons-vue'
import { getQualificationPage, reviewQualification, batchReviewQualification } from '@/api/qualification'
import { getDepts } from '@/api/org'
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
// ===== 批量审核（新增）：独立变量与函数，不触碰上方原有单条审核逻辑 =====
const tableRef=ref(null),selectedRows=ref([]),batchVisible=ref(false),batchSubmitting=ref(false)
const batchForm=reactive({status:1,reason:'',rejectAttachmentPath:''})
const checkedKeys=ref([]),deptNames=ref({})
function onSelectionChange(rows){selectedRows.value=rows}
// 候选专业项：按「申报 + 专业」逐项列出，院管理员可在弹窗里按系/专业取消勾选
const batchItems=computed(()=>{
  const list=[]
  for(const row of selectedRows.value){
    for(const review of (row.reviewItems||[])){
      if(review.status===0&&review.majorId!=null) list.push({
        key:row.id+':'+review.majorId,id:row.id,majorId:review.majorId,
        majorName:review.majorName||('专业'+review.majorId),
        departmentId:review.departmentId,
        owner:row.teacherName||('申报'+row.id)
      })
    }
  }
  return list
})
const batchGroups=computed(()=>{
  const map=new Map()
  for(const it of batchItems.value){
    const k=String(it.departmentId??'unknown')
    if(!map.has(k)) map.set(k,{dept:k,items:[]})
    map.get(k).items.push(it)
  }
  return [...map.values()]
})
function deptLabel(id){return deptNames.value[String(id)]||('部门 '+id)}
async function loadDeptNames(){
  try{const list=await getDepts()||[];const m={};for(const d of list)m[String(d.id)]=d.name;deptNames.value=m}
  catch(e){deptNames.value={}}
}
function toggleAllCheck(v){checkedKeys.value=v?batchItems.value.map(i=>i.key):[]}
function openBatch(status){
  if(!batchItems.value.length) return ElMessage.warning('所选记录中没有待审核的专业')
  Object.assign(batchForm,{status,reason:'',rejectAttachmentPath:''})
  checkedKeys.value=batchItems.value.map(i=>i.key)
  batchVisible.value=true
}
function batchUploadSuccess(res){
  if(res.code===200){batchForm.rejectAttachmentPath=res.data;ElMessage.success('示例文件上传成功')}
  else ElMessage.error(res.msg||'上传失败')
}
async function submitBatch(){
  const picked=batchItems.value.filter(i=>checkedKeys.value.includes(i.key))
  if(!picked.length) return ElMessage.warning('请至少勾选一个待审核专业')
  if(batchForm.status===2&&!batchForm.reason.trim()) return ElMessage.warning('请填写驳回原因')
  batchSubmitting.value=true
  try{
    const r=(await batchReviewQualification({
      status:batchForm.status,reason:batchForm.reason,
      rejectAttachmentPath:batchForm.rejectAttachmentPath,
      items:picked.map(i=>({id:i.id,majorId:i.majorId}))
    }))||{}
    if(r.failed){
      ElMessage.warning('完成：成功 '+(r.success||0)+' 项，失败 '+r.failed+' 项'+(r.errors&&r.errors.length?'（'+r.errors[0]+'）':''))
    }else{
      ElMessage.success('审核完成，成功 '+(r.success||0)+' 项')
    }
    batchVisible.value=false
    tableRef.value?.clearSelection()
    selectedRows.value=[]
    loadData()
  }catch(e){ElMessage.error(e.message||'批量审核失败')}finally{batchSubmitting.value=false}
}
onMounted(()=>{loadData();loadDeptNames()})
</script><style scoped lang="scss">.card-header{display:flex;justify-content:space-between;align-items:center;font-weight:600;font-size:16px}.search-bar{display:flex;align-items:center;gap:10px}.pagination{display:flex;justify-content:flex-end;margin-top:16px}.attachment-list{display:flex;flex-direction:column;gap:4px}.attachment-item{display:flex;align-items:center;gap:8px}.file-name{font-size:12px;color:#606266;flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.attachment-actions{display:flex;gap:4px}.attachment-actions :deep(.el-button){margin:0}.major-tags{display:flex;flex-wrap:wrap;gap:4px}.text-content{white-space:pre-wrap;line-height:1.8;max-height:420px;overflow:auto}.empty{color:#c0c4cc}.uploaded{margin-left:10px;color:#67c23a;font-size:12px}.header-left{display:flex;align-items:center;gap:10px}.selected-tip{font-size:12px;color:#909399;font-weight:400}.batch-major-list{max-height:300px;overflow:auto;width:100%;border:1px solid #ebeef5;border-radius:6px;padding:14px 16px;box-sizing:border-box}.batch-group{margin-bottom:16px}.batch-group:last-child{margin-bottom:0}.batch-group-title{font-size:13px;color:#606266;font-weight:600;line-height:20px;margin:0 0 8px;padding-left:4px}.batch-major-item{display:flex;align-items:center;width:100%;height:auto;min-height:36px;margin:0 0 4px;padding:0 10px;border-radius:4px;box-sizing:border-box;--el-checkbox-checked-text-color:#303133}.batch-major-item:last-child{margin-bottom:0}.batch-major-item:hover{background:#f5f7fa}.batch-major-item :deep(.el-checkbox__label){flex:1;min-width:0;padding-left:8px;font-size:14px;line-height:22px;color:#303133;white-space:normal}</style>