import request from './request'

export function getProfile() {
  return request({ url: '/api/profile', method: 'get' })
}

export function updateProfile(data) {
  return request({ url: '/api/profile', method: 'put', data })
}

export function changePassword(data) {
  return request({ url: '/api/profile/password', method: 'put', data })
}
