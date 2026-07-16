import request from './request'

export function exportQualification(params) {
  return request({ url: '/export/qualification', method: 'get', params, responseType: 'blob' })
}

export function exportTopic(params) {
  return request({ url: '/export/topic', method: 'get', params, responseType: 'blob' })
}

export function exportSelection(params) {
  return request({ url: '/export/selection', method: 'get', params, responseType: 'blob' })
}

export function exportAssignment(params) {
  return request({ url: '/export/assignment', method: 'get', params, responseType: 'blob' })
}
