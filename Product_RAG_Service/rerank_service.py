import os
from threading import Lock

from dotenv import load_dotenv
from sentence_transformers import CrossEncoder

load_dotenv()

# 重排模型：cross-encoder，对 (query, 文档文本) 打分，用于把召回结果精排
RERANK_MODEL = os.getenv("RERANK_MODEL", "BAAI/bge-reranker-base")
# 是否启用重排；可用环境变量关闭，方便做 A/B 对比
RERANK_ENABLED = os.getenv("RERANK_ENABLED", "true").lower() in ("1", "true", "yes", "on")

# 模型加载较慢，模块级缓存，保证进程内只加载一次
_reranker: CrossEncoder | None = None
_lock = Lock()


def get_reranker() -> CrossEncoder:
    """
    懒加载重排模型，首次调用才加载，之后复用同一个对象。
    """
    global _reranker
    if _reranker is None:
        with _lock:
            if _reranker is None:
                _reranker = CrossEncoder(RERANK_MODEL)
    return _reranker


def rerank(query: str, texts: list[str]) -> list[float]:
    """
    对若干候选文档文本按与 query 的相关性打分（越大越相关）。

    返回与 texts 等长的分数列表，顺序与输入一致。
    """
    if not texts:
        return []

    model = get_reranker()
    # CrossEncoder 输入是 (query, passage) 对，输出相关性 logit
    scores = model.predict([[query, text] for text in texts])
    return [float(score) for score in scores]
