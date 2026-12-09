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
        token: 'mock-admin-token'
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
