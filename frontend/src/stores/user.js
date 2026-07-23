import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, getUserInfo as getUserInfoApi } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))

  const userType = computed(() => userInfo.value.userType || '')
  const realName = computed(() => userInfo.value.realName || '')
  const username = computed(() => userInfo.value.username || '')
  const roles = computed(() => userInfo.value.roles || '')
  const grade = computed(() => userInfo.value.grade || '')
  const advisorId = computed(() => userInfo.value.advisorId || null)
  const advisorName = computed(() => userInfo.value.advisorName || '')

  async function login(loginForm) {
    const res = await loginApi(loginForm)
    token.value = res.token
    userInfo.value = { userId: res.userId, username: res.username, realName: res.realName, roles: res.roles, userType: res.userType, grade: res.grade, advisorId: res.advisorId, advisorName: res.advisorName }
    localStorage.setItem('token', res.token)
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  /**
   * CAS 自动登录：用后端传来的 token 换取用户信息
   */
  async function autoLogin(tokenValue) {
    token.value = tokenValue
    localStorage.setItem('token', tokenValue)
    const res = await getUserInfoApi()
    userInfo.value = { userId: res.userId, username: res.username, realName: res.realName, roles: res.roles, userType: res.userType, grade: res.grade, advisorId: res.advisorId, advisorName: res.advisorName }
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  async function fetchUserInfo() {
    const res = await getUserInfoApi()
    userInfo.value = { userId: res.userId, username: res.username, realName: res.realName, roles: res.roles, userType: res.userType, grade: res.grade, advisorId: res.advisorId, advisorName: res.advisorName }
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  function logout() {
    token.value = ''
    userInfo.value = {}
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return { token, userInfo, userType, realName, username, roles, grade, advisorId, advisorName, login, autoLogin, fetchUserInfo, logout }
})
