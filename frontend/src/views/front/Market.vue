<template>
  <div class="space-y-6">
    <!-- 热门推荐 -->
    <div v-if="hot.length" class="space-y-3">
      <h2 class="font-bold text-slate-800 flex items-center gap-2">🔥 热门推荐</h2>
      <div class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
        <router-link
          v-for="h in hot"
          :key="h.id"
          :to="`/product/${h.id}`"
          class="bg-white rounded-xl border border-slate-200 p-2 hover:border-indigo-300 transition"
        >
          <img :src="h.imageUrl" class="w-full h-24 object-cover rounded-lg bg-slate-100" />
          <div class="text-xs font-medium text-slate-900 truncate mt-1">{{ h.name }}</div>
          <div class="text-xs text-rose-600 font-bold">¥{{ h.price }}</div>
          <div class="text-[10px] text-slate-400">浏览 {{ h.viewCount || 0 }}</div>
        </router-link>
      </div>
    </div>

    <!-- AI 需求解析 -->
    <div class="bg-gradient-to-r from-indigo-50 to-purple-50 p-4 rounded-xl border border-indigo-100 flex flex-wrap items-center gap-2">
      <span class="text-xs font-medium text-indigo-700 shrink-0">AI 需求解析</span>
      <input
        v-model="aiQuery"
        @keyup.enter="parseDemand"
        type="text"
        placeholder="用一句话说需求，如：200 元以内的土蜂蜜"
        class="flex-1 min-w-[220px] px-3.5 py-2 text-sm border border-indigo-200 rounded-lg focus:outline-none focus:border-indigo-500"
      />
      <button
        @click="parseDemand"
        :disabled="aiLoading"
        class="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 text-white text-sm font-medium rounded-lg"
      >
        {{ aiLoading ? '解析中...' : '解析并筛选' }}
      </button>
      <span v-if="aiReason" class="text-xs text-slate-600 w-full">{{ aiReason }}</span>
    </div>

    <!-- 筛选栏 -->
    <div class="bg-white p-4 rounded-xl border border-slate-200 flex flex-wrap items-center gap-3">
      <select
        v-model="filters.categoryId"
        @change="handleSearch"
        class="px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:border-indigo-500"
      >
        <option value="">全部分类</option>
        <optgroup v-for="top in categories" :key="top.id" :label="top.name">
          <option v-for="leaf in (top.children || [])" :key="leaf.id" :value="leaf.id">
            {{ leaf.name }}
          </option>
        </optgroup>
      </select>

      <!-- 仅管理员可见状态筛选 -->
      <select
        v-if="authStore.isAdmin"
        v-model="filters.status"
        @change="handleSearch"
        class="px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:border-indigo-500"
      >
        <option value="">全部状态</option>
        <option :value="1">已上架 (PUBLIC)</option>
        <option :value="0">已下架 (ADMIN_ONLY)</option>
      </select>

      <div class="flex-1 min-w-[200px] flex gap-2">
        <input
          v-model="filters.keyword"
          @keyup.enter="handleSearch"
          type="text"
          placeholder="输入商品名称或关键词筛选..."
          class="flex-1 px-3.5 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-500"
        />
        <button
          @click="handleSearch"
          class="px-5 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg"
        >
          搜索
        </button>
      </div>
    </div>

    <!-- 错误条 -->
    <div v-if="error" class="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-xl text-sm">
      {{ error }}
    </div>

    <!-- 加载骨架 -->
    <div v-if="loading" class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
      <div v-for="n in 3" :key="n" class="bg-white rounded-xl border border-slate-200 p-4 animate-pulse space-y-3">
        <div class="h-44 bg-slate-200 rounded-lg"></div>
        <div class="h-4 bg-slate-200 rounded w-3/4"></div>
        <div class="h-4 bg-slate-200 rounded w-1/2"></div>
      </div>
    </div>

    <!-- 空状态 -->
    <div
      v-else-if="products.length === 0"
      class="bg-white rounded-xl border border-slate-200 py-16 text-center text-slate-500"
    >
      <PackageOpen class="w-12 h-12 mx-auto text-slate-300 mb-3" />
      <p class="text-sm">暂无符合条件的商品</p>
    </div>

    <!-- 商品网格 -->
    <div v-else class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
      <div
        v-for="item in products"
        :key="item.id"
        class="bg-white rounded-xl border border-slate-200 overflow-hidden hover:shadow-md transition flex flex-col"
      >
        <router-link :to="`/product/${item.id}`" class="block relative h-48 bg-slate-100 overflow-hidden">
          <img
            :src="item.imageUrl"
            :alt="item.name"
            class="w-full h-full object-cover hover:scale-105 transition duration-300"
          />
          <span
            :class="[
              'absolute top-3 right-3 text-xs px-2 py-0.5 rounded font-medium',
              item.status === 1 ? 'bg-emerald-500 text-white' : 'bg-slate-700 text-white'
            ]"
          >
            {{ item.status === 1 ? '上架中' : '已下架' }}
          </span>
        </router-link>

        <div class="p-4 flex-1 flex flex-col justify-between space-y-3">
          <div>
            <div class="flex items-center justify-between gap-2 mb-1.5">
              <span class="text-xs px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 font-medium">
                {{ item.categoryName }}
              </span>
              <span class="text-xs text-slate-400">库存: {{ item.stock }} {{ item.unit || '件' }}</span>
            </div>
            <router-link
              :to="`/product/${item.id}`"
              class="font-semibold text-slate-900 hover:text-indigo-600 line-clamp-1 block"
            >
              {{ item.name }}
            </router-link>
            <p class="text-xs text-slate-500 line-clamp-2 mt-1">{{ item.description }}</p>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-between">
            <span class="text-lg font-bold text-rose-600">¥{{ item.price.toFixed(2) }}</span>

            <!-- ADMIN 额外带 [编辑]/[删除] -->
            <div v-if="authStore.isAdmin" class="flex items-center gap-2">
              <button
                @click="router.push('/admin/products')"
                class="text-xs px-2.5 py-1 rounded border border-slate-300 hover:bg-slate-50 text-slate-700"
              >
                编辑
              </button>
              <button
                @click="handleDelete(item.id)"
                class="text-xs px-2.5 py-1 rounded border border-red-200 hover:bg-red-50 text-red-600"
              >
                删除
              </button>
            </div>
            <router-link
              v-else
              :to="`/product/${item.id}`"
              class="text-xs font-medium text-indigo-600 hover:text-indigo-800"
            >
              查看详情 →
            </router-link>
          </div>
        </div>
      </div>
    </div>

    <!-- 分页器（默认每页 5 条） -->
    <Pagination
      v-model:page="page"
      :page-size="pageSize"
      :total="total"
      @update:page="fetchProducts"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { PackageOpen } from 'lucide-vue-next'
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
const pageSize = ref(5)
const total = ref(0)

const filters = reactive({
  categoryId: '',
  status: '',
  keyword: ''
})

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

const aiQuery = ref('')
const aiLoading = ref(false)
const aiReason = ref('')

async function parseDemand() {
  if (!aiQuery.value.trim()) return authStore.showToast('请先输入需求', 'warning')
  aiLoading.value = true
  try {
    const res = await apiService.aiParseDemand(aiQuery.value)
    filters.keyword = (res.keywords && res.keywords.length ? res.keywords.join(' ') : aiQuery.value) || ''
    // 只采用叶子分类：一级分类直接过滤会漏掉子分类商品
    const leaves = (categories.value || []).flatMap((t) => t.children || [])
    if (res.categoryId && leaves.some((l) => String(l.id) === String(res.categoryId))) {
      filters.categoryId = res.categoryId
    } else {
      filters.categoryId = ''
    }
    aiReason.value = res.reason ? `${res.reason}（已按关键词筛选）` : ''
    handleSearch()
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
