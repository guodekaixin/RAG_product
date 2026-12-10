<template>
  <div class="min-h-screen flex bg-slate-100">
    <!-- 左侧菜单 Sidebar -->
    <aside class="w-60 bg-slate-900 text-slate-300 flex flex-col shrink-0">
      <div class="h-16 px-5 flex items-center gap-2.5 border-b border-slate-800 text-white font-bold">
        <Database class="w-5 h-5 text-indigo-400" />
        <span>RAG 后台管理端</span>
      </div>

      <nav class="flex-1 p-3 space-y-1">
        <router-link
          to="/admin/dashboard"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <BarChart3 class="w-4 h-4" />
          <span>数据看板</span>
        </router-link>

        <router-link
          to="/admin/products"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <Package class="w-4 h-4" />
          <span>商品管理</span>
        </router-link>

        <router-link
          to="/admin/categories"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <FolderTree class="w-4 h-4" />
          <span>分类管理</span>
        </router-link>

        <router-link
          to="/admin/orders"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <ClipboardList class="w-4 h-4" />
          <span>订单管理</span>
        </router-link>

        <router-link
          to="/admin/users"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <Users class="w-4 h-4" />
          <span>用户管理</span>
        </router-link>

        <router-link
          to="/admin/logs"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <ScrollText class="w-4 h-4" />
          <span>操作日志</span>
        </router-link>

        <router-link
          to="/admin/rag-ops"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <Cpu class="w-4 h-4" />
          <span>RAG 运维</span>
        </router-link>
      </nav>

      <div class="p-4 border-t border-slate-800">
        <router-link
          to="/market"
          class="flex items-center justify-center gap-2 w-full py-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs text-slate-200"
        >
          <ArrowLeft class="w-3.5 h-3.5" />
          <span>返回前台商品市场</span>
        </router-link>
      </div>
    </aside>

    <!-- 右侧主体 -->
    <div class="flex-1 flex flex-col min-w-0">
      <!-- 顶部条：面包屑 + 当前管理员 -->
      <header class="h-16 bg-white border-b border-slate-200 px-6 flex items-center justify-between">
        <div class="flex items-center gap-2 text-sm text-slate-500">
          <span>后台管理</span>
          <span>/</span>
          <span class="font-medium text-slate-800">{{ route.meta.title }}</span>
        </div>

        <div class="flex items-center gap-3">
          <span class="text-xs px-2 py-0.5 rounded bg-purple-100 text-purple-700 font-semibold">
            ADMIN
          </span>
          <span class="text-sm font-medium text-slate-700">
            {{ authStore.userInfo?.nickname }}
          </span>
          <button
            @click="handleLogout"
            class="text-xs text-slate-500 hover:text-red-600 ml-2"
          >
            退出
          </button>
        </div>
      </header>

      <!-- 主内容区 -->
      <main class="flex-1 p-6 overflow-auto">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { Database, Package, FolderTree, Cpu, ArrowLeft, BarChart3, ClipboardList, Users, ScrollText } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>
