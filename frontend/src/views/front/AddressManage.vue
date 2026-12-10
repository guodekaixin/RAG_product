<template>
  <div class="space-y-6">
    <div class="bg-white p-5 rounded-2xl border border-slate-200 space-y-3">
      <h2 class="text-base font-bold text-slate-800">{{ form.id ? '编辑地址' : '新增地址' }}</h2>
      <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <input v-model="form.contactName" placeholder="收货人" class="px-3 py-2 text-sm border border-slate-300 rounded-lg" />
        <input v-model="form.contactPhone" placeholder="电话" class="px-3 py-2 text-sm border border-slate-300 rounded-lg" />
      </div>
      <input v-model="form.address" placeholder="详细地址" class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg" />
      <div class="flex items-center gap-3">
        <label class="flex items-center gap-2 text-sm text-slate-600">
          <input v-model="form.isDefault" type="checkbox" :true-value="1" :false-value="0" /> 设为默认
        </label>
        <button @click="save" class="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm rounded-lg">保存</button>
        <button v-if="form.id" @click="reset" class="px-4 py-2 bg-slate-100 text-slate-600 text-sm rounded-lg">取消编辑</button>
      </div>
    </div>

    <div v-if="list.length === 0" class="bg-white rounded-xl border border-slate-200 py-12 text-center text-slate-500">暂无地址</div>
    <div v-else class="grid grid-cols-1 sm:grid-cols-2 gap-4">
      <div v-for="a in list" :key="a.id" class="bg-white p-4 rounded-xl border border-slate-200 space-y-2">
        <div class="flex items-center gap-2">
          <span class="font-semibold text-slate-900">{{ a.contactName }}</span>
          <span class="text-sm text-slate-500">{{ a.contactPhone }}</span>
          <span v-if="a.isDefault === 1" class="text-[11px] px-1.5 py-0.5 rounded bg-emerald-50 text-emerald-700">默认</span>
        </div>
        <p class="text-sm text-slate-600">{{ a.address }}</p>
        <div class="flex gap-3 text-xs pt-1">
          <button v-if="a.isDefault !== 1" @click="setDefault(a.id)" class="text-indigo-600">设为默认</button>
          <button @click="edit(a)" class="text-slate-600">编辑</button>
          <button @click="remove(a.id)" class="text-red-600">删除</button>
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
const list = ref([])
const form = reactive({ id: null, contactName: '', contactPhone: '', address: '', isDefault: 0 })

async function load() {
  try {
    list.value = await apiService.getAddresses()
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

function reset() {
  form.id = null
  form.contactName = ''
  form.contactPhone = ''
  form.address = ''
  form.isDefault = 0
}

function edit(a) {
  Object.assign(form, a)
}

async function save() {
  if (!form.contactName || !form.contactPhone || !form.address) {
    authStore.showToast('请填写完整地址信息', 'warning')
    return
  }
  try {
    const body = { contactName: form.contactName, contactPhone: form.contactPhone, address: form.address, isDefault: form.isDefault }
    if (form.id) await apiService.updateAddress(form.id, body)
    else await apiService.addAddress(body)
    authStore.showToast('已保存')
    reset()
    load()
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

async function remove(id) {
  if (!confirm('确认删除该地址？')) return
  await apiService.deleteAddress(id)
  load()
}

async function setDefault(id) {
  await apiService.setDefaultAddress(id)
  load()
}

onMounted(load)
</script>
