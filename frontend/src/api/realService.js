// 真实后端 API 实现：与 mockService 暴露同名同签名的 apiService，页面无需改动。
import service from './request'

async function call(promise) {
  const res = await promise // request.js 已返回 Result { code, message, data }
  if (res && res.code === 200) return res.data
  throw new Error((res && res.message) || '请求失败')
}

function parseData(s) {
  try {
    return JSON.parse(s)
  } catch (e) {
    return s
  }
}

// 通过 fetch 读取后端 SSE（原生 EventSource 无法带 Authorization 头）
async function streamAnswer(query, hybrid, onText) {
  const token = localStorage.getItem('rag_token') || ''
  const resp = await fetch('/api/rag/answer/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: JSON.stringify({ query, topK: 5, minScore: 0.4, hybrid })
  })
  if (!resp.ok || !resp.body) {
    throw new Error(`AI 流式接口不可用（${resp.status}）`)
  }
  const reader = resp.body.getReader()
  const decoder = new TextDecoder()
  let buf = ''
  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buf += decoder.decode(value, { stream: true })
    let idx
    while ((idx = buf.indexOf('\n\n')) >= 0) {
      const block = buf.slice(0, idx)
      buf = buf.slice(idx + 2)
      let evt = ''
      const dataLines = []
      for (const ln of block.split('\n')) {
        if (ln.startsWith('event:')) evt = ln.slice(6).trim()
        else if (ln.startsWith('data:')) dataLines.push(ln.slice(5).trim())
      }
      const raw = dataLines.join('\n')
      if (evt === 'done') return true
      if (evt === 'error') throw new Error(parseData(raw) || '生成失败')
      if (evt === 'sources') continue
      if (raw) {
        const t = parseData(raw)
        if (typeof t === 'string' && t) onText(t)
      }
    }
  }
  return true
}

export const apiService = {
  // P1 登录 / 注册
  async login({ username, password }) {
    const data = await call(service.post('/users/login', { username, password }))
    return { username: data.username, nickname: data.nickname, roleCode: data.roleCode, token: data.token }
  },

  async getCaptcha() {
    return await call(service.get('/captcha'))
  },
  async aiFillFromImage(image) {
    return await call(service.post('/ai/fill-from-image', { image }))
  },
  async aiParseDemand(query) {
    return await call(service.post('/ai/parse-demand', { query }))
  },

  async register({ username, password, captchaId, captchaCode }) {
    if (!password || password.length < 6) throw new Error('密码不少于 6 位')
    const nickname = `新用户_${username}`
    await call(service.post('/users/register', { username, password, nickname, captchaId, captchaCode }))
    return this.login({ username, password })
  },

  // P2 & A1 商品列表
  async getProducts({ page = 1, pageSize = 5, keyword = '', categoryId = '', status = '', isAdmin = false }) {
    const params = { pageNum: page, pageSize }
    if (keyword) params.name = keyword
    if (categoryId) params.categoryId = categoryId
    if (isAdmin) {
      if (status !== '' && status !== null && status !== undefined) params.status = status
    } else {
      params.status = 1 // 非管理员只看上架
    }
    const data = await call(service.get('/products', { params }))
    return { records: (data && data.records) || [], total: (data && data.total) || 0, page, pageSize }
  },

  // P3 商品详情
  async getProductById(id, isAdmin = false) {
    const data = await call(service.get(`/products/${id}`))
    if (!isAdmin && Number(data.status) !== 1) throw new Error('商品不存在或无访问权限')
    return data
  },

  // A1 新增 / 编辑商品
  async saveProduct(form) {
    const body = {
      name: form.name,
      price: Number(form.price),
      stock: Number(form.stock),
      status: form.status !== undefined && form.status !== null && form.status !== ''
        ? Number(form.status)
        : 1,
      categoryId: form.categoryId ? Number(form.categoryId) : null,
      imageUrl: form.imageUrl || '',
      description: form.description || '',
      unit: form.unit || '件',
      conditionGrade: form.conditionGrade ? Number(form.conditionGrade) : 1,
      origin: form.origin || '',
      specification: form.specification || '',
      shelfLife: form.shelfLife || '',
      shippingPlace: form.shippingPlace || '',
      shippingDesc: form.shippingDesc || '',
      imagesJson: form.imagesJson || null
    }
    if (form.id) await call(service.put(`/products/${form.id}`, body))
    else await call(service.post('/products', body))
    return true
  },

  async deleteProduct(id) {
    await call(service.delete(`/products/${id}`))
    return true
  },

  async myProducts({ name = '', status = '', page = 1, pageSize = 5 } = {}) {
    const params = { pageNum: page, pageSize }
    if (name) params.name = name
    if (status !== '' && status !== null && status !== undefined) params.status = status
    const data = await call(service.get('/products/my/page', { params }))
    return { records: (data && data.records) || [], total: (data && data.total) || 0, page, pageSize }
  },

  async setProductStatus(id, status) {
    await call(service.put(`/products/${id}/status`, null, { params: { status } }))
    return true
  },

  async saleOrders({ status = null, page = 1, pageSize = 10 } = {}) {
    const params = { pageNum: page, pageSize }
    if (status !== null && status !== undefined && status !== '') params.status = status
    return await call(service.get('/order/sale/page', { params }))
  },

  async hotProducts(limit = 6) {
    return await call(service.get('/products/hot', { params: { limit } }))
  },

  async uploadImage(file) {
    const fd = new FormData()
    fd.append('file', file)
    return await call(service.post('/files/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } }))
  },

  // A2 分类管理
  async getCategories() {
    const data = await call(service.get('/categories'))
    return (data || []).slice().sort((a, b) => (a.sort || 0) - (b.sort || 0))
  },

  async saveCategory(form) {
    const body = {
      name: form.name,
      sort: Number(form.sort || 0),
      status: Number(form.status),
      description: form.description || '',
      parentId: form.parentId ? Number(form.parentId) : 0,
      level: form.parentId ? 2 : 1
    }
    if (form.id) await call(service.put(`/categories/${form.id}`, body))
    else await call(service.post('/categories', body))
    return true
  },

  async deleteCategory(id) {
    await call(service.delete(`/categories/${id}`))
    return true
  },

  // P5 语义搜索（含 score 与 visibilityScope）
  async semanticSearch({ query, hybrid = true, minScore = 0.5, isAdmin = false }) {
    if (!query || !query.trim()) return []
    const data = await call(service.get('/rag/search', { params: { query, topK: 10, minScore, hybrid } }))
    const items = (data && data.items) || []
    return items.map((it) => ({ product: it.product, score: it.score, visibilityScope: it.visibilityScope }))
  },

  // P4 AI 导购（真实 /rag/search + /rag/answer 或 SSE /rag/answer/stream）
  async chatWithAi({ message, hybrid = true, stream = true, isAdmin = false, onSources, onChunk, onDone }) {
    const searchRes = await this.semanticSearch({ query: message, hybrid, minScore: 0.45, isAdmin })
    const topSources = searchRes.slice(0, 3).map((it) => ({
      productId: it.product.id,
      score: it.score,
      product: it.product
    }))
    if (onSources) onSources(topSources)

    let fullAnswer = ''
    if (stream) {
      await streamAnswer(message, hybrid, (chunk) => {
        fullAnswer += chunk
        if (onChunk) onChunk(chunk)
      })
    } else {
      const data = await call(service.post('/rag/answer', { query: message, topK: 5, minScore: 0.4, hybrid }))
      fullAnswer = (data && data.answer) || ''
      if (onChunk) onChunk(fullAnswer)
    }
    if (onDone) onDone()
    return { answer: fullAnswer, sources: topSources }
  },

  // A3 RAG 运维
  async getRagSyncStatus() {
    const data = await call(service.get('/debug/rag/status'))
    return (data || []).map((d) => ({
      productId: d.productId,
      status: d.syncStatus,
      lastError: d.lastError || '-',
      lastSyncTime: d.lastSyncedAt ? String(d.lastSyncedAt).replace('T', ' ').slice(0, 19) : '-',
      embeddingModel: d.embeddingModel || '-'
    }))
  },

  async syncSingleProduct(productId) {
    const data = await call(service.post(`/debug/rag/sync-product/${productId}`))
    return (data && data.message) || `商品 #${productId} 同步已触发`
  },

  async retryFailedRag() {
    const data = await call(service.post('/debug/rag/retry'))
    return `重试完成：共 ${data.total} 条，成功 ${data.successCount}，失败 ${data.failedCount}`
  },

  async rebuildAllRag() {
    const data = await call(service.post('/debug/rag/rebuild-all-products'))
    return `全量重建完成：共 ${data.total} 条，成功 ${data.successCount}，失败 ${data.failedCount}`
  },

  // 分类树（一级/二级）
  async getCategoryTree() {
    const data = await call(service.get('/categories/tree'))
    return data || []
  },

  // 商品偏好
  async recordBrowse(productId) {
    await call(service.post(`/preference/browse/${productId}`))
    return true
  },

  async interactionStatus(productId) {
    return await call(service.get(`/preference/interaction/status/${productId}`))
  },

  async toggleInteraction(productId, type) {
    return await call(service.post(`/preference/interaction/${productId}/${type}`))
  },

  async myInteractions(type, page = 1, pageSize = 10) {
    return await call(service.get('/preference/interaction/page', { params: { type, pageNum: page, pageSize } }))
  },

  async myBrowse(page = 1, pageSize = 10) {
    return await call(service.get('/preference/browse/page', { params: { pageNum: page, pageSize } }))
  },

  // 收货地址
  async getAddresses() {
    return await call(service.get('/address/list'))
  },
  async addAddress(form) {
    await call(service.post('/address', form))
    return true
  },
  async updateAddress(id, form) {
    await call(service.put(`/address/${id}`, form))
    return true
  },
  async deleteAddress(id) {
    await call(service.delete(`/address/${id}`))
    return true
  },
  async setDefaultAddress(id) {
    await call(service.put(`/address/${id}/default`))
    return true
  },
  async regeo(lng, lat) {
    return await call(service.get('/geo/regeo', { params: { lng, lat } }))
  },

  // 订单
  async createOrder({ productId, quantity, addressId, remark }) {
    return await call(service.post('/order', { productId, quantity, addressId, remark }))
  },
  async myOrders({ status = null, page = 1, pageSize = 10 }) {
    const params = { pageNum: page, pageSize }
    if (status !== null && status !== undefined && status !== '') params.status = status
    return await call(service.get('/order/page', { params }))
  },
  async payOrder(id) {
    return await call(service.put(`/order/${id}/pay`))
  },
  async cancelOrder(id) {
    return await call(service.put(`/order/${id}/cancel`))
  },
  async completeOrder(id) {
    return await call(service.put(`/order/${id}/complete`))
  },
  async deleteOrder(id) {
    await call(service.delete(`/order/${id}`))
    return true
  },

  // 商品评价
  async getComments(productId, page = 1, pageSize = 10) {
    return await call(service.get(`/comment/product/${productId}`, { params: { pageNum: page, pageSize } }))
  },
  async addComment({ productId, content, parentId = 0, rating = 5 }) {
    await call(service.post('/comment', { productId, content, parentId, rating }))
    return true
  },
  async deleteComment(id) {
    await call(service.delete(`/comment/${id}`))
    return true
  },

  // 后台看板
  async dashboard() {
    return await call(service.get('/admin/statistics/dashboard'))
  },

  // 社区动态
  async dynamicPage({ page = 1, pageSize = 10 } = {}) {
    return await call(service.get('/dynamic/page', { params: { pageNum: page, pageSize } }))
  },
  async createDynamic({ content, images, videoUrl = null }) {
    await call(service.post('/dynamic', { content, images, videoUrl }))
    return true
  },
  async updateDynamic(id, { content, images, videoUrl = null }) {
    await call(service.put(`/dynamic/${id}`, { content, images, videoUrl }))
    return true
  },
  async myDynamics({ page = 1, pageSize = 10 } = {}) {
    return await call(service.get('/dynamic/my/page', { params: { pageNum: page, pageSize } }))
  },
  async deleteDynamic(id) {
    await call(service.delete(`/dynamic/${id}`))
    return true
  },
  async likeDynamic(id) {
    return await call(service.post(`/dynamic/${id}/like`))
  },
  async dynamicComments(id, page = 1, pageSize = 20) {
    return await call(service.get(`/dynamic/${id}/comments`, { params: { pageNum: page, pageSize } }))
  },
  async addDynamicComment(id, content) {
    await call(service.post(`/dynamic/${id}/comment`, { content }))
    return true
  },

  // 私信
  async me() {
    return await call(service.get('/users/me'))
  },
  async updateProfile(patch) {
    return await call(service.put('/users/profile', patch))
  },
  async messageUsers() {
    return await call(service.get('/message/users'))
  },
  async messageConversations() {
    return await call(service.get('/message/conversations'))
  },
  async messagePage(peerId) {
    return await call(service.get('/message/page', { params: { peerId } }))
  },
  async sendMessage(toUserId, content) {
    await call(service.post('/message', { toUserId, content }))
    return true
  },
  async markRead(peerId) {
    await call(service.put(`/message/read/${peerId}`))
    return true
  },
  async messageUnreadCount() {
    return await call(service.get('/message/unread-count'))
  },
  async openMessageSession(productId) {
    return await call(service.post('/message/session/open', { productId }))
  },

  // 订单详情
  async orderDetail(id) {
    return await call(service.get(`/order/${id}`))
  },

  // 通知中心
  async notifications({ page = 1, pageSize = 10 } = {}) {
    return await call(service.get('/notification/page', { params: { pageNum: page, pageSize } }))
  },
  async notificationUnreadCount() {
    return await call(service.get('/notification/unread-count'))
  },
  async readNotification(id) {
    await call(service.put(`/notification/read/${id}`))
    return true
  },
  async readAllNotifications() {
    await call(service.put('/notification/read-all'))
    return true
  },

  // 后台：用户 / 订单
  async adminUsers({ keyword = '', page = 1, pageSize = 10 } = {}) {
    return await call(service.get('/admin/users/page', { params: { keyword, pageNum: page, pageSize } }))
  },
  async adminSetUserStatus(id, status) {
    await call(service.put(`/admin/users/${id}/status`, { status }))
    return true
  },
  async adminOrders({ status = null, page = 1, pageSize = 10 } = {}) {
    const params = { pageNum: page, pageSize }
    if (status !== null && status !== '') params.status = status
    return await call(service.get('/admin/orders/page', { params }))
  },
  async adminLogs({ page = 1, pageSize = 20 } = {}) {
    return await call(service.get('/admin/logs/page', { params: { pageNum: page, pageSize } }))
  },
  async categoryView() {
    return await call(service.get('/admin/statistics/category-view'))
  }
}
