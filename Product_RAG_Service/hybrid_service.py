"""
混合检索服务：文档切块 + 词法召回（TF-IDF char n-gram）+ 向量召回 + RRF 融合。

设计说明：
- 向量召回沿用 Qdrant（稠密语义）；
- 词法召回用 sklearn TfidfVectorizer(analyzer="char", ngram_range=(2,3)) 对
  "商品文本切块"建索引，无需额外模型/依赖（jieba/rank_bm25 均未装，char n-gram 对中文够用）；
- 两路结果用 RRF（Reciprocal Rank Fusion）融合，取 topK。
- 索引在进程内缓存，商品同步/删除后调用 invalidate() 失效，下次查询重建。
"""
import os

from sklearn.feature_extraction.text import TfidfVectorizer

from qdrant_store import scroll_all_docs

# 切块参数（按字符）
CHUNK_SIZE = int(os.getenv("HYBRID_CHUNK_SIZE", "140"))
CHUNK_OVERLAP = int(os.getenv("HYBRID_CHUNK_OVERLAP", "30"))
# 词法通道召回数
LEXICAL_TOPN = int(os.getenv("HYBRID_LEXICAL_TOPN", "20"))

_INDEX = {
    "built": False,
    "chunks": [],   # list[str]
    "pids": [],     # list[int]
    "vis": [],      # list[str]
    "vec": None,    # TfidfVectorizer
    "matrix": None, # scipy sparse (n_chunks x vocab)
}


def invalidate() -> None:
    """商品同步/删除后调用，下一次查询重建索引。"""
    _INDEX["built"] = False
    _INDEX["matrix"] = None


def _chunk_text(text: str, size: int, overlap: int) -> list[str]:
    """把文本按字符切成带重叠的块。"""
    text = (text or "").strip()
    if not text:
        return []
    if len(text) <= size:
        return [text]
    chunks = []
    start = 0
    while start < len(text):
        end = min(start + size, len(text))
        chunks.append(text[start:end])
        if end >= len(text):
            break
        start = end - overlap
        if start <= 0:
            start = end
    return chunks


def build_index(force: bool = False) -> None:
    """从 Qdrant 拉全部商品文本，切块并构建 TF-IDF 索引（进程内缓存）。"""
    if _INDEX["built"] and not force:
        return

    docs = scroll_all_docs()
    chunks, pids, vis = [], [], []
    for doc in docs:
        pid = doc.get("productId")
        if pid is None:
            continue
        for chunk in _chunk_text(doc.get("sourceText") or "", CHUNK_SIZE, CHUNK_OVERLAP):
            chunks.append(chunk)
            pids.append(int(pid))
            vis.append(doc.get("visibilityScope"))

    if not chunks:
        _INDEX.update({"built": True, "chunks": [], "pids": [], "vis": [], "vec": None, "matrix": None})
        return

    vectorizer = TfidfVectorizer(analyzer="char", ngram_range=(2, 3), min_df=1)
    matrix = vectorizer.fit_transform(chunks)
    _INDEX.update({
        "built": True,
        "chunks": chunks,
        "pids": pids,
        "vis": vis,
        "vec": vectorizer,
        "matrix": matrix,
    })


def lexical_search(query: str, top_n: int, role_code: str) -> list[dict]:
    """
    词法召回：对查询做同样的 char n-gram TF-IDF，按余弦相似度排序。
    结果按商品聚合（同商品取最高分块），非管理员只保留 PUBLIC。
    """
    build_index()
    if _INDEX["matrix"] is None:
        return []

    query_vec = _INDEX["vec"].transform([query])
    sims = (_INDEX["matrix"] @ query_vec.T).toarray().ravel()

    is_admin = (role_code or "").upper() == "ADMIN"
    best = {}  # productId -> (score, chunk)
    for i, score in enumerate(sims):
        if score <= 0:
            continue
        if not is_admin and (_INDEX["vis"][i] or "").upper() != "PUBLIC":
            continue
        pid = _INDEX["pids"][i]
        if pid not in best or score > best[pid][0]:
            best[pid] = (float(score), _INDEX["chunks"][i])

    items = [{"productId": pid, "score": sc, "snippet": sn} for pid, (sc, sn) in best.items()]
    items.sort(key=lambda x: x["score"], reverse=True)
    return items[:top_n]


def rrf_fuse(dense: list[dict], lexical: list[dict], k: int = 60, top_k: int = 5) -> list[dict]:
    """
    用 RRF 融合两路召回：score = Σ 1/(k + rank)。
    名次越靠前贡献越大；同一商品在两路都出现则得分叠加。
    """
    scores = {}
    meta = {}

    for rank, item in enumerate(dense, start=1):
        pid = item["productId"]
        scores[pid] = scores.get(pid, 0.0) + 1.0 / (k + rank)
        entry = meta.setdefault(pid, {})
        entry["denseScore"] = item.get("score")
        entry["visibilityScope"] = item.get("visibilityScope")

    for rank, item in enumerate(lexical, start=1):
        pid = item["productId"]
        scores[pid] = scores.get(pid, 0.0) + 1.0 / (k + rank)
        entry = meta.setdefault(pid, {})
        entry["snippet"] = item.get("snippet")
        entry["lexScore"] = item.get("score")

    # 融合排序用 RRF 分；但对外展示分优先用向量相似度（避免页面出现 0.03 这类小分）
    fused = []
    for pid, rrf in scores.items():
        m = meta.get(pid, {})
        display = m.get("denseScore")
        if display is None:
            display = m.get("lexScore")
        if display is None:
            display = rrf
        item = {"productId": pid, "score": float(display), "rrfScore": rrf}
        item.update(m)
        item["score"] = float(display)
        fused.append((rrf, item))

    fused.sort(key=lambda pair: pair[0], reverse=True)
    return [it for _, it in fused][:top_k]


def hybrid_search(query: str, role_code: str, top_k: int, min_score: float, dense_search_fn) -> list[dict]:
    """
    混合检索入口：向量召回 + 词法召回 → RRF 融合。
    dense_search_fn 由调用方传入（通常是 qdrant_store.search_product_docs），避免循环依赖。
    """
    recall_n = max(LEXICAL_TOPN, top_k * 4)
    dense = dense_search_fn(query, role_code, recall_n, min_score)
    lexical = lexical_search(query, recall_n, role_code)
    return rrf_fuse(dense, lexical, k=60, top_k=top_k)
