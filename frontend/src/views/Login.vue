<template>
  <div class="min-h-screen flex items-center justify-center bg-slate-100 px-4">
    <div class="max-w-md w-full bg-white rounded-2xl shadow-lg border border-slate-200 p-8">
      <!-- 标题 -->
      <div class="text-center mb-6">
        <div class="w-12 h-12 bg-indigo-100 text-indigo-600 rounded-xl flex items-center justify-center mx-auto mb-3">
          <ShoppingBag class="w-6 h-6" />
        </div>
        <h1 class="text-xl font-bold text-slate-900">商品 RAG 智能导购系统</h1>
        <p class="text-xs text-slate-500 mt-1">支持语义检索与多轮 AI 导购问答</p>
      </div>

      <!-- Tab（登录 / 注册） -->
      <div class="grid grid-cols-2 bg-slate-100 p-1 rounded-lg mb-6">
        <button
          @click="switchTab('login')"
          :class="[
            'py-2 text-sm font-medium rounded-md transition',
            activeTab === 'login' ? 'bg-white text-indigo-600 shadow-sm' : 'text-slate-600'
          ]"
        >
          账号登录
        </button>
        <button
          @click="switchTab('register')"
          :class="[
            'py-2 text-sm font-medium rounded-md transition',
            activeTab === 'register' ? 'bg-white text-indigo-600 shadow-sm' : 'text-slate-600'
          ]"
        >
          新用户注册
        </button>
      </div>

      <!-- 表单 -->
      <form @submit.prevent="handleSubmit" class="space-y-4">
        <div>
          <label class="block text-xs font-medium text-slate-700 mb-1">用户名</label>
          <input
            v-model="form.username"
            type="text"
            placeholder="请输入用户名"
            class="w-full px-3.5 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-500"
          />
        </div>

        <div>
          <label class="block text-xs font-medium text-slate-700 mb-1">密码</label>
          <input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            class="w-full px-3.5 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-500"
          />
        </div>

        <!-- 验证码（仅注册） -->
        <div v-if="activeTab === 'register'" class="space-y-1.5">
          <label class="block text-xs font-medium text-slate-700">验证码</label>
          <div class="flex items-center gap-2">
            <input
              v-model="form.captchaCode"
              placeholder="输入验证码"
              class="flex-1 px-3.5 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-500"
            />
            <img
              v-if="captchaImage"
              :src="captchaImage"
              @click="loadCaptcha"
              class="h-10 w-[120px] rounded border border-slate-200 cursor-pointer"
              title="点击刷新"
            />
          </div>
          <button type="button" @click="loadCaptcha" class="text-xs text-indigo-600">看不清？换一张</button>
        </div>

        <!-- 错误提示行 -->
        <div v-if="errorMsg" class="text-xs text-red-600 bg-red-50 border border-red-200 px-3 py-2 rounded-lg">
          {{ errorMsg }}
        </div>

        <button
          type="submit"
          :disabled="loading"
          class="w-full py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white font-medium text-sm rounded-lg transition disabled:opacity-50"
        >
          {{ loading ? '处理中...' : activeTab === 'login' ? '立即登录' : '注册并登录' }}
        </button>
      </form>

      <div class="mt-6 pt-4 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
        <span>请使用你的账号登录，管理员请用实际密码</span>
        <router-link to="/market" class="text-indigo-600 hover:underline">访客浏览商品市场 →</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ShoppingBag } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const activeTab = ref('login')
const loading = ref(false)
const errorMsg = ref('')
const form = reactive({
  username: '',
  password: '',
  captchaId: '',
  captchaCode: ''
})
const captchaImage = ref('')

async function loadCaptcha() {
  try {
    const res = await apiService.getCaptcha()
    form.captchaId = res.captchaId
    captchaImage.value = res.image
    form.captchaCode = ''
  } catch (e) {
    captchaImage.value = ''
  }
}

function switchTab(tab) {
  activeTab.value = tab
  errorMsg.value = ''
  if (tab === 'register' && !captchaImage.value) loadCaptcha()
}

async function handleSubmit() {
  errorMsg.value = ''
  loading.value = true
  try {
    const res =
      activeTab.value === 'login'
        ? await apiService.login(form)
        : await apiService.register(form)

    authStore.setAuth(res)
    authStore.showToast(`欢迎回来，${res.nickname}`)

    // 登录成功跳转：USER -> 商品市场；ADMIN -> 后台
    if (res.roleCode === 'ADMIN') {
      router.push('/admin/products')
    } else {
      const redirect = route.query.redirect || '/market'
      router.push(redirect)
    }
  } catch (err) {
    errorMsg.value = err.message || '操作失败，请检查输入'
    if (activeTab.value === 'register') loadCaptcha()
  } finally {
    loading.value = false
  }
}
</script>
