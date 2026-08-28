import request from './request'

export function getTimeNodePage(params) {
  return request({ url: '/time-node/page', method: 'get', params })
}

export function getTimeNodeList() {
  return request({ url: '/time-node/list', method: 'get' })
}

export function getTimeNodeById(id) {
  return request({ url: `/time-node/${id}`, method: 'get' })
}

export function createTimeNode(data) {
  return request({ url: '/time-node', method: 'post', data, skipErrorMessage: true })
}

export function updateTimeNode(data) {
  return request({ url: '/time-node', method: 'put', data, skipErrorMessage: true })
}

export function deleteTimeNode(id) {
  return request({ url: `/time-node/${id}`, method: 'delete' })
}

export function checkActive(code, grade) {
  return request({ url: `/time-node/active/${code}`, method: 'get', params: grade ? { grade } : {} })
}

export function checkAction(action, grade) {
  return request({ url: '/time-node/check-action', method: 'get', params: { action, ...(grade ? { grade } : {}) } })
}
