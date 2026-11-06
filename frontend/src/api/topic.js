import request from './request'

export function getTopicPage(params) {
  return request({ url: '/topic/page', method: 'get', params })
}

export function getApprovedTopics(params) {
  return request({ url: '/topic/approved', method: 'get', params })
}

export function getAvailableTopicsPage(params) {
  return request({ url: '/topic/available-page', method: 'get', params })
}

export function getApprovedTopicsByTeacher(teacherId, keyword, studentId) {
  return request({
    url: '/topic/approved-by-teacher',
    method: 'get',
    params: { teacherId, ...(keyword ? { keyword } : {}), ...(studentId ? { studentId } : {}) }
  })
}

export function getMyTopics(params) {
  return request({ url: '/topic/my', method: 'get', params })
}

export function getTopicById(id) {
  return request({ url: `/topic/${id}`, method: 'get' })
}

export function submitTopic(data) {
  return request({ url: '/topic/submit', method: 'post', data })
}

export function reviewTopic(id, status, reason, rejectAttachmentPath, majorId) {
  return request({ url: `/topic/review/${id}/${status}`, method: 'post', params: { ...(reason ? { reason } : {}), ...(rejectAttachmentPath ? { rejectAttachmentPath } : {}), ...(majorId ? { majorId } : {}) } })
}

export function batchReviewTopic(data) {
  return request({ url: '/topic/batch-review', method: 'post', data })
}

export function withdrawTopic(id) {
  return request({ url: `/topic/${id}/withdraw`, method: 'post' })
}
