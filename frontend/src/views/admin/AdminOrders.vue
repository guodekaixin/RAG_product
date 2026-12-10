<template>
  <div class="space-y-4">
    <div class="flex items-center gap-2 flex-wrap">
      <h1 class="text-lg font-bold text-slate-900 mr-2">订单管理</h1>
      <button
        v-for="t in tabs"
        :key="t.label"
        @click="switchTab(t.value)"
        :class="[
          'px-3 py-1.5 text-sm rounded-lg border',
          active === t.value ? 'bg-indigo-600 text-white border-indigo-600' : 'bg-white text-slate-600 border-slate-300'
        ]"
      >
        {{ t.label }}
      </button>
    </div>

    <div class="bg-white rounded-xl border border-slate-200 overflow-hidden">
      <table class="w-full text-sm">
        <thead class="bg-slate-50 text-slate-500 text-xs">
          <tr>
            <th class="text-left px-4 py-2.5">订单号</th>
            <th class="text-left px-4 py-2.5">商品</th>
            <th class="text-left px-4 py-2.5">买家收货</th>
            <th class="text-right px-4 py-2.5">金额</th>
            <th class="text-left px-4 py-2.5">状态</th>
            <th class="text-left px-4 py-2.5">时间</th>
            <th class="text-right px-4 py-2.5">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-for="o in orders" :key="o.id">
            <td class="px-4 py-2.5 text-slate-500 text-xs">{{ o.orderNo }}</td>
            <td class="px-4 py-2.5">
              <div class="flex items-center gap-2">
                <img :src="o.productImage" class="w-8 h-8 rounded object-cover bg-slate-100" />
                <span class="truncate max-w-[160px]">{{ o.productName }}</span>
              </div>
            </td>
            <td class="px-4 py-2.5 text-xs text-slate-600">{{ o.contactName }} {{ o.contactPhone }}</td>
            <td class="px-4 py-2.5 text-right text-rose-600 font-medium">¥{{ Number(o.totalAmount).toFixed(2) }}</td>
            <td class="px-4 py-2.5">
              <span :class="['text-[11px] px-2 py-0.5 rounded', statusClass(o.status)]">{{ statusText(o.status) }}</span>
            </td>
            <td class="px-4 py-2.5 text-xs text-slate-500">{{ fmt(o.createTime) }}</td>
            <td class="px-4 py-2.5 text-right">
              <router-link :to="`/orders/${o.id}`" class="text-xs px-2.5 py-1 rounded border border-slate-300">查看</router-link>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="orders.length === 0" class="p-8 text-center text-sm text-slate-400">暂无订单</div>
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

const tabs = [
  { label: '全部', value: null },
  { label: '未支付', value: 0 },
  { label: '已支付', value: 1 },
  { label: '已取消', value: 2 },
  { label: '已完成', value: 3 }
]
const active = ref(null)
const orders = ref([])
const page = ref(1)
const pageSize = 10
const total = ref(0)

const STATUS = { 0: '未支付', 1: '已支付', 2: '已取消', 3: '已完成' }
function statusText(s) {
  return STATUS[s] || s
}
function statusClass(s) {
  if (s === 0) return 'bg-amber-50 text-amber-700'
  if (s === 1) return 'bg-indigo-50 text-indigo-700'
  if (s === 3) return 'bg-emerald-50 text-emerald-700'
  return 'bg-slate-100 text-slate-600'
}
function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}

async function load() {
  try {
    const res = await apiService.adminOrders({ status: active.value, page: page.value, pageSize })
    orders.value = res.records || []
    total.value = res.total || 0
  } catch (e) {
    orders.value = []
  }
}

function switchTab(v) {
  active.value = v
  page.value = 1
  load()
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
