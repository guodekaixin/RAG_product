<template>
  <div class="bg-white rounded-xl border border-slate-200 p-6 space-y-5">
    <div class="flex items-center justify-between">
      <h2 class="text-base font-bold text-slate-800">商品分类管理</h2>
      <button
        @click="openModal()"
        class="px-4 py-1.5 bg-indigo-600 text-white text-sm font-medium rounded-lg hover:bg-indigo-700"
      >
        + 新增分类
      </button>
    </div>

    <!-- 表格：ID / 名称 / 排序 / 状态 / 操作 -->
    <table class="w-full text-left border-collapse text-sm">
      <thead>
        <tr class="border-b border-slate-200 bg-slate-50 text-slate-600 text-xs">
          <th class="py-3 px-4">ID</th>
          <th class="py-3 px-4">分类名称</th>
          <th class="py-3 px-4">父级</th>
          <th class="py-3 px-4">层级</th>
          <th class="py-3 px-4">描述</th>
          <th class="py-3 px-4">排序 (sort)</th>
          <th class="py-3 px-4">状态</th>
          <th class="py-3 px-4 text-right">操作</th>
        </tr>
      </thead>
      <tbody class="divide-y divide-slate-100">
        <tr v-for="cat in categories" :key="cat.id" class="hover:bg-slate-50">
          <td class="py-3 px-4 font-mono text-xs">#{{ cat.id }}</td>
          <td class="py-3 px-4 font-medium">{{ cat.name }}</td>
          <td class="py-3 px-4 text-xs text-slate-500">{{ cat.parentId ? catName(cat.parentId) : '—' }}</td>
          <td class="py-3 px-4 text-xs">{{ cat.level || 1 }}</td>
          <td class="py-3 px-4 text-xs text-slate-500 max-w-[180px] truncate">{{ cat.description }}</td>
          <td class="py-3 px-4">{{ cat.sort }}</td>
          <td class="py-3 px-4">
            <span
              :class="[
                'px-2 py-0.5 rounded text-xs font-medium',
                cat.status === 1 ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-200 text-slate-600'
              ]"
            >
              {{ cat.status === 1 ? '启用' : '停用' }}
            </span>
          </td>
          <td class="py-3 px-4 text-right space-x-3">
            <button @click="openModal(cat)" class="text-indigo-600 hover:underline text-xs">编辑</button>
            <button @click="handleDelete(cat.id)" class="text-red-600 hover:underline text-xs">删除</button>
          </td>
        </tr>
      </tbody>
    </table>

    <!-- 新增/编辑弹窗：名称 / 排序 / 状态 -->
    <div v-if="modalOpen" class="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
      <div class="bg-white rounded-2xl max-w-sm w-full p-6 space-y-4">
        <h3 class="text-base font-bold">{{ form.id ? '编辑分类' : '新增分类' }}</h3>
        <div class="space-y-3 text-sm">
          <div>
            <label class="block text-xs text-slate-600 mb-1">分类名称</label>
            <input v-model="form.name" type="text" class="w-full px-3 py-2 border rounded-lg" />
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">父分类</label>
            <select v-model.number="form.parentId" class="w-full px-3 py-2 border rounded-lg bg-white">
              <option :value="0">无（一级分类）</option>
              <option v-for="t in tops" :key="t.id" :value="t.id">{{ t.name }}</option>
            </select>
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">描述</label>
            <input v-model="form.description" type="text" class="w-full px-3 py-2 border rounded-lg" />
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">排序值 (越小越靠前)</label>
            <input v-model.number="form.sort" type="number" class="w-full px-3 py-2 border rounded-lg" />
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">状态</label>
            <select v-model.number="form.status" class="w-full px-3 py-2 border rounded-lg bg-white">
              <option :value="1">1 - 启用</option>
              <option :value="0">0 - 停用</option>
            </select>
          </div>
        </div>
        <div class="flex justify-end gap-2 pt-3 border-t">
          <button @click="modalOpen = false" class="px-4 py-1.5 text-sm border rounded-lg">取消</button>
          <button @click="handleSave" class="px-4 py-1.5 text-sm bg-indigo-600 text-white rounded-lg">保存</button>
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
const categories = ref([])
const tops = ref([])
const modalOpen = ref(false)
const form = reactive({ id: null, name: '', sort: 1, status: 1, description: '', parentId: 0 })

async function loadData() {
  categories.value = await apiService.getCategories()
  try {
    tops.value = await apiService.getCategoryTree()
  } catch (e) {
    tops.value = []
  }
}

function catName(id) {
  return categories.value.find((c) => c.id === id)?.name || '-'
}

function openModal(row = null) {
  if (row) Object.assign(form, row)
  else Object.assign(form, { id: null, name: '', sort: 10, status: 1, description: '', parentId: 0 })
  modalOpen.value = true
}

async function handleSave() {
  if (!form.name) return
  await apiService.saveCategory({ ...form })
  modalOpen.value = false
  authStore.showToast('分类已保存')
  loadData()
}

async function handleDelete(id) {
  if (!confirm('确认删除该分类吗？')) return
  await apiService.deleteCategory(id)
  authStore.showToast('分类已删除')
  loadData()
}

onMounted(loadData)
</script>
