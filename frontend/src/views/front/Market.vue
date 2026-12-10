<template>
  <div class="space-y-5">
    <!-- AI 需求解析 -->
    <div class="bg-white rounded-2xl border border-slate-200 px-4 py-3 flex flex-wrap items-center gap-3 shadow-sm">
      <span class="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-800 shrink-0">
        <Sparkles class="w-4 h-4 text-indigo-500" /> AI 需求解析
      </span>
      <input
        v-model="aiQuery"
        @keyup.enter="parseDemand"
        type="text"
        placeholder="输入一句话需求，如“200元以内适合送长辈的土蜂蜜”"
        class="flex-1 min-w-[240px] px-4 py-2 text-sm bg-slate-50 border border-slate-200 rounded-full focus:outline-none focus:border-indigo-400 focus:bg-white"
      />
      <button
        @click="parseDemand"
        :disabled="aiLoading"
        class="px-5 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 text-white text-sm font-medium rounded-full shadow-sm"
      >
        {{ aiLoading ? '解析中...' : 'AI 解析筛选' }}
      </button>
      <span v-if="aiReason" class="text-xs text-slate-500 w-full pl-1">{{ aiReason }}</span>
    </div>

    <!-- 深色 Hero -->
    <div class="relative overflow-hidden rounded-2xl bg-gradient-to-br from-slate-900 via-blue-950 to-blue-800 text-white px-8 py-9 min-h-[230px] flex flex-col justify-between shadow-lg">
      <div class="absolute -right-12 -top-16 w-72 h-72 rounded-full bg-blue-500/20 blur-2xl"></div>
      <div class="absolute right-24 bottom-0 w-52 h-52 rounded-full bg-cyan-400/10 blur-2xl"></div>
      <div class="relative max-w-2xl">
        <span class="inline-block text-xs px-3 py-1 rounded-full bg-white/10 border border-white/20 mb-3">
          AI 智能导购入口 · 本地 RAG 语义检索
        </span>
        <h1 class="text-2xl sm:text-3xl font-bold leading-snug">说出你的吃法与场景<br />AI 帮你挑出地道好货</h1>
        <p class="text-sm text-blue-100 mt-2">大模型语义检索 · 实时流式对话，结果全部来自站内真实商品，支持多轮追问与引用溯源。</p>
      </div>
      <div class="relative flex flex-wrap gap-3 mt-6">
        <button @click="router.push('/ai-guide')" class="px-5 py-2.5 rounded-lg bg-white text-blue-900 text-sm font-semibold hover:bg-blue-50">
          进入 AI 导购助手（流式多轮）
        </button>
        <button @click="scrollToCatalog" class="px-5 py-2.5 rounded-lg border border-white/40 text-white text-sm font-medium hover:bg-white/10">
          浏览精选商品
        </button>
      </div>
    </div>

    <!-- 分类图标九宫格 -->
    <div class="grid grid-cols-5 sm:grid-cols-9 gap-2">
      <button
        v-for="(top, i) in categories"
        :key="top.id"
        @click="filterByCategory(String(top.id))"
        class="bg-white rounded-xl border border-slate-200 px-2 py-3 flex flex-col items-center gap-1.5 hover:border-indigo-300 hover:shadow-sm transition text-xs text-slate-700"
      >
        <span class="text-2xl leading-none">{{ categoryIcons[i % categoryIcons.length] }}</span>
        <span class="truncate w-full text-center">{{ top.name }}</span>
      </button>
      <button
        @click="filterByCategory('')"
        class="bg-white rounded-xl border border-slate-200 px-2 py-3 flex flex-col items-center gap-1.5 hover:border-indigo-300 hover:shadow-sm transition text-xs text-slate-700"
      >
        <span class="text-2xl leading-none">🧺</span>
        <span>全部分类</span>
      </button>
    </div>

    <!-- 热门推荐 -->
    <div v-if="hot.length" class="space-y-3">
      <h2 class="font-bold text-slate-800 flex items-center gap-2">🔥 热门推荐 · 按浏览量 Top 6 精选</h2>
      <div class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
        <router-link
          v-for="(h, i) in hot"
          :key="h.id"
          :to="`/product/${h.id}`"
          class="group bg-white rounded-xl border border-slate-200 overflow-hidden hover:border-indigo-300 hover:shadow-md transition"
        >
          <div class="relative h-28 bg-slate-100">
            <img v-if="h.imageUrl" :src="h.imageUrl" :alt="h.name" class="w-full h-full object-cover group-hover:scale-105 transition" />
            <div v-else class="w-full h-full grid place-items-center text-4xl">📦</div>
            <span class="absolute top-2 left-2 text-[10px] px-2 py-0.5 rounded bg-slate-900/75 text-white">
              {{ i === 0 ? '🏆 人气第一' : '热门推荐' }}
            </span>
          </div>
          <div class="p-2.5 space-y-1">
            <div class="text-xs font-medium text-slate-900 truncate">{{ h.name }}</div>
            <div class="text-sm font-bold text-rose-600">¥{{ h.price }}</div>
            <div class="flex items-center justify-between text-[10px] text-slate-400">
              <span>浏览 {{ h.viewCount || 0 }}</span>
              <span>❤ {{ h.likeCount || 0 }}</span>
            </div>
          </div>
        </router-link>
      </div>
    </div>

    <!-- 筛选 + 商品列表 -->
    <section id="catalogSection" class="space-y-4 scroll-mt-24">
      <div class="bg-white p-4 rounded-xl border border-slate-200 flex flex-wrap items-center gap-3">
        <select
          v-model="filters.categoryId"
          @change="handleSearch"
          class="px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:border-indigo-500"
        >
          <option value="">全部分类</option>
          <optgroup v-for="top in categories" :key="top.id" :label="top.name">
            <option v-for="leaf in (top.children || [])" :key="leaf.id" :value="leaf.id">{{ leaf.name }}</option>
          </optgroup>
        </select>
        <select
          v-if="authStore.isAdmin"
          v-model="filters.status"
          @change="handleSearch"
          class="px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white"
        >
          <option value="">全部状态</option>
          <option :value="1">已上架 (PUBLIC)</option>
          <option :value="0">已下架 (ADMIN_ONLY)</option>
        </select>
        <div class="flex items-center gap-1.5 text-xs text-slate-500">
          <span class="mr-1">排序</span>
          <button
            v-for="s in sorts"
            :key="s.key"
            @click="sortMode = s.key"
            :class="['px-2.5 py-1.5 rounded-lg border text-xs', sortMode === s.key ? 'bg-indigo-50 text-indigo-700 border-indigo-300 font-semibold' : 'bg-white border-slate-200 text-slate-600 hover:border-indigo-200']"
          >
            {{ s.label }}
          </button>
        </div>
        <div class="flex-1 min-w-[200px] flex gap-2">
          <input
            v-model="filters.keyword"
            @keyup.enter="handleSearch"
            type="text"
            placeholder="输入商品名称或关键词筛选..."
            class="flex-1 px-3.5 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-500"
          />
          <button @click="handleSearch" class="px-5 py-2 bg-indigo-600 text-white text-sm font-medium rounded-lg hover:bg-indigo-700">搜索</button>
        </div>
        <span class="text-xs text-slate-500">共 {{ total }} 款商品</span>
      </div>

      <div v-if="error" class="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-xl text-sm">{{ error }}</div>

      <div v-if="loading" class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-5">
        <div v-for="n in 4" :key="n" class="bg-white rounded-xl border border-slate-200 p-4 animate-pulse space-y-3">
          <div class="h-44 bg-slate-200 rounded-lg"></div>
          <div class="h-4 bg-slate-200 rounded w-3/4"></div>
          <div class="h-4 bg-slate-200 rounded w-1/2"></div>
        </div>
      </div>

      <div v-else-if="products.length === 0" class="bg-white rounded-xl border border-slate-200 py-16 text-center text-slate-500">
        <PackageOpen class="w-12 h-12 mx-auto text-slate-300 mb-3" />
        <p class="text-sm">暂无符合条件的商品</p>
      </div>

      <div v-else class="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-5">
        <div
          v-for="item in displayProducts"
          :key="item.id"
          class="bg-white rounded-xl border border-slate-200 overflow-hidden hover:shadow-md transition flex flex-col group"
        >
          <router-link :to="`/product/${item.id}`" class="block relative h-44 bg-slate-100 overflow-hidden">
            <img v-if="item.imageUrl" :src="item.imageUrl" :alt="item.name" class="w-full h-full object-cover group-hover:scale-105 transition duration-300" />
            <div v-else class="w-full h-full grid place-items-center text-5xl">📦</div>
            <span :class="['absolute top-2 right-2 text-[10px] px-2 py-0.5 rounded font-medium', item.status === 1 ? 'bg-emerald-500 text-white' : 'bg-slate-700 text-white']">
              {{ item.status === 1 ? '上架中' : '已下架' }}
            </span>
          </router-link>
          <div class="p-3.5 flex-1 flex flex-col justify-between space-y-2">
            <div>
              <div class="flex items-center justify-between gap-2 mb-1">
                <span class="text-[11px] px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 font-medium truncate">{{ item.categoryName }}</span>
                <span class="text-[10px] text-slate-400 shrink-0">库存 {{ item.stock }}</span>
              </div>
              <router-link :to="`/product/${item.id}`" class="font-semibold text-sm text-slate-900 hover:text-indigo-600 line-clamp-1 block">{{ item.name }}</router-link>
              <p class="text-xs text-slate-500 line-clamp-2 mt-1">{{ item.description }}</p>
            </div>
            <div class="pt-2 border-t border-slate-100 flex items-center justify-between">
              <span class="text-lg font-bold text-rose-600">¥{{ item.price.toFixed(2) }}</span>
              <div v-if="authStore.isAdmin" class="flex items-center gap-1.5">
                <button @click="router.push('/admin/products')" class="text-[11px] px-2 py-1 rounded border border-slate-300 hover:bg-slate-50">编辑</button>
                <button @click="handleDelete(item.id)" class="text-[11px] px-2 py-1 rounded border border-red-200 text-red-600 hover:bg-red-50">删除</button>
              </div>
              <span v-else class="text-[11px] text-slate-400">👁 {{ item.viewCount || 0 }} · ❤ {{ item.likeCount || 0 }}</span>
            </div>
          </div>
        </div>
      </div>

      <Pagination v-model:page="page" :page-size="pageSize" :total="total" @update:page="fetchProducts" />
    </section>

    <!-- 底部双卡 -->
    <div class="grid grid-cols-1 md:grid-cols-2 gap-4 pb-6">
      <div class="bg-white rounded-xl border border-slate-200 p-5">
        <h3 class="text-sm font-bold text-slate-800 flex items-center gap-2">🙋 社区好物动态</h3>
        <p class="text-xs text-slate-500 mt-1">看看大家都在用什么、怎么吃，真实使用笔记与买家食谱。</p>
        <router-link to="/community" class="inline-block mt-3 text-xs font-semibold text-indigo-600 hover:text-indigo-800">去看看 →</router-link>
      </div>
      <div class="bg-white rounded-xl border border-slate-200 p-5">
        <h3 class="text-sm font-bold text-slate-800 flex items-center gap-2">💬 AI 实时搜索建议 & 常见问题</h3>
        <p class="text-xs text-slate-500 mt-1">“适合火锅的蘸料怎么选？”“200 元内送长辈的土蜂蜜？” 直接问 AI。</p>
        <router-link to="/ai-guide" class="inline-block mt-3 text-xs font-semibold text-indigo-600 hover:text-indigo-800">进入 AI 导购 →</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { PackageOpen, Sparkles } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'
import Pagination from '@/components/Pagination.vue'

const router = useRouter()
const authStore = useAuthStore()

const categories = ref([])
const hot = ref([])
const products = ref([])
const loading = ref(false)
const error = ref('')
const page = ref(1)
const pageSize = ref(12)
const total = ref(0)
const sortMode = ref('default')
const categoryIcons = ['🌿', '🎒', '📚', '👗', '🏠', '📖', '🏕️', '💄', '🧺']
const sorts = [
  { key: 'default', label: '综合推荐' },
  { key: 'sales', label: '销量优先' },
  { key: 'price-asc', label: '价格从低到高' },
  { key: 'price-desc', label: '价格从高到低' }
]

const displayProducts = computed(() => {
  const list = [...products.value]
  if (sortMode.value === 'price-asc') list.sort((a, b) => a.price - b.price)
  else if (sortMode.value === 'price-desc') list.sort((a, b) => b.price - a.price)
  else if (sortMode.value === 'sales') list.sort((a, b) => (b.likeCount || 0) - (a.likeCount || 0))
  return list
})

const filters = reactive({ categoryId: '', status: '', keyword: '' })

async function fetchProducts() {
  loading.value = true
  error.value = ''
  try {
    const res = await apiService.getProducts({
      page: page.value,
      pageSize: pageSize.value,
      categoryId: filters.categoryId,
      status: filters.status,
      keyword: filters.keyword,
      isAdmin: authStore.isAdmin
    })
    products.value = res.records
    total.value = res.total
  } catch (err) {
    error.value = err.message || '加载商品失败'
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  fetchProducts()
}

function scrollToCatalog() {
  document.getElementById('catalogSection')?.scrollIntoView({ behavior: 'smooth' })
}

function filterByCategory(id) {
  filters.categoryId = id
  handleSearch()
  scrollToCatalog()
}

const aiQuery = ref('')
const aiLoading = ref(false)
const aiReason = ref('')

async function parseDemand() {
  if (!aiQuery.value.trim()) return authStore.showToast('请先输入需求', 'warning')
  aiLoading.value = true
  try {
    const res = await apiService.aiParseDemand(aiQuery.value)
    filters.keyword = (res.keywords && res.keywords.length ? res.keywords.join(' ') : aiQuery.value) || ''
    const leaves = (categories.value || []).flatMap((t) => t.children || [])
    filters.categoryId = res.categoryId && leaves.some((l) => String(l.id) === String(res.categoryId)) ? res.categoryId : ''
    aiReason.value = res.reason ? `${res.reason}（已按关键词筛选）` : ''
    handleSearch()
    scrollToCatalog()
  } catch (err) {
    authStore.showToast(err.message, 'error')
  } finally {
    aiLoading.value = false
  }
}

async function handleDelete(id) {
  if (!confirm('确认删除该商品吗？')) return
  await apiService.deleteProduct(id)
  authStore.showToast('商品已删除')
  fetchProducts()
}

onMounted(async () => {
  try {
    hot.value = await apiService.hotProducts(6)
  } catch (e) {
    hot.value = []
  }
  try {
    categories.value = await apiService.getCategoryTree()
  } catch (e) {
    categories.value = []
  }
  if (!categories.value.length) {
    const flat = await apiService.getCategories()
    categories.value = flat.map((c) => ({ ...c, children: [] }))
  }
  fetchProducts()
})
</script>
