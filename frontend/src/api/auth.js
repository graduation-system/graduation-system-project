import request from './request'

export function login(data) {
  return request({ url: '/auth/login', method: 'post', data })
}

export function getUserInfo() {
  return request({ url: '/auth/info', method: 'get' })
}

/**
 * CAS 相关接口
 */
export function getCasLogoutUrl() {
  return request({ url: '/auth/cas-logout-url', method: 'get' })
}
