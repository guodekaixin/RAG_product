<template>
  <div class="space-y-6 max-w-3xl">
    <div class="flex items-center gap-3">
      <router-link to="/orders" class="text-sm text-slate-500 hover:text-indigo-600">← 返回订单列表</router-link>
    </div>

    <div v-if="loading" class="bg-white rounded-2xl border border-slate-200 p-8 text-center text-slate-400">加载中...</div>
    <div v-else-if="!order" class="bg-white rounded-2xl border border-slate-200 p-8 text-center text-slate-400">订单不存在</div>

    <div v-else class="bg-white rounded-2xl border border-slate-200 p-6 space-y-5">
      <div class="flex items-center justify-between">
        <h1 class="text-lg font-bold text-slate-900">订单详情</h1>
        <span :class="['text-xs px-2.5 py-1 rounded font-medium', statusClass]">{{ statusText }}</span>
      </div>

      <div class="flex gap-4 items-center bg-slate-50 rounded-xl p-3">
        <img :src="order.productImage" class="w-20 h-20 rounded-lg object-cover bg-slate-200" />
        <div class="flex-1">
          <router-link :to="`/product/${order.productId}`" class="font-medium text-slate-900 hover:text-indigo-600">{{ order.productName }}</router-link>
          <div class="text-xs text-slate-500 mt-1">单价 ¥{{ Number(order.productPrice).toFixed(2) }} × {{ order.quantity }}</div>
        </div>
        <div class="text-rose-600 font-bold">¥{{ Number(order.totalAmount).toFixed(2) }}</div>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
        <div><span class="text-slate-400">订单号：</span>{{ order.orderNo }}</div>
        <div><span class="text-slate-400">下单时间：</span>{{ fmt(order.createTime) }}</div>
        <div><span class="text-slate-400">支付时间：</span>{{ fmt(order.paymentTime) || '—' }}</div>
        <div><span class="text-slate-400">收货人：</span>{{ order.contactName }} {{ order.contactPhone }}</div>
        <div class="sm:col-span-2"><span class="text-slate-400">收货地址：</span>{{ order.address }}</div>
        <div v-if="order.remark" class="sm:col-span-2"><span class="text-slate-400">备注：</span>{{ order.remark }}</div>
      </div>

      <div class="flex gap-2 pt-2 border-t border-slate-100">
        <button v-if="order.status === 0" @click="act('pay')" class="px-4 py-2 text-sm rounded-lg bg-indigo-600 text-white">支付</button>
        <button v-if="order.status === 0" @click="act('cancel')" class="px-4 py-2 text-sm rounded-lg border border-slate-300">取消订单</button>
        <button v-if="order.status === 1" @click="act('complete')" class="px-4 py-2 text-sm rounded-lg bg-emerald-600 text-white">确认完成</button>
        <button v-if="order.status === 2 || order.status === 3" @click="act('delete')" class="px-4 py-2 text-sm rounded-lg border border-red-200 text-red-600">删除订单</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const order = ref(null)
const loading = ref(false)

const STATUS = { 0: '未支付', 1: '已支付', 2: '已取消', 3: '已完成' }
const statusText = computed(() => (order.value ? STATUS[order.value.status] : ''))
const statusClass = computed(() => {
  const s = order.value?.status
  if (s === 0) return 'bg-amber-50 text-amber-700'
  if (s === 1) return 'bg-indigo-50 text-indigo-700'
  if (s === 3) return 'bg-emerald-50 text-emerald-700'
  return 'bg-slate-100 text-slate-600'
})

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : ''
}

async function load() {
  loading.value = true
  try {
    order.value = await apiService.orderDetail(route.params.id)
  } catch (e) {
    order.value = null
    authStore.showToast(e.message, 'error')
  } finally {
    loading.value = false
  }
}

async function act(type) {
  try {
    if (type === 'pay') await apiService.payOrder(order.value.id)
    if (type === 'cancel') await apiService.cancelOrder(order.value.id)
    if (type === 'complete') await apiService.completeOrder(order.value.id)
    if (type === 'delete') {
      await apiService.deleteOrder(order.value.id)
      authStore.showToast('已删除')
      router.push('/orders')
      return
    }
    authStore.showToast('操作成功')
    load()
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

onMounted(load)
</script>
