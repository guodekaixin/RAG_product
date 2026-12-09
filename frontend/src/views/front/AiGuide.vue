<template>
  <div class="h-[calc(100vh-7.5rem)] grid grid-cols-1 lg:grid-cols-12 gap-4">
    <!-- 左侧：当前会话历史（多轮上下文列表） -->
    <aside class="hidden lg:flex lg:col-span-3 bg-white rounded-2xl border border-slate-200 flex-col overflow-hidden">
      <div class="p-4 border-b border-slate-100 flex items-center justify-between">
        <span class="font-semibold text-sm text-slate-800">会话历史</span>
        <button
          @click="createNewSession"
          class="text-xs px-2.5 py-1 bg-indigo-50 text-indigo-600 hover:bg-indigo-100 rounded-lg font-medium"
        >
          + 新对话
        </button>
      </div>
      <div class="flex-1 overflow-y-auto p-2 space-y-1">
        <button
          v-for="session in sessions"
          :key="session.id"
          @click="currentSessionId = session.id"
          :class="[
            'w-full text-left px-3 py-2.5 rounded-xl text-xs transition truncate',
            currentSessionId === session.id
              ? 'bg-indigo-50 text-indigo-700 font-medium'
              : 'text-slate-600 hover:bg-slate-50'
          ]"
        >
          {{ session.title }}
        </button>
      </div>
    </aside>

    <!-- 中间主区：对话流 + 输入区 -->
    <section class="lg:col-span-6 bg-white rounded-2xl border border-slate-200 flex flex-col overflow-hidden">
      <!-- 顶部状态栏 -->
      <div class="px-4 py-3 border-b border-slate-100 flex items-center justify-between bg-slate-50/50">
        <div class="flex items-center gap-2">
          <Bot class="w-5 h-5 text-indigo-600" />
          <span class="font-semibold text-sm text-slate-800">AI 智能导购助手</span>
        </div>
        <span v-if="isStreaming" class="text-xs text-indigo-600 flex items-center gap-1 animate-pulse">
          <Loader2 class="w-3.5 h-3.5 animate-spin" />
          正在检索并生成回答...
        </span>
      </div>

      <!-- 对话流 -->
      <div ref="chatContainer" class="flex-1 overflow-y-auto p-4 space-y-4">
        <!-- 空会话引导语 -->
        <div v-if="currentMessages.length === 0" class="h-full flex flex-col items-center justify-center text-center px-6">
          <div class="w-12 h-12 rounded-2xl bg-indigo-50 text-indigo-600 flex items-center justify-center mb-3">
            <Sparkles class="w-6 h-6" />
          </div>
          <h3 class="text-sm font-bold text-slate-800">有什么可以帮您挑选的？</h3>
          <p class="text-xs text-slate-500 mt-1 max-w-sm">
            我已接入全库商品向量知识库，支持自然语言需求理解与多轮对比推荐。
          </p>
          <div class="mt-4 flex flex-wrap justify-center gap-2">
            <button
              v-for="tip in quickPrompts"
              :key="tip"
              @click="sendQuickPrompt(tip)"
              class="text-xs px-3 py-1.5 rounded-full bg-slate-100 hover:bg-indigo-50 hover:text-indigo-700 text-slate-600 transition"
            >
              {{ tip }}
            </button>
          </div>
        </div>

        <!-- 消息气泡 -->
        <div
          v-for="(msg, index) in currentMessages"
          :key="index"
          :class="['flex flex-col', msg.role === 'user' ? 'items-end' : 'items-start']"
        >
          <div
            :class="[
              'max-w-[88%] rounded-2xl px-4 py-3 text-sm leading-relaxed whitespace-pre-wrap',
              msg.role === 'user'
                ? 'bg-indigo-600 text-white rounded-br-none'
                : 'bg-slate-100 text-slate-800 rounded-bl-none'
            ]"
          >
            {{ msg.content }}
            <span v-if="msg.streaming" class="inline-block w-1.5 h-4 ml-1 bg-indigo-600 animate-pulse align-middle"></span>

            <!-- 助手气泡内嵌「引用来源」Chip：形如 商品#ID · 相似度 -->
            <div v-if="msg.sources && msg.sources.length > 0" class="mt-3 pt-2.5 border-t border-slate-200/80">
              <div class="text-[11px] text-slate-500 mb-1.5 font-medium">引用知识库来源：</div>
              <div class="flex flex-wrap gap-1.5">
                <router-link
                  v-for="src in msg.sources"
                  :key="src.productId"
                  :to="`/product/${src.productId}`"
                  class="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-white border border-indigo-200 text-indigo-700 hover:bg-indigo-50 text-xs font-medium shadow-sm transition"
                >
                  <span>商品#{{ src.productId }}</span>
                  <span class="text-slate-300">·</span>
                  <span>相似度 {{ (src.score * 100).toFixed(0) }}%</span>
                </router-link>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区 + 开关（流式输出 / 混合检索 hybrid） -->
      <div class="p-3 border-t border-slate-200 bg-white space-y-2.5">
        <div class="flex items-center gap-4 px-1 text-xs text-slate-600">
          <label class="inline-flex items-center gap-1.5 cursor-pointer">
            <input type="checkbox" v-model="streamMode" class="rounded text-indigo-600 focus:ring-indigo-500" />
            <span>流式输出 (SSE)</span>
          </label>
          <label class="inline-flex items-center gap-1.5 cursor-pointer">
            <input type="checkbox" v-model="hybridMode" class="rounded text-indigo-600 focus:ring-indigo-500" />
            <span>混合检索 (Hybrid)</span>
          </label>
        </div>

        <form @submit.prevent="handleSend" class="flex gap-2">
          <input
            v-model="inputText"
            type="text"
            placeholder="输入您的购物理想条件，支持多轮追问..."
            class="flex-1 px-4 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-indigo-500"
          />
          <button
            type="submit"
            :disabled="isStreaming || !inputText.trim()"
            class="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-xl disabled:opacity-50"
          >
            发送
          </button>
        </form>
      </div>
    </section>

    <!-- 右侧（可选）：本次回答引用的商品卡片区 -->
    <aside class="hidden lg:flex lg:col-span-3 bg-white rounded-2xl border border-slate-200 flex-col overflow-hidden">
      <div class="p-4 border-b border-slate-100 font-semibold text-sm text-slate-800">
        本次引用商品 ({{ latestReferencedProducts.length }})
      </div>
      <div class="flex-1 overflow-y-auto p-3 space-y-3 bg-slate-50/50">
        <div v-if="latestReferencedProducts.length === 0" class="text-center text-xs text-slate-400 py-12">
          对话命中知识库后，相关商品卡片将在此展示
        </div>
        <router-link
          v-for="src in latestReferencedProducts"
          :key="src.productId"
          :to="`/product/${src.productId}`"
          class="block bg-white p-3 rounded-xl border border-slate-200 hover:border-indigo-400 transition shadow-sm"
        >
          <img :src="src.product.imageUrl" class="w-full h-28 object-cover rounded-lg bg-slate-100 mb-2" />
          <div class="flex items-center justify-between text-[11px] mb-1">
            <span class="text-indigo-600 font-semibold">商品#{{ src.productId }}</span>
            <span class="px-1.5 py-0.5 rounded bg-emerald-50 text-emerald-700">
              匹配 {{ (src.score * 100).toFixed(0) }}%
            </span>
          </div>
          <div class="text-xs font-bold text-slate-800 line-clamp-1">{{ src.product.name }}</div>
          <div class="text-sm font-bold text-rose-600 mt-1">¥{{ src.product.price }}</div>
        </router-link>
      </div>
    </aside>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { Bot, Sparkles, Loader2 } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const route = useRoute()
const authStore = useAuthStore()

const streamMode = ref(true)
const hybridMode = ref(true)
const inputText = ref('')
const isStreaming = ref(false)
const chatContainer = ref(null)

const quickPrompts = [
  '推荐一套适合程序员的高效办公外设',
  '2000元左右有什么降噪效果好的耳机？',
  '久坐办公买哪款椅子比较好？'
]

const sessions = ref([
  { id: 1, title: '默认导购会话', messages: [] }
])
const currentSessionId = ref(1)

const currentSession = computed(() => sessions.value.find((s) => s.id === currentSessionId.value))
const currentMessages = computed(() => currentSession.value?.messages || [])

const latestReferencedProducts = computed(() => {
  const msgs = currentMessages.value
  for (let i = msgs.length - 1; i >= 0; i--) {
    if (msgs[i].role === 'assistant' && msgs[i].sources?.length) {
      return msgs[i].sources
    }
  }
  return []
})

function createNewSession() {
  const newId = Date.now()
  sessions.value.unshift({
    id: newId,
    title: `新会话 ${sessions.value.length + 1}`,
    messages: []
  })
  currentSessionId.value = newId
}

function scrollToBottom() {
  nextTick(() => {
    if (chatContainer.value) {
      chatContainer.value.scrollTop = chatContainer.value.scrollHeight
    }
  })
}

function sendQuickPrompt(text) {
  inputText.value = text
  handleSend()
}

async function handleSend() {
  const text = inputText.value.trim()
  if (!text || isStreaming.value) return

  if (currentSession.value.messages.length === 0) {
    currentSession.value.title = text.slice(0, 14)
  }

  currentSession.value.messages.push({ role: 'user', content: text })
  inputText.value = ''
  isStreaming.value = true
  scrollToBottom()

  const assistantMsg = {
    role: 'assistant',
    content: '',
    sources: [],
    streaming: true
  }
  currentSession.value.messages.push(assistantMsg)

  try {
    await apiService.chatWithAi({
      message: text,
      hybrid: hybridMode.value,
      stream: streamMode.value,
      isAdmin: authStore.isAdmin,
      onSources: (sources) => {
        assistantMsg.sources = sources
        scrollToBottom()
      },
      onChunk: (chunk) => {
        assistantMsg.content += chunk
        scrollToBottom()
      },
      onDone: () => {
        assistantMsg.streaming = false
        isStreaming.value = false
        scrollToBottom()
      }
    })
  } catch (err) {
    assistantMsg.streaming = false
    isStreaming.value = false
    authStore.setRagDegraded(true, 'LLM 服务响应异常，已触发降级保护')
  }
}

onMounted(() => {
  if (route.query.prompt) {
    inputText.value = String(route.query.prompt)
    handleSend()
  }
})
</script>
