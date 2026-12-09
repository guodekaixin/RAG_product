# 阶段1 测试记录 —— 检索重排（Rerank）

- 时间：2026-12-08
- 目标：在向量召回基础上加 cross-encoder 重排，提升 topK 相关性；可开关，便于 A/B。

## 改动

| 文件 | 改动 |
|---|---|
| `Product_RAG_Service/rerank_service.py`（新增） | 懒加载 `CrossEncoder("BAAI/bge-reranker-base")`，`rerank(query, texts)->scores` |
| `Product_RAG_Service/qdrant_store.py` | `search_product_docs`：召回 `RECALL_K`(默认20) → rerank 精排取 topK；`RERANK_ENABLED` 开关 |
| `.env` / `.env.example` | 新增 `RERANK_ENABLED`、`RERANK_MODEL`、`RECALL_K` |

设计要点：`minScore` 仍作为**向量召回阈值**（保证语义过滤不变）；rerank 只对已召回的候选重排。对外响应字段仍是 `productId/score/visibilityScope` 三字段（`score`=rerank 分），避免 Java 反序列化失败。

## A/B 对比（query：便宜又好用的耳机，USER，top5）

| 方案 | 排序（productId: score） | 耗时 |
|---|---|---|
| 仅向量召回 | 7:0.614, 6:0.599, 8:0.415, 3:0.409, 5:0.402 | 0.02s |
| **加 rerank** | **7:0.879**, 6:0.395, 8:0.109, 1:0.076, 4:0.069 | 0.07s |

- top1 都是 7（小米蓝牙耳机 Air2，符合"便宜好用耳机"），但 rerank 把置信度从 0.614 提到 0.879、把无关噪声（吸尘器）压到 0.109。
- rerank 开销：20 候选约 +50ms。

## 端到端回归（Spring Boot → FastAPI）

- 登录 `admin` → JWT → `GET /rag/search?query=便宜又好用的耳机&topK=3&minScore=0.3`：
  - top1 `7 小米蓝牙耳机 Air2 0.879`，`6 索尼 XM5 0.395`，`8 戴森 0.109`
  - 首请求 14.5s（冷启动加载 embedding+reranker 模型）；**热态 0.16s**
- `GET /rag/answer?query=推荐一款便宜的降噪耳机`：`success=true`，答案「推荐小米蓝牙耳机 Air2，价格便宜，性价比高。[2]」
  - 注：3b 小模型的引用编号偶有不精确（此处标 [2] 而小米是 [1]），属模型行为，不影响检索正确性；如需更准可换 7b 或加引用校验。
- 权限过滤（rerank 下仍生效）：
  - USER 查「内部工程机」→ `[8,4,9,5,3]`（不含 11）
  - ADMIN → `[11,8,4,9,5]`（含 11）

## 结论

| 项 | 结论 |
|---|---|
| rerank 生效 | ✅ topK 相关性提升，置信度拉开 |
| 延迟 | ✅ +~50ms/请求，可接受 |
| 权限过滤 | ✅ rerank 后仍正确 |
| 生成链路 | ✅ `/rag/answer` 正常（小模型引用可优化） |
| Java 兼容 | ✅ 响应字段不变，Java 链路无改动即可用 |

## 运维副产物
- 期间发现 Qdrant 容器因 Docker 重启停掉，已 `docker update --restart unless-stopped qdrant`，避免再次 502。
