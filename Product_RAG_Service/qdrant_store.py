import os
from typing import Any

from dotenv import load_dotenv
from qdrant_client import QdrantClient
from qdrant_client.models import Distance, FieldCondition, Filter, MatchValue, PointIdsList, PointStruct, VectorParams

from embedding_service import encode_document, encode_query
from rerank_service import RERANK_ENABLED, rerank

# 读取配置文件中的环境配置
load_dotenv()

QDRANT_URL = os.getenv("QDRANT_URL", "http://localhost:6333")
QDRANT_COLLECTION = os.getenv("QDRANT_COLLECTION", "product_zh_v2")
QDRANT_VECTOR_SIZE = int(os.getenv("QDRANT_VECTOR_SIZE", "512"))
# 召回候选数：开启重排时先取 RECALL_K 个，再精排到 topK
RECALL_K = int(os.getenv("RECALL_K", "20"))

# QdrantClient 是 qdrant-client 提供的客户端对象，用来操作 Qdrant 服务端。
client = QdrantClient(url=QDRANT_URL)


def ensure_collection() -> None:
    """
    确保 Qdrant 集合存在。

    作用：
    模块加载时如果集合不存在就创建（512 维、Cosine 距离），
    已经存在则直接跳过，重复启动服务不会报错。
    """
    if client.collection_exists(QDRANT_COLLECTION):
        return

    client.create_collection(
        collection_name=QDRANT_COLLECTION,
        vectors_config=VectorParams(
            size=QDRANT_VECTOR_SIZE,
            distance=Distance.COSINE,
        ),
    )


def upsert_product_doc(doc: dict[str, Any]) -> str:
    """
    把 product_rag_doc 写入 Qdrant。

    作用：
    1. 使用 product_id 作为 point id
    2. 使用真实 embedding 生成向量
    3. 把检索过滤需要的字段放进 payload
    """
    product_id = doc["product_id"]
    point_id = product_id  # 直接使用整数作为 point id

    # 用 bge-small-zh-v1.5 对商品文档文本编码，得到 512 维归一化向量
    vector = encode_document(doc.get("source_text") or "")

    payload = {
        "productId": product_id,
        "sourceHash": doc.get("source_hash"),
        "visibilityScope": doc.get("visibility_scope"),
        "syncStatus": doc.get("sync_status"),
        "sourceText": doc.get("source_text"),
    }

    point = PointStruct(
        id=point_id,
        vector=vector,
        payload=payload,
    )

    client.upsert(
        collection_name=QDRANT_COLLECTION,
        points=[point],
    )

    return str(point_id)


def search_product_docs(query: str, role_code: str, top_k: int = 5, min_score: float = 0.0) -> list[dict[str, Any]]:
    """
    在 Qdrant 中做向量相似度检索，可选 cross-encoder 重排。

    流程：
    1. 用 encode_query 把查询编码成向量（带 bge 检索前缀）
    2. 召回 RECALL_K 个候选（min_score 作为向量相似度阈值）
    3. 开启重排时，用 bge-reranker 对 (query, 文档文本) 精排，取 topK
    4. 非管理员只返回 visibilityScope == PUBLIC 的点
    """
    query_vector = encode_query(query)

    # 非管理员只能看到 PUBLIC 的文档；管理员不过滤
    query_filter = None
    if not role_code or role_code.upper() != "ADMIN":
        query_filter = Filter(
            must=[FieldCondition(key="visibilityScope", match=MatchValue(value="PUBLIC"))]
        )

    # 开启重排时多召回一些候选；否则直接按 topK 召回
    recall_limit = max(RECALL_K, top_k) if RERANK_ENABLED else top_k

    response = client.query_points(
        collection_name=QDRANT_COLLECTION,
        query=query_vector,
        limit=recall_limit,
        score_threshold=min_score,
        query_filter=query_filter,
        with_payload=True,
    )

    hits = response.points
    if not hits:
        return []

    # 开启重排：对召回的候选文本精排后取 topK
    if RERANK_ENABLED:
        texts = [(hit.payload or {}).get("sourceText") or "" for hit in hits]
        scores = rerank(query, texts)
        ranked = sorted(zip(hits, scores), key=lambda pair: pair[1], reverse=True)[:top_k]

        results = []
        for hit, rerank_score in ranked:
            payload = hit.payload or {}
            results.append({
                "productId": payload.get("productId"),
                "score": float(rerank_score),
                "visibilityScope": payload.get("visibilityScope"),
            })
        return results

    # 未开启重排：直接按向量分数降序
    results = []
    for hit in hits:
        payload = hit.payload or {}
        results.append({
            "productId": payload.get("productId"),
            "score": float(hit.score),
            "visibilityScope": payload.get("visibilityScope"),
        })

    results.sort(key=lambda item: item["score"], reverse=True)
    return results[:top_k]


def retrieve_source_texts(product_ids: list) -> dict[int, str]:
    """
    根据商品 ID 取回 Qdrant 中保存的商品标准文本。

    作用：
    生成阶段需要把召回商品的完整文本拼进 prompt，search 只返回 ID 和分数，
    这里再按 ID 把 sourceText 取回来。
    """
    if not product_ids:
        return {}

    points = client.retrieve(
        collection_name=QDRANT_COLLECTION,
        ids=[int(pid) for pid in product_ids],
        with_payload=True,
    )

    texts = {}
    for point in points:
        payload = point.payload or {}
        texts[int(point.id)] = payload.get("sourceText") or ""
    return texts


def delete_product_point(product_id: int) -> None:
    """
    从 Qdrant 删除指定商品对应的向量 point。

    point id 就是 product_id；删除是幂等的，point 不存在也不会报错。
    """
    client.delete(
        collection_name=QDRANT_COLLECTION,
        points_selector=PointIdsList(points=[int(product_id)]),
    )


def scroll_all_docs() -> list[dict[str, Any]]:
    """
    滚动读取集合中所有 point 的 payload（productId / sourceText / visibilityScope）。
    供混合检索的"切块 + 词法索引"构建语料使用。
    """
    docs: list[dict[str, Any]] = []
    offset = None
    while True:
        points, offset = client.scroll(
            collection_name=QDRANT_COLLECTION,
            limit=256,
            offset=offset,
            with_payload=True,
            with_vectors=False,
        )
        for point in points:
            payload = point.payload or {}
            docs.append({
                "productId": payload.get("productId"),
                "sourceText": payload.get("sourceText") or "",
                "visibilityScope": payload.get("visibilityScope"),
            })
        if offset is None:
            break
    return docs


# 模块加载时确保集合已经创建，保证后续 upsert 有可用的集合
ensure_collection()
