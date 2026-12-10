<template>
  <div class="max-w-3xl space-y-4">
    <div class="flex items-center justify-between">
      <h1 class="text-lg font-bold text-slate-900">通知中心</h1>
      <button @click="readAll" class="text-xs px-3 py-1.5 rounded-lg border border-slate-300 hover:bg-slate-50">全部标为已读</button>
    </div>

    <div v-if="loading" class="bg-white rounded-xl border p-8 text-center text-slate-400">加载中...</div>
    <div v-else-if="items.length === 0" class="bg-white rounded-xl border p-10 text-center text-slate-400">暂无通知</div>

    <div v-else class="bg-white rounded-xl border divide-y divide-slate-100">
      <div
        v-for="n in items"
        :key="n.id"
        :class="['p-4 flex gap-3 items-start', n.isRead ? '' : 'bg-indigo-50/40']"
      >
        <div class="flex-1">
          <div class="flex items-center gap-2">
            <span class="font-medium text-slate-800 text-sm">{{ n.title }}</span>
            <span v-if="!n.isRead" class="text-[10px] px-1.5 py-0.5 rounded bg-rose-500 text-white">未读</span>
            <span class="text-[11px] text-slate-400 ml-auto">{{ fmt(n.createTime) }}</span>
          </div>
          <p class="text-sm text-slate-600 mt-1">{{ n.content }}</p>
        </div>
        <button v-if="!n.isRead" @click="markRead(n)" class="text-xs text-indigo-600 shrink-0">标为已读</button>
      </div>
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
const items = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}

async function load() {
  loading.value = true
  try {
    const res = await apiService.notifications({ page: page.value, pageSize })
    items.value = res.records || []
    total.value = res.total || 0
  } catch (e) {
    items.value = []
  } finally {
    loading.value = false
  }
}

async function markRead(n) {
  await apiService.readNotification(n.id)
  n.isRead = 1
}

async function readAll() {
  await apiService.readAllNotifications()
  items.value.forEach((n) => (n.isRead = 1))
  authStore.showToast('已全部标为已读')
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
