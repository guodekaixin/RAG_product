# 商品 RAG 导购 — 前端（Vue 3 + Vite）

由 `docs/rag-frontend.md` 的完整代码还原而成，含前台导购端（访客/USER）与后台管理端（ADMIN）共 8 个页面、SSE 流式对话、混合检索开关、角色路由守卫。

## 技术栈
Vue 3（Composition API）· Vite · Vue Router · Pinia · Tailwind CSS · Axios · lucide-vue-next

## 运行
```bash
cd frontend
npm install
npm run dev      # 开发模式，默认 http://localhost:5173
npm run build    # 生产构建，输出 dist/
```

## 数据来源（已接真实后端）
默认走 `src/api/realService.js`，通过 Vite 代理 `/api → http://localhost:8080`（`rewrite` 去掉前缀）调用真实 Spring Boot 接口：
- 登录/注册：`/users/login`、`/users/register`（真实 JWT）
- 商品/分类：`/products`、`/categories`
- 语义/混合检索：`/rag/search`（hybrid 开关）
- AI 导购：`/rag/search` + `/rag/answer/stream`（fetch 读取 SSE，带 Authorization）
- RAG 运维：`/debug/rag/status`、`/debug/rag/sync-product/{id}`、`/debug/rag/retry`、`/debug/rag/rebuild-all-products`

`src/api/mockService.js` 保留为离线 Mock 参考（不参与运行）。若需离线演示，把页面里的 `@/api/realService` 改回 `@/api/mockService` 即可。

启动顺序：先起 MySQL/Redis/Qdrant/Ollama 与后端（Boot 8080 + FastAPI 8001），再 `npm run dev`。

## 目录
```
src/
  api/         request.js（Axios 封装）、mockService.js（Mock + 接口契约）
  stores/      auth.js（token/角色/RAG降级/Toast）
  router/      index.js（角色守卫 guest/USER/ADMIN）
  layouts/     FrontLayout.vue、AdminLayout.vue
  components/  Pagination.vue、AiChatDrawer.vue
  views/       Login.vue、front/*（Market/ProductDetail/AiGuide/SemanticSearch）、admin/*（ProductManage/CategoryManage/RagOps）
```

## 接入真实后端（后续）
后端 `product_management`（8080）为纯 REST，无 `context-path`。切换真实接口需要：
1. `vite.config.js` 的 `/api` 代理去掉前缀（`rewrite: p => p.replace(/^\/api/, '')`）或把 `request.js` 的 `baseURL` 改成空、代理前缀另配；
2. 用真实实现替换 `mockService.js` 的 `apiService`（login/products/categories/rag search/answer 流式/rag debug）；
3. 后端补一个「RAG 全量同步状态列表」接口供 A3 表格使用（当前仅有 sync/retry/rebuild）。
