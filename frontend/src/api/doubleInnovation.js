import request from './request'

export function applyDoubleInnovation(data) {
  return request({ url: '/double-innovation/apply', method: 'post', data })
}

export function getMyDoubleInnovation() {
  return request({ url: '/double-innovation/my', method: 'get' })
}

export function getDoubleInnovationPage(params) {
  return request({ url: '/double-innovation/page', method: 'get', params })
}

export function reviewDoubleInnovation(id, status, reason) {
  return request({ url: `/double-innovation/review/${id}/${status}`, method: 'post', params: reason ? { reason } : {} })
}
