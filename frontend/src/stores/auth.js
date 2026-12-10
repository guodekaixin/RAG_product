import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('rag_token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('rag_user') || 'null'))
  
  // 全局状态：RAG 降级提示条 & 全局 Toast
  const ragDegraded = ref(false)
  const ragDegradedMsg = ref('')
  const toast = ref({ show: false, message: '', type: 'info' })

  const isLoggedIn = computed(() => !!token.value && !!userInfo.value)
  const roleCode = computed(() => userInfo.value?.roleCode || 'GUEST')
  const isAdmin = computed(() => roleCode.value === 'ADMIN')

  function setAuth(data) {
    // data: { username, nickname, roleCode, token }
    token.value = data.token
    userInfo.value = {
      userId: data.userId,
      username: data.username,
      nickname: data.nickname,
      roleCode: data.roleCode
    }
    localStorage.setItem('rag_token', data.token)
    localStorage.setItem('rag_user', JSON.stringify(userInfo.value))
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('rag_token')
    localStorage.removeItem('rag_user')
  }

  function setRagDegraded(status, msg = 'AI 检索服务当前处于降级模式，部分语义推荐可能受限，不影响正常浏览。') {
    ragDegraded.value = status
    ragDegradedMsg.value = msg
  }

  function showToast(message, type = 'info') {
    toast.value = { show: true, message, type }
    setTimeout(() => {
      toast.value.show = false
    }, 3000)
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    roleCode,
    isAdmin,
    ragDegraded,
    ragDegradedMsg,
    toast,
    setAuth,
    logout,
    setRagDegraded,
    showToast
  }
})
