import os
import hashlib
from typing import Any

from dotenv import load_dotenv
from qdrant_client import QdrantClient
from qdrant_client.models import PointStruct

# 读取配置文件中的环境配置
load_dotenv()

QDRANT_URL = os.getenv("QDRANT_URL", "http://localhost:6333")
QDRANT_COLLECTION = os.getenv("QDRANT_COLLECTION", "product_zh_v1")
QDRANT_VECTOR_SIZE = int(os.getenv("QDRANT_VECTOR_SIZE", "384"))

# QdrantClient 是 qdrant-client 提供的客户端对象，用来操作 Qdrant 服务端。
client = QdrantClient(url=QDRANT_URL)


def build_mock_vector(source_hash: str) -> list[float]:
    """
    构造一个稳定的 384 维测试向量。

    作用：
    当前还没有接真实 embedding 模型，所以先用 source_hash 生成伪向量。
    这样同一个商品文档每次生成的测试向量一致，便于调试。
    """
    seed = source_hash or "empty-source-hash"
    digest = hashlib.sha256(seed.encode("utf-8")).digest()

    vector = []
    for i in range(QDRANT_VECTOR_SIZE):
        # digest 只有 32 字节，所以用 i % len(digest) 循环取值。
        value = digest[i % len(digest)] / 255.0
        vector.append(value)

    return vector


def upsert_product_doc(doc: dict[str, Any]) -> str:
    """
    把 product_rag_doc 写入 Qdrant。

    作用：
    1. 使用 product_id 作为 point id 的来源
    2. 使用测试向量作为 vector
    3. 把检索过滤需要的字段放进 payload
    """
    product_id = doc["product_id"]
    point_id = product_id  # 直接使用整数作为 point id

    vector = build_mock_vector(doc.get("source_hash") or "")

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