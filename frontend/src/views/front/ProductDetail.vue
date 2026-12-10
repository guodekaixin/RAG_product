<template>
  <div class="space-y-8">
    <div v-if="loading" class="bg-white rounded-2xl p-8 border border-slate-200 animate-pulse h-80"></div>

    <div v-else-if="product" class="bg-white rounded-2xl border border-slate-200 overflow-hidden">
      <div class="grid grid-cols-1 md:grid-cols-2 gap-8 p-6 md:p-8">
        <!-- 左：商品图（多图轮播） -->
        <div class="space-y-2">
          <div class="rounded-xl overflow-hidden bg-slate-100 border border-slate-200 aspect-square max-h-[420px]">
            <img :src="mainImage || product.imageUrl" :alt="product.name" class="w-full h-full object-cover" />
          </div>
          <div v-if="gallery.length > 1" class="flex gap-2 overflow-x-auto pb-1">
            <button
              v-for="(g, i) in gallery"
              :key="i"
              @click="mainImage = g"
              :class="['w-16 h-16 rounded-lg overflow-hidden border-2 shrink-0', mainImage === g ? 'border-indigo-500' : 'border-slate-200']"
            >
              <img :src="g" class="w-full h-full object-cover" />
            </button>
          </div>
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
            <button @click="contactSeller" class="px-4 py-2.5 text-sm font-medium rounded-xl border border-indigo-200 text-indigo-600 hover:bg-indigo-50">联系卖家</button>
            <button @click="openBuy" class="px-5 py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-medium rounded-xl">立即购买</button>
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

    <!-- 商品评价 -->
    <div class="bg-white rounded-2xl border border-slate-200 p-6 space-y-4">
      <h2 class="font-bold text-slate-800">商品评价（{{ commentTotal }}）</h2>
      <div v-if="authStore.isLoggedIn" class="space-y-2">
        <div class="flex items-center gap-1 text-sm">
          <span class="text-xs text-slate-500">评分</span>
          <button
            v-for="n in 5"
            :key="n"
            @click="rating = n"
            :class="['text-lg leading-none', n <= rating ? 'text-amber-400' : 'text-slate-300']"
          >★</button>
          <span class="text-xs text-slate-400 ml-1">{{ rating }} 星</span>
        </div>
        <div class="flex gap-2">
          <input v-model="commentText" @keyup.enter="submitComment" placeholder="写下你的评价..." class="flex-1 px-3 py-2 text-sm border border-slate-300 rounded-lg" />
          <button @click="submitComment" class="px-4 py-2 bg-indigo-600 text-white text-sm rounded-lg">发表</button>
        </div>
      </div>
      <div v-if="comments.length === 0" class="text-sm text-slate-400">暂无评价，来做第一个评价的人吧。</div>
      <div v-else class="space-y-3">
        <div v-for="c in topComments" :key="c.id" class="border-b border-slate-100 pb-3">
          <div class="flex items-center gap-2 text-sm">
            <span class="font-medium text-slate-800">{{ c.userName }}</span>
            <span class="text-xs text-slate-400">{{ fmtTime(c.createTime) }}</span>
            <button v-if="authStore.isLoggedIn" @click="startReply(c)" class="text-xs text-indigo-600">回复</button>
            <button v-if="authStore.isAdmin" @click="removeComment(c.id)" class="text-xs text-red-500 ml-auto">删除</button>
          </div>
          <p class="text-sm text-slate-600 mt-1">
            <span class="text-amber-400 mr-1">{{ '★'.repeat(c.rating || 5) }}</span>{{ c.content }}
          </p>

          <div v-if="repliesOf(c.id).length" class="mt-2 ml-4 pl-3 border-l-2 border-slate-100 space-y-1.5">
            <div v-for="r in repliesOf(c.id)" :key="r.id" class="text-sm">
              <span class="font-medium text-slate-700">{{ r.userName }}</span>
              <span class="text-[11px] text-slate-400 ml-1">{{ fmtTime(r.createTime) }}</span>
              <span class="text-slate-600">：{{ r.content }}</span>
            </div>
          </div>

          <div v-if="replyTo && replyTo.id === c.id" class="mt-2 flex gap-2">
            <input v-model="replyText" @keyup.enter="submitReply" :placeholder="`回复 @${replyTo.userName}`" class="flex-1 px-3 py-1.5 text-sm border border-slate-300 rounded-lg" />
            <button @click="submitReply" class="px-3 py-1.5 text-sm bg-indigo-600 text-white rounded-lg">发送</button>
            <button @click="cancelReply" class="px-3 py-1.5 text-sm border border-slate-300 rounded-lg">取消</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 立即购买弹窗 -->
    <div v-if="showBuy" class="fixed inset-0 bg-black/40 z-50 flex items-center justify-center p-4">
      <div class="bg-white rounded-2xl p-6 w-full max-w-md space-y-4">
        <h3 class="font-bold text-slate-900">购买「{{ product.name }}」</h3>
        <div v-if="addresses.length === 0" class="text-sm text-amber-700 bg-amber-50 p-3 rounded-lg">
          还没有收货地址，请先到「地址」页添加。
        </div>
        <select v-else v-model="buyForm.addressId" class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg">
          <option value="" disabled>选择收货地址</option>
          <option v-for="a in addresses" :key="a.id" :value="a.id">{{ a.contactName }} {{ a.contactPhone }} · {{ a.address }}</option>
        </select>
        <div class="flex items-center gap-3">
          <span class="text-sm text-slate-600">数量</span>
          <input v-model.number="buyForm.quantity" type="number" min="1" class="w-24 px-3 py-2 text-sm border border-slate-300 rounded-lg" />
          <span class="text-sm text-slate-500">合计 ¥{{ (Number(product.price) * buyForm.quantity).toFixed(2) }}</span>
        </div>
        <input v-model="buyForm.remark" placeholder="备注（可选）" class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg" />
        <div class="flex justify-end gap-2 pt-2">
          <button @click="showBuy = false" class="px-4 py-2 text-sm bg-slate-100 rounded-lg">取消</button>
          <button @click="submitOrder" class="px-4 py-2 text-sm bg-emerald-600 text-white rounded-lg">提交订单</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, reactive, watch, onMounted } from 'vue'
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
const showBuy = ref(false)
const addresses = ref([])
const buyForm = reactive({ quantity: 1, addressId: '', remark: '' })
const comments = ref([])
const commentTotal = ref(0)
const commentText = ref('')
const rating = ref(5)
const mainImage = ref('')
const gallery = computed(() => {
  const p = product.value
  if (!p) return []
  let arr = []
  try {
    arr = p.imagesJson ? JSON.parse(p.imagesJson) : []
  } catch (e) {
    arr = []
  }
  if (!Array.isArray(arr) || arr.length === 0) arr = [p.imageUrl].filter(Boolean)
  return arr
})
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

async function contactSeller() {
  try {
    const res = await apiService.openMessageSession(product.value.id)
    router.push({ path: '/messages', query: { peer: res.peerId, name: res.peerName } })
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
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

async function openBuy() {
  try {
    addresses.value = await apiService.getAddresses()
  } catch (e) {
    addresses.value = []
  }
  const def = addresses.value.find((a) => a.isDefault === 1) || addresses.value[0]
  buyForm.addressId = def ? def.id : ''
  buyForm.quantity = 1
  buyForm.remark = ''
  showBuy.value = true
}

async function submitOrder() {
  if (!buyForm.addressId) {
    authStore.showToast('请选择收货地址', 'warning')
    return
  }
  try {
    await apiService.createOrder({
      productId: product.value.id,
      quantity: buyForm.quantity,
      addressId: buyForm.addressId,
      remark: buyForm.remark
    })
    showBuy.value = false
    authStore.showToast('下单成功')
    router.push('/orders')
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

async function loadComments() {
  if (!product.value) return
  try {
    const res = await apiService.getComments(product.value.id, 1, 20)
    comments.value = res.records || []
    commentTotal.value = res.total || 0
  } catch (e) {
    comments.value = []
  }
}

async function submitComment() {
  if (!commentText.value.trim()) return
  try {
    await apiService.addComment({ productId: product.value.id, content: commentText.value.trim(), rating: rating.value })
    commentText.value = ''
    rating.value = 5
    authStore.showToast('评价成功')
    loadComments()
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

async function removeComment(id) {
  if (!confirm('删除该评价？')) return
  await apiService.deleteComment(id)
  loadComments()
}

const topComments = computed(() => comments.value.filter((c) => !c.parentId))
function repliesOf(id) {
  return comments.value.filter((c) => c.parentId === id)
}

const replyTo = ref(null)
const replyText = ref('')

function startReply(c) {
  replyTo.value = { id: c.id, userName: c.userName }
  replyText.value = ''
}

function cancelReply() {
  replyTo.value = null
  replyText.value = ''
}

async function submitReply() {
  if (!replyText.value.trim() || !replyTo.value) return
  try {
    await apiService.addComment({
      productId: product.value.id,
      content: replyText.value.trim(),
      parentId: replyTo.value.id
    })
    replyText.value = ''
    replyTo.value = null
    authStore.showToast('回复成功')
    loadComments()
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

function fmtTime(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : ''
}

async function loadDetail(id) {
  loading.value = true
  try {
    product.value = await apiService.getProductById(id, authStore.isAdmin)
    mainImage.value = (gallery.value[0] || product.value.imageUrl || '')
    if (authStore.isLoggedIn) {
      try {
        await apiService.recordBrowse(product.value.id)
        pref.value = await apiService.interactionStatus(product.value.id)
      } catch (e) {
        /* 偏好失败不影响详情 */
      }
    }
    await loadComments()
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
