<template>
  <div class="space-y-6">
    <!-- 顶部：搜索框回填 + 结果数量 + 开关（混合检索 hybrid / 相似度阈值） -->
    <div class="bg-white p-5 rounded-2xl border border-slate-200 space-y-4">
      <form @submit.prevent="doSearch" class="flex gap-3">
        <input
          v-model="query"
          type="text"
          placeholder="输入自然语言描述进行语义检索..."
          class="flex-1 px-4 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-indigo-500"
        />
        <button
          type="submit"
          class="px-6 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-xl"
        >
          语义检索
        </button>
      </form>

      <div class="flex flex-wrap items-center justify-between gap-4 pt-2 border-t border-slate-100 text-xs text-slate-600">
        <div>
          共检索到 <span class="font-bold text-indigo-600">{{ results.length }}</span> 条匹配结果
        </div>

        <div class="flex flex-wrap items-center gap-6">
          <label class="inline-flex items-center gap-2 cursor-pointer">
            <input type="checkbox" v-model="hybrid" @change="doSearch" class="rounded text-indigo-600" />
            <span class="font-medium">开启混合检索 (Hybrid: 向量 + 关键词)</span>
          </label>

          <div class="flex items-center gap-2">
            <span>相似度阈值 (score ≥ {{ minScore }}):</span>
            <input
              type="range"
              v-model.number="minScore"
              min="0.3"
              max="0.9"
              step="0.05"
              @change="doSearch"
              class="w-24 accent-indigo-600"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="text-center py-12 text-sm text-slate-500">正在进行向量相似度计算...</div>

    <!-- 空结果 / 低分提示 -->
    <div
      v-else-if="results.length === 0"
      class="bg-white rounded-2xl border border-slate-200 py-16 text-center space-y-2"
    >
      <p class="text-sm font-medium text-slate-700">未找到高于相似度阈值 ({{ minScore }}) 的商品</p>
      <p class="text-xs text-slate-400">建议调低相似度阈值，或尝试开启混合检索开关</p>
    </div>

    <!-- 结果列表：商品卡片 + 相似度分数 score + 可见范围标签（PUBLIC / ADMIN_ONLY） -->
    <div v-else class="space-y-4">
      <div
        v-for="item in results"
        :key="item.product.id"
        class="bg-white p-4 rounded-2xl border border-slate-200 hover:border-indigo-300 transition flex flex-col sm:flex-row gap-4 items-start sm:items-center"
      >
        <img
          :src="item.product.imageUrl"
          class="w-full sm:w-28 h-28 rounded-xl object-cover bg-slate-100 shrink-0"
        />

        <div class="flex-1 min-w-0 space-y-1.5">
          <div class="flex flex-wrap items-center gap-2">
            <!-- 相似度分数 score -->
            <span class="px-2.5 py-0.5 rounded-full bg-indigo-50 text-indigo-700 text-xs font-bold">
              Score: {{ item.score.toFixed(2) }} ({{ (item.score * 100).toFixed(0) }}%)
            </span>

            <!-- 可见范围标签 -->
            <span
              :class="[
                'px-2 py-0.5 rounded text-[11px] font-semibold',
                item.visibilityScope === 'PUBLIC'
                  ? 'bg-emerald-50 text-emerald-700'
                  : 'bg-amber-100 text-amber-800'
              ]"
            >
              {{ item.visibilityScope }}
            </span>

            <span class="text-xs text-slate-400">{{ item.product.categoryName }}</span>
          </div>

          <router-link
            :to="`/product/${item.product.id}`"
            class="text-base font-bold text-slate-900 hover:text-indigo-600 block"
          >
            {{ item.product.name }}
          </router-link>

          <p class="text-xs text-slate-500 line-clamp-2">{{ item.product.description }}</p>
        </div>

        <div class="sm:text-right shrink-0 w-full sm:w-auto flex sm:flex-col justify-between items-center sm:items-end gap-2 pt-2 sm:pt-0 border-t sm:border-t-0 border-slate-100">
          <div class="text-lg font-bold text-rose-600">¥{{ item.product.price.toFixed(2) }}</div>
          <router-link
            :to="`/product/${item.product.id}`"
            class="px-4 py-1.5 rounded-lg bg-slate-900 text-white text-xs hover:bg-slate-800"
          >
            查看详情
          </router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const query = ref('')
const hybrid = ref(true)
const minScore = ref(0.55)
const results = ref([])
const loading = ref(false)

async function doSearch() {
  if (!query.value.trim()) return
  router.replace({ query: { q: query.value.trim() } })
  loading.value = true
  try {
    results.value = await apiService.semanticSearch({
      query: query.value,
      hybrid: hybrid.value,
      minScore: minScore.value,
      isAdmin: authStore.isAdmin
    })
  } finally {
    loading.value = false
  }
}

watch(
  () => route.query.q,
  (newQ) => {
    if (newQ && newQ !== query.value) {
      query.value = String(newQ)
      doSearch()
    }
  }
)

onMounted(() => {
  query.value = String(route.query.q || '办公外设')
  doSearch()
})
</script>
