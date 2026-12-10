<template>
  <div class="bg-white rounded-xl border border-slate-200 p-6 space-y-5">
    <!-- 筛选栏：名称 | 分类 | 状态 | [查询] [新增] -->
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div class="flex flex-wrap items-center gap-2.5">
        <input
          v-model="filters.keyword"
          type="text"
          placeholder="商品名称..."
          class="px-3 py-1.5 text-sm border border-slate-300 rounded-lg"
        />
        <select v-model="filters.categoryId" class="px-3 py-1.5 text-sm border border-slate-300 rounded-lg bg-white">
          <option value="">全部分类</option>
          <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
        </select>
        <select v-model="filters.status" class="px-3 py-1.5 text-sm border border-slate-300 rounded-lg bg-white">
          <option value="">全部状态</option>
          <option :value="1">上架</option>
          <option :value="0">下架</option>
        </select>
        <button
          @click="handleQuery"
          class="px-4 py-1.5 bg-slate-800 text-white text-sm rounded-lg hover:bg-slate-700"
        >
          查询
        </button>
      </div>

      <button
        @click="openModal()"
        class="px-4 py-1.5 bg-indigo-600 text-white text-sm font-medium rounded-lg hover:bg-indigo-700"
      >
        + 新增商品
      </button>
    </div>

    <!-- 表格列：ID / 图片 / 名称 / 价格 / 库存 / 分类 / 状态 / 更新时间 / 操作（编辑 · 删除） -->
    <div class="overflow-x-auto">
      <table class="w-full text-left border-collapse text-sm">
        <thead>
          <tr class="border-b border-slate-200 bg-slate-50 text-slate-600 text-xs">
            <th class="py-3 px-3">ID</th>
            <th class="py-3 px-3">图片</th>
            <th class="py-3 px-3">名称</th>
            <th class="py-3 px-3">价格</th>
            <th class="py-3 px-3">库存</th>
            <th class="py-3 px-3">分类</th>
            <th class="py-3 px-3">状态</th>
            <th class="py-3 px-3">创建时间</th>
            <th class="py-3 px-3 text-right">操作</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-for="row in list" :key="row.id" class="hover:bg-slate-50">
            <td class="py-3 px-3 font-mono text-xs">#{{ row.id }}</td>
            <td class="py-3 px-3">
              <img :src="row.imageUrl" class="w-10 h-10 rounded object-cover bg-slate-100" />
            </td>
            <td class="py-3 px-3 font-medium text-slate-900 max-w-xs truncate">{{ row.name }}</td>
            <td class="py-3 px-3 text-rose-600 font-semibold">¥{{ row.price }}</td>
            <td class="py-3 px-3">{{ row.stock }}</td>
            <td class="py-3 px-3">
              <span class="px-2 py-0.5 rounded bg-slate-100 text-xs">{{ row.categoryName }}</span>
            </td>
            <td class="py-3 px-3">
              <span
                :class="[
                  'px-2 py-0.5 rounded text-xs font-medium',
                  row.status === 1 ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-200 text-slate-600'
                ]"
              >
                {{ row.status === 1 ? '上架' : '下架' }}
              </span>
            </td>
            <td class="py-3 px-3 text-xs text-slate-500">{{ row.createTime }}</td>
            <td class="py-3 px-3 text-right space-x-2">
              <button @click="openModal(row)" class="text-indigo-600 hover:underline text-xs">编辑</button>
              <button @click="handleDelete(row.id)" class="text-red-600 hover:underline text-xs">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 分页器 -->
    <Pagination v-model:page="page" :page-size="5" :total="total" @update:page="fetchList" />

    <!-- 新增/编辑弹窗 -->
    <div v-if="modalOpen" class="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4">
      <div class="bg-white rounded-2xl max-w-lg w-full p-6 space-y-4 shadow-xl">
        <h3 class="text-base font-bold text-slate-900">{{ form.id ? '编辑商品' : '新增商品' }}</h3>

        <div class="grid grid-cols-2 gap-3 text-sm">
          <div class="col-span-2">
            <label class="block text-xs text-slate-600 mb-1">商品名称</label>
            <input v-model="form.name" type="text" class="w-full px-3 py-2 border rounded-lg" />
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">价格 (元)</label>
            <input v-model.number="form.price" type="number" step="0.01" class="w-full px-3 py-2 border rounded-lg" />
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">库存</label>
            <input v-model.number="form.stock" type="number" class="w-full px-3 py-2 border rounded-lg" />
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">所属分类</label>
            <select v-model="form.categoryId" class="w-full px-3 py-2 border rounded-lg bg-white">
              <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">上下架状态</label>
            <select v-model.number="form.status" class="w-full px-3 py-2 border rounded-lg bg-white">
              <option :value="1">1 - 上架 (PUBLIC)</option>
              <option :value="0">0 - 下架 (ADMIN_ONLY)</option>
            </select>
          </div>
          <div>
            <label class="block text-xs text-slate-600 mb-1">单位</label>
            <input v-model="form.unit" class="w-full px-3 py-2 border rounded-lg" />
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
          <div class="col-span-2"><label class="block text-xs text-slate-600 mb-1">发货说明</label><input v-model="form.shippingDesc" class="w-full px-3 py-2 border rounded-lg" /></div>
          <div class="col-span-2">
            <label class="block text-xs text-slate-600 mb-1">图片 URL</label>
            <input v-model="form.imageUrl" type="text" class="w-full px-3 py-2 border rounded-lg" />
            <input type="file" accept="image/*" @change="onUpload" class="mt-1 text-xs" />
            <input type="file" accept="image/*" @change="onAiFill" class="mt-1 text-xs" />
            <button type="button" @click="aiFill" :disabled="aiLoading" class="mt-1 ml-2 text-xs px-2 py-1 rounded border border-indigo-200 text-indigo-600 disabled:opacity-40">
              {{ aiLoading ? 'AI 识别中...' : 'AI 识别图片填商品' }}
            </button>
          </div>
          <div class="col-span-2">
            <label class="block text-xs text-slate-600 mb-1">商品描述（用于 RAG 向量化构建）</label>
            <textarea v-model="form.description" rows="3" class="w-full px-3 py-2 border rounded-lg"></textarea>
          </div>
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
const categories = ref([])
const page = ref(1)
const total = ref(0)
const modalOpen = ref(false)

const filters = reactive({ keyword: '', categoryId: '', status: '' })
const form = reactive({
  id: null,
  name: '',
  price: 0,
  stock: 10,
  categoryId: 1,
  status: 1,
  unit: '件',
  conditionGrade: 1,
  origin: '',
  specification: '',
  shelfLife: '',
  shippingPlace: '',
  shippingDesc: '',
  imagesJson: null,
  imageUrl: 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=600&q=80',
  description: ''
})

async function fetchList() {
  const res = await apiService.getProducts({
    page: page.value,
    pageSize: 5,
    ...filters,
    isAdmin: true
  })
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
      id: null,
      name: '',
      price: 99,
      stock: 50,
      categoryId: categories.value[0]?.id || 1,
      status: 1,
      unit: '件',
      conditionGrade: 1,
      origin: '',
      specification: '',
      shelfLife: '',
      shippingPlace: '',
      shippingDesc: '',
      imagesJson: null,
      imageUrl: 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=600&q=80',
      description: ''
    })
  }
  modalOpen.value = true
}

async function handleSave() {
  if (!form.name) return authStore.showToast('请输入商品名称', 'warning')
  await apiService.saveProduct({ ...form })
  modalOpen.value = false
  authStore.showToast('商品保存成功')
  fetchList()
}

async function handleDelete(id) {
  if (!confirm(`确认永久删除商品 #${id} 吗？`)) return
  await apiService.deleteProduct(id)
  authStore.showToast('删除成功')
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
let aiFile = null

function onAiFill(e) {
  aiFile = e.target.files && e.target.files[0]
  if (aiFile) authStore.showToast('已选择图片，点「AI 识别图片填商品」')
}

function readAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const fr = new FileReader()
    fr.onload = () => resolve(fr.result)
    fr.onerror = reject
    fr.readAsDataURL(file)
  })
}

async function aiFill() {
  if (!aiFile) return authStore.showToast('请先选择一张图片', 'warning')
  aiLoading.value = true
  try {
    const dataUrl = await readAsDataUrl(aiFile)
    const res = await apiService.aiFillFromImage(dataUrl)
    if (res.name) form.name = res.name
    if (res.description) form.description = res.description
    if (res.price) form.price = res.price
    if (res.unit) form.unit = res.unit
    if (res.origin) form.origin = res.origin
    if (res.categoryId) form.categoryId = res.categoryId
    authStore.showToast('AI 已填充，请核对后保存')
  } catch (err) {
    authStore.showToast(err.message, 'error')
  } finally {
    aiLoading.value = false
  }
}

onMounted(async () => {
  try {
    const tree = await apiService.getCategoryTree()
    const leaves = tree.flatMap((t) => t.children || [])
    categories.value = leaves.length ? leaves : await apiService.getCategories()
  } catch (e) {
    categories.value = await apiService.getCategories()
  }
  fetchList()
})
</script>
