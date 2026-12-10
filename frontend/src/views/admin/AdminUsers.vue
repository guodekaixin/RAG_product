<template>
  <div class="space-y-4">
    <div class="flex items-center gap-3">
      <h1 class="text-lg font-bold text-slate-900">用户管理</h1>
      <input v-model="keyword" @keyup.enter="search" placeholder="搜索用户名/昵称" class="ml-auto px-3 py-1.5 text-sm border rounded-lg w-56" />
      <button @click="search" class="px-3 py-1.5 text-sm rounded-lg bg-indigo-600 text-white">搜索</button>
    </div>

    <div class="bg-white rounded-xl border border-slate-200 overflow-hidden">
      <table class="w-full text-sm">
        <thead class="bg-slate-50 text-slate-500 text-xs">
          <tr>
            <th class="text-left px-4 py-2.5">ID</th>
            <th class="text-left px-4 py-2.5">用户名</th>
            <th class="text-left px-4 py-2.5">昵称</th>
            <th class="text-left px-4 py-2.5">手机</th>
            <th class="text-left px-4 py-2.5">角色</th>
            <th class="text-left px-4 py-2.5">状态</th>
            <th class="text-right px-4 py-2.5">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-for="u in users" :key="u.id">
            <td class="px-4 py-2.5 text-slate-500">#{{ u.id }}</td>
            <td class="px-4 py-2.5 font-medium text-slate-800">{{ u.username }}</td>
            <td class="px-4 py-2.5">{{ u.nickname || '—' }}</td>
            <td class="px-4 py-2.5">{{ u.phone || '—' }}</td>
            <td class="px-4 py-2.5">{{ u.roleCode || 'USER' }}</td>
            <td class="px-4 py-2.5">
              <span :class="['text-[11px] px-2 py-0.5 rounded', u.status === 1 ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-500']">
                {{ u.status === 1 ? '正常' : '禁用' }}
              </span>
            </td>
            <td class="px-4 py-2.5 text-right">
              <button @click="toggle(u)" class="text-xs px-2.5 py-1 rounded border border-slate-300">
                {{ u.status === 1 ? '禁用' : '启用' }}
              </button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="users.length === 0" class="p-8 text-center text-sm text-slate-400">暂无用户</div>
    </div>

    <div class="flex justify-center gap-2" v-if="total > pageSize">
      <button @click="prev" :disabled="page === 1" class="px-3 py-1.5 text-sm border rounded-lg disabled:opacity-40">上一页</button>
      <span class="text-sm text-slate-500 py-1.5">{{ page }} / {{ Math.ceil(total / pageSize) }}</span>
      <button @click="next" :disabled="page >= Math.ceil(total / pageSize)" class="px-3 py-1.5 text-sm border rounded-lg disabled:opacity-40">下一页</button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const authStore = useAuthStore()
const users = ref([])
const keyword = ref('')
const page = ref(1)
const pageSize = 10
const total = ref(0)

async function load() {
  try {
    const res = await apiService.adminUsers({ keyword: keyword.value, page: page.value, pageSize })
    users.value = res.records || []
    total.value = res.total || 0
  } catch (e) {
    users.value = []
  }
}

function search() {
  page.value = 1
  load()
}

async function toggle(u) {
  const next = u.status === 1 ? 0 : 1
  await apiService.adminSetUserStatus(u.id, next)
  u.status = next
  authStore.showToast('已更新')
}

function prev() {
  if (page.value > 1) {
    page.value--
    load()
  }
}

function next() {
  page.value++
  load()
}

onMounted(load)
</script>
