import axios from 'axios'
import { useAuthStore } from '@/stores/auth'
import router from '@/router'

const service = axios.create({
  baseURL: '/api',
  timeout: 60000
})

service.interceptors.request.use(
  (config) => {
    const authStore = useAuthStore()
    if (authStore.token) {
      config.headers['Authorization'] = `Bearer ${authStore.token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

service.interceptors.response.use(
  (response) => {
    const authStore = useAuthStore()
    // 检查后端响应头或字段是否标记 RAG 降级
    if (response.headers['x-rag-degraded'] === 'true' || response.data?.degraded) {
      authStore.setRagDegraded(true)
    }
    return response.data
  },
  (error) => {
    const authStore = useAuthStore()
    if (error.response && error.response.status === 401) {
      authStore.logout()
      authStore.showToast('登录已过期，请重新登录', 'error')
      router.push('/login')
    } else {
      authStore.showToast(error.response?.data?.message || '网络请求异常', 'error')
    }
    return Promise.reject(error)
  }
)

export default service
