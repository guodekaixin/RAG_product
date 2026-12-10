<template>
  <div class="space-y-4">
    <h1 class="text-lg font-bold text-slate-900">操作日志</h1>

    <div class="bg-white rounded-xl border border-slate-200 overflow-hidden">
      <table class="w-full text-sm">
        <thead class="bg-slate-50 text-slate-500 text-xs">
          <tr>
            <th class="text-left px-4 py-2.5">时间</th>
            <th class="text-left px-4 py-2.5">操作人</th>
            <th class="text-left px-4 py-2.5">模块</th>
            <th class="text-left px-4 py-2.5">方法</th>
            <th class="text-left px-4 py-2.5">路径</th>
            <th class="text-right px-4 py-2.5">状态</th>
            <th class="text-right px-4 py-2.5">耗时</th>
            <th class="text-left px-4 py-2.5">IP</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-for="l in logs" :key="l.id">
            <td class="px-4 py-2.5 text-xs text-slate-500">{{ fmt(l.createTime) }}</td>
            <td class="px-4 py-2.5">{{ l.username || '—' }}</td>
            <td class="px-4 py-2.5 text-xs">{{ l.module }}</td>
            <td class="px-4 py-2.5">
              <span :class="['text-[11px] px-1.5 py-0.5 rounded font-medium', methodClass(l.method)]">{{ l.method }}</span>
            </td>
            <td class="px-4 py-2.5 text-xs text-slate-600 truncate max-w-[240px]">{{ l.uri }}</td>
            <td class="px-4 py-2.5 text-right">
              <span :class="l.status < 400 ? 'text-emerald-600' : 'text-rose-600'">{{ l.status }}</span>
            </td>
            <td class="px-4 py-2.5 text-right text-xs text-slate-500">{{ l.costMs }} ms</td>
            <td class="px-4 py-2.5 text-xs text-slate-400">{{ l.ip }}</td>
          </tr>
        </tbody>
      </table>
      <div v-if="logs.length === 0" class="p-8 text-center text-sm text-slate-400">暂无日志（做一次后台写操作后出现）</div>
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
import { apiService } from '@/api/realService'

const logs = ref([])
const page = ref(1)
const pageSize = 20
const total = ref(0)

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : ''
}
function methodClass(m) {
  if (m === 'POST') return 'bg-emerald-50 text-emerald-700'
  if (m === 'PUT') return 'bg-amber-50 text-amber-700'
  if (m === 'DELETE') return 'bg-rose-50 text-rose-700'
  return 'bg-slate-100 text-slate-600'
}

async function load() {
  try {
    const res = await apiService.adminLogs({ page: page.value, pageSize })
    logs.value = res.records || []
    total.value = res.total || 0
  } catch (e) {
    logs.value = []
  }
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
