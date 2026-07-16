import request from './request'

export function getQualificationPage(params) {
  return request({ url: '/qualification/page', method: 'get', params })
}

export function getMyQualifications() {
  return request({ url: '/qualification/my', method: 'get' })
}

export function getQualificationList(params) {
  return request({ url: '/qualification/list', method: 'get', params })
}

export function submitQualification(data) {
  if (data.attachmentPath) {
    const fd = new FormData()
    fd.append('majorId', data.majorId)
    fd.append('researchDirection', data.researchDirection)
    fd.append('guidanceHistory', data.guidanceHistory)
    fd.append('researchAchievements', data.researchAchievements)
    fd.append('attachmentPath', data.attachmentPath)
    return request({ url: '/qualification/submit', method: 'post', data: fd, headers: { 'Content-Type': 'multipart/form-data' } })
  }
  return request({ url: '/qualification/submit', method: 'post', data })
}

export function reviewQualification(id, status, reason) {
  return request({ url: `/qualification/review/${id}/${status}`, method: 'post', params: reason ? { reason } : {} })
}
