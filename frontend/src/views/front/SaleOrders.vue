<template>
  <div class="space-y-6">
    <div class="flex items-center gap-2 flex-wrap">
      <button
        v-for="t in tabs"
        :key="t.label"
        @click="switchTab(t.value)"
        :class="[
          'px-4 py-2 text-sm font-medium rounded-lg border transition',
          active === t.value ? 'bg-indigo-600 text-white border-indigo-600' : 'bg-white text-slate-600 border-slate-300 hover:bg-slate-50'
        ]"
      >
        {{ t.label }}
      </button>
    </div>

    <div v-if="orders.length === 0" class="bg-white rounded-xl border border-slate-200 py-16 text-center text-slate-500">暂无销售订单</div>
    <div v-else class="space-y-3">
      <div v-for="o in orders" :key="o.id" class="bg-white p-4 rounded-xl border border-slate-200 flex flex-col sm:flex-row sm:items-center gap-4">
        <img :src="o.productImage" class="w-16 h-16 rounded-lg object-cover bg-slate-100 shrink-0" />
        <div class="flex-1 min-w-0">
          <div class="flex items-center gap-2">
            <span class="font-semibold text-slate-900 truncate">{{ o.productName }}</span>
            <span :class="['text-[11px] px-2 py-0.5 rounded font-medium', statusClass(o.status)]">{{ statusText(o.status) }}</span>
          </div>
          <div class="text-xs text-slate-500 mt-1">订单号 {{ o.orderNo }} · {{ fmt(o.createTime) }}</div>
          <div class="text-xs text-slate-500 mt-0.5">买家收货：{{ o.contactName }} {{ o.contactPhone }} · {{ o.address }}</div>
        </div>
        <div class="text-right">
          <div class="text-rose-600 font-bold">¥{{ Number(o.totalAmount).toFixed(2) }}</div>
          <div class="text-xs text-slate-400">× {{ o.quantity }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const authStore = useAuthStore()
const tabs = [
  { label: '全部', value: null },
  { label: '未支付', value: 0 },
  { label: '已支付', value: 1 },
  { label: '已取消', value: 2 },
  { label: '已完成', value: 3 }
]
const active = ref(null)
const orders = ref([])

const STATUS_TEXT = { 0: '未支付', 1: '已支付', 2: '已取消', 3: '已完成' }
const STATUS_CLASS = {
  0: 'bg-amber-50 text-amber-700',
  1: 'bg-indigo-50 text-indigo-700',
  2: 'bg-slate-100 text-slate-600',
  3: 'bg-emerald-50 text-emerald-700'
}
function statusText(s) { return STATUS_TEXT[s] || s }
function statusClass(s) { return STATUS_CLASS[s] || '' }
function fmt(t) { return t ? String(t).replace('T', ' ').slice(0, 19) : '' }

async function load() {
  try {
    const res = await apiService.saleOrders({ status: active.value, page: 1, pageSize: 20 })
    orders.value = res.records || []
  } catch (e) {
    orders.value = []
    authStore.showToast(e.message, 'error')
  }
}

function switchTab(v) {
  active.value = v
  load()
}

onMounted(load)
</script>
