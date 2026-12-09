# 商品 RAG 导购系统 — 前端项目完整代码文档

本方案基于 **Vue 3 (Composition API) + Vite + Vue Router + Pinia + Tailwind CSS** 构建，完整实现了文档中规定的 **前台导购端（访客/USER）** 与 **后台管理端（ADMIN）** 的全部 8 个核心页面、SSE 流式输出对话、混合检索开关、角色权限路由守卫及 Mock 模拟联调数据。

---

## 一、 项目目录结构

```text
product-rag-frontend/
├── index.html                      # 入口 HTML
├── package.json                    # 依赖配置
├── vite.config.js                  # Vite 配置（含代理设置）
├── tailwind.config.js              # Tailwind CSS 配置
├── postcss.config.js               # PostCSS 配置
└── src/
    ├── main.js                     # 应用入口
    ├── App.vue                     # 根组件（含全局 Toast 与降级提示条）
    ├── style.css                   # 全局样式与 Tailwind 指令
    ├── router/
    │   └── index.js                # 路由配置与角色权限守卫 (guest / USER / ADMIN)
    ├── stores/
    │   └── auth.js                 # 用户认证状态管理 (Token / Role / 401处理)
    ├── api/
    │   ├── request.js              # Axios 封装（拦截器、401跳转、RAG降级捕获）
    │   └── mockService.js          # 完整业务接口与 Mock 模拟数据（支持 SSE 流式模拟）
    ├── layouts/
    │   ├── FrontLayout.vue         # 前台布局（TopBar + Main + 可选右侧 AI 抽屉）
    │   └── AdminLayout.vue         # 后台布局（左侧 Sidebar + 顶部面包屑 + Main）
    ├── components/
    │   ├── Pagination.vue          # 通用分页器组件（默认每页 5 条）
    │   └── AiChatDrawer.vue        # 前台右侧折叠「AI 助手」抽屉组件
    └── views/
        ├── Login.vue               # P1 登录 / 注册页
        ├── front/
        │   ├── Market.vue          # P2 商品市场（首页）
        │   ├── ProductDetail.vue   # P3 商品详情页（含相似推荐与问 AI）
        │   ├── AiGuide.vue         # P4 AI 导购助手（核心流式对话 + 引用来源）
        │   └── SemanticSearch.vue  # P5 语义搜索结果（含 score 与混合检索开关）
        └── admin/
            ├── ProductManage.vue   # A1 后台 · 商品管理（增删改查弹窗）
            ├── CategoryManage.vue  # A2 后台 · 分类管理（启停与排序）
            └── RagOps.vue          # A3 后台 · RAG 运维（单条同步/重试/全量重建）
```

---

## 二、 工程配置文件

### 1. `package.json`
```json
{
  "name": "product-rag-frontend",
  "version": "1.0.0",
  "private": true,
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "axios": "^1.6.7",
    "lucide-vue-next": "^0.344.0",
    "pinia": "^2.1.7",
    "vue": "^3.4.19",
    "vue-router": "^4.3.0"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.0.4",
    "autoprefixer": "^10.4.17",
    "postcss": "^8.4.35",
    "tailwindcss": "^3.4.1",
    "vite": "^5.1.4"
  }
}
```

### 2. `vite.config.js`
```javascript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src')
    }
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
```

### 3. `tailwind.config.js`
```javascript
/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {},
  },
  plugins: [],
}
```

### 4. `postcss.config.js`
```javascript
export default {
  plugins: {
    tailwindcss: {},
    autoprefixer: {},
  },
}
```

### 5. `index.html`
```html
<!DOCTYPE html>
<html lang="zh-CN">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>商品 RAG 智能导购系统</title>
  </head>
  <body class="bg-slate-50 text-slate-800 antialiased">
    <div id="app"></div>
    <script type="module" src="/src/main.js"></script>
  </body>
</html>
```

---

## 三、 入口与核心状态管理

### 6. `src/style.css`
```css
@tailwind base;
@tailwind components;
@tailwind utilities;

/* 自定义滚动条 */
::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}
::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 3px;
}
::-webkit-scrollbar-track {
  background: transparent;
}
```

### 7. `src/main.js`
```javascript
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import './style.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')
```

### 8. `src/stores/auth.js`
```javascript
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('rag_token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('rag_user') || 'null'))
  
  // 全局状态：RAG 降级提示条 & 全局 Toast
  const ragDegraded = ref(false)
  const ragDegradedMsg = ref('')
  const toast = ref({ show: false, message: '', type: 'info' })

  const isLoggedIn = computed(() => !!token.value && !!userInfo.value)
  const roleCode = computed(() => userInfo.value?.roleCode || 'GUEST')
  const isAdmin = computed(() => roleCode.value === 'ADMIN')

  function setAuth(data) {
    // data: { username, nickname, roleCode, token }
    token.value = data.token
    userInfo.value = {
      username: data.username,
      nickname: data.nickname,
      roleCode: data.roleCode
    }
    localStorage.setItem('rag_token', data.token)
    localStorage.setItem('rag_user', JSON.stringify(userInfo.value))
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('rag_token')
    localStorage.removeItem('rag_user')
  }

  function setRagDegraded(status, msg = 'AI 检索服务当前处于降级模式，部分语义推荐可能受限，不影响正常浏览。') {
    ragDegraded.value = status
    ragDegradedMsg.value = msg
  }

  function showToast(message, type = 'info') {
    toast.value = { show: true, message, type }
    setTimeout(() => {
      toast.value.show = false
    }, 3000)
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    roleCode,
    isAdmin,
    ragDegraded,
    ragDegradedMsg,
    toast,
    setAuth,
    logout,
    setRagDegraded,
    showToast
  }
})
```

### 9. `src/router/index.js`
```javascript
import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

import Login from '@/views/Login.vue'
import FrontLayout from '@/layouts/FrontLayout.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'

import Market from '@/views/front/Market.vue'
import ProductDetail from '@/views/front/ProductDetail.vue'
import AiGuide from '@/views/front/AiGuide.vue'
import SemanticSearch from '@/views/front/SemanticSearch.vue'

import ProductManage from '@/views/admin/ProductManage.vue'
import CategoryManage from '@/views/admin/CategoryManage.vue'
import RagOps from '@/views/admin/RagOps.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { title: '登录 / 注册', public: true }
  },
  {
    path: '/',
    component: FrontLayout,
    redirect: '/market',
    children: [
      {
        path: 'market',
        name: 'Market',
        component: Market,
        meta: { title: '商品市场', public: true }
      },
      {
        path: 'product/:id',
        name: 'ProductDetail',
        component: ProductDetail,
        meta: { title: '商品详情', requiresAuth: true }
      },
      {
        path: 'ai-guide',
        name: 'AiGuide',
        component: AiGuide,
        meta: { title: 'AI 导购助手', requiresAuth: true }
      },
      {
        path: 'search',
        name: 'SemanticSearch',
        component: SemanticSearch,
        meta: { title: '语义搜索结果', requiresAuth: true }
      }
    ]
  },
  {
    path: '/admin',
    component: AdminLayout,
    redirect: '/admin/products',
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      {
        path: 'products',
        name: 'AdminProducts',
        component: ProductManage,
        meta: { title: '商品管理' }
      },
      {
        path: 'categories',
        name: 'AdminCategories',
        component: CategoryManage,
        meta: { title: '分类管理' }
      },
      {
        path: 'rag-ops',
        name: 'AdminRagOps',
        component: RagOps,
        meta: { title: 'RAG 运维' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()
  document.title = `${to.meta.title || '首页'} - 商品 RAG 导购系统`

  // 未登录拦截（除了公开页面如登录页、商品市场首页）
  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    authStore.showToast('请先登录后访问该功能', 'warning')
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }

  // 管理员权限校验
  if (to.meta.requiresAdmin && !authStore.isAdmin) {
    authStore.showToast('无权限访问后台管理端', 'error')
    return next('/market')
  }

  next()
})

export default router
```

---

## 四、 API 请求与 Mock 模拟层

### 10. `src/api/request.js`
```javascript
import axios from 'axios'
import { useAuthStore } from '@/stores/auth'
import router from '@/router'

const service = axios.create({
  baseURL: '/api',
  timeout: 15000
})

service.interceptors.request.use(
  (config) => {
    const authStore = useAuthStore()
    if (authStore.token) {
      config.headers['Authorization'] = `Bearer ${authStore.token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

service.interceptors.response.use(
  (response) => {
    const authStore = useAuthStore()
    // 检查后端响应头或字段是否标记 RAG 降级
    if (response.headers['x-rag-degraded'] === 'true' || response.data?.degraded) {
      authStore.setRagDegraded(true)
    }
    return response.data
  },
  (error) => {
    const authStore = useAuthStore()
    if (error.response && error.response.status === 401) {
      authStore.logout()
      authStore.showToast('登录已过期，请重新登录', 'error')
      router.push('/login')
    } else {
      authStore.showToast(error.response?.data?.message || '网络请求异常', 'error')
    }
    return Promise.reject(error)
  }
)

export default service
```

### 11. `src/api/mockService.js`
> **说明**：为确保前端项目开箱即用、无需依赖后端即可完整演示所有交互（包括 SSE 打字机流式事件 `event: sources -> data -> event: done`），此处提供完整的内存数据与异步服务。对接真实 SpringBoot/FastAPI 后端时，只需将方法体替换为 `request.get/post` 即可。

```javascript
// 初始分类数据
let categories = [
  { id: 1, name: '智能数码', sort: 1, status: 1 },
  { id: 2, name: '办公外设', sort: 2, status: 1 },
  { id: 3, name: '家居生活', sort: 3, status: 1 },
  { id: 4, name: '内部测试品', sort: 99, status: 0 }
]

// 初始商品数据 (status: 1 上架 / 0 下架)
let products = [
  {
    id: 101,
    name: 'Keychron Q1 Pro 客制化无线机械键盘',
    price: 1180.00,
    stock: 45,
    status: 1,
    categoryId: 2,
    categoryName: '办公外设',
    imageUrl: 'https://images.unsplash.com/photo-1595225476474-87563907a212?auto=format&fit=crop&w=600&q=80',
    description: '全铝合金CNC机身，Gasket结构，支持QMK/VIA开源改键，蓝牙5.1三模连接，Mac/Windows双系统一键切换，适合程序员与重度文字工作者。',
    createTime: '2026-11-15 10:20:00'
  },
  {
    id: 102,
    name: 'Sony WH-1000XM5 头戴式无线降噪耳机',
    price: 2299.00,
    stock: 28,
    status: 1,
    categoryId: 1,
    categoryName: '智能数码',
    imageUrl: 'https://images.unsplash.com/photo-1618366712010-f4ae9c647dcb?auto=format&fit=crop&w=600&q=80',
    description: '双芯片驱动8麦克风高解析度降噪，30小时超长续航，支持多点连接与智能免摘对话，差旅通勤与专注办公神器。',
    createTime: '2026-11-18 14:12:00'
  },
  {
    id: 103,
    name: '人体工学网布办公椅 Pro',
    price: 1650.00,
    stock: 12,
    status: 1,
    categoryId: 3,
    categoryName: '家居生活',
    imageUrl: 'https://images.unsplash.com/photo-1505843490538-5133c6c7d0e1?auto=format&fit=crop&w=600&q=80',
    description: '自适应动态腰托设计，4D扶手调节，高弹植绒网布透气不闷热，有效缓解久坐腰椎压力。',
    createTime: '2026-11-20 09:30:00'
  },
  {
    id: 104,
    name: 'Dell UltraSharp 27英寸 4K Type-C 显示器',
    price: 3499.00,
    stock: 8,
    status: 1,
    categoryId: 2,
    categoryName: '办公外设',
    imageUrl: 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=600&q=80',
    description: 'IPS Black面板，2000:1高对比度，98% DCI-P3色域，支持90W反向充电与菊花链多屏扩展。',
    createTime: '2026-11-25 16:45:00'
  },
  {
    id: 105,
    name: '米家智能台灯 Pro 读写版',
    price: 299.00,
    stock: 120,
    status: 1,
    categoryId: 3,
    categoryName: '家居生活',
    imageUrl: 'https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=600&q=80',
    description: '国AA级照度标准，Ra95高显色指数，无频闪护眼，支持米家APP与语音无级调光调色温。',
    createTime: '2026-12-01 11:00:00'
  },
  {
    id: 106,
    name: '工程测试机 - 未公开原型款 VR 头显',
    price: 5999.00,
    stock: 2,
    status: 0,
    categoryId: 4,
    categoryName: '内部测试品',
    imageUrl: 'https://images.unsplash.com/photo-1622979135225-d2ba269cf1ac?auto=format&fit=crop&w=600&q=80',
    description: '【仅管理员可见】内部测试阶段硬件，Micro-OLED 4K双目屏，待下季度正式发布。',
    createTime: '2026-12-05 18:00:00'
  }
]

// RAG 向量同步状态表
let ragSyncRecords = [
  { productId: 101, status: 'SUCCESS', lastError: '-', lastSyncTime: '2026-12-09 10:00:12', embeddingModel: 'text-embedding-v3' },
  { productId: 102, status: 'SUCCESS', lastError: '-', lastSyncTime: '2026-12-09 10:00:14', embeddingModel: 'text-embedding-v3' },
  { productId: 103, status: 'FAILED', lastError: 'VectorDB connection timeout (504)', lastSyncTime: '2026-12-09 10:01:05', embeddingModel: 'text-embedding-v3' },
  { productId: 104, status: 'SUCCESS', lastError: '-', lastSyncTime: '2026-12-09 10:01:20', embeddingModel: 'text-embedding-v3' },
  { productId: 105, status: 'PENDING', lastError: '-', lastSyncTime: '-', embeddingModel: 'text-embedding-v3' },
  { productId: 106, status: 'SUCCESS', lastError: '-', lastSyncTime: '2026-12-09 10:02:00', embeddingModel: 'text-embedding-v3' }
]

const delay = (ms = 350) => new Promise((resolve) => setTimeout(resolve, ms))

export const apiService = {
  // P1 登录与注册
  async login({ username, password }) {
    await delay(400)
    if (!username || !password) throw new Error('请输入用户名和密码')
    if (username === 'admin') {
      return {
        username: 'admin',
        nickname: '系统管理员',
        roleCode: 'ADMIN',
        token: 'mock-jwt-token-admin-999'
      }
    }
    return {
      username,
      nickname: `极客用户_${username}`,
      roleCode: 'USER',
      token: `mock-jwt-token-user-${Date.now()}`
    }
  },

  async register({ username, password }) {
    await delay(400)
    if (!username || password.length < 4) throw new Error('用户名不能为空且密码不少于4位')
    return {
      username,
      nickname: `新用户_${username}`,
      roleCode: 'USER',
      token: `mock-jwt-token-user-${Date.now()}`
    }
  },

  // P2 & A1 商品列表查询
  async getProducts({ page = 1, pageSize = 5, keyword = '', categoryId = '', status = '', isAdmin = false }) {
    await delay(300)
    let list = [...products]
    // 权限过滤：普通用户/访客仅看 status === 1 (PUBLIC)
    if (!isAdmin) {
      list = list.filter((p) => p.status === 1)
    } else if (status !== '' && status !== null) {
      list = list.filter((p) => p.status === Number(status))
    }

    if (categoryId) {
      list = list.filter((p) => p.categoryId === Number(categoryId))
    }
    if (keyword) {
      const kw = keyword.toLowerCase()
      list = list.filter(
        (p) => p.name.toLowerCase().includes(kw) || p.description.toLowerCase().includes(kw)
      )
    }

    const total = list.length
    const start = (page - 1) * pageSize
    const records = list.slice(start, start + pageSize)
    return { records, total, page, pageSize }
  },

  // P3 商品详情
  async getProductById(id, isAdmin = false) {
    await delay(250)
    const item = products.find((p) => p.id === Number(id))
    if (!item || (!isAdmin && item.status !== 1)) {
      throw new Error('商品不存在或无访问权限')
    }
    return { ...item }
  },

  // A1 新增/编辑商品
  async saveProduct(form) {
    await delay(300)
    const cat = categories.find((c) => c.id === Number(form.categoryId))
    const categoryName = cat ? cat.name : '未分类'
    if (form.id) {
      const idx = products.findIndex((p) => p.id === Number(form.id))
      if (idx !== -1) {
        products[idx] = { ...products[idx], ...form, categoryName }
      }
    } else {
      const newId = Math.max(...products.map((p) => p.id), 100) + 1
      products.unshift({
        ...form,
        id: newId,
        categoryName,
        createTime: new Date().toLocaleString('zh-CN', { hour12: false }).replace(/\//g, '-')
      })
      ragSyncRecords.unshift({
        productId: newId,
        status: 'PENDING',
        lastError: '-',
        lastSyncTime: '-',
        embeddingModel: 'text-embedding-v3'
      })
    }
    return true
  },

  // A1 删除商品
  async deleteProduct(id) {
    await delay(250)
    products = products.filter((p) => p.id !== Number(id))
    ragSyncRecords = ragSyncRecords.filter((r) => r.productId !== Number(id))
    return true
  },

  // A2 分类列表
  async getCategories() {
    await delay(200)
    return [...categories].sort((a, b) => a.sort - b.sort)
  },

  async saveCategory(form) {
    await delay(250)
    if (form.id) {
      const idx = categories.findIndex((c) => c.id === Number(form.id))
      if (idx !== -1) categories[idx] = { ...categories[idx], ...form }
    } else {
      const newId = Math.max(...categories.map((c) => c.id), 0) + 1
      categories.push({ ...form, id: newId })
    }
    return true
  },

  async deleteCategory(id) {
    await delay(200)
    categories = categories.filter((c) => c.id !== Number(id))
    return true
  },

  // P5 语义搜索结果 (含 score 与 visibilityScope)
  async semanticSearch({ query, hybrid = true, minScore = 0.5, isAdmin = false }) {
    await delay(450)
    if (!query || !query.trim()) return []
    const kw = query.toLowerCase()

    return products
      .filter((p) => (isAdmin ? true : p.status === 1))
      .map((p) => {
        // 模拟语义与混合检索相似度计算
        let score = 0.52
        if (p.name.toLowerCase().includes(kw) || p.description.toLowerCase().includes(kw)) {
          score = 0.91
        } else if (
          (kw.includes('办公') || kw.includes('电脑') || kw.includes('程序员')) &&
          [101, 103, 104].includes(p.id)
        ) {
          score = 0.84
        } else if ((kw.includes('降噪') || kw.includes('音乐') || kw.includes('耳机')) && p.id === 102) {
          score = 0.89
        } else if ((kw.includes('护眼') || kw.includes('灯')) && p.id === 105) {
          score = 0.86
        }
        if (hybrid) score = Math.min(0.99, Number((score + 0.03).toFixed(2)))
        return {
          product: p,
          score,
          visibilityScope: p.status === 1 ? 'PUBLIC' : 'ADMIN_ONLY'
        }
      })
      .filter((item) => item.score >= minScore)
      .sort((a, b) => b.score - a.score)
  },

  // P4 AI 导购对话（支持流式 SSE 事件模拟：event: sources -> data 片段 -> event: done）
  async chatWithAi({ message, hybrid = true, stream = true, isAdmin = false, onSources, onChunk, onDone }) {
    // 1. 先检索相关商品作为引用来源
    const searchRes = await this.semanticSearch({ query: message, hybrid, minScore: 0.6, isAdmin })
    const topSources = searchRes.slice(0, 3).map((item) => ({
      productId: item.product.id,
      score: item.score,
      product: item.product
    }))

    // 触发 event: sources
    if (onSources) onSources(topSources)

    // 2. 构造自然语言导购回答
    let fullAnswer = ''
    if (topSources.length > 0) {
      const names = topSources.map((s) => `**${s.product.name}**（¥${s.product.price}）`).join('、')
      fullAnswer = `根据您的需求「${message}」，我为您检索并匹配了知识库中最相关的商品：${names}。\n\n`
      fullAnswer += topSources
        .map(
          (s, idx) =>
            `${idx + 1}. **${s.product.name}**（匹配度 ${(s.score * 100).toFixed(0)}%）：${s.product.description}`
        )
        .join('\n')
      fullAnswer += `\n\n您可以点击下方引用标签直接查看商品详情，或继续告诉我您的预算范围以便进一步筛选！`
    } else {
      fullAnswer = `抱歉，当前商品库中暂未找到与「${message}」高度匹配的商品。您可以尝试换个关键词（例如：机械键盘、降噪耳机、人体工学椅、4K显示器），或前往【商品市场】浏览全部商品。`
    }

    // 3. 流式输出 vs 非流式输出
    if (stream) {
      const chars = Array.from(fullAnswer)
      for (let i = 0; i < chars.length; i += 3) {
        await delay(35)
        const slice = chars.slice(i, i + 3).join('')
        if (onChunk) onChunk(slice)
      }
      if (onDone) onDone()
    } else {
      await delay(500)
      if (onChunk) onChunk(fullAnswer)
      if (onDone) onDone()
    }

    return { answer: fullAnswer, sources: topSources }
  },

  // A3 RAG 运维接口
  async getRagSyncStatus() {
    await delay(250)
    return [...ragSyncRecords]
  },

  async syncSingleProduct(productId) {
    await delay(400)
    const id = Number(productId)
    const exists = products.find((p) => p.id === id)
    if (!exists) throw new Error(`商品 ID #${id} 不存在`)

    const now = new Date().toLocaleString('zh-CN', { hour12: false }).replace(/\//g, '-')
    const idx = ragSyncRecords.findIndex((r) => r.productId === id)
    const record = {
      productId: id,
      status: 'SUCCESS',
      lastError: '-',
      lastSyncTime: now,
      embeddingModel: 'text-embedding-v3'
    }
    if (idx !== -1) ragSyncRecords[idx] = record
    else ragSyncRecords.unshift(record)
    return `商品 #${id} 向量化同步成功`
  },

  async retryFailedRag() {
    await delay(600)
    const now = new Date().toLocaleString('zh-CN', { hour12: false }).replace(/\//g, '-')
    let count = 0
    ragSyncRecords = ragSyncRecords.map((r) => {
      if (r.status === 'FAILED' || r.status === 'PENDING') {
        count++
        return { ...r, status: 'SUCCESS', lastError: '-', lastSyncTime: now }
      }
      return r
    })
    return `已完成重试，共恢复 ${count} 条向量索引记录`
  },

  async rebuildAllRag() {
    await delay(800)
    const now = new Date().toLocaleString('zh-CN', { hour12: false }).replace(/\//g, '-')
    ragSyncRecords = products.map((p) => ({
      productId: p.id,
      status: 'SUCCESS',
      lastError: '-',
      lastSyncTime: now,
      embeddingModel: 'text-embedding-v3'
    }))
    return `全量重建索引完成，共同步 ${ragSyncRecords.length} 个商品向量`
  }
}
```

---

## 五、 通用组件与布局骨架

### 12. `src/App.vue`
```vue
<template>
  <div class="min-h-screen flex flex-col">
    <!-- 全局 RAG 降级提示条（不阻断正常浏览） -->
    <div
      v-if="authStore.ragDegraded"
      class="bg-amber-50 border-b border-amber-200 px-4 py-2 text-amber-800 text-sm flex items-center justify-between"
    >
      <div class="flex items-center gap-2">
        <AlertTriangle class="w-4 h-4 text-amber-600 shrink-0" />
        <span>{{ authStore.ragDegradedMsg }}</span>
      </div>
      <button
        @click="authStore.setRagDegraded(false)"
        class="text-amber-600 hover:text-amber-900 text-xs underline"
      >
        关闭提示
      </button>
    </div>

    <!-- 全局 Toast 通知 -->
    <Transition name="fade">
      <div
        v-if="authStore.toast.show"
        :class="[
          'fixed top-5 right-5 z-50 px-4 py-2.5 rounded-lg shadow-lg text-sm font-medium flex items-center gap-2 border',
          authStore.toast.type === 'error'
            ? 'bg-red-50 text-red-700 border-red-200'
            : authStore.toast.type === 'warning'
            ? 'bg-amber-50 text-amber-700 border-amber-200'
            : 'bg-slate-800 text-white border-slate-700'
        ]"
      >
        <span>{{ authStore.toast.message }}</span>
      </div>
    </Transition>

    <router-view />
  </div>
</template>

<script setup>
import { AlertTriangle } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
</script>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
```

### 13. `src/components/Pagination.vue`
```vue
<template>
  <div v-if="total > 0" class="flex items-center justify-between pt-4 border-t border-slate-200 text-sm">
    <div class="text-slate-500">
      共 <span class="font-medium text-slate-800">{{ total }}</span> 条记录，第 {{ page }} / {{ totalPages }} 页
    </div>
    <div class="flex items-center gap-1.5">
      <button
        :disabled="page <= 1"
        @click="$emit('update:page', page - 1)"
        class="px-3 py-1.5 rounded border border-slate-300 bg-white text-slate-700 hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed"
      >
        上一页
      </button>
      <button
        v-for="p in totalPages"
        :key="p"
        @click="$emit('update:page', p)"
        :class="[
          'px-3 py-1.5 rounded border text-sm font-medium',
          p === page
            ? 'bg-indigo-600 text-white border-indigo-600'
            : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-50'
        ]"
      >
        {{ p }}
      </button>
      <button
        :disabled="page >= totalPages"
        @click="$emit('update:page', page + 1)"
        class="px-3 py-1.5 rounded border border-slate-300 bg-white text-slate-700 hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed"
      >
        下一页
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  page: { type: Number, required: true },
  pageSize: { type: Number, default: 5 },
  total: { type: Number, required: true }
})

defineEmits(['update:page'])

const totalPages = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)))
</script>
```

### 14. `src/components/AiChatDrawer.vue`（前台右侧折叠「AI 助手」抽屉）
```vue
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
import { apiService } from '@/api/mockService'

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
```

### 15. `src/layouts/FrontLayout.vue`（前台布局骨架）
```vue
<template>
  <div class="min-h-screen flex flex-col bg-slate-50">
    <!-- 顶部导航栏 TopBar -->
    <header class="bg-white border-b border-slate-200 sticky top-0 z-30">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
        <!-- Logo + 导航 -->
        <div class="flex items-center gap-8">
          <router-link to="/market" class="flex items-center gap-2 font-bold text-lg text-indigo-600">
            <ShoppingBag class="w-6 h-6" />
            <span>RAG 智能导购</span>
          </router-link>

          <nav class="hidden md:flex items-center gap-1">
            <router-link
              to="/market"
              class="px-3 py-2 rounded-lg text-sm font-medium transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              商品市场
            </router-link>
            <router-link
              to="/ai-guide"
              class="px-3 py-2 rounded-lg text-sm font-medium flex items-center gap-1.5 transition"
              active-class="bg-indigo-50 text-indigo-700"
            >
              <Sparkles class="w-4 h-4 text-indigo-500" />
              <span>AI 导购</span>
            </router-link>
          </nav>
        </div>

        <!-- 全局语义搜索框 -->
        <form @submit.prevent="handleGlobalSearch" class="flex-1 max-w-md hidden sm:flex">
          <div class="relative w-full">
            <input
              v-model="globalQuery"
              type="text"
              placeholder="自然语言语义搜索，如：适合程序员的无线键盘..."
              class="w-full pl-9 pr-16 py-1.5 text-sm bg-slate-100 border border-transparent focus:bg-white focus:border-indigo-500 rounded-full outline-none transition"
            />
            <Search class="w-4 h-4 text-slate-400 absolute left-3 top-2" />
            <button
              type="submit"
              class="absolute right-1.5 top-1 bg-indigo-600 text-white text-xs px-2.5 py-1 rounded-full hover:bg-indigo-700"
            >
              搜一下
            </button>
          </div>
        </form>

        <!-- 用户区 -->
        <div class="flex items-center gap-3">
          <template v-if="authStore.isLoggedIn">
            <router-link
              v-if="authStore.isAdmin"
              to="/admin"
              class="text-xs font-medium px-2.5 py-1.5 rounded-lg bg-slate-800 text-white hover:bg-slate-700 flex items-center gap-1"
            >
              <Settings class="w-3.5 h-3.5" />
              <span>进入后台</span>
            </router-link>

            <div class="flex items-center gap-2 pl-2 border-l border-slate-200">
              <div class="w-8 h-8 rounded-full bg-indigo-100 text-indigo-700 flex items-center justify-center font-bold text-xs">
                {{ authStore.userInfo.nickname?.slice(0, 1) || 'U' }}
              </div>
              <div class="hidden lg:flex flex-col">
                <span class="text-xs font-medium text-slate-800">{{ authStore.userInfo.nickname }}</span>
                <span
                  :class="[
                    'text-[10px] px-1.5 rounded w-fit font-semibold',
                    authStore.isAdmin ? 'bg-purple-100 text-purple-700' : 'bg-emerald-100 text-emerald-700'
                  ]"
                >
                  {{ authStore.roleCode }}
                </span>
              </div>
              <button
                @click="handleLogout"
                class="text-xs text-slate-500 hover:text-red-600 ml-1 px-2 py-1 rounded hover:bg-slate-100"
              >
                退出
              </button>
            </div>
          </template>

          <template v-else>
            <router-link
              to="/login"
              class="px-4 py-1.5 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700"
            >
              登录
            </router-link>
          </template>
        </div>
      </div>
    </header>

    <!-- 主内容区 Main -->
    <main class="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-6">
      <router-view />
    </main>

    <!-- 可选：右侧折叠 AI 助手抽屉 -->
    <AiChatDrawer />
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ShoppingBag, Sparkles, Search, Settings } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import AiChatDrawer from '@/components/AiChatDrawer.vue'

const router = useRouter()
const authStore = useAuthStore()
const globalQuery = ref('')

function handleGlobalSearch() {
  if (!globalQuery.value.trim()) return
  router.push({ path: '/search', query: { q: globalQuery.value.trim() } })
}

function handleLogout() {
  authStore.logout()
  authStore.showToast('已安全退出登录')
  router.push('/login')
}
</script>
```

### 16. `src/layouts/AdminLayout.vue`（后台布局骨架）
```vue
<template>
  <div class="min-h-screen flex bg-slate-100">
    <!-- 左侧菜单 Sidebar -->
    <aside class="w-60 bg-slate-900 text-slate-300 flex flex-col shrink-0">
      <div class="h-16 px-5 flex items-center gap-2.5 border-b border-slate-800 text-white font-bold">
        <Database class="w-5 h-5 text-indigo-400" />
        <span>RAG 后台管理端</span>
      </div>

      <nav class="flex-1 p-3 space-y-1">
        <router-link
          to="/admin/products"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <Package class="w-4 h-4" />
          <span>商品管理</span>
        </router-link>

        <router-link
          to="/admin/categories"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <FolderTree class="w-4 h-4" />
          <span>分类管理</span>
        </router-link>

        <router-link
          to="/admin/rag-ops"
          class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium hover:bg-slate-800 hover:text-white transition"
          active-class="bg-indigo-600 text-white hover:bg-indigo-600"
        >
          <Cpu class="w-4 h-4" />
          <span>RAG 运维</span>
        </router-link>
      </nav>

      <div class="p-4 border-t border-slate-800">
        <router-link
          to="/market"
          class="flex items-center justify-center gap-2 w-full py-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs text-slate-200"
        >
          <ArrowLeft class="w-3.5 h-3.5" />
          <span>返回前台商品市场</span>
        </router-link>
      </div>
    </aside>

    <!-- 右侧主体 -->
    <div class="flex-1 flex flex-col min-w-0">
      <!-- 顶部条：面包屑 + 当前管理员 -->
      <header class="h-16 bg-white border-b border-slate-200 px-6 flex items-center justify-between">
        <div class="flex items-center gap-2 text-sm text-slate-500">
          <span>后台管理</span>
          <span>/</span>
          <span class="font-medium text-slate-800">{{ route.meta.title }}</span>
        </div>

        <div class="flex items-center gap-3">
          <span class="text-xs px-2 py-0.5 rounded bg-purple-100 text-purple-700 font-semibold">
            ADMIN
          </span>
          <span class="text-sm font-medium text-slate-700">
            {{ authStore.userInfo?.nickname }}
          </span>
          <button
            @click="handleLogout"
            class="text-xs text-slate-500 hover:text-red-600 ml-2"
          >
            退出
          </button>
        </div>
      </header>

      <!-- 主内容区 -->
      <main class="flex-1 p-6 overflow-auto">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { Database, Package, FolderTree, Cpu, ArrowLeft } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>
```

---

## 六、 业务页面完整代码（P1 ~ P5 与 A1 ~ A3）

### 17. `src/views/Login.vue`（P1 登录 / 注册）
```vue
<template>
  <div class="min-h-screen flex items-center justify-center bg-slate-100 px-4">
    <div class="max-w-md w-full bg-white rounded-2xl shadow-lg border border-slate-200 p-8">
      <!-- 标题 -->
      <div class="text-center mb-6">
        <div class="w-12 h-12 bg-indigo-100 text-indigo-600 rounded-xl flex items-center justify-center mx-auto mb-3">
          <ShoppingBag class="w-6 h-6" />
        </div>
        <h1 class="text-xl font-bold text-slate-900">商品 RAG 智能导购系统</h1>
        <p class="text-xs text-slate-500 mt-1">支持语义检索与多轮 AI 导购问答</p>
      </div>

      <!-- Tab（登录 / 注册） -->
      <div class="grid grid-cols-2 bg-slate-100 p-1 rounded-lg mb-6">
        <button
          @click="switchTab('login')"
          :class="[
            'py-2 text-sm font-medium rounded-md transition',
            activeTab === 'login' ? 'bg-white text-indigo-600 shadow-sm' : 'text-slate-600'
          ]"
        >
          账号登录
        </button>
        <button
          @click="switchTab('register')"
          :class="[
            'py-2 text-sm font-medium rounded-md transition',
            activeTab === 'register' ? 'bg-white text-indigo-600 shadow-sm' : 'text-slate-600'
          ]"
        >
          新用户注册
        </button>
      </div>

      <!-- 表单 -->
      <form @submit.prevent="handleSubmit" class="space-y-4">
        <div>
          <label class="block text-xs font-medium text-slate-700 mb-1">用户名</label>
          <input
            v-model="form.username"
            type="text"
            placeholder="请输入用户名（输入 admin 进入管理员后台）"
            class="w-full px-3.5 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-500"
          />
        </div>

        <div>
          <label class="block text-xs font-medium text-slate-700 mb-1">密码</label>
          <input
            v-model="form.password"
            type="password"
            placeholder="请输入密码（任意字符演示）"
            class="w-full px-3.5 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-500"
          />
        </div>

        <!-- 错误提示行 -->
        <div v-if="errorMsg" class="text-xs text-red-600 bg-red-50 border border-red-200 px-3 py-2 rounded-lg">
          {{ errorMsg }}
        </div>

        <button
          type="submit"
          :disabled="loading"
          class="w-full py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white font-medium text-sm rounded-lg transition disabled:opacity-50"
        >
          {{ loading ? '处理中...' : activeTab === 'login' ? '立即登录' : '注册并登录' }}
        </button>
      </form>

      <div class="mt-6 pt-4 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
        <span>测试账号: admin / user</span>
        <router-link to="/market" class="text-indigo-600 hover:underline">访客浏览商品市场 →</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ShoppingBag } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/mockService'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const activeTab = ref('login')
const loading = ref(false)
const errorMsg = ref('')
const form = reactive({
  username: '',
  password: ''
})

function switchTab(tab) {
  activeTab.value = tab
  errorMsg.value = ''
}

async function handleSubmit() {
  errorMsg.value = ''
  loading.value = true
  try {
    const res =
      activeTab.value === 'login'
        ? await apiService.login(form)
        : await apiService.register(form)

    authStore.setAuth(res)
    authStore.showToast(`欢迎回来，${res.nickname}`)

    // 登录成功跳转：USER -> 商品市场；ADMIN -> 后台
    if (res.roleCode === 'ADMIN') {
      router.push('/admin/products')
    } else {
      const redirect = route.query.redirect || '/market'
      router.push(redirect)
    }
  } catch (err) {
    errorMsg.value = err.message || '操作失败，请检查输入'
  } finally {
    loading.value = false
  }
}
</script>
```

### 18. `src/views/front/Market.vue`（P2 商品市场 - 首页）
```vue
<template>
  <div class="space-y-6">
    <!-- 筛选栏 -->
    <div class="bg-white p-4 rounded-xl border border-slate-200 flex flex-wrap items-center gap-3">
      <select
        v-model="filters.categoryId"
        @change="handleSearch"
        class="px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:border-indigo-500"
      >
        <option value="">全部分类</option>
        <option v-for="cat in categories" :key="cat.id" :value="cat.id">
          {{ cat.name }}
        </option>
      </select>

      <!-- 仅管理员可见状态筛选 -->
      <select
        v-if="authStore.isAdmin"
        v-model="filters.status"
        @change="handleSearch"
        class="px-3 py-2 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:border-indigo-500"
      >
        <option value="">全部状态</option>
        <option :value="1">已上架 (PUBLIC)</option>
        <option :value="0">已下架 (ADMIN_ONLY)</option>
      </select>

      <div class="flex-1 min-w-[200px] flex gap-2">
        <input
          v-model="filters.keyword"
          @keyup.enter="handleSearch"
          type="text"
          placeholder="输入商品名称或关键词筛选..."
          class="flex-1 px-3.5 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-500"
        />
        <button
          @click="handleSearch"
          class="px-5 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg"
        >
          搜索
        </button>
      </div>
    </div>

    <!-- 错误条 -->
    <div v-if="error" class="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-xl text-sm">
      {{ error }}
    </div>

    <!-- 加载骨架 -->
    <div v-if="loading" class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
      <div v-for="n in 3" :key="n" class="bg-white rounded-xl border border-slate-200 p-4 animate-pulse space-y-3">
        <div class="h-44 bg-slate-200 rounded-lg"></div>
        <div class="h-4 bg-slate-200 rounded w-3/4"></div>
        <div class="h-4 bg-slate-200 rounded w-1/2"></div>
      </div>
    </div>

    <!-- 空状态 -->
    <div
      v-else-if="products.length === 0"
      class="bg-white rounded-xl border border-slate-200 py-16 text-center text-slate-500"
    >
      <PackageOpen class="w-12 h-12 mx-auto text-slate-300 mb-3" />
      <p class="text-sm">暂无符合条件的商品</p>
    </div>

    <!-- 商品网格 -->
    <div v-else class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
      <div
        v-for="item in products"
        :key="item.id"
        class="bg-white rounded-xl border border-slate-200 overflow-hidden hover:shadow-md transition flex flex-col"
      >
        <router-link :to="`/product/${item.id}`" class="block relative h-48 bg-slate-100 overflow-hidden">
          <img
            :src="item.imageUrl"
            :alt="item.name"
            class="w-full h-full object-cover hover:scale-105 transition duration-300"
          />
          <span
            :class="[
              'absolute top-3 right-3 text-xs px-2 py-0.5 rounded font-medium',
              item.status === 1 ? 'bg-emerald-500 text-white' : 'bg-slate-700 text-white'
            ]"
          >
            {{ item.status === 1 ? '上架中' : '已下架' }}
          </span>
        </router-link>

        <div class="p-4 flex-1 flex flex-col justify-between space-y-3">
          <div>
            <div class="flex items-center justify-between gap-2 mb-1.5">
              <span class="text-xs px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 font-medium">
                {{ item.categoryName }}
              </span>
              <span class="text-xs text-slate-400">库存: {{ item.stock }}</span>
            </div>
            <router-link
              :to="`/product/${item.id}`"
              class="font-semibold text-slate-900 hover:text-indigo-600 line-clamp-1 block"
            >
              {{ item.name }}
            </router-link>
            <p class="text-xs text-slate-500 line-clamp-2 mt-1">{{ item.description }}</p>
          </div>

          <div class="pt-3 border-t border-slate-100 flex items-center justify-between">
            <span class="text-lg font-bold text-rose-600">¥{{ item.price.toFixed(2) }}</span>

            <!-- ADMIN 额外带 [编辑]/[删除] -->
            <div v-if="authStore.isAdmin" class="flex items-center gap-2">
              <button
                @click="router.push('/admin/products')"
                class="text-xs px-2.5 py-1 rounded border border-slate-300 hover:bg-slate-50 text-slate-700"
              >
                编辑
              </button>
              <button
                @click="handleDelete(item.id)"
                class="text-xs px-2.5 py-1 rounded border border-red-200 hover:bg-red-50 text-red-600"
              >
                删除
              </button>
            </div>
            <router-link
              v-else
              :to="`/product/${item.id}`"
              class="text-xs font-medium text-indigo-600 hover:text-indigo-800"
            >
              查看详情 →
            </router-link>
          </div>
        </div>
      </div>
    </div>

    <!-- 分页器（默认每页 5 条） -->
    <Pagination
      v-model:page="page"
      :page-size="pageSize"
      :total="total"
      @update:page="fetchProducts"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { PackageOpen } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/mockService'
import Pagination from '@/components/Pagination.vue'

const router = useRouter()
const authStore = useAuthStore()

const categories = ref([])
const products = ref([])
const loading = ref(false)
const error = ref('')

const page = ref(1)
const pageSize = ref(5)
const total = ref(0)

const filters = reactive({
  categoryId: '',
  status: '',
  keyword: ''
})

async function fetchProducts() {
  loading.value = true
  error.value = ''
  try {
    const res = await apiService.getProducts({
      page: page.value,
      pageSize: pageSize.value,
      categoryId: filters.categoryId,
      status: filters.status,
      keyword: filters.keyword,
      isAdmin: authStore.isAdmin
    })
    products.value = res.records
    total.value = res.total
  } catch (err) {
    error.value = err.message || '加载商品失败'
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  fetchProducts()
}

async function handleDelete(id) {
  if (!confirm('确认删除该商品吗？')) return
  await apiService.deleteProduct(id)
  authStore.showToast('商品已删除')
  fetchProducts()
}

onMounted(async () => {
  categories.value = await apiService.getCategories()
  fetchProducts()
})
</script>
```

### 19. `src/views/front/ProductDetail.vue`（P3 商品详情）
```vue
<template>
  <div class="space-y-8">
    <div v-if="loading" class="bg-white rounded-2xl p-8 border border-slate-200 animate-pulse h-80"></div>

    <div v-else-if="product" class="bg-white rounded-2xl border border-slate-200 overflow-hidden">
      <div class="grid grid-cols-1 md:grid-cols-2 gap-8 p-6 md:p-8">
        <!-- 左：大图占位 -->
        <div class="rounded-xl overflow-hidden bg-slate-100 border border-slate-200 aspect-square max-h-[420px]">
          <img :src="product.imageUrl" :alt="product.name" class="w-full h-full object-cover" />
        </div>

        <!-- 右：商品信息与操作 -->
        <div class="flex flex-col justify-between space-y-6">
          <div class="space-y-4">
            <div class="flex items-center gap-2">
              <span class="text-xs px-2.5 py-1 rounded-full bg-indigo-50 text-indigo-700 font-medium">
                {{ product.categoryName }}
              </span>
              <span
                :class="[
                  'text-xs px-2.5 py-1 rounded-full font-medium',
                  product.status === 1 ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-200 text-slate-700'
                ]"
              >
                {{ product.status === 1 ? '在售中 (PUBLIC)' : '已下架 (ADMIN_ONLY)' }}
              </span>
            </div>

            <h1 class="text-2xl font-bold text-slate-900">{{ product.name }}</h1>

            <div class="bg-slate-50 p-4 rounded-xl flex items-baseline justify-between">
              <div>
                <span class="text-xs text-slate-500 block">参考售价</span>
                <span class="text-3xl font-bold text-rose-600">¥{{ product.price.toFixed(2) }}</span>
              </div>
              <div class="text-right text-sm text-slate-600">
                剩余库存：<span class="font-semibold text-slate-900">{{ product.stock }}</span> 件
              </div>
            </div>

            <div>
              <h3 class="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-2">商品详细描述</h3>
              <p class="text-sm text-slate-600 leading-relaxed">{{ product.description }}</p>
            </div>
          </div>

          <!-- 按钮区：[问 AI] / [返回列表] / ADMIN 额外 [编辑]/[删除] -->
          <div class="pt-4 border-t border-slate-100 flex flex-wrap items-center gap-3">
            <button
              @click="askAiAboutProduct"
              class="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-xl flex items-center gap-2 shadow-sm"
            >
              <Sparkles class="w-4 h-4" />
              <span>问 AI 导购</span>
            </button>

            <button
              @click="router.push('/market')"
              class="px-4 py-2.5 bg-white border border-slate-300 hover:bg-slate-50 text-slate-700 text-sm font-medium rounded-xl"
            >
              返回列表
            </button>

            <template v-if="authStore.isAdmin">
              <button
                @click="router.push('/admin/products')"
                class="px-4 py-2.5 bg-slate-800 hover:bg-slate-700 text-white text-sm font-medium rounded-xl"
              >
                编辑商品
              </button>
              <button
                @click="handleDelete"
                class="px-4 py-2.5 bg-red-50 hover:bg-red-100 text-red-600 text-sm font-medium rounded-xl"
              >
                删除
              </button>
            </template>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部（可选）：相似推荐（来自语义搜索） -->
    <div v-if="similarList.length > 0" class="space-y-4">
      <h2 class="text-base font-bold text-slate-800 flex items-center gap-2">
        <Sparkles class="w-4 h-4 text-indigo-500" />
        <span>基于向量语义的相似商品推荐</span>
      </h2>
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <router-link
          v-for="item in similarList"
          :key="item.product.id"
          :to="`/product/${item.product.id}`"
          class="bg-white p-4 rounded-xl border border-slate-200 hover:border-indigo-300 transition flex items-center gap-3"
        >
          <img :src="item.product.imageUrl" class="w-16 h-16 rounded-lg object-cover bg-slate-100 shrink-0" />
          <div class="min-w-0 flex-1">
            <div class="text-sm font-medium text-slate-900 truncate">{{ item.product.name }}</div>
            <div class="text-xs text-rose-600 font-bold mt-1">¥{{ item.product.price }}</div>
            <div class="text-[11px] text-indigo-600 mt-0.5">语义相似度: {{ (item.score * 100).toFixed(0) }}%</div>
          </div>
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Sparkles } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/mockService'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const product = ref(null)
const similarList = ref([])
const loading = ref(false)

async function loadDetail(id) {
  loading.value = true
  try {
    product.value = await apiService.getProductById(id, authStore.isAdmin)
    // 获取相似推荐
    const res = await apiService.semanticSearch({
      query: product.value.name,
      hybrid: true,
      minScore: 0.5,
      isAdmin: authStore.isAdmin
    })
    similarList.value = res.filter((r) => r.product.id !== product.value.id).slice(0, 3)
  } catch (err) {
    authStore.showToast(err.message, 'error')
    router.push('/market')
  } finally {
    loading.value = false
  }
}

function askAiAboutProduct() {
  router.push({
    path: '/ai-guide',
    query: { prompt: `请帮我详细分析一下「${product.value.name}」的优缺点及适用人群？` }
  })
}

async function handleDelete() {
  if (!confirm('确定要删除该商品吗？')) return
  await apiService.deleteProduct(product.value.id)
  authStore.showToast('已删除')
  router.push('/market')
}

watch(
  () => route.params.id,
  (newId) => {
    if (newId) loadDetail(newId)
  }
)

onMounted(() => {
  loadDetail(route.params.id)
})
</script>
```

### 20. `src/views/front/AiGuide.vue`（P4 AI 导购助手 - 核心页）
```vue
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
import { apiService } from '@/api/mockService'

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
```

### 21. `src/views/front/SemanticSearch.vue`（P5 语义搜索结果）
```vue
<template>
  <div class="space-y-6">
    <!-- 顶部：搜索框回填 + 结果数量 + 开关（混合检索 hybrid / 相似度阈值） -->
    <div class="bg-white p-5 rounded-2xl border border-slate-200 space-y-4">
      <form @submit.prevent="doSearch" class="flex gap-3">
        <input
          v-model="query"
          type="text"
          placeholder="输入自然语言描述进行语义检索..."
          class="flex-1 px-4 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-indigo-500"
        />
        <button
          type="submit"
          class="px-6 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-xl"
        >
          语义检索
        </button>
      </form>

      <div class="flex flex-wrap items-center justify-between gap-4 pt-2 border-t border-slate-100 text-xs text-slate-600">
        <div>
          共检索到 <span class="font-bold text-indigo-600">{{ results.length }}</span> 条匹配结果
        </div>

        <div class="flex flex-wrap items-center gap-6">
          <label class="inline-flex items-center gap-2 cursor-pointer">
            <input type="checkbox" v-model="hybrid" @change="doSearch" class="rounded text-indigo-600" />
            <span class="font-medium">开启混合检索 (Hybrid: 向量 + 关键词)</span>
          </label>

          <div class="flex items-center gap-2">
            <span>相似度阈值 (score ≥ {{ minScore }}):</span>
            <input
              type="range"
              v-model.number="minScore"
              min="0.3"
              max="0.9"
              step="0.05"
              @change="doSearch"
              class="w-24 accent-indigo-600"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="text-center py-12 text-sm text-slate-500">正在进行向量相似度计算...</div>

    <!-- 空结果 / 低分提示 -->
    <div
      v-else-if="results.length === 0"
      class="bg-white rounded-2xl border border-slate-200 py-16 text-center space-y-2"
    >
      <p class="text-sm font-medium text-slate-700">未找到高于相似度阈值 ({{ minScore }}) 的商品</p>
      <p class="text-xs text-slate-400">建议调低相似度阈值，或尝试开启混合检索开关</p>
    </div>

    <!-- 结果列表：商品卡片 + 相似度分数 score + 可见范围标签（PUBLIC / ADMIN_ONLY） -->
    <div v-else class="space-y-4">
      <div
        v-for="item in results"
        :key="item.product.id"
        class="bg-white p-4 rounded-2xl border border-slate-200 hover:border-indigo-300 transition flex flex-col sm:flex-row gap-4 items-start sm:items-center"
      >
        <img
          :src="item.product.imageUrl"
          class="w-full sm:w-28 h-28 rounded-xl object-cover bg-slate-100 shrink-0"
        />

        <div class="flex-1 min-w-0 space-y-1.5">
          <div class="flex flex-wrap items-center gap-2">
            <!-- 相似度分数 score -->
            <span class="px-2.5 py-0.5 rounded-full bg-indigo-50 text-indigo-700 text-xs font-bold">
              Score: {{ item.score.toFixed(2) }} ({{ (item.score * 100).toFixed(0) }}%)
            </span>

            <!-- 可见范围标签 -->
            <span
              :class="[
                'px-2 py-0.5 rounded text-[11px] font-semibold',
                item.visibilityScope === 'PUBLIC'
                  ? 'bg-emerald-50 text-emerald-700'
                  : 'bg-amber-100 text-amber-800'
              ]"
            >
              {{ item.visibilityScope }}
            </span>

            <span class="text-xs text-slate-400">{{ item.product.categoryName }}</span>
          </div>

          <router-link
            :to="`/product/${item.product.id}`"
            class="text-base font-bold text-slate-900 hover:text-indigo-600 block"
          >
            {{ item.product.name }}
          </router-link>

          <p class="text-xs text-slate-500 line-clamp-2">{{ item.product.description }}</p>
        </div>

        <div class="sm:text-right shrink-0 w-full sm:w-auto flex sm:flex-col justify-between items-center sm:items-end gap-2 pt-2 sm:pt-0 border-t sm:border-t-0 border-slate-100">
          <div class="text-lg font-bold text-rose-600">¥{{ item.product.price.toFixed(2) }}</div>
          <router-link
            :to="`/product/${item.product.id}`"
            class="px-4 py-1.5 rounded-lg bg-slate-900 text-white text-xs hover:bg-slate-800"
          >
            查看详情
          </router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { apiService } from '@/api/mockService'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const query = ref('')
const hybrid = ref(true)
const minScore = ref(0.55)
const results = ref([])
const loading = ref(false)

async function doSearch() {
  if (!query.value.trim()) return
  router.replace({ query: { q: query.value.trim() } })
  loading.value = true
  try {
    results.value = await apiService.semanticSearch({
      query: query.value,
      hybrid: hybrid.value,
      minScore: minScore.value,
      isAdmin: authStore.isAdmin
    })
  } finally {
    loading.value = false
  }
}

watch(
  () => route.query.q,
  (newQ) => {
    if (newQ && newQ !== query.value) {
      query.value = String(newQ)
      doSearch()
    }
  }
)

onMounted(() => {
  query.value = String(route.query.q || '办公外设')
  doSearch()
})
</script>
```

### 22. `src/views/admin/ProductManage.vue`（A1 后台 · 商品管理）
```vue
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
          <div class="col-span-2">
            <label class="block text-xs text-slate-600 mb-1">图片 URL</label>
            <input v-model="form.imageUrl" type="text" class="w-full px-3 py-2 border rounded-lg" />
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
import { apiService } from '@/api/mockService'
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

onMounted(async () => {
  categories.value = await apiService.getCategories()
  fetchList()
})
</script>
```

### 23. `src/views/admin/CategoryManage.vue`（A2 后台 · 分类管理）
```vue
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
          <th class="py-3 px-4">排序 (sort)</th>
          <th class="py-3 px-4">状态</th>
          <th class="py-3 px-4 text-right">操作</th>
        </tr>
      </thead>
      <tbody class="divide-y divide-slate-100">
        <tr v-for="cat in categories" :key="cat.id" class="hover:bg-slate-50">
          <td class="py-3 px-4 font-mono text-xs">#{{ cat.id }}</td>
          <td class="py-3 px-4 font-medium">{{ cat.name }}</td>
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
import { apiService } from '@/api/mockService'

const authStore = useAuthStore()
const categories = ref([])
const modalOpen = ref(false)
const form = reactive({ id: null, name: '', sort: 1, status: 1 })

async function loadData() {
  categories.value = await apiService.getCategories()
}

function openModal(row = null) {
  if (row) Object.assign(form, row)
  else Object.assign(form, { id: null, name: '', sort: 10, status: 1 })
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
```

### 24. `src/views/admin/RagOps.vue`（A3 后台 · RAG 运维）
```vue
<template>
  <div class="space-y-6">
    <!-- 操作区：同步单个商品（productId 输入 + [同步]） | [重试失败] | [全量重建] -->
    <div class="bg-white rounded-xl border border-slate-200 p-5 flex flex-wrap items-center justify-between gap-4">
      <div class="flex items-center gap-2">
        <input
          v-model="targetProductId"
          type="number"
          placeholder="输入商品 ID (如 103)"
          class="px-3 py-2 text-sm border border-slate-300 rounded-lg w-44"
        />
        <button
          @click="handleSyncSingle"
          :disabled="busy"
          class="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg disabled:opacity-50"
        >
          同步单个商品
        </button>
      </div>

      <div class="flex items-center gap-3">
        <button
          @click="handleRetryFailed"
          :disabled="busy"
          class="px-4 py-2 bg-amber-500 hover:bg-amber-600 text-white text-sm font-medium rounded-lg disabled:opacity-50"
        >
          重试失败任务
        </button>
        <button
          @click="handleRebuildAll"
          :disabled="busy"
          class="px-4 py-2 bg-slate-900 hover:bg-slate-800 text-white text-sm font-medium rounded-lg disabled:opacity-50"
        >
          全量重建向量库
        </button>
      </div>
    </div>

    <!-- 只读结果 / 日志提示区 -->
    <div class="bg-slate-900 text-emerald-400 font-mono text-xs p-4 rounded-xl border border-slate-800">
      <div class="text-slate-400 mb-1">// RAG 向量索引运维终端日志</div>
      <div>&gt; {{ opLog }}</div>
    </div>

    <!-- 状态表：商品ID / 同步状态（PENDING / SUCCESS / FAILED）/ 最后错误 / 最后同步时间 / 向量模型 -->
    <div class="bg-white rounded-xl border border-slate-200 overflow-hidden">
      <table class="w-full text-left border-collapse text-sm">
        <thead>
          <tr class="border-b border-slate-200 bg-slate-50 text-slate-600 text-xs">
            <th class="py-3 px-4">商品 ID</th>
            <th class="py-3 px-4">同步状态</th>
            <th class="py-3 px-4">最后错误信息</th>
            <th class="py-3 px-4">最后同步时间</th>
            <th class="py-3 px-4">向量模型</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-for="rec in records" :key="rec.productId" class="hover:bg-slate-50">
            <td class="py-3 px-4 font-mono font-semibold">#{{ rec.productId }}</td>
            <td class="py-3 px-4">
              <span
                :class="[
                  'px-2.5 py-0.5 rounded-full text-xs font-bold',
                  rec.status === 'SUCCESS'
                    ? 'bg-emerald-50 text-emerald-700'
                    : rec.status === 'FAILED'
                    ? 'bg-red-50 text-red-700'
                    : 'bg-amber-50 text-amber-700'
                ]"
              >
                {{ rec.status }}
              </span>
            </td>
            <td class="py-3 px-4 text-xs text-red-600 font-mono">{{ rec.lastError }}</td>
            <td class="py-3 px-4 text-xs text-slate-500">{{ rec.lastSyncTime }}</td>
            <td class="py-3 px-4 text-xs font-mono text-slate-600">{{ rec.embeddingModel }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { apiService } from '@/api/mockService'

const records = ref([])
const targetProductId = ref('')
const busy = ref(false)
const opLog = ref('系统就绪，等待执行向量同步指令...')

async function loadRecords() {
  records.value = await apiService.getRagSyncStatus()
}

async function handleSyncSingle() {
  if (!targetProductId.value) return
  busy.value = true
  try {
    const msg = await apiService.syncSingleProduct(targetProductId.value)
    opLog.value = `[${new Date().toLocaleTimeString()}] ${msg}`
    targetProductId.value = ''
    await loadRecords()
  } catch (err) {
    opLog.value = `[ERROR] ${err.message}`
  } finally {
    busy.value = false
  }
}

async function handleRetryFailed() {
  busy.value = true
  try {
    const msg = await apiService.retryFailedRag()
    opLog.value = `[${new Date().toLocaleTimeString()}] ${msg}`
    await loadRecords()
  } finally {
    busy.value = false
  }
}

async function handleRebuildAll() {
  if (!confirm('全量重建将重新计算所有商品的 Embedding 向量，确认执行？')) return
  busy.value = true
  try {
    const msg = await apiService.rebuildAllRag()
    opLog.value = `[${new Date().toLocaleTimeString()}] ${msg}`
    await loadRecords()
  } finally {
    busy.value = false
  }
}

onMounted(loadRecords)
</script>
```

---

## 七、 本地启动指南

1. 创建目录并按上述结构放置文件后，在根目录执行依赖安装：
   ```bash
   npm install
   ```
2. 启动开发服务器：
   ```bash
   npm run dev
   ```
3. 浏览器访问 `http://localhost:5173`：
   - **普通用户测试**：输入任意用户名（如 `alice`）登录，自动进入 **P2 商品市场**，可体验 **P3 详情**、**P4 AI 导购流式对话（含引用来源 Chip）** 及 **P5 语义搜索结果**。
   - **管理员测试**：输入用户名 `admin` 登录，自动进入 **A1 后台商品管理**，可体验商品/分类增删改查及 **A3 RAG 向量运维**，且在前台可查看 `ADMIN_ONLY` 下架商品。