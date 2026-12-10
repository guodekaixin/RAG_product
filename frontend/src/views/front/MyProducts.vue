<template>
  <div class="bg-white rounded-xl border border-slate-200 p-6 space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div class="flex flex-wrap items-center gap-2.5">
        <input v-model="filters.keyword" placeholder="商品名称..." class="px-3 py-1.5 text-sm border border-slate-300 rounded-lg" />
        <select v-model="filters.status" class="px-3 py-1.5 text-sm border border-slate-300 rounded-lg bg-white">
          <option value="">全部状态</option>
          <option :value="1">上架</option>
          <option :value="0">下架</option>
        </select>
        <button @click="handleQuery" class="px-4 py-1.5 bg-slate-800 text-white text-sm rounded-lg">查询</button>
      </div>
      <button @click="openModal()" class="px-4 py-1.5 bg-indigo-600 text-white text-sm font-medium rounded-lg">+ 发布商品</button>
    </div>

    <div class="overflow-x-auto">
      <table class="w-full text-left border-collapse text-sm">
        <thead>
          <tr class="border-b border-slate-200 bg-slate-50 text-slate-600 text-xs">
            <th class="py-3 px-3">ID</th>
            <th class="py-3 px-3">图片</th>
            <th class="py-3 px-3">名称</th>
            <th class="py-3 px-3">价格</th>
            <th class="py-3 px-3">库存</th>
            <th class="py-3 px-3">单位</th>
            <th class="py-3 px-3">分类</th>
            <th class="py-3 px-3">状态</th>
            <th class="py-3 px-3 text-right">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-for="row in list" :key="row.id" class="hover:bg-slate-50">
            <td class="py-3 px-3 font-mono text-xs">#{{ row.id }}</td>
            <td class="py-3 px-3"><img :src="row.imageUrl" class="w-10 h-10 rounded object-cover bg-slate-100" /></td>
            <td class="py-3 px-3 font-medium text-slate-900 max-w-xs truncate">{{ row.name }}</td>
            <td class="py-3 px-3 text-rose-600 font-semibold">¥{{ row.price }}</td>
            <td class="py-3 px-3">{{ row.stock }}</td>
            <td class="py-3 px-3">{{ row.unit || '件' }}</td>
            <td class="py-3 px-3"><span class="px-2 py-0.5 rounded bg-slate-100 text-xs">{{ row.categoryName }}</span></td>
            <td class="py-3 px-3">
              <span :class="['px-2 py-0.5 rounded text-xs font-medium', row.status === 1 ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-200 text-slate-600']">
                {{ row.status === 1 ? '上架' : '下架' }}
              </span>
            </td>
            <td class="py-3 px-3 text-right space-x-2">
              <button @click="openModal(row)" class="text-indigo-600 hover:underline text-xs">编辑</button>
              <button @click="toggleStatus(row)" class="text-slate-600 hover:underline text-xs">{{ row.status === 1 ? '下架' : '上架' }}</button>
              <button @click="handleDelete(row.id)" class="text-red-600 hover:underline text-xs">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="list.length === 0" class="py-10 text-center text-sm text-slate-400">还没有发布商品</div>
    </div>

    <Pagination v-model:page="page" :page-size="5" :total="total" @update:page="fetchList" />

    <div v-if="modalOpen" class="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4 overflow-auto">
      <div class="bg-white rounded-2xl max-w-2xl w-full p-6 space-y-4 shadow-xl my-8">
        <h3 class="text-base font-bold text-slate-900">{{ form.id ? '编辑商品' : '发布商品' }}</h3>
        <div class="grid grid-cols-2 gap-3 text-sm">
          <div class="col-span-2">
            <label class="block text-xs text-slate-600 mb-1">商品名称</label>
            <input v-model="form.name" class="w-full px-3 py-2 border rounded-lg" />
          </div>
          <div><label class="block text-xs text-slate-600 mb-1">价格(元)</label><input v-model.number="form.price" type="number" step="0.01" class="w-full px-3 py-2 border rounded-lg" /></div>
          <div><label class="block text-xs text-slate-600 mb-1">库存</label><input v-model.number="form.stock" type="number" class="w-full px-3 py-2 border rounded-lg" /></div>
          <div><label class="block text-xs text-slate-600 mb-1">单位</label><input v-model="form.unit" placeholder="件/斤/箱/袋" class="w-full px-3 py-2 border rounded-lg" /></div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">分类</label>
            <select v-model="form.categoryId" class="w-full px-3 py-2 border rounded-lg bg-white">
              <option v-for="c in leaves" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">品质等级</label>
            <select v-model.number="form.conditionGrade" class="w-full px-3 py-2 border rounded-lg bg-white">
              <option :value="1">1 特优</option><option :value="2">2 优选</option><option :value="3">3 标准</option><option :value="4">4 家常</option><option :value="5">5 其他</option>
            </select>
          </div>
          <div><label class="block text-xs text-slate-600 mb-1">产地</label><input v-model="form.origin" class="w-full px-3 py-2 border rounded-lg" /></div>
          <div><label class="block text-xs text-slate-600 mb-1">规格</label><input v-model="form.specification" class="w-full px-3 py-2 border rounded-lg" /></div>
          <div><label class="block text-xs text-slate-600 mb-1">保质期</label><input v-model="form.shelfLife" class="w-full px-3 py-2 border rounded-lg" /></div>
          <div><label class="block text-xs text-slate-600 mb-1">发货地</label><input v-model="form.shippingPlace" class="w-full px-3 py-2 border rounded-lg" /></div>
          <div class="col-span-2">
            <label class="block text-xs text-slate-600 mb-1">商品图片</label>
            <input v-model="form.imageUrl" class="w-full px-3 py-2 border rounded-lg" />
            <div class="mt-1 flex items-center gap-2 flex-wrap">
              <input type="file" accept="image/*" @change="onPickImage" class="text-xs" />
              <button
                type="button"
                @click="aiFill"
                :disabled="aiLoading"
                class="text-xs px-2 py-1 rounded border border-indigo-200 text-indigo-600 disabled:opacity-40"
              >
                {{ aiLoading ? 'AI 识别中...' : '✨ AI 识别图片填商品' }}
              </button>
              <span class="text-xs text-slate-400">选图后自动上传；点 AI 自动填名称/描述/价格/单位/产地/分类，请核对后再保存</span>
            </div>
          </div>
          <div class="col-span-2"><label class="block text-xs text-slate-600 mb-1">商品描述</label><textarea v-model="form.description" rows="3" class="w-full px-3 py-2 border rounded-lg"></textarea></div>
        </div>
        <div class="flex justify-end gap-2 pt-3 border-t">
          <button @click="modalOpen = false" class="px-4 py-2 text-sm border rounded-lg">取消</button>
          <button @click="handleSave" class="px-4 py-2 text-sm bg-indigo-600 text-white rounded-lg">保存</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/realService'
import Pagination from '@/components/Pagination.vue'

const authStore = useAuthStore()
const list = ref([])
const leaves = ref([])
const page = ref(1)
const total = ref(0)
const modalOpen = ref(false)
const filters = reactive({ keyword: '', status: '' })
const form = reactive({
  id: null, name: '', price: 0, stock: 10, unit: '件', categoryId: null, conditionGrade: 1,
  origin: '', specification: '', shelfLife: '', shippingPlace: '', imageUrl: '', description: ''
})

async function loadCategories() {
  try {
    const tree = await apiService.getCategoryTree()
    leaves.value = tree.flatMap((t) => t.children || [])
  } catch (e) {
    leaves.value = []
  }
  if (!leaves.value.length) {
    const flat = await apiService.getCategories()
    leaves.value = flat
  }
}

async function fetchList() {
  const res = await apiService.myProducts({ name: filters.keyword, status: filters.status, page: page.value, pageSize: 5 })
  list.value = res.records
  total.value = res.total
}

function handleQuery() {
  page.value = 1
  fetchList()
}

function openModal(row = null) {
  if (row) {
    Object.assign(form, row)
  } else {
    Object.assign(form, {
      id: null, name: '', price: 19.9, stock: 10, unit: '件', categoryId: leaves.value[0]?.id || null,
      conditionGrade: 1, origin: '', specification: '', shelfLife: '', shippingPlace: '', imageUrl: '', description: ''
    })
  }
  modalOpen.value = true
}

async function handleSave() {
  if (!form.name) return authStore.showToast('请输入商品名称', 'warning')
  if (!form.categoryId) return authStore.showToast('请选择分类', 'warning')
  try {
    await apiService.saveProduct({ ...form })
    modalOpen.value = false
    authStore.showToast('保存成功')
    fetchList()
  } catch (e) {
    authStore.showToast(e.message, 'error')
  }
}

async function toggleStatus(row) {
  await apiService.setProductStatus(row.id, row.status === 1 ? 0 : 1)
  authStore.showToast('状态已更新')
  fetchList()
}

async function handleDelete(id) {
  if (!confirm(`确认删除商品 #${id} 吗？`)) return
  await apiService.deleteProduct(id)
  authStore.showToast('已删除')
  fetchList()
}

async function onUpload(e) {
  const f = e.target.files && e.target.files[0]
  if (!f) return
  try {
    form.imageUrl = await apiService.uploadImage(f)
    authStore.showToast('上传成功')
  } catch (err) {
    authStore.showToast(err.message, 'error')
  }
}

const aiLoading = ref(false)
let pickedImage = null

function readAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const fr = new FileReader()
    fr.onload = () => resolve(fr.result)
    fr.onerror = reject
    fr.readAsDataURL(file)
  })
}

// 选图即上传（拿到 imageUrl），同时留一份给 AI 识别
async function onPickImage(e) {
  const f = e.target.files && e.target.files[0]
  if (!f) return
  pickedImage = f
  try {
    form.imageUrl = await apiService.uploadImage(f)
    authStore.showToast('图片已上传，可点 AI 自动填写')
  } catch (err) {
    authStore.showToast(err.message, 'error')
  }
}

async function aiFill() {
  if (!pickedImage) return authStore.showToast('请先选择商品图片', 'warning')
  aiLoading.value = true
  try {
    const dataUrl = await readAsDataUrl(pickedImage)
    const res = await apiService.aiFillFromImage(dataUrl)
    if (res.name) form.name = res.name
    if (res.description) form.description = res.description
    if (res.price) form.price = res.price
    if (res.unit) form.unit = res.unit
    if (res.origin) form.origin = res.origin
    // 分类下拉只列叶子节点：返回一级分类时不强行赋值，避免下拉显示为空
    if (res.categoryId && categories.value.some((c) => String(c.id) === String(res.categoryId))) {
      form.categoryId = res.categoryId
    }
    authStore.showToast('AI 已填写，请核对后保存')
  } catch (err) {
    authStore.showToast(err.message, 'error')
  } finally {
    aiLoading.value = false
  }
}

onMounted(async () => {
  await loadCategories()
  fetchList()
})
</script>
