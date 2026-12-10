<template>
  <div class="min-h-screen flex flex-col bg-slate-50">
    <!-- 顶部：品牌 + 全局搜索 + 用户 -->
    <header class="bg-white border-b border-slate-200 sticky top-0 z-30">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 h-14 flex items-center justify-between gap-4">
        <router-link to="/market" class="flex items-center gap-2.5 shrink-0">
          <span class="w-8 h-8 rounded-lg bg-gradient-to-br from-indigo-600 to-blue-500 grid place-items-center text-white text-xs font-extrabold">AI</span>
          <span class="flex flex-col leading-tight">
            <span class="font-bold text-base text-slate-900">RAG_product</span>
            <span class="text-[10px] text-slate-400">智能导购 | RAG 智能导购平台</span>
          </span>
          <span class="hidden lg:inline-block text-[10px] px-1.5 py-0.5 rounded border border-slate-200 text-slate-400">v2026.12</span>
        </router-link>

        <!-- 全局语义搜索框（带历史） -->
        <form @submit.prevent="handleGlobalSearch" class="flex-1 max-w-xl hidden sm:flex">
          <div class="relative w-full">
            <input
              v-model="globalQuery"
              type="text"
              placeholder="AI 需求解析：输入一句话需求，如“200元以内适合送长辈的土蜂蜜”"
              class="w-full pl-4 pr-20 py-1.5 text-sm bg-slate-50 border border-indigo-100 focus:bg-white focus:border-indigo-400 rounded-full outline-none transition"
              @focus="showHistory = true"
              @blur="hideHistory"
            />
            <button type="submit" class="absolute right-1 top-1 bg-indigo-600 text-white text-xs px-3 py-1 rounded-full hover:bg-indigo-700">AI 解析筛选</button>
            <div v-if="showHistory && history.length" class="absolute top-full left-0 right-0 mt-1 bg-white border border-slate-200 rounded-lg shadow-lg z-40 py-1">
              <div class="px-3 py-1 text-[11px] text-slate-400">搜索历史</div>
              <button v-for="h in history" :key="h" type="button" @click="pickHistory(h)" class="block w-full text-left px-3 py-1.5 text-sm text-slate-700 hover:bg-slate-50">{{ h }}</button>
            </div>
          </div>
        </form>

        <div class="flex items-center gap-2.5">
          <template v-if="authStore.isLoggedIn">
            <router-link v-if="authStore.isAdmin" to="/admin" class="hidden md:flex items-center gap-1 text-xs font-medium px-2.5 py-1.5 rounded-lg bg-slate-800 text-white hover:bg-slate-700">
              <Settings class="w-3.5 h-3.5" /> 后台管理
            </router-link>
            <router-link to="/messages" class="relative p-1.5 rounded-lg hover:bg-slate-100 text-slate-500" title="消息">
              <MessageCircle class="w-5 h-5" />
              <span v-if="msgUnread" class="absolute -top-0.5 -right-0.5 min-w-[16px] h-4 px-1 rounded-full bg-rose-500 text-white text-[10px] leading-4 text-center">{{ msgUnread > 99 ? '99+' : msgUnread }}</span>
            </router-link>
            <router-link to="/notifications" class="relative p-1.5 rounded-lg hover:bg-slate-100 text-slate-500" title="通知">
              <Bell class="w-5 h-5" />
              <span v-if="notifUnread" class="absolute -top-0.5 -right-0.5 min-w-[16px] h-4 px-1 rounded-full bg-rose-500 text-white text-[10px] leading-4 text-center">{{ notifUnread > 99 ? '99+' : notifUnread }}</span>
            </router-link>
            <div class="flex items-center gap-2 pl-2 border-l border-slate-200">
              <router-link to="/profile" class="w-8 h-8 rounded-full bg-indigo-100 text-indigo-700 flex items-center justify-center font-bold text-xs overflow-hidden">
                <img v-if="authStore.userInfo.avatar" :src="authStore.userInfo.avatar" class="w-full h-full object-cover" />
                <span v-else>{{ authStore.userInfo.nickname?.slice(0, 1) || 'U' }}</span>
              </router-link>
              <div class="hidden lg:flex flex-col leading-tight">
                <router-link to="/profile" class="text-xs font-medium text-slate-800 hover:text-indigo-600">{{ authStore.userInfo.nickname }}</router-link>
                <span :class="['text-[10px] px-1.5 rounded w-fit font-semibold', authStore.isAdmin ? 'bg-purple-100 text-purple-700' : 'bg-emerald-100 text-emerald-700']">{{ authStore.roleCode }}</span>
              </div>
              <button @click="handleLogout" class="text-xs text-slate-500 hover:text-red-600 ml-1 px-2 py-1 rounded hover:bg-slate-100">退出</button>
            </div>
          </template>
          <template v-else>
            <router-link to="/login" class="px-4 py-1.5 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700">登录</router-link>
          </template>
        </div>
      </div>

      <!-- 二级导航 -->
      <nav class="border-t border-slate-100">
        <div class="max-w-7xl mx-auto px-4 sm:px-6 h-10 flex items-center gap-1 overflow-x-auto">
          <router-link to="/market" class="nav-item" active-class="nav-item-active">
            <ShoppingBag class="w-3.5 h-3.5" /> 商城首页
          </router-link>
          <router-link to="/ai-guide" class="nav-item" active-class="nav-item-active">
            <Sparkles class="w-3.5 h-3.5" /> AI 智能导购（RAG）
          </router-link>
          <router-link to="/search" class="nav-item" active-class="nav-item-active">
            <Search class="w-3.5 h-3.5" /> 语义检索
          </router-link>
          <router-link to="/community" class="nav-item" active-class="nav-item-active">
            <MessageCircle class="w-3.5 h-3.5" /> 社区动态
          </router-link>
          <template v-if="authStore.isLoggedIn">
            <router-link to="/my-products" class="nav-item" active-class="nav-item-active">卖家中心</router-link>
            <router-link to="/orders" class="nav-item" active-class="nav-item-active">我的订单</router-link>
            <router-link to="/sale-orders" class="nav-item" active-class="nav-item-active">销售订单</router-link>
            <router-link to="/my" class="nav-item" active-class="nav-item-active">偏好中心</router-link>
            <router-link to="/address" class="nav-item" active-class="nav-item-active">地址</router-link>
          </template>
          <router-link v-if="authStore.isAdmin" to="/admin" class="nav-item" active-class="nav-item-active">后台管理</router-link>
        </div>
      </nav>
    </header>

    <!-- 主内容区 -->
    <main class="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-6">
      <router-view />
    </main>

    <!-- 右侧折叠 AI 助手抽屉 -->
    <AiChatDrawer />
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ShoppingBag, Sparkles, Search, Settings, Bell, MessageCircle } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'
import AiChatDrawer from '@/components/AiChatDrawer.vue'

const router = useRouter()
const authStore = useAuthStore()
const globalQuery = ref('')
const history = ref(JSON.parse(localStorage.getItem('rag_search_history') || '[]'))
const showHistory = ref(false)
const msgUnread = ref(0)
const notifUnread = ref(0)
let unreadTimer = null

async function loadUnread() {
  if (!authStore.isLoggedIn) return
  try {
    const m = await apiService.messageUnreadCount()
    msgUnread.value = Number(m.count || 0)
  } catch (e) { /* ignore */ }
  try {
    const n = await apiService.notificationUnreadCount()
    notifUnread.value = Number(n.count || 0)
  } catch (e) { /* ignore */ }
}

onMounted(() => {
  loadUnread()
  unreadTimer = setInterval(loadUnread, 15000)
})

onUnmounted(() => {
  if (unreadTimer) clearInterval(unreadTimer)
})

function hideHistory() {
  setTimeout(() => { showHistory.value = false }, 150)
}

function pushHistory(q) {
  history.value = [q, ...history.value.filter((x) => x !== q)].slice(0, 5)
  localStorage.setItem('rag_search_history', JSON.stringify(history.value))
}

function pickHistory(h) {
  globalQuery.value = h
  showHistory.value = false
  handleGlobalSearch()
}

function handleGlobalSearch() {
  const q = globalQuery.value.trim()
  if (!q) return
  pushHistory(q)
  router.push({ path: '/search', query: { q } })
}

function handleLogout() {
  authStore.logout()
  authStore.showToast('已安全退出登录')
  router.push('/login')
}
</script>

<style scoped>
.nav-item {
  display: inline-flex;
  align-items: center;
  gap: 0.35rem;
  padding: 0.35rem 0.8rem;
  border-radius: 0.5rem;
  font-size: 0.8125rem;
  font-weight: 500;
  color: #64748b;
  white-space: nowrap;
  transition: all 0.15s;
}
.nav-item:hover { color: #4f46e5; background: #eef2ff; }
.nav-item-active { color: #4f46e5; background: #eef2ff; font-weight: 600; }
</style>
