<template>
  <div class="space-y-6">
    <!-- 操作区：同步单个商品（productId 输入 + [同步]） | [重试失败] | [全量重建] -->
    <div class="bg-white rounded-xl border border-slate-200 p-5 flex flex-wrap items-center justify-between gap-4">
      <div class="flex items-center gap-2">
        <input
          v-model="targetProductId"
          type="number"
          placeholder="输入商品 ID (如 103)"
          class="px-3 py-2 text-sm border border-slate-300 rounded-lg w-44"
        />
        <button
          @click="handleSyncSingle"
          :disabled="busy"
          class="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg disabled:opacity-50"
        >
          同步单个商品
        </button>
      </div>

      <div class="flex items-center gap-3">
        <button
          @click="handleRetryFailed"
          :disabled="busy"
          class="px-4 py-2 bg-amber-500 hover:bg-amber-600 text-white text-sm font-medium rounded-lg disabled:opacity-50"
        >
          重试失败任务
        </button>
        <button
          @click="handleRebuildAll"
          :disabled="busy"
          class="px-4 py-2 bg-slate-900 hover:bg-slate-800 text-white text-sm font-medium rounded-lg disabled:opacity-50"
        >
          全量重建向量库
        </button>
      </div>
    </div>

    <!-- 只读结果 / 日志提示区 -->
    <div class="bg-slate-900 text-emerald-400 font-mono text-xs p-4 rounded-xl border border-slate-800">
      <div class="text-slate-400 mb-1">// RAG 向量索引运维终端日志</div>
      <div>&gt; {{ opLog }}</div>
    </div>

    <!-- 状态表：商品ID / 同步状态（PENDING / SUCCESS / FAILED）/ 最后错误 / 最后同步时间 / 向量模型 -->
    <div class="bg-white rounded-xl border border-slate-200 overflow-hidden">
      <table class="w-full text-left border-collapse text-sm">
        <thead>
          <tr class="border-b border-slate-200 bg-slate-50 text-slate-600 text-xs">
            <th class="py-3 px-4">商品 ID</th>
            <th class="py-3 px-4">同步状态</th>
            <th class="py-3 px-4">最后错误信息</th>
            <th class="py-3 px-4">最后同步时间</th>
            <th class="py-3 px-4">向量模型</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-for="rec in records" :key="rec.productId" class="hover:bg-slate-50">
            <td class="py-3 px-4 font-mono font-semibold">#{{ rec.productId }}</td>
            <td class="py-3 px-4">
              <span
                :class="[
                  'px-2.5 py-0.5 rounded-full text-xs font-bold',
                  rec.status === 'SUCCESS'
                    ? 'bg-emerald-50 text-emerald-700'
                    : rec.status === 'FAILED'
                    ? 'bg-red-50 text-red-700'
                    : 'bg-amber-50 text-amber-700'
                ]"
              >
                {{ rec.status }}
              </span>
            </td>
            <td class="py-3 px-4 text-xs text-red-600 font-mono">{{ rec.lastError }}</td>
            <td class="py-3 px-4 text-xs text-slate-500">{{ rec.lastSyncTime }}</td>
            <td class="py-3 px-4 text-xs font-mono text-slate-600">{{ rec.embeddingModel }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { apiService } from '@/api/realService'

const records = ref([])
const targetProductId = ref('')
const busy = ref(false)
const opLog = ref('系统就绪，等待执行向量同步指令...')

async function loadRecords() {
  records.value = await apiService.getRagSyncStatus()
}

async function handleSyncSingle() {
  if (!targetProductId.value) return
  busy.value = true
  try {
    const msg = await apiService.syncSingleProduct(targetProductId.value)
    opLog.value = `[${new Date().toLocaleTimeString()}] ${msg}`
    targetProductId.value = ''
    await loadRecords()
  } catch (err) {
    opLog.value = `[ERROR] ${err.message}`
  } finally {
    busy.value = false
  }
}

async function handleRetryFailed() {
  busy.value = true
  try {
    const msg = await apiService.retryFailedRag()
    opLog.value = `[${new Date().toLocaleTimeString()}] ${msg}`
    await loadRecords()
  } finally {
    busy.value = false
  }
}

async function handleRebuildAll() {
  if (!confirm('全量重建将重新计算所有商品的 Embedding 向量，确认执行？')) return
  busy.value = true
  try {
    const msg = await apiService.rebuildAllRag()
    opLog.value = `[${new Date().toLocaleTimeString()}] ${msg}`
    await loadRecords()
  } finally {
    busy.value = false
  }
}

onMounted(loadRecords)
</script>
