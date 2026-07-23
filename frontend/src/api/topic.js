import request from './request'

export function getTopicPage(params) {
  return request({ url: '/topic/page', method: 'get', params })
}

export function getApprovedTopics(params) {
  return request({ url: '/topic/approved', method: 'get', params })
}

export function getMyTopics() {
  return request({ url: '/topic/my', method: 'get' })
}

export function getTopicById(id) {
  return request({ url: `/topic/${id}`, method: 'get' })
}

export function submitTopic(data) {
  return request({ url: '/topic/submit', method: 'post', data })
}

export function reviewTopic(id, status, reason) {
  return request({ url: `/topic/review/${id}/${status}`, method: 'post', params: reason ? { reason } : {} })
}

export function deleteTopic(id) {
  return request({ url: `/topic/${id}`, method: 'delete' })
}
