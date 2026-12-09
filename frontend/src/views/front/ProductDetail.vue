<template>
  <div class="space-y-8">
    <div v-if="loading" class="bg-white rounded-2xl p-8 border border-slate-200 animate-pulse h-80"></div>

    <div v-else-if="product" class="bg-white rounded-2xl border border-slate-200 overflow-hidden">
      <div class="grid grid-cols-1 md:grid-cols-2 gap-8 p-6 md:p-8">
        <!-- 左：大图占位 -->
        <div class="rounded-xl overflow-hidden bg-slate-100 border border-slate-200 aspect-square max-h-[420px]">
          <img :src="product.imageUrl" :alt="product.name" class="w-full h-full object-cover" />
        </div>

        <!-- 右：商品信息与操作 -->
        <div class="flex flex-col justify-between space-y-6">
          <div class="space-y-4">
            <div class="flex items-center gap-2">
              <span class="text-xs px-2.5 py-1 rounded-full bg-indigo-50 text-indigo-700 font-medium">
                {{ product.categoryName }}
              </span>
              <span
                :class="[
                  'text-xs px-2.5 py-1 rounded-full font-medium',
                  product.status === 1 ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-200 text-slate-700'
                ]"
              >
                {{ product.status === 1 ? '在售中 (PUBLIC)' : '已下架 (ADMIN_ONLY)' }}
              </span>
            </div>

            <h1 class="text-2xl font-bold text-slate-900">{{ product.name }}</h1>

            <div class="bg-slate-50 p-4 rounded-xl flex items-baseline justify-between">
              <div>
                <span class="text-xs text-slate-500 block">参考售价</span>
                <span class="text-3xl font-bold text-rose-600">¥{{ product.price.toFixed(2) }}</span>
              </div>
              <div class="text-right text-sm text-slate-600">
                剩余库存：<span class="font-semibold text-slate-900">{{ product.stock }}</span> 件
              </div>
            </div>

            <div>
              <h3 class="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-2">商品详细描述</h3>
              <p class="text-sm text-slate-600 leading-relaxed">{{ product.description }}</p>
            </div>

            <div class="grid grid-cols-2 gap-x-4 gap-y-2 text-sm text-slate-600">
              <div v-if="product.unit">单位：{{ product.unit }}</div>
              <div v-if="product.origin">产地：{{ product.origin }}</div>
              <div v-if="product.specification">规格：{{ product.specification }}</div>
              <div v-if="product.shelfLife">保质期：{{ product.shelfLife }}</div>
              <div v-if="product.shippingPlace">发货地：{{ product.shippingPlace }}</div>
              <div v-if="product.conditionGrade">品质：{{ condText }}</div>
            </div>
          </div>

          <!-- 按钮区：[问 AI] / [返回列表] / ADMIN 额外 [编辑]/[删除] -->
          <div class="pt-4 border-t border-slate-100 flex flex-wrap items-center gap-3">
            <button @click="togglePref('WANT')" :class="prefBtn('want')">想要 {{ product.wantCount || 0 }}</button>
            <button @click="togglePref('COLLECT')" :class="prefBtn('collected')">收藏 {{ product.collectCount || 0 }}</button>
            <button @click="togglePref('LIKE')" :class="prefBtn('liked')">点赞 {{ product.likeCount || 0 }}</button>
            <button
              @click="askAiAboutProduct"
              class="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-xl flex items-center gap-2 shadow-sm"
            >
              <Sparkles class="w-4 h-4" />
              <span>问 AI 导购</span>
            </button>

            <button
              @click="router.push('/market')"
              class="px-4 py-2.5 bg-white border border-slate-300 hover:bg-slate-50 text-slate-700 text-sm font-medium rounded-xl"
            >
              返回列表
            </button>

            <template v-if="authStore.isAdmin">
              <button
                @click="router.push('/admin/products')"
                class="px-4 py-2.5 bg-slate-800 hover:bg-slate-700 text-white text-sm font-medium rounded-xl"
              >
                编辑商品
              </button>
              <button
                @click="handleDelete"
                class="px-4 py-2.5 bg-red-50 hover:bg-red-100 text-red-600 text-sm font-medium rounded-xl"
              >
                删除
              </button>
            </template>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部（可选）：相似推荐（来自语义搜索） -->
    <div v-if="similarList.length > 0" class="space-y-4">
      <h2 class="text-base font-bold text-slate-800 flex items-center gap-2">
        <Sparkles class="w-4 h-4 text-indigo-500" />
        <span>基于向量语义的相似商品推荐</span>
      </h2>
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <router-link
          v-for="item in similarList"
          :key="item.product.id"
          :to="`/product/${item.product.id}`"
          class="bg-white p-4 rounded-xl border border-slate-200 hover:border-indigo-300 transition flex items-center gap-3"
        >
          <img :src="item.product.imageUrl" class="w-16 h-16 rounded-lg object-cover bg-slate-100 shrink-0" />
          <div class="min-w-0 flex-1">
            <div class="text-sm font-medium text-slate-900 truncate">{{ item.product.name }}</div>
            <div class="text-xs text-rose-600 font-bold mt-1">¥{{ item.product.price }}</div>
            <div class="text-[11px] text-indigo-600 mt-0.5">语义相似度: {{ (item.score * 100).toFixed(0) }}%</div>
          </div>
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Sparkles } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const product = ref(null)
const similarList = ref([])
const loading = ref(false)
const pref = ref({ want: false, collected: false, liked: false })
const COND_MAP = { 1: '特优', 2: '优选', 3: '标准', 4: '家常', 5: '其他' }
const condText = computed(() => COND_MAP[product.value?.conditionGrade] || '标准')

function prefBtn(key) {
  return [
    'px-4 py-2.5 text-sm font-medium rounded-xl border',
    pref.value[key]
      ? 'bg-indigo-50 border-indigo-300 text-indigo-700'
      : 'bg-white border-slate-300 text-slate-700 hover:bg-slate-50'
  ]
}

async function togglePref(type) {
  if (!product.value) return
  const res = await apiService.toggleInteraction(product.value.id, type)
  if (type === 'WANT') {
    product.value.wantCount = res.count
    pref.value.want = res.active
  } else if (type === 'COLLECT') {
    product.value.collectCount = res.count
    pref.value.collected = res.active
  } else {
    product.value.likeCount = res.count
    pref.value.liked = res.active
  }
}

async function loadDetail(id) {
  loading.value = true
  try {
    product.value = await apiService.getProductById(id, authStore.isAdmin)
    if (authStore.isLoggedIn) {
      try {
        await apiService.recordBrowse(product.value.id)
        pref.value = await apiService.interactionStatus(product.value.id)
      } catch (e) {
        /* 偏好失败不影响详情 */
      }
    }
    // 获取相似推荐
    const res = await apiService.semanticSearch({
      query: product.value.name,
      hybrid: true,
      minScore: 0.5,
      isAdmin: authStore.isAdmin
    })
    similarList.value = res.filter((r) => r.product.id !== product.value.id).slice(0, 3)
  } catch (err) {
    authStore.showToast(err.message, 'error')
    router.push('/market')
  } finally {
    loading.value = false
  }
}

function askAiAboutProduct() {
  router.push({
    path: '/ai-guide',
    query: { prompt: `请帮我详细分析一下「${product.value.name}」的优缺点及适用人群？` }
  })
}

async function handleDelete() {
  if (!confirm('确定要删除该商品吗？')) return
  await apiService.deleteProduct(product.value.id)
  authStore.showToast('已删除')
  router.push('/market')
}

watch(
  () => route.params.id,
  (newId) => {
    if (newId) loadDetail(newId)
  }
)

onMounted(() => {
  loadDetail(route.params.id)
})
</script>
