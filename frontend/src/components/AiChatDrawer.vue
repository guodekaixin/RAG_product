<template>
  <div>
    <!-- 悬浮触发按钮 -->
    <button
      v-if="!open && route.path !== '/ai-guide'"
      @click="open = true"
      class="fixed bottom-6 right-6 z-40 bg-indigo-600 hover:bg-indigo-700 text-white px-4 py-3 rounded-full shadow-lg flex items-center gap-2 text-sm font-medium transition"
    >
      <Bot class="w-5 h-5" />
      <span>AI 导购助手</span>
    </button>

    <!-- 侧边抽屉面板 -->
    <div
      v-if="open"
      class="fixed inset-y-0 right-0 z-50 w-96 bg-white shadow-2xl border-l border-slate-200 flex flex-col"
    >
      <div class="px-4 py-3 bg-indigo-600 text-white flex items-center justify-between">
        <div class="flex items-center gap-2 font-medium">
          <Bot class="w-5 h-5" />
          <span>快捷 AI 导购</span>
        </div>
        <div class="flex items-center gap-2">
          <router-link
            to="/ai-guide"
            @click="open = false"
            class="text-xs bg-indigo-500 hover:bg-indigo-400 px-2 py-1 rounded"
          >
            全屏对话
          </router-link>
          <button @click="open = false" class="p-1 hover:bg-indigo-500 rounded">
            <X class="w-4 h-4" />
          </button>
        </div>
      </div>

      <div class="flex-1 overflow-y-auto p-4 space-y-3 bg-slate-50">
        <div v-if="messages.length === 0" class="text-center text-slate-400 text-xs py-10">
          输入您的购物需求，例如：“推荐一款适合写代码的键盘”
        </div>
        <div
          v-for="(msg, idx) in messages"
          :key="idx"
          :class="['flex flex-col', msg.role === 'user' ? 'items-end' : 'items-start']"
        >
          <div
            :class="[
              'max-w-[85%] rounded-lg px-3 py-2 text-xs leading-relaxed whitespace-pre-wrap',
              msg.role === 'user'
                ? 'bg-indigo-600 text-white'
                : 'bg-white border border-slate-200 text-slate-700'
            ]"
          >
            {{ msg.content }}
            <div v-if="msg.sources?.length" class="mt-2 pt-2 border-t border-slate-100 flex flex-wrap gap-1">
              <router-link
                v-for="src in msg.sources"
                :key="src.productId"
                :to="`/product/${src.productId}`"
                @click="open = false"
                class="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 hover:bg-indigo-100 text-[11px]"
              >
                商品#{{ src.productId }} · {{ (src.score * 100).toFixed(0) }}%
              </router-link>
            </div>
          </div>
        </div>
      </div>

      <form @submit.prevent="handleSend" class="p-3 border-t border-slate-200 bg-white flex gap-2">
        <input
          v-model="input"
          type="text"
          placeholder="问问 AI 推荐..."
          class="flex-1 text-sm border border-slate-300 rounded-lg px-3 py-1.5 focus:outline-none focus:border-indigo-500"
        />
        <button
          type="submit"
          :disabled="loading || !input.trim()"
          class="bg-indigo-600 text-white px-3 py-1.5 rounded-lg text-sm hover:bg-indigo-700 disabled:opacity-50"
        >
          发送
        </button>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Bot, X } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const open = ref(false)
const input = ref('')
const loading = ref(false)
const messages = ref([])

async function handleSend() {
  if (!authStore.isLoggedIn) {
    open.value = false
    router.push('/login')
    return
  }
  const text = input.value.trim()
  if (!text || loading.value) return

  messages.value.push({ role: 'user', content: text })
  input.value = ''
  loading.value = true

  const aiMsg = { role: 'assistant', content: '', sources: [] }
  messages.value.push(aiMsg)

  await apiService.chatWithAi({
    message: text,
    hybrid: true,
    stream: true,
    isAdmin: authStore.isAdmin,
    onSources: (srcs) => {
      aiMsg.sources = srcs
    },
    onChunk: (chunk) => {
      aiMsg.content += chunk
    },
    onDone: () => {
      loading.value = false
    }
  })
}
</script>
