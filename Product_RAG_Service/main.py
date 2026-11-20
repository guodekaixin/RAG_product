from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from typing import Optional
from fastapi import FastAPI, HTTPException
from db import find_product_rag_doc
from qdrant_store import upsert_product_doc

# FastAPI 应用对象，相当于这个 Python 服务的入口
app = FastAPI(title="Product RAG Service")


class RagSyncProductRequest(BaseModel):
    """
    接收 Spring Boot 发来的商品同步请求。
    字段名 productId 要和 Java 后端 RagSyncProductRequest 保持一致。
    """
    productId: int


class RagSyncResponse(BaseModel):
    """
    返回给 Spring Boot 的同步结果。
    字段名要和 Java 后端 RagSyncResponse 保持一致。
    """
    success: bool
    message: str
    qdrantPointId: Optional[str] = None
    embeddingModel: Optional[str] = None


@app.get("/health")
def health():
    """
    健康检查接口。
    先用它确认 FastAPI 服务是否正常启动。
    """
    return {"status": "ok"}


@app.post("/api/rag/sync/product", response_model=RagSyncResponse)
def sync_product(request: RagSyncProductRequest):
    """
    商品同步接口。

    当前阶段：
    1. 根据 productId 查询 MySQL 的 product_rag_doc
    2. 使用测试向量写入 Qdrant
    3. 返回 qdrantPointId 给 Spring Boot
    """
    doc = find_product_rag_doc(request.productId)

    if doc is None:
        return RagSyncResponse(
            success=False,
            message=f"product_rag_doc 不存在，productId={request.productId}",
        )

    point_id = upsert_product_doc(doc)

    return RagSyncResponse(
        success=True,
        message=f"商品 {request.productId} 已写入 Qdrant",
        qdrantPointId=point_id,
        embeddingModel="mock-hash-vector-v1"
    )

@app.get("/debug/product-rag-doc/{product_id}")
def debug_product_rag_doc(product_id: int):
    """
    调试接口：根据 productId 查询 MySQL 中的 product_rag_doc。

    注意：
    这个接口只验证 FastAPI 能不能读到 MySQL。
    当前不生成 embedding，也不写 Qdrant。
    """
    doc = find_product_rag_doc(product_id)

    if doc is None:
        raise HTTPException(
            status_code=404,
            detail=f"product_rag_doc 不存在，productId={product_id}"
        )

    source_text = doc.get("source_text") or ""

    return {
        "productId": doc.get("product_id"),
        "sourceHash": doc.get("source_hash"),
        "visibilityScope": doc.get("visibility_scope"),
        "syncStatus": doc.get("sync_status"),
        "lastError": doc.get("last_error"),
        "sourceTextPreview": source_text[:120]
    }