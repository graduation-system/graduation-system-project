import request from './request'

export function login(data) {
  return request({ url: '/auth/login', method: 'post', data })
}

export function getUserInfo() {
  return request({ url: '/auth/info', method: 'get' })
}

/** 切换当前会话角色，接口返回携带新 JWT 的完整登录信息。 */
export function switchRole(role) {
  return request({ url: '/auth/switch-role', method: 'post', data: { role } })
}

/**
 * CAS 相关接口
 */
export function getCasLogoutUrl() {
  return request({ url: '/auth/cas-logout-url', method: 'get' })
}
