<template>
  <div class="space-y-6">
    <div class="flex items-center gap-2">
      <button
        v-for="t in tabs"
        :key="t.key"
        @click="switchTab(t.key)"
        :class="[
          'px-4 py-2 text-sm font-medium rounded-lg border transition',
          active === t.key
            ? 'bg-indigo-600 text-white border-indigo-600'
            : 'bg-white text-slate-600 border-slate-300 hover:bg-slate-50'
        ]"
      >
        {{ t.label }}
      </button>
    </div>

    <div v-if="loading" class="bg-white rounded-xl border border-slate-200 p-8 text-center text-slate-400">
      加载中...
    </div>

    <div v-else-if="items.length === 0" class="bg-white rounded-xl border border-slate-200 py-16 text-center text-slate-500">
      暂无{{ currentLabel }}记录
    </div>

    <div v-else class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
      <router-link
        v-for="it in items"
        :key="it.productId + '-' + (it.time || '')"
        :to="`/product/${it.productId}`"
        class="bg-white p-4 rounded-xl border border-slate-200 hover:border-indigo-300 transition flex items-center gap-3"
      >
        <img :src="it.product.imageUrl" class="w-16 h-16 rounded-lg object-cover bg-slate-100 shrink-0" />
        <div class="min-w-0 flex-1">
          <div class="text-sm font-medium text-slate-900 truncate">{{ it.product.name }}</div>
          <div class="text-sm text-rose-600 font-bold mt-0.5">¥{{ it.product.price }}</div>
          <div class="text-[11px] text-slate-400 mt-0.5">
            {{ it.product.categoryName }}<span v-if="it.time"> · {{ fmt(it.time) }}</span>
          </div>
        </div>
      </router-link>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const authStore = useAuthStore()
const tabs = [
  { key: 'COLLECT', label: '我的收藏' },
  { key: 'WANT', label: '想要' },
  { key: 'BROWSE', label: '浏览历史' }
]
const active = ref('COLLECT')
const items = ref([])
const loading = ref(false)
const currentLabel = computed(() => tabs.find((t) => t.key === active.value)?.label || '')

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : ''
}

async function load() {
  loading.value = true
  try {
    const res = active.value === 'BROWSE'
      ? await apiService.myBrowse(1, 20)
      : await apiService.myInteractions(active.value, 1, 20)
    items.value = res.records || []
  } catch (e) {
    items.value = []
    authStore.showToast(e.message || '加载失败', 'error')
  } finally {
    loading.value = false
  }
}

function switchTab(k) {
  active.value = k
  load()
}

onMounted(load)
</script>
