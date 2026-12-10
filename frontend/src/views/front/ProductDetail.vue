<template>
  <div class="space-y-5">
    <!-- 面包屑 -->
    <div class="text-xs text-slate-500 flex items-center gap-1.5">
      <router-link to="/market" class="hover:text-indigo-600">首页</router-link>
      <span>›</span>
      <span>{{ product?.categoryName || '商品分类' }}</span>
      <span>›</span>
      <span class="text-slate-700 truncate max-w-[320px]">{{ product?.name || '商品详情' }}</span>
    </div>

    <div v-if="loading" class="bg-white rounded-2xl p-8 border border-slate-200 animate-pulse h-80"></div>

    <div v-else-if="product" class="grid grid-cols-1 lg:grid-cols-[minmax(0,1fr)_320px] gap-5 items-start">
      <div class="space-y-5">
        <!-- 主商品卡：左图 + 右信息 -->
        <section class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
          <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
            <!-- 主图 + 缩略图 -->
            <div>
              <div class="rounded-xl overflow-hidden bg-slate-100 border border-slate-200 aspect-square">
                <img v-if="mainImage || product.imageUrl" :src="mainImage || product.imageUrl" :alt="product.name" class="w-full h-full object-cover" />
                <div v-else class="w-full h-full grid place-items-center text-7xl">📦</div>
              </div>
              <div v-if="gallery.length > 1" class="flex gap-2 mt-3 overflow-x-auto pb-1">
                <button
                  v-for="(g, i) in gallery"
                  :key="i"
                  @click="mainImage = g"
                  :class="['w-16 h-16 rounded-lg overflow-hidden border-2 shrink-0', mainImage === g ? 'border-indigo-500' : 'border-slate-200']"
                >
                  <img :src="g" class="w-full h-full object-cover" />
                </button>
              </div>
              <div class="flex flex-wrap items-center gap-4 text-xs text-slate-400 mt-4">
                <span>👁 {{ product.viewCount || 0 }} 浏览</span>
                <span>❤ {{ product.collectCount || 0 }} 收藏</span>
                <span>👍 {{ product.likeCount || 0 }} 点赞</span>
                <span>{{ commentTotal }} 条评价</span>
              </div>
              <div class="flex flex-wrap gap-3 text-[11px] text-emerald-700 mt-3 pt-3 border-t border-slate-100">
                <span>✓ 平台认证</span><span>✓ 产地直发</span><span>✓ 七天退换</span>
              </div>
            </div>

            <!-- 信息与购买 -->
            <div class="space-y-3">
              <div class="flex flex-wrap items-center gap-2">
                <span class="text-xs px-2.5 py-1 rounded-full bg-indigo-50 text-indigo-700 font-medium">{{ product.categoryName }}</span>
                <span :class="['text-xs px-2.5 py-1 rounded-full font-medium', product.status === 1 ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-200 text-slate-700']">
                  {{ product.status === 1 ? '现货在售' : '已下架' }}
                </span>
              </div>
              <h1 class="text-xl font-bold text-slate-900 leading-snug">{{ product.name }}</h1>
              <p class="text-xs text-slate-500">{{ product.description || '产地直供好物，详情见下方说明。' }}</p>

              <div class="bg-rose-50 rounded-xl px-4 py-3 flex items-baseline justify-between">
                <div>
                  <span class="text-2xl font-extrabold text-rose-600">¥{{ product.price.toFixed(2) }}</span>
                  <span class="ml-2 text-[11px] text-rose-500">包邮 · 实物特惠</span>
                </div>
                <div class="text-xs text-slate-600">库存 <span class="font-semibold text-slate-900">{{ product.stock }}</span> {{ product.unit || '件' }}</div>
              </div>

              <div class="text-xs text-slate-500 space-y-1.5">
                <div>发货地：{{ product.shippingPlace || product.origin || '产地直发' }}</div>
                <div>规格：{{ product.specification || product.unit || '标准装' }} · 品质：{{ condText }}</div>
                <div v-if="product.shelfLife">保质期：{{ product.shelfLife }}</div>
              </div>

              <div class="text-xs text-slate-600 pt-2 border-t border-slate-100">
                店铺：<span class="font-medium text-slate-800">平台认证卖家</span>
                <span class="ml-2 text-indigo-600">来自「{{ product.categoryName }}」专区</span>
              </div>

              <div class="flex items-center gap-3 text-xs pt-1">
                <span class="text-slate-500">数量</span>
                <div class="inline-flex border border-slate-300 rounded-lg overflow-hidden">
                  <button @click="buyForm.quantity = Math.max(1, buyForm.quantity - 1)" class="w-8 h-8 bg-slate-50 hover:bg-slate-100">−</button>
                  <input v-model.number="buyForm.quantity" type="number" min="1" class="w-12 h-8 text-center text-sm outline-none border-x border-slate-200" />
                  <button @click="buyForm.quantity = Math.min(product.stock || 99, buyForm.quantity + 1)" class="w-8 h-8 bg-slate-50 hover:bg-slate-100">+</button>
                </div>
              </div>

              <div class="flex flex-wrap gap-2 pt-2">
                <button @click="openBuy" class="flex-1 min-w-[130px] h-10 rounded-lg bg-indigo-600 text-white text-sm font-semibold hover:bg-indigo-700">立即购买（置单下单）</button>
                <button @click="contactSeller" class="flex-1 min-w-[130px] h-10 rounded-lg bg-indigo-50 text-indigo-700 text-sm font-semibold border border-indigo-200 hover:bg-indigo-100">联系卖家咨询</button>
              </div>
              <div class="flex gap-4 text-xs pt-1">
                <button @click="togglePref('WANT')" :class="pref.want ? 'text-indigo-600 font-semibold' : 'text-slate-500 hover:text-indigo-600'">♡ 想要 {{ product.wantCount || 0 }}</button>
                <button @click="togglePref('COLLECT')" :class="pref.collected ? 'text-rose-600 font-semibold' : 'text-slate-500 hover:text-rose-600'">☆ 收藏 {{ product.collectCount || 0 }}</button>
                <button @click="togglePref('LIKE')" :class="pref.liked ? 'text-amber-600 font-semibold' : 'text-slate-500 hover:text-amber-600'">👍 点赞 {{ product.likeCount || 0 }}</button>
              </div>
            </div>
          </div>

          <div class="mt-5 rounded-xl bg-sky-50 border border-sky-100 px-4 py-3 text-xs text-sky-800 flex flex-wrap items-center gap-2">
            <Sparkles class="w-4 h-4 text-sky-600 shrink-0" />
            <strong>🤖 本品 AI 导购点评：</strong>
            <span class="flex-1">{{ aiSummary }}</span>
            <button @click="askAiAboutProduct" class="text-sky-700 font-semibold hover:underline">问 AI 更多 →</button>
          </div>
        </section>

        <!-- Tab 区 -->
        <section class="bg-white rounded-2xl border border-slate-200 p-5">
          <div class="flex flex-wrap gap-6 border-b border-slate-200 pb-3 mb-4">
            <button
              v-for="t in tabs"
              :key="t.key"
              @click="activeTab = t.key"
              :class="['text-sm font-semibold pb-1', activeTab === t.key ? 'text-indigo-600 border-b-2 border-indigo-600' : 'text-slate-500 hover:text-slate-800']"
            >
              {{ t.label }}{{ t.key === 'reviews' ? ` (${commentTotal})` : '' }}
            </button>
          </div>

          <div v-if="activeTab === 'detail'" class="text-sm text-slate-600 leading-relaxed space-y-3">
            <p>{{ product.description || '该商品暂无更多描述，以下为系统收录信息。' }}</p>
            <div class="grid grid-cols-2 md:grid-cols-3 gap-x-6 gap-y-2 text-xs">
              <div>商品分类：{{ product.categoryName }}</div>
              <div>单位规格：{{ product.unit || '件' }} / {{ product.specification || '标准装' }}</div>
              <div>产地：{{ product.origin || '—' }}</div>
              <div>成色品质：{{ condText }}</div>
              <div>保质期：{{ product.shelfLife || '—' }}</div>
              <div>发货地：{{ product.shippingPlace || '产地直发' }}</div>
            </div>
            <div v-if="gallery.length > 1" class="grid grid-cols-2 md:grid-cols-4 gap-2 pt-2">
              <img v-for="(g, i) in gallery" :key="i" :src="g" class="w-full h-24 object-cover rounded-lg bg-slate-100" />
            </div>
          </div>

          <div v-else-if="activeTab === 'specs'" class="text-sm text-slate-600">
            <div class="grid grid-cols-2 md:grid-cols-3 gap-x-6 gap-y-3 text-xs">
              <div>商品名称：<span class="text-slate-800">{{ product.name }}</span></div>
              <div>分类：<span class="text-slate-800">{{ product.categoryName }}</span></div>
              <div>价格：<span class="text-rose-600 font-semibold">¥{{ product.price.toFixed(2) }}</span></div>
              <div>库存：<span class="text-slate-800">{{ product.stock }} {{ product.unit || '件' }}</span></div>
              <div>产地：<span class="text-slate-800">{{ product.origin || '—' }}</span></div>
              <div>发货说明：<span class="text-slate-800">{{ product.shippingDesc || '下单后尽快发出' }}</span></div>
            </div>
          </div>

          <div v-else-if="activeTab === 'reviews'" class="space-y-4">
            <div v-if="authStore.isLoggedIn" class="bg-slate-50 rounded-xl p-3 space-y-2">
              <div class="flex items-center gap-1 text-sm">
                <span class="text-xs text-slate-500">评分</span>
                <button v-for="n in 5" :key="n" @click="rating = n" :class="['text-lg leading-none', n <= rating ? 'text-amber-400' : 'text-slate-300']">★</button>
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
                <p class="text-sm text-slate-600 mt-1"><span class="text-amber-400 mr-1">{{ '★'.repeat(c.rating || 5) }}</span>{{ c.content }}</p>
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

          <div v-else class="space-y-3 text-sm text-slate-600">
            <p class="text-xs text-slate-500">基于本商品信息的 AI 问答与吃法推荐，支持继续追问：</p>
            <button
              v-for="q in aiQuestions(product.name)"
              :key="q"
              @click="router.push({ path: '/ai-guide', query: { prompt: q } })"
              class="block w-full text-left px-4 py-2.5 rounded-lg bg-sky-50 hover:bg-sky-100 text-sky-800 text-xs"
            >
              {{ q }} →
            </button>
          </div>
        </section>

        <!-- 相似推荐 -->
        <div v-if="similarList.length > 0" class="space-y-3">
          <h2 class="text-base font-bold text-slate-800 flex items-center gap-2"><Sparkles class="w-4 h-4 text-indigo-500" /> 基于向量语义的相似商品推荐</h2>
          <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <router-link v-for="item in similarList" :key="item.product.id" :to="`/product/${item.product.id}`" class="bg-white p-3 rounded-xl border border-slate-200 hover:border-indigo-300 transition flex items-center gap-3">
              <img :src="item.product.imageUrl" class="w-16 h-16 rounded-lg object-cover bg-slate-100 shrink-0" />
              <div class="min-w-0 flex-1">
                <div class="text-sm font-medium text-slate-900 truncate">{{ item.product.name }}</div>
                <div class="text-xs text-rose-600 font-bold mt-1">¥{{ item.product.price }}</div>
                <div class="text-[11px] text-indigo-600 mt-0.5">语义相似度 {{ (item.score * 100).toFixed(0) }}%</div>
              </div>
            </router-link>
          </div>
        </div>
      </div>

      <!-- 右侧栏：AI 导购 + 猜你喜欢 -->
      <aside class="space-y-4">
        <div class="bg-gradient-to-b from-sky-50 to-white rounded-xl border border-sky-100 p-4">
          <h3 class="text-sm font-bold text-slate-800 flex items-center gap-2"><Sparkles class="w-4 h-4 text-sky-600" /> 本品 AI 智能导购助手（RAG）</h3>
          <div class="mt-3 rounded-lg bg-white border border-slate-200 p-3 text-xs text-slate-600 space-y-2">
            <p><strong class="text-sky-700">AI 助手：</strong>关于本商品，您可以问我任何问题。已为您检索该商品详情与买家评价。</p>
            <p class="text-slate-400">建议问题：</p>
            <button v-for="q in quickQuestions" :key="q" @click="router.push({ path: '/ai-guide', query: { prompt: `${q}「${product.name}」？` } })" class="block w-full text-left px-2 py-1.5 rounded bg-slate-50 hover:bg-indigo-50 hover:text-indigo-700">
              {{ q }}
            </button>
          </div>
          <button @click="askAiAboutProduct" class="mt-3 w-full py-2 rounded-lg bg-indigo-600 text-white text-xs font-semibold hover:bg-indigo-700">开始流式对话 →</button>
        </div>

        <div v-if="similarList.length" class="bg-white rounded-xl border border-slate-200 p-4 space-y-3">
          <h3 class="text-sm font-bold text-slate-800">相似推荐 · 猜你喜欢</h3>
          <router-link v-for="item in similarList.slice(0, 3)" :key="item.product.id" :to="`/product/${item.product.id}`" class="flex gap-3 items-center group">
            <img :src="item.product.imageUrl" class="w-14 h-14 rounded-lg object-cover bg-slate-100 shrink-0" />
            <div class="min-w-0">
              <div class="text-xs font-medium text-slate-800 truncate group-hover:text-indigo-600">{{ item.product.name }}</div>
              <div class="text-xs text-rose-600 font-bold">¥{{ item.product.price }}</div>
              <div class="text-[10px] text-slate-400">规格 {{ item.product.unit || '件' }} · 产地 {{ item.product.origin || '—' }}</div>
            </div>
          </router-link>
        </div>
      </aside>
    </div>

    <!-- 立即购买弹窗 -->
    <div v-if="showBuy" class="fixed inset-0 bg-black/40 z-50 flex items-center justify-center p-4">
      <div class="bg-white rounded-2xl p-6 w-full max-w-md space-y-4">
        <h3 class="font-bold text-slate-900">购买「{{ product.name }}」</h3>
        <div v-if="addresses.length === 0" class="text-sm text-amber-700 bg-amber-50 p-3 rounded-lg">还没有收货地址，请先到「地址」页添加。</div>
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
          <button @click="submitOrder" class="px-4 py-2 text-sm bg-indigo-600 text-white rounded-lg">提交订单</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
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
const activeTab = ref('detail')
const tabs = [
  { key: 'detail', label: '商品详情' },
  { key: 'specs', label: '规格参数' },
  { key: 'reviews', label: '累计评价' },
  { key: 'qa', label: 'AI 问答与吃法推荐' }
]
const quickQuestions = ['适合送长辈吗？', '有什么吃法建议？', '性价比怎么样？']
function aiQuestions(name) {
  return [`${name}适合什么场景？`, `${name}的保存方法？`, `${name}和同类商品比怎么样？`]
}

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
const aiSummary = computed(() => {
  const d = (product.value?.description || '').trim()
  return d ? (d.length > 80 ? d.slice(0, 80) + '…' : d) : '本商品信息已收录，支持自然语言问答，点右侧「开始流式对话」了解更多。'
})
const COND_MAP = { 1: '特优', 2: '优选', 3: '标准', 4: '家常', 5: '其他' }
const condText = computed(() => COND_MAP[product.value?.conditionGrade] || '标准')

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
    await apiService.addComment({ productId: product.value.id, content: replyText.value.trim(), parentId: replyTo.value.id })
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
    activeTab.value = 'detail'
    if (authStore.isLoggedIn) {
      try {
        await apiService.recordBrowse(product.value.id)
        pref.value = await apiService.interactionStatus(product.value.id)
      } catch (e) {
        /* 偏好失败不影响详情 */
      }
    }
    await loadComments()
    const res = await apiService.semanticSearch({ query: product.value.name, hybrid: true, minScore: 0.5, isAdmin: authStore.isAdmin })
    similarList.value = res.filter((r) => r.product.id !== product.value.id).slice(0, 3)
  } catch (err) {
    authStore.showToast('商品详情加载失败：' + err.message, 'error')
  } finally {
    loading.value = false
  }
}

function askAiAboutProduct() {
  router.push({ path: '/ai-guide', query: { prompt: `请帮我详细分析一下「${product.value.name}」的优缺点及适用人群？` } })
}

async function handleDelete() {
  if (!confirm('确定要删除该商品吗？')) return
  await apiService.deleteProduct(product.value.id)
  authStore.showToast('已删除')
  router.push('/market')
}

watch(() => route.params.id, (newId) => { if (newId) loadDetail(newId) })
onMounted(() => { loadDetail(route.params.id) })
</script>
