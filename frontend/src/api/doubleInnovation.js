import request from './request'

export function applyDoubleInnovation(data) {
  if (data.attachmentPath) {
    const fd = new FormData()
    fd.append('reason', data.reason)
    fd.append('achievements', data.achievements)
    fd.append('attachmentPath', data.attachmentPath)
    return request({ url: '/double-innovation/apply', method: 'post', data: fd, headers: { 'Content-Type': 'multipart/form-data' } })
  }
  return request({ url: '/double-innovation/apply', method: 'post', data })
}

export function getMyDoubleInnovation() {
  return request({ url: '/double-innovation/my', method: 'get' })
}

export function getPendingDoubleInnovations() {
  return request({ url: '/double-innovation/pending', method: 'get' })
}

export function reviewDoubleInnovation(id, status, reason) {
  return request({ url: `/double-innovation/review/${id}/${status}`, method: 'post', params: reason ? { reason } : {} })
}
