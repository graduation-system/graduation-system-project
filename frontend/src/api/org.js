import request from './request'

export function getOrgPage(params) {
  return request({ url: '/org/page', method: 'get', params })
}

export function getOrgTree() {
  return request({ url: '/org/tree', method: 'get' })
}

export function getMajors() {
  return request({ url: '/org/majors', method: 'get' })
}

export function getDepts() {
  return request({ url: '/org/depts', method: 'get' })
}

export function createOrg(data) {
  return request({ url: '/org', method: 'post', data })
}

export function updateOrg(data) {
  return request({ url: '/org', method: 'put', data })
}

export function deleteOrg(id) {
  return request({ url: `/org/${id}`, method: 'delete' })
}
