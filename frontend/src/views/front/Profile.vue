<template>
  <div class="max-w-2xl space-y-5">
    <h1 class="text-lg font-bold text-slate-900">个人资料</h1>

    <div v-if="loading" class="bg-white rounded-2xl border p-8 text-center text-slate-400">加载中...</div>
    <div v-else class="bg-white rounded-2xl border border-slate-200 p-6 space-y-5">
      <div class="flex items-center gap-4">
        <div class="w-16 h-16 rounded-full overflow-hidden bg-indigo-100 flex items-center justify-center text-indigo-700 font-bold text-xl">
          <img v-if="form.avatar" :src="form.avatar" class="w-full h-full object-cover" />
          <span v-else>{{ (form.nickname || 'U').slice(0, 1) }}</span>
        </div>
        <div>
          <div class="font-semibold text-slate-900">{{ form.username }}</div>
          <div class="text-xs text-slate-500">{{ form.roleCode }} · 注册于 {{ fmt(form.createTime) }}</div>
        </div>
        <div class="ml-auto">
          <input type="file" accept="image/*" @change="onAvatar" class="text-xs" />
        </div>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <div>
          <label class="block text-xs text-slate-500 mb-1">昵称</label>
          <input v-model="form.nickname" class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg" />
        </div>
        <div>
          <label class="block text-xs text-slate-500 mb-1">手机号</label>
          <input v-model="form.phone" class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg" />
        </div>
        <div class="sm:col-span-2">
          <label class="block text-xs text-slate-500 mb-1">邮箱</label>
          <input v-model="form.email" class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg" />
        </div>
      </div>

      <div class="flex gap-2">
        <button @click="save" class="px-4 py-2 bg-indigo-600 text-white text-sm rounded-lg">保存资料</button>
        <router-link to="/market" class="px-4 py-2 text-sm rounded-lg border border-slate-300">返回市场</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'

const authStore = useAuthStore()
const loading = ref(false)
const form = ref({ username: '', nickname: '', phone: '', email: '', avatar: '', roleCode: '', createTime: '' })

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 10) : ''
}

async function load() {
  loading.value = true
  try {
    const me = await apiService.me()
    form.value = {
      username: me.username,
      nickname: me.nickname,
      phone: me.phone || '',
      email: me.email || '',
      avatar: me.avatar || '',
      roleCode: me.roleCode,
      createTime: me.createTime
    }
  } catch (e) {
    authStore.showToast(e.message, 'error')
  } finally {
    loading.value = false
  }
}

async function onAvatar(e) {
  const f = e.target.files && e.target.files[0]
  if (!f) return
  try {
    form.value.avatar = await apiService.uploadImage(f)
    authStore.showToast('头像已上传，记得保存')
  } catch (err) {
    authStore.showToast(err.message, 'error')
  }
}

async function save() {
  try {
    const updated = await apiService.updateProfile({
      nickname: form.value.nickname,
      phone: form.value.phone,
      email: form.value.email,
      avatar: form.value.avatar
    })
    authStore.userInfo.nickname = updated.nickname
    authStore.userInfo.avatar = updated.avatar
    localStorage.setItem('rag_user', JSON.stringify(authStore.userInfo))
    authStore.showToast('资料已保存')
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

onMounted(load)
</script>
