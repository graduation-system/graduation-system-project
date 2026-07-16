import request from './request'

export function getMySelections() {
  return request({ url: '/selection/my', method: 'get' })
}

export function getSelectionsByTeacher(teacherId) {
  return request({ url: `/selection/teacher/${teacherId}`, method: 'get' })
}

export function getSelectionsByTopic(topicId) {
  return request({ url: `/selection/topic/${topicId}`, method: 'get' })
}

export function getSelectionPage(params) {
  return request({ url: '/selection/page', method: 'get', params })
}

export function submitSelection(data) {
  return request({ url: '/selection/submit', method: 'post', data })
}

export function getAvailableTopics(params) {
  return request({ url: '/selection/topics/available', method: 'get', params })
}

export function getCandidates() {
  return request({ url: '/selection/candidates', method: 'get' })
}

export function confirmStudent(id) {
  return request({ url: `/selection/confirm/${id}`, method: 'put' })
}

export function rejectStudent(id) {
  return request({ url: `/selection/reject/${id}`, method: 'put' })
}

export function getMyPhase() {
  return request({ url: '/selection/my-phase', method: 'get' })
}
