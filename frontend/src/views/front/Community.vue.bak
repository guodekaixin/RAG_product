<template>
  <div class="max-w-2xl mx-auto space-y-5">
    <!-- 发布框 -->
    <div class="bg-white rounded-2xl border border-slate-200 p-5 space-y-3">
      <textarea v-model="content" rows="2" placeholder="分享你的山货/农家生活..." class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg"></textarea>
      <div class="flex items-center gap-2">
        <input v-model="imageUrl" placeholder="图片 URL（可选）" class="flex-1 px-3 py-2 text-sm border border-slate-300 rounded-lg" />
        <button @click="publish" class="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm rounded-lg">发布</button>
      </div>
    </div>

    <div v-if="posts.length === 0" class="bg-white rounded-xl border border-slate-200 py-12 text-center text-slate-500">还没有动态，来发第一条吧</div>

    <!-- 动态列表 -->
    <div v-for="p in posts" :key="p.id" class="bg-white rounded-2xl border border-slate-200 p-5 space-y-3">
      <div class="flex items-center gap-2">
        <div class="w-8 h-8 rounded-full bg-indigo-100 text-indigo-700 flex items-center justify-center text-xs font-bold">
          {{ (p.userName || 'U').slice(0, 1) }}
        </div>
        <div class="flex-1">
          <div class="text-sm font-medium text-slate-900">{{ p.userName }}</div>
          <div class="text-[11px] text-slate-400">{{ fmt(p.createTime) }}</div>
        </div>
      </div>

      <p class="text-sm text-slate-700 whitespace-pre-wrap">{{ p.content }}</p>
      <div v-if="images(p).length" class="grid grid-cols-3 gap-2">
        <img v-for="(img, i) in images(p)" :key="i" :src="img" class="w-full h-28 object-cover rounded-lg bg-slate-100" />
      </div>

      <div class="flex items-center gap-4 text-sm pt-2 border-t border-slate-100">
        <button @click="toggleLike(p)" :class="['flex items-center gap-1', p.liked ? 'text-rose-600' : 'text-slate-500']">
          <span>{{ p.liked ? '♥' : '♡' }}</span>
          <span>{{ p.likeCount || 0 }}</span>
        </button>
        <span class="text-slate-400 text-xs">评论 {{ p.commentCount || 0 }}</span>
        <button v-if="authStore.isAdmin" @click="removePost(p.id)" class="ml-auto text-xs text-red-500">删除</button>
      </div>

      <!-- 评论 -->
      <div class="space-y-2 bg-slate-50 rounded-xl p-3">
        <div v-for="c in (commentsMap[p.id] || [])" :key="c.id" class="text-xs text-slate-600">
          <span class="font-medium text-slate-800">{{ c.userName }}</span>
          <span class="text-slate-400 mx-1">·</span>{{ c.content }}
          <span class="text-slate-400 ml-2">{{ fmt(c.createTime) }}</span>
        </div>
        <div class="flex gap-2 pt-1">
          <input v-model="inputMap[p.id]" @keyup.enter="submitComment(p)" placeholder="写评论..." class="flex-1 px-3 py-1.5 text-xs border border-slate-300 rounded-lg" />
          <button @click="submitComment(p)" class="px-3 py-1.5 text-xs bg-slate-800 text-white rounded-lg">发送</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const authStore = useAuthStore()
const posts = ref([])
const content = ref('')
const imageUrl = ref('')
const commentsMap = reactive({})
const inputMap = reactive({})

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : ''
}

function images(p) {
  try {
    const arr = p.images ? JSON.parse(p.images) : []
    return Array.isArray(arr) ? arr.filter(Boolean) : []
  } catch (e) {
    return []
  }
}

async function loadComments(postId) {
  try {
    const res = await apiService.dynamicComments(postId, 1, 20)
    commentsMap[postId] = res.records || []
  } catch (e) {
    commentsMap[postId] = []
  }
}

async function load() {
  try {
    const res = await apiService.dynamicPage({ page: 1, pageSize: 10 })
    posts.value = res.records || []
    for (const p of posts.value) {
      loadComments(p.id)
    }
  } catch (e) {
    posts.value = []
    authStore.showToast(e.message, 'error')
  }
}

async function publish() {
  if (!content.value.trim()) return authStore.showToast('请输入内容', 'warning')
  try {
    await apiService.createDynamic({
      content: content.value.trim(),
      images: imageUrl.value.trim() ? JSON.stringify([imageUrl.value.trim()]) : '[]'
    })
    content.value = ''
    imageUrl.value = ''
    authStore.showToast('发布成功')
    load()
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

async function toggleLike(p) {
  const res = await apiService.likeDynamic(p.id)
  p.liked = res.liked
  p.likeCount = res.count
}

async function submitComment(p) {
  const text = (inputMap[p.id] || '').trim()
  if (!text) return
  await apiService.addDynamicComment(p.id, text)
  inputMap[p.id] = ''
  p.commentCount = (p.commentCount || 0) + 1
  loadComments(p.id)
}

async function removePost(id) {
  if (!confirm('删除该动态？')) return
  await apiService.deleteDynamic(id)
  load()
}

onMounted(load)
</script>
