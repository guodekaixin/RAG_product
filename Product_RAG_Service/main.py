import json
import os

import requests
from fastapi import FastAPI, HTTPException
from fastapi.responses import StreamingResponse
from pydantic import BaseModel
from typing import Optional
from fastapi import FastAPI, HTTPException
from db import find_product_rag_doc
from embedding_service import EMBEDDING_MODEL
from prompt_builder import build_prompt
from qdrant_store import delete_product_point, retrieve_source_texts, search_product_docs, upsert_product_doc

# FastAPI 应用对象，相当于这个 Python 服务的入口
app = FastAPI(title="Product RAG Service")

# 本地 Ollama 服务地址与生成模型，可通过 .env 覆盖
OLLAMA_URL = os.getenv("OLLAMA_URL", "http://localhost:11434")
OLLAMA_MODEL = os.getenv("OLLAMA_MODEL", "qwen2.5:7b-instruct")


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


class RagSearchRequestModel(BaseModel):
    """
    接收 Spring Boot 发来的语义搜索请求。
    字段名要和 Java 后端 RagSearchRequest 保持一致：query/roleCode/topK/minScore。
    """
    query: str
    roleCode: str = "USER"
    topK: int = 5
    minScore: float = 0.0


class RagDeleteProductRequest(BaseModel):
    """
    接收 Spring Boot 发来的商品向量删除请求。
    字段名 productId 要和 Java 后端 RagDeleteProductRequest 保持一致。
    """
    productId: int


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
        embeddingModel=EMBEDDING_MODEL
    )


@app.post("/api/rag/search")
def search_products(request: RagSearchRequestModel):
    """
    语义检索接口。

    根据用户查询在 Qdrant 中做向量检索，返回相关商品 ID、相似度分数和可见范围。
    """
    query = (request.query or "").strip()
    if not query:
        return {
            "success": False,
            "message": "搜索关键词不能为空",
            "query": request.query,
            "minScore": request.minScore,
            "items": [],
        }

    try:
        items = search_product_docs(query, request.roleCode, request.topK, request.minScore)
        return {
            "success": True,
            "message": f"找到 {len(items)} 条相关商品",
            "query": query,
            "minScore": request.minScore,
            "items": items,
        }
    except Exception as e:
        return {
            "success": False,
            "message": f"搜索失败：{e}",
            "query": query,
            "minScore": request.minScore,
            "items": [],
        }


@app.post("/api/rag/answer")
def answer_products(request: RagSearchRequestModel):
    """
    检索增强生成接口。

    先检索相关商品，把商品标准文本拼成上下文交给本地 Ollama 生成中文答案；
    LLM 不可用时降级返回 success=False，不影响商品主流程。
    """
    query = (request.query or "").strip()
    if not query:
        return {"success": False, "message": "搜索关键词不能为空", "query": request.query, "answer": "", "sources": []}

    try:
        items = search_product_docs(query, request.roleCode, request.topK, request.minScore)
    except Exception as e:
        return {"success": False, "message": f"检索失败：{e}", "query": query, "answer": "", "sources": []}

    sources = [{"productId": it["productId"], "score": it["score"]} for it in items]
    if not items:
        return {"success": True, "message": "未找到相关商品，无法生成回答", "query": query, "answer": "", "sources": sources}

    # 根据命中的商品 ID 取回商品标准文本，拼成 prompt
    texts = retrieve_source_texts([it["productId"] for it in items])
    prompt = build_prompt(query, items, texts)

    try:
        resp = requests.post(
            f"{OLLAMA_URL}/api/chat",
            json={
                "model": OLLAMA_MODEL,
                "messages": [{"role": "user", "content": prompt}],
                "stream": False,
            },
            timeout=60,
        )
    except requests.RequestException as e:
        return {"success": False, "message": f"LLM 服务不可用：{e}", "query": query, "answer": "", "sources": sources}

    if resp.status_code != 200:
        return {"success": False, "message": f"LLM 服务返回状态码 {resp.status_code}", "query": query, "answer": "", "sources": sources}

    answer = ((resp.json().get("message") or {}).get("content") or "").strip()
    return {"success": True, "message": "生成成功", "query": query, "answer": answer, "sources": sources}


@app.get("/api/rag/answer/stream")
def answer_stream(query: str, roleCode: str = "USER", topK: int = 5, minScore: float = 0.0):
    """
    流式生成接口（SSE）。

    事件序列：
    - event: sources  data: [{productId, score}...]
    - data: "<内容片段>"（多次）
    - event: done
    - event: error    data: "错误信息"
    """
    def event_stream():
        q = (query or "").strip()
        if not q:
            yield "event: error\ndata: \"搜索关键词不能为空\"\n\n"
            return

        try:
            items = search_product_docs(q, roleCode, topK, minScore)
        except Exception as e:
            yield f"event: error\ndata: {json.dumps(f'检索失败：{e}', ensure_ascii=False)}\n\n"
            return

        sources = [{"productId": it["productId"], "score": it["score"]} for it in items]
        yield f"event: sources\ndata: {json.dumps(sources, ensure_ascii=False)}\n\n"

        if not items:
            yield "event: done\ndata: {}\n\n"
            return

        texts = retrieve_source_texts([it["productId"] for it in items])
        prompt = build_prompt(q, items, texts)

        try:
            resp = requests.post(
                f"{OLLAMA_URL}/api/chat",
                json={
                    "model": OLLAMA_MODEL,
                    "messages": [{"role": "user", "content": prompt}],
                    "stream": True,
                },
                stream=True,
                timeout=120,
            )
        except requests.RequestException as e:
            yield f"event: error\ndata: {json.dumps(f'LLM 服务不可用：{e}', ensure_ascii=False)}\n\n"
            return

        if resp.status_code != 200:
            yield f"event: error\ndata: {json.dumps(f'LLM 服务返回 {resp.status_code}', ensure_ascii=False)}\n\n"
            return

        for line in resp.iter_lines(decode_unicode=False):
            if not line:
                continue
            try:
                obj = json.loads(line.decode("utf-8") if isinstance(line, bytes) else line)
            except Exception:
                continue
            chunk = (obj.get("message") or {}).get("content") or ""
            if chunk:
                yield f"data: {json.dumps(chunk, ensure_ascii=False)}\n\n"
            if obj.get("done"):
                break

        yield "event: done\ndata: {}\n\n"

    return StreamingResponse(event_stream(), media_type="text/event-stream")


@app.post("/api/rag/delete/product")
def delete_product(request: RagDeleteProductRequest):
    """
    删除商品向量接口。

    point id 就是 product_id；删除幂等，商品不存在也不报错。
    """
    try:
        delete_product_point(request.productId)
        return RagSyncResponse(
            success=True,
            message=f"商品 {request.productId} 的向量已删除",
            qdrantPointId=str(request.productId),
        )
    except Exception as e:
        return RagSyncResponse(success=False, message=f"删除向量失败：{e}")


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