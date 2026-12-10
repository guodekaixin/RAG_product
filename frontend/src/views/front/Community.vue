<template>
  <div class="max-w-2xl mx-auto space-y-5">
    <!-- 发布框 -->
    <div class="bg-white rounded-2xl border border-slate-200 p-5 space-y-3">
      <textarea v-model="content" rows="2" placeholder="分享你的山货/农家生活..." class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg"></textarea>

      <div v-if="draftImages.length" class="flex flex-wrap gap-2">
        <div v-for="(u, i) in draftImages" :key="i" class="relative">
          <img :src="u" class="w-16 h-16 rounded-lg object-cover bg-slate-100" />
          <button @click="draftImages.splice(i, 1)" class="absolute -top-1.5 -right-1.5 w-4 h-4 rounded-full bg-rose-500 text-white text-[10px] leading-4">×</button>
        </div>
      </div>
      <video v-if="videoUrl" :src="videoUrl" controls class="w-full max-h-56 rounded-lg bg-slate-900"></video>

      <div class="flex items-center gap-2">
        <label class="text-xs px-3 py-1.5 border border-slate-300 rounded-lg cursor-pointer hover:bg-slate-50">
          图片<input type="file" accept="image/*" multiple hidden @change="onImages" />
        </label>
        <label class="text-xs px-3 py-1.5 border border-slate-300 rounded-lg cursor-pointer hover:bg-slate-50">
          视频<input type="file" accept="video/*" hidden @change="onVideo" />
        </label>
        <button v-if="videoUrl" @click="videoUrl = ''" class="text-xs text-rose-600">移除视频</button>
        <span v-if="uploading" class="text-xs text-slate-400">上传中...</span>
        <button @click="publish" class="ml-auto px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm rounded-lg">发布</button>
      </div>
    </div>

    <!-- 切换 -->
    <div class="flex gap-2">
      <button
        v-for="t in tabs"
        :key="t.value"
        @click="switchTab(t.value)"
        :class="['px-4 py-1.5 text-sm rounded-lg border', tab === t.value ? 'bg-indigo-600 text-white border-indigo-600' : 'bg-white text-slate-600 border-slate-300']"
      >{{ t.label }}</button>
    </div>

    <div v-if="posts.length === 0" class="bg-white rounded-xl border border-slate-200 py-12 text-center text-slate-500">
      {{ tab === 'mine' ? '你还没有发过动态' : '还没有动态，来发第一条吧' }}
    </div>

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
        <template v-if="canEdit(p)">
          <button @click="startEdit(p)" class="text-xs text-indigo-600">编辑</button>
          <button @click="removePost(p.id)" class="text-xs text-red-500">删除</button>
        </template>
      </div>

      <template v-if="editingId === p.id">
        <textarea v-model="editContent" rows="3" class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg"></textarea>
        <div class="flex gap-2">
          <button @click="saveEdit(p)" class="px-3 py-1.5 text-sm bg-indigo-600 text-white rounded-lg">保存</button>
          <button @click="cancelEdit" class="px-3 py-1.5 text-sm border border-slate-300 rounded-lg">取消</button>
        </div>
      </template>
      <template v-else>
        <p class="text-sm text-slate-700 whitespace-pre-wrap">{{ p.content }}</p>
        <div v-if="images(p).length" class="grid grid-cols-3 gap-2">
          <img v-for="(img, i) in images(p)" :key="i" :src="img" class="w-full h-28 object-cover rounded-lg bg-slate-100" />
        </div>
        <video v-if="p.videoUrl" :src="p.videoUrl" controls class="w-full max-h-80 rounded-lg bg-slate-900"></video>
      </template>

      <div class="flex items-center gap-4 text-sm pt-2 border-t border-slate-100">
        <button @click="toggleLike(p)" :class="['flex items-center gap-1', p.liked ? 'text-rose-600' : 'text-slate-500']">
          <span>{{ p.liked ? '♥' : '♡' }}</span>
          <span>{{ p.likeCount || 0 }}</span>
        </button>
        <span class="text-slate-400 text-xs">评论 {{ p.commentCount || 0 }}</span>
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
const draftImages = ref([])
const videoUrl = ref('')
const uploading = ref(false)
const tab = ref('all')
const editingId = ref(null)
const editContent = ref('')
const myId = ref(null)
const commentsMap = reactive({})
const inputMap = reactive({})

const tabs = [
  { label: '广场', value: 'all' },
  { label: '我的动态', value: 'mine' }
]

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

function canEdit(p) {
  return authStore.isAdmin || (myId.value && p.userId === myId.value)
}

async function loadMe() {
  try {
    const me = await apiService.me()
    myId.value = me.id
  } catch (e) {
    myId.value = authStore.userInfo?.userId || null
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
    const res = tab.value === 'mine'
      ? await apiService.myDynamics({ page: 1, pageSize: 20 })
      : await apiService.dynamicPage({ page: 1, pageSize: 10 })
    posts.value = res.records || []
    for (const p of posts.value) loadComments(p.id)
  } catch (e) {
    posts.value = []
    authStore.showToast(e.message, 'error')
  }
}

function switchTab(v) {
  tab.value = v
  load()
}

async function onImages(e) {
  const files = [...(e.target.files || [])]
  if (!files.length) return
  uploading.value = true
  try {
    for (const f of files) {
      const url = await apiService.uploadImage(f)
      draftImages.value.push(url)
    }
  } catch (err) {
    authStore.showToast(err.message, 'error')
  } finally {
    uploading.value = false
    e.target.value = ''
  }
}

async function onVideo(e) {
  const f = e.target.files && e.target.files[0]
  if (!f) return
  uploading.value = true
  try {
    videoUrl.value = await apiService.uploadImage(f)
    authStore.showToast('视频已上传')
  } catch (err) {
    authStore.showToast(err.message, 'error')
  } finally {
    uploading.value = false
    e.target.value = ''
  }
}

async function publish() {
  if (!content.value.trim()) return authStore.showToast('请输入内容', 'warning')
  try {
    await apiService.createDynamic({
      content: content.value.trim(),
      images: JSON.stringify(draftImages.value),
      videoUrl: videoUrl.value || null
    })
    content.value = ''
    draftImages.value = []
    videoUrl.value = ''
    authStore.showToast('发布成功')
    load()
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

function startEdit(p) {
  editingId.value = p.id
  editContent.value = p.content
}

function cancelEdit() {
  editingId.value = null
  editContent.value = ''
}

async function saveEdit(p) {
  if (!editContent.value.trim()) return authStore.showToast('内容不能为空', 'warning')
  try {
    await apiService.updateDynamic(p.id, {
      content: editContent.value.trim(),
      images: p.images,
      videoUrl: p.videoUrl
    })
    authStore.showToast('已更新')
    cancelEdit()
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

onMounted(async () => {
  await loadMe()
  load()
})
</script>
