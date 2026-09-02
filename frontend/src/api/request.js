import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  response => {
    // 导出接口返回 blob，直接返回
    if (response.config.responseType === 'blob') {
      return response.config.rawResponse ? response : response.data
    }
    const res = response.data
    if (res.code === 200) {
      return res.data
    }
    // 时间节点保存接口由页面统一展示后端业务错误，避免拦截器和页面各提示一次。
    if (!response.config.skipErrorMessage) {
      ElMessage.error(res.msg || '请求失败')
    }
    return Promise.reject(new Error(res.msg || '请求失败'))
  },
  error => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      router.push('/login')
      ElMessage.error(error.response?.data?.msg || '登录已过期，请重新登录')
    } else if (!error.config?.skipErrorMessage) {
      // 下载等调用方需要自行根据 Blob 错误内容给出业务提示时，避免重复弹出 Axios 的英文错误。
      ElMessage.error(error.response?.data?.msg || error.message || '网络错误')
    }
    return Promise.reject(error)
  }
)

export default request
