import request from './request'

export function getUserPage(params) {
  return request({ url: '/user/page', method: 'get', params })
}

export function getUserList(params) {
  return request({ url: '/user/list', method: 'get', params })
}

export function getUserById(id) {
  return request({ url: `/user/${id}`, method: 'get' })
}

export function createUser(data) {
  return request({ url: '/user', method: 'post', data })
}

export function updateUser(data) {
  return request({ url: '/user', method: 'put', data })
}

export function deleteUser(id) {
  return request({ url: `/user/${id}`, method: 'delete' })
}

export function updateUserStatus(id, status) {
  return request({ url: `/user/status/${id}/${status}`, method: 'put' })
}

export function updateAdvisor(userId, advisorId) {
  return request({ url: '/user/advisor', method: 'put', params: { userId, advisorId } })
}

export function importUsers(file, roleType) {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('roleType', roleType)
  return request({ url: '/user/import', method: 'post', data: formData, headers: { 'Content-Type': 'multipart/form-data' } })
}

export function getImportResult(taskId) {
  return request({ url: `/user/import/result/${taskId}`, method: 'get' })
}

export function downloadTemplate(roleType) {
  return request({
    url: '/user/import/template',
    method: 'get',
    params: { roleType },
    responseType: 'blob'
  })
}

export function getClassNamesByOrgAndGrade(orgId, grade) {
  return request({ url: '/user/classNameOptions', method: 'get', params: { orgId, grade } })
}
