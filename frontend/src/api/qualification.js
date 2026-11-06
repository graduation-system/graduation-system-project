import request from './request'

export function getQualificationPage(params) {
  return request({ url: '/qualification/page', method: 'get', params })
}

export function getMyQualifications(params) {
  return request({ url: '/qualification/my', method: 'get', params })
}

export function getQualificationList(params) {
  return request({ url: '/qualification/list', method: 'get', params })
}

export function submitQualification(data) {
  return request({ url: '/qualification/submit', method: 'post', data })
}

export function reviewQualification(id, status, reason, rejectAttachmentPath, majorId) {
  return request({ url: `/qualification/review/${id}/${status}`, method: 'post', params: { ...(reason ? { reason } : {}), ...(rejectAttachmentPath ? { rejectAttachmentPath } : {}), ...(majorId ? { majorId } : {}) } })
}

export function batchReviewQualification(data) {
  return request({ url: '/qualification/batch-review', method: 'post', data })
}

export function withdrawQualification(id) {
  return request({ url: `/qualification/${id}/withdraw`, method: 'post' })
}
