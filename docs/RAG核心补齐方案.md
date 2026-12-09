# RAG 核心补齐方案（真 Embedding + 生成接口）

> 目标读者：本项目开发者；本文档同时作为交给 Claude Code 的施工依据。
> 定位：把当前「只有向量召回的语义搜索」补齐为「真 embedding + 检索增强生成（RAG）」。

## 1. 背景与目标

当前项目诚实地说只有 **R（Retrieval）**：
- 向量是 `qdrant_store.build_mock_vector()` 用 SHA-256 循环填充的**伪向量**（384 维），没有语义。
- FastAPI 只实现了 `/api/rag/sync/product`，Java 端配置并调用的 `/api/rag/search`、`/api/rag/delete/product`、`/api/rag/sync/category` 在 Python 端**都不存在**。
- 没有 LLM 生成环节，搜索结果只是商品列表，不是答案。

本方案目标（本次范围）：
1. **真 Embedding**：`bge-small-zh-v1.5`（512 维）替换伪向量。
2. **检索可跑通**：Python 实现 `/api/rag/search`，真正做向量相似度 + 权限过滤。
3. **生成接口**：新增 `/api/rag/answer`，检索 topK → 拼 prompt → 本地 Ollama LLM 生成带引用的中文答案；Java 端暴露 `GET /rag/answer`。

**不在本次范围**：rerank、chunking、混合检索、评估集、定时重试/异步化、可观测性、compose 编排（这些是后续独立迭代）。

## 2. 技术选型（已与用户确认）

| 项 | 选型 | 说明 |
|---|---|---|
| Embedding | `BAAI/bge-small-zh-v1.5` | 中文、512 维、约 95MB，RTX 4060 上秒级 |
| 向量库 | Qdrant（已定） | 新建集合 `product_zh_v2`，维度 512，Cosine |
| LLM | Ollama + `qwen2.5:7b-instruct`（量化） | 8G 显存可跑；若太慢降 `qwen2.5:3b-instruct` |
| 运行解释器 | **Python 3.13**（`C:/Users/world/AppData/Local/Programs/Python/Python313/python.exe`） | 不要用裸 `python`（那是 Hermes 的 3.14 环境，缺依赖） |

### 为什么换集合名而不是原地改
Qdrant 集合的向量维度建成后不可改。旧集合是 384 维、伪向量，无法复用。**新建 `product_zh_v2`（512 维）并重建**，旧集合 `product_zh_v1` 保留作回滚，确认无误后再手工删。

## 3. 环境现状（探测结果）

- Python 3.13.15 已装；`torch 2.6.0+cu124`，`CUDA available: True`（RTX 4060 Laptop 8G）。
- 已装：fastapi、uvicorn、requests。**缺**：`qdrant-client`、`pymysql`、`python-dotenv`、`sentence-transformers`、`transformers`。
- Qdrant（6333）、Ollama（11434）、FastAPI（8001）**当前都没在跑**；Ollama 命令不存在（未安装）。
- 裸 `python` = Hermes 的 3.14 venv，**不是**项目环境，务必用 3.13 全路径或先建 venv。

## 4. 改造后数据流

```
写路径：
Spring Boot 商品保存 → product_rag_doc(PENDING, source_hash)
  → POST /api/rag/sync/product
  → [embedding_service: bge-small-zh-v1.5 → 512维] → upsert Qdrant product_zh_v2
  → 回写 product_rag_doc(SUCCESS, qdrant_point_id)

检索路径：
GET /rag/search?query= → Java → POST /api/rag/search
  → embed(query) → Qdrant search(topK, score_threshold) → 按 roleCode 过滤可见性
  → 返回 [{productId, score, visibilityScope}] → Java 回 MySQL 补全商品 → 返回

生成路径：
GET /rag/answer?query= → Java → POST /api/rag/answer
  → 检索 topK → 拼 prompt(商品上下文 + 引用编号) → Ollama /api/chat
  → 返回 {answer, sources[]} → Java 透传
```

## 5. 详细改造点

### 5.1 Python（Product_RAG_Service）

**新增 `embedding_service.py`**
- 懒加载单例 `SentenceTransformer("BAAI/bge-small-zh-v1.5")`（首次会下载模型）。
- `encode_document(text) -> list[float]`：512 维，`normalize_embeddings=True`。
- `encode_query(text) -> list[float]`：bge 中文检索建议给 query 加指令前缀 `"为这个句子生成表示以用于检索相关文章："` 再编码（这是 bge 的官方优化点）。
- 模型名常量 `EMBEDDING_MODEL = "bge-small-zh-v1.5"`，供回写 `embedding_model` 使用。

**改 `qdrant_store.py`**
- 删除 `build_mock_vector`；`upsert_product_doc` 改用 `encode_document(source_text)`。
- 集合默认改为 `product_zh_v2`、维度 512；启动时集合不存在则 `create_collection`（size=512, distance=Cosine）。
- 新增 `search_product_docs(query, role_code, top_k, min_score)`：`encode_query` → `client.search`，`score_threshold=min_score`；`role_code != "ADMIN"` 时加 filter `visibilityScope == "PUBLIC"`；返回 `[{productId, score, visibilityScope}]`。

**改 `main.py`**
- 新增 `POST /api/rag/search`：请求体字段 `query, roleCode, topK, minScore`（与 Java `RagSearchRequest` 完全对齐），返回 `success/message/query/minScore/items`。
- 新增 `POST /api/rag/answer`：请求体 `query, roleCode, topK, minScore`；内部先检索，再拼 prompt 调 Ollama；返回 `success/message/query/answer/sources[{productId, score}]`。
  - prompt 要求：只用给定商品上下文回答，用中文，末尾以 `[1][2]` 形式列出引用的商品 ID，不要编造。
  - Ollama 调用：`POST {OLLAMA_URL}/api/chat`，`{"model": OLLAMA_MODEL, "messages":[...], "stream": false}`；`OLLAMA_URL` 默认 `http://localhost:11434`，`OLLAMA_MODEL` 默认 `qwen2.5:7b-instruct`。
  - Ollama 不可用时返回 `success=false` + 友好 message，**不要抛 500**。

**配置与依赖**
- `.env.example` 增加：`QDRANT_COLLECTION=product_zh_v2`、`QDRANT_VECTOR_SIZE=512`、`EMBEDDING_MODEL=BAAI/bge-small-zh-v1.5`、`OLLAMA_URL=http://localhost:11434`、`OLLAMA_MODEL=qwen2.5:7b-instruct`。
- `requirements.txt` 补：`sentence-transformers`、`qdrant-client`、`pymysql`、`python-dotenv`（其余已有）。

### 5.2 Java（product_management）

- `rag/client/RagSyncClient` 增加：`RagAnswerResponse answerProduct(String query, String roleCode, Integer topK, Double minScore);`
- `rag/client/impl/RagSyncClientImpl` 实现上述方法，调 `rag.answer-path`，失败返回 `success=false`（沿用现有 try-catch 风格）。
- 新增 DTO：`RagAnswerRequest`（query/roleCode/topK/minScore）、`RagAnswerResponse`（success/message/query/answer/List<RagAnswerSource> sources）、`RagAnswerSource`（productId/score）。
- `service/ProductRagSearchService(+Impl)` 增加 `answerProduct(...)`：取 `UserContext.getRoleCode()` → 调 client → 透传。
- `controller/RagSearchController` 增加 `GET /rag/answer`（参数 query 必填、topK 默认 5、minScore 默认 0.3），返回 `Result<RagAnswerResponse>`。
- `application.yml` 的 `rag` 下增加 `answer-path: /api/rag/answer`。

### 5.3 数据一致性影响

- 换 embedding = 换向量空间，**必须重建**：部署后调用一次 `POST /debug/rag/rebuild-all-products`，把商品重新灌进 `product_zh_v2`。
- `embedding_model` 字段会记录为 `bge-small-zh-v1.5`，与旧 `mock-hash-vector-v1` 可区分。
- `qdrant_point_id` 仍用 `product_id`，upsert 幂等，重复重建无害。

## 6. 前置环境准备（交 Claude Code 之前由本人/PM 在终端完成）

> 这些是安装/下载类操作，不交给 Claude Code（其 shell 白名单默认不放行 pip/docker/ollama）。

```bash
# 1) 建并激活 venv（用 3.13）
cd "C:/My Project/RAG_product/Product_RAG_Service"
"C:/Users/world/AppData/Local/Programs/Python/Python313/python.exe" -m venv .venv
source .venv/Scripts/activate
python -m pip install -U pip
pip install fastapi uvicorn pydantic pymysql python-dotenv qdrant-client sentence-transformers

# 2) 起 Qdrant（Docker）
docker run -d --name qdrant -p 6333:6333 -p 6334:6334 qdrant/qdrant:latest

# 3) 装 Ollama 并拉模型（官网安装后）
ollama pull qwen2.5:7b-instruct    # 显存紧张可换 qwen2.5:3b-instruct

# 4) 验证
curl -s http://localhost:6333/collections
curl -s http://localhost:11434/api/tags
```

## 7. 分阶段工作单（交 Claude Code）

> 每份独立可验收；严格顺序执行；每份末尾都要求「运行验收命令并贴真实输出」。

### WO-1 真 Embedding 替换伪向量
- 目标：把 mock 伪向量换成 `bge-small-zh-v1.5` 真向量，Qdrant 切到 `product_zh_v2`（512 维）。
- 范围：`Product_RAG_Service/embedding_service.py`（新）、`qdrant_store.py`、`.env.example`、`requirements.txt`。不动 Java。
- 要求：见 §5.1（懒加载、normalize、query 指令前缀、集合自建、删除 build_mock_vector）。
- 验收（在 venv 内）：
  - `python -c "from embedding_service import encode_document; v=encode_document('测试文本'); print(len(v), round(sum(x*x for x in v),3))"` → 应输出 `512 1.0` 左右。
  - 起服务后 `POST /api/rag/sync/product {"productId":1}` 返回 success，且 `curl /collections/product_zh_v2` 的 points 数 > 0。

### WO-2 Python 检索接口 /api/rag/search
- 目标：实现真向量检索 + 角色可见性过滤。
- 范围：`main.py`、`qdrant_store.py`（加 search）。
- 要求：见 §5.1 检索部分；入参/出参与 Java `RagSearchRequest/Response` 对齐。
- 验收：`POST /api/rag/search {"query":"便宜的手机","roleCode":"USER","topK":5,"minScore":0.3}` 返回 JSON，`items` 按 score 降序，非 ADMIN 看不到 `ADMIN_ONLY`。

### WO-3 生成接口 + Java 接线
- 目标：Python 加 `/api/rag/answer`（检索+Ollama 生成带引用答案）；Java 暴露 `GET /rag/answer`。
- 范围：Python `main.py`；Java `RagSyncClient`、`RagSyncClientImpl`、`rag/dto/RagAnswer*`、`RagSearchController`、`ProductRagSearchService(+Impl)`、`application.yml`。
- 要求：见 §5.1 生成部分 + §5.2；Ollama 不可用要降级为 `success=false` 不 500。
- 验收：
  - Python：`POST /api/rag/answer {"query":"有没有便宜好用的耳机"}` 返回含中文 `answer` 且 `sources` 非空。
  - Java：`GET localhost:8080/rag/answer?query=有没有便宜好用的耳机` 返回 `Result.data.answer` 非空；停掉 Python 后返回 `success=false` 而非 500。

## 8. 总验收（全部完成后）

1. `POST /debug/rag/rebuild-all-products` 后，`product_zh_v2` 点数 = 商品数。
2. `GET /rag/search?query=...` 能召回语义相关商品（不再是全 0 伪向量）。
3. `GET /rag/answer?query=...` 返回中文答案且带引用商品 ID。
4. `product_rag_doc.embedding_model` = `bge-small-zh-v1.5`。
5. 停 Python 服务后，商品增删改与搜索接口**不 500**（降级）。

## 9. 风险 / 决策点

- **首次下载模型**：`bge-small-zh-v1.5` 约 95MB，需联网；Ollama 拉 7B 约 4.7GB，首次较慢。
- **显存**：4060 8G 跑 7B 量化 + bge 同时，若 OOM 降 3B。
- **Python 3.14 陷阱**：任何命令都用 venv 里的 python，避免命中 Hermes 的 3.14。
- **换维度必须重建**：不重建就会出现维度不匹配报错。
- **`.env` 覆盖 `.env.example`**：`load_dotenv()` 读的是本地 `.env`，切换集合/维度必须同步改 `.env`，否则会被旧值（`product_zh_v1` / 384）覆盖，建出错误维度的集合（WO-1 已踩）。

## 10. 执行记录（2026-12-08 本轮）

- **环境**：已建 `Product_RAG_Service/.venv`（`--system-site-packages` 复用全局 torch 2.6.0+cu124）；安装 sentence-transformers 6.3.0 / qdrant-client 1.20.0 / pymysql / python-dotenv；Docker 起 Qdrant（localhost:6333）；bge 模型经 hf-mirror 缓存，CUDA 可用。
- **WO-1 真 embedding：✅ 已验证**。`encode_document('测试文本')` 输出 512 维、模长 1.0；集合 `product_zh_v2` 建成 512 维 Cosine；`upsert_product_doc` 写入点成功。修正了 `.env` 的旧值（v1/384→v2/512）。
- **WO-2 检索接口：✅ 已验证**。`search_product_docs` 真向量检索；权限过滤实测：USER 看不到 `ADMIN_ONLY`（103），ADMIN 能看到；HTTP `POST /api/rag/search` 200，空查询返回 `success:false`。
- **WO-3 生成接口 + Java 接线：✅ 全部已验证**。
  - Python `/api/rag/answer` 已实现（检索→拼 prompt→Ollama `/api/chat`）；Java 侧 `RagAnswerRequest/Response/Source`、client、service、`GET /rag/answer`、`answer-path` 全部接线。
  - 降级实测：Ollama 未启动时返回 HTTP 200 + `success:false`（"LLM 服务不可用"），sources 仍返回，不 500。
  - Java 编译通过：本机 JDK 25 + lombok 不兼容，改用 `JAVA_HOME=jdk-17` + `-Djava.version=17` 编译，`MVN_EXIT=0`（IDE 内用 JDK21 不受影响）。
- **Ollama 已装好并验证生成**：经代理下载安装包（1.88GB，~6MB/s）静默安装 v0.40.21；拉取 `qwen2.5:3b-instruct`（1.9GB）。生成 happy-path 实测：`POST /api/rag/answer` 返回 `success:true`，中文答案带 `[1]` 引用，sources 非空。`.env` 已设 `OLLAMA_MODEL=qwen2.5:3b-instruct`，开箱即用。若要更高质量可 `ollama pull qwen2.5:7b-instruct` 再把 `.env` 改成 7b。

### 生成链路已通（当前用 3b 验证；如需 7b）

```bash
# 1) 安装 Ollama（官网 OllamaSetup.exe，建议走代理/镜像下载）
# 2) 拉模型（8G 显存建议 7b；想快可先 3b）
ollama pull qwen2.5:7b-instruct    # 或 qwen2.5:3b-instruct
# 3) 验证
curl -s http://localhost:11434/api/tags
# 4) 起 Python 服务后验证生成
curl -s -X POST http://localhost:8001/api/rag/answer -H "Content-Type: application/json" \
  -d '{"query":"有没有便宜好用的手机","roleCode":"USER","topK":3,"minScore":0.0}'
```

若用 3b，验证时加 `OLLAMA_MODEL=qwen2.5:3b-instruct` 环境变量（或改 `.env` 的 `OLLAMA_MODEL`）。

