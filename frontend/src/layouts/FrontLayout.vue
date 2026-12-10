<template>
  <div class="min-h-screen flex flex-col bg-slate-50">
    <!-- 顶部导航栏 TopBar -->
    <header class="bg-white border-b border-slate-200 sticky top-0 z-30">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
        <!-- Logo + 导航 -->
        <div class="flex items-center gap-8">
          <router-link to="/market" class="flex items-center gap-2 font-bold text-lg text-indigo-600">
            <ShoppingBag class="w-6 h-6" />
            <span>RAG 智能导购</span>
          </router-link>

          <nav class="hidden md:flex items-center gap-1">
            <router-link
              to="/market"
              class="px-3 py-2 rounded-lg text-sm font-medium transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              商品市场
            </router-link>
            <router-link
              to="/ai-guide"
              class="px-3 py-2 rounded-lg text-sm font-medium flex items-center gap-1.5 transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              <Sparkles class="w-4 h-4 text-indigo-500" />
              <span>AI 导购</span>
            </router-link>
            <router-link
              v-if="authStore.isLoggedIn"
              to="/my"
              class="px-3 py-2 rounded-lg text-sm font-medium transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              我的
            </router-link>
            <router-link
              v-if="authStore.isLoggedIn"
              to="/orders"
              class="px-3 py-2 rounded-lg text-sm font-medium transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              订单
            </router-link>
            <router-link
              v-if="authStore.isLoggedIn"
              to="/address"
              class="px-3 py-2 rounded-lg text-sm font-medium transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              地址
            </router-link>
            <router-link
              v-if="authStore.isLoggedIn"
              to="/my-products"
              class="px-3 py-2 rounded-lg text-sm font-medium transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              我的商品
            </router-link>
            <router-link
              v-if="authStore.isLoggedIn"
              to="/sale-orders"
              class="px-3 py-2 rounded-lg text-sm font-medium transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              销售订单
            </router-link>
            <router-link
              v-if="authStore.isLoggedIn"
              to="/community"
              class="px-3 py-2 rounded-lg text-sm font-medium transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              社区
            </router-link>
            <router-link
              v-if="authStore.isLoggedIn"
              to="/messages"
              class="px-3 py-2 rounded-lg text-sm font-medium transition relative"
              active-class="bg-indigo-50 text-indigo-700"
            >
              消息
              <span v-if="msgUnread" class="absolute -top-0.5 -right-0.5 min-w-[16px] h-4 px-1 rounded-full bg-rose-500 text-white text-[10px] leading-4 text-center">{{ msgUnread > 99 ? '99+' : msgUnread }}</span>
            </router-link>
            <router-link
              v-if="authStore.isLoggedIn"
              to="/notifications"
              class="px-3 py-2 rounded-lg text-sm font-medium transition relative"
              active-class="bg-indigo-50 text-indigo-700"
            >
              通知
              <span v-if="notifUnread" class="absolute -top-0.5 -right-0.5 min-w-[16px] h-4 px-1 rounded-full bg-rose-500 text-white text-[10px] leading-4 text-center">{{ notifUnread > 99 ? '99+' : notifUnread }}</span>
            </router-link>
          </nav>
        </div>

        <!-- 全局语义搜索框 -->
        <form @submit.prevent="handleGlobalSearch" class="flex-1 max-w-md hidden sm:flex">
          <div class="relative w-full">
            <input
              v-model="globalQuery"
              type="text"
              placeholder="自然语言语义搜索，如：适合程序员的无线键盘..."
              class="w-full pl-9 pr-16 py-1.5 text-sm bg-slate-100 border border-transparent focus:bg-white focus:border-indigo-500 rounded-full outline-none transition"
              @focus="showHistory = true"
              @blur="hideHistory"
            />
            <Search class="w-4 h-4 text-slate-400 absolute left-3 top-2" />
            <button
              type="submit"
              class="absolute right-1.5 top-1 bg-indigo-600 text-white text-xs px-2.5 py-1 rounded-full hover:bg-indigo-700"
            >
              搜一下
            </button>
            <div v-if="showHistory && history.length" class="absolute top-full left-0 right-0 mt-1 bg-white border border-slate-200 rounded-lg shadow-lg z-40 py-1">
              <div class="px-3 py-1 text-[11px] text-slate-400">搜索历史</div>
              <button
                v-for="h in history"
                :key="h"
                type="button"
                @click="pickHistory(h)"
                class="block w-full text-left px-3 py-1.5 text-sm text-slate-700 hover:bg-slate-50"
              >
                {{ h }}
              </button>
            </div>
          </div>
        </form>

        <!-- 用户区 -->
        <div class="flex items-center gap-3">
          <template v-if="authStore.isLoggedIn">
            <router-link
              v-if="authStore.isAdmin"
              to="/admin"
              class="text-xs font-medium px-2.5 py-1.5 rounded-lg bg-slate-800 text-white hover:bg-slate-700 flex items-center gap-1"
            >
              <Settings class="w-3.5 h-3.5" />
              <span>进入后台</span>
            </router-link>

            <div class="flex items-center gap-2 pl-2 border-l border-slate-200">
              <router-link to="/profile" class="w-8 h-8 rounded-full bg-indigo-100 text-indigo-700 flex items-center justify-center font-bold text-xs overflow-hidden">
                <img v-if="authStore.userInfo.avatar" :src="authStore.userInfo.avatar" class="w-full h-full object-cover" />
                <span v-else>{{ authStore.userInfo.nickname?.slice(0, 1) || 'U' }}</span>
              </router-link>
              <div class="hidden lg:flex flex-col">
                <router-link to="/profile" class="text-xs font-medium text-slate-800 hover:text-indigo-600">{{ authStore.userInfo.nickname }}</router-link>
                <span
                  :class="[
                    'text-[10px] px-1.5 rounded w-fit font-semibold',
                    authStore.isAdmin ? 'bg-purple-100 text-purple-700' : 'bg-emerald-100 text-emerald-700'
                  ]"
                >
                  {{ authStore.roleCode }}
                </span>
              </div>
              <button
                @click="handleLogout"
                class="text-xs text-slate-500 hover:text-red-600 ml-1 px-2 py-1 rounded hover:bg-slate-100"
              >
                退出
              </button>
            </div>
          </template>

          <template v-else>
            <router-link
              to="/login"
              class="px-4 py-1.5 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700"
            >
              登录
            </router-link>
          </template>
        </div>
      </div>
    </header>

    <!-- 主内容区 Main -->
    <main class="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-6">
      <router-view />
    </main>

    <!-- 可选：右侧折叠 AI 助手抽屉 -->
    <AiChatDrawer />
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ShoppingBag, Sparkles, Search, Settings } from 'lucide-vue-next'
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
