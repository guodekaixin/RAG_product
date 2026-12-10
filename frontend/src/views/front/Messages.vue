<template>
  <div class="bg-white rounded-2xl border border-slate-200 overflow-hidden flex h-[72vh]">
    <!-- 左侧：会话列表 -->
    <aside class="w-64 border-r border-slate-200 flex flex-col">
      <div class="p-3 border-b border-slate-100">
        <div class="text-xs text-slate-400 mb-1">发起新私信</div>
        <select @change="startWithUser" class="w-full px-2 py-1.5 text-sm border border-slate-300 rounded-lg bg-white">
          <option value="">选择用户...</option>
          <option v-for="u in users" :key="u.id" :value="u.id">{{ u.name }}</option>
        </select>
      </div>
      <div class="flex-1 overflow-auto">
        <button
          v-for="c in conversations"
          :key="c.peerId"
          @click="selectPeer(c)"
          :class="['w-full text-left px-3 py-2.5 border-b border-slate-50 hover:bg-slate-50', activePeer && activePeer.peerId === c.peerId ? 'bg-indigo-50' : '']"
        >
          <div class="flex items-center justify-between">
            <span class="text-sm font-medium text-slate-800">{{ c.peerName }}</span>
            <span v-if="c.unread" class="text-[10px] px-1.5 rounded-full bg-rose-500 text-white">{{ c.unread }}</span>
          </div>
          <div class="text-xs text-slate-400 truncate">{{ c.lastContent }}</div>
        </button>
        <div v-if="conversations.length === 0" class="p-4 text-xs text-slate-400 text-center">暂无会话</div>
      </div>
    </aside>

    <!-- 右侧：聊天区 -->
    <section class="flex-1 flex flex-col">
      <div v-if="!activePeer" class="flex-1 flex items-center justify-center text-sm text-slate-400">选择左侧会话或发起新私信</div>
      <template v-else>
        <header class="h-12 px-4 flex items-center border-b border-slate-100 font-medium text-slate-800 text-sm">
          {{ activePeer.peerName }}
        </header>
        <div ref="scrollBox" class="flex-1 overflow-auto p-4 space-y-3 bg-slate-50">
          <div v-for="m in messages" :key="m.id" :class="['flex', m.fromUserId === myId ? 'justify-end' : 'justify-start']">
            <div :class="['max-w-[70%] px-3 py-2 rounded-2xl text-sm', m.fromUserId === myId ? 'bg-indigo-600 text-white' : 'bg-white border border-slate-200 text-slate-700']">
              {{ m.content }}
            </div>
          </div>
          <div v-if="messages.length === 0" class="text-center text-xs text-slate-400 py-8">还没有消息，打个招呼吧</div>
        </div>
        <div class="p-3 border-t border-slate-100 flex gap-2">
          <input v-model="text" @keyup.enter="send" placeholder="输入消息..." class="flex-1 px-3 py-2 text-sm border border-slate-300 rounded-lg" />
          <button @click="send" class="px-4 py-2 bg-indigo-600 text-white text-sm rounded-lg">发送</button>
        </div>
      </template>
    </section>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const route = useRoute()
const authStore = useAuthStore()
const conversationList = ref([])
const conversations = conversationList
const users = ref([])
const activePeer = ref(null)
const messages = ref([])
const text = ref('')
const myId = ref(null)
const scrollBox = ref(null)
let timer = null

async function loadMe() {
  try {
    const me = await apiService.me()
    myId.value = me.id
  } catch (e) {
    myId.value = authStore.userInfo?.userId || null
  }
}

async function loadConversations() {
  try {
    conversationList.value = await apiService.messageConversations()
  } catch (e) {
    conversationList.value = []
  }
}

async function loadMessages() {
  if (!activePeer.value) return
  try {
    messages.value = await apiService.messagePage(activePeer.value.peerId)
    await nextTick()
    if (scrollBox.value) scrollBox.value.scrollTop = scrollBox.value.scrollHeight
  } catch (e) {
    messages.value = []
  }
}

async function selectPeer(c) {
  activePeer.value = { peerId: c.peerId, peerName: c.peerName }
  await loadMessages()
  await apiService.markRead(c.peerId)
  loadConversations()
}

async function startWithUser(e) {
  const id = Number(e.target.value)
  if (!id) return
  const u = users.value.find((x) => x.id === id)
  activePeer.value = { peerId: id, peerName: u ? u.name : '用户' + id }
  await loadMessages()
  e.target.value = ''
}

async function send() {
  if (!text.value.trim() || !activePeer.value) return
  await apiService.sendMessage(activePeer.value.peerId, text.value.trim())
  text.value = ''
  await loadMessages()
  loadConversations()
}

onMounted(async () => {
  await loadMe()
  try { users.value = await apiService.messageUsers() } catch (e) { users.value = [] }
  await loadConversations()
  if (route.query.peer) {
    activePeer.value = {
      peerId: Number(route.query.peer),
      peerName: route.query.name || '卖家'
    }
    await loadMessages()
    await apiService.markRead(activePeer.value.peerId)
    loadConversations()
  }
  timer = setInterval(() => {
    loadConversations()
    if (activePeer.value) loadMessages()
  }, 8000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>
