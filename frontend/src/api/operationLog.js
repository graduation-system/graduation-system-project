import request from './request'

export function getOperationLogPage(params) {
  return request({ url: '/operation-log/page', method: 'get', params })
}
