<template>
  <div class="space-y-6">
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
      <div v-for="c in cards" :key="c.label" class="bg-white p-5 rounded-2xl border border-slate-200">
        <div class="text-xs text-slate-500">{{ c.label }}</div>
        <div class="text-2xl font-bold text-slate-900 mt-1">{{ c.value }}</div>
      </div>
    </div>

    <div class="bg-white p-5 rounded-2xl border border-slate-200">
      <h3 class="font-bold text-slate-800 mb-4">订单状态分布</h3>
      <div class="grid grid-cols-2 sm:grid-cols-4 gap-3">
        <div v-for="s in statusItems" :key="s.label" class="rounded-xl bg-slate-50 p-4 text-center">
          <div class="text-xl font-bold text-slate-900">{{ s.value }}</div>
          <div class="text-xs text-slate-500">{{ s.label }}</div>
        </div>
      </div>
    </div>

    <div class="bg-white p-5 rounded-2xl border border-slate-200">
      <h3 class="font-bold text-slate-800 mb-4">分类浏览量 Top 10</h3>
      <div v-if="catViews.length === 0" class="text-sm text-slate-400">暂无数据</div>
      <div v-else class="space-y-2">
        <div v-for="c in catViews" :key="c.categoryId" class="flex items-center gap-3">
          <span class="text-xs text-slate-600 w-28 truncate" :title="c.name">{{ c.name }}</span>
          <div class="flex-1 h-3 bg-slate-100 rounded-full overflow-hidden">
            <div class="h-full bg-indigo-500" :style="{ width: pct(c) + '%' }"></div>
          </div>
          <span class="text-xs text-slate-500 w-20 text-right">{{ c.views }} / {{ c.productCount }}件</span>
        </div>
      </div>
    </div>

    <div class="bg-white p-5 rounded-2xl border border-slate-200">
      <h3 class="font-bold text-slate-800">累计销售额</h3>
      <div class="text-3xl font-bold text-rose-600 mt-2">¥{{ Number(data.totalSales || 0).toFixed(2) }}</div>
      <p class="text-xs text-slate-400 mt-1">统计口径：已支付 + 已完成订单</p>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { apiService } from '@/api/realService'

const data = ref({})
const catViews = ref([])
const maxViews = computed(() => Math.max(1, ...catViews.value.map((c) => Number(c.views || 0))))
function pct(c) {
  return Math.round((Number(c.views || 0) / maxViews.value) * 100)
}
const cards = computed(() => [
  { label: '商品总数', value: data.value.productCount ?? '-' },
  { label: '分类总数', value: data.value.categoryCount ?? '-' },
  { label: '用户总数', value: data.value.userCount ?? '-' },
  { label: '订单总数', value: data.value.orderCount ?? '-' }
])
const statusItems = computed(() => {
  const s = data.value.orderStatus || {}
  return [
    { label: '未支付', value: s.unpaid || 0 },
    { label: '已支付', value: s.paid || 0 },
    { label: '已取消', value: s.canceled || 0 },
    { label: '已完成', value: s.completed || 0 }
  ]
})

onMounted(async () => {
  data.value = await apiService.dashboard()
  try {
    catViews.value = await apiService.categoryView()
  } catch (e) {
    catViews.value = []
  }
})
</script>
