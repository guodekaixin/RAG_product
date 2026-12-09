"""
检索评估脚本。

用法：
    python eval/run_eval.py on    # 开启 rerank
    python eval/run_eval.py off   # 关闭 rerank（仅向量召回）

对 eval/queries.jsonl 里的每条 query 执行检索，计算
Recall@1/3/5、MRR、nDCG@5，并打印未完全命中的样例。
"""
import json
import math
import os
import sys

# 注意：RERANK_ENABLED 是 qdrant_store 模块级常量，必须在 import 之前设置。
mode = (sys.argv[1] if len(sys.argv) > 1 else "on").lower()
os.environ["RERANK_ENABLED"] = "true" if mode in ("on", "true", "1") else "false"

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, ROOT)

from qdrant_store import search_product_docs  # noqa: E402
from hybrid_service import hybrid_search  # noqa: E402

TOPK = 5


def retrieve(q: str) -> list:
    if mode == "hybrid":
        return hybrid_search(q, "USER", TOPK, 0.0, search_product_docs)
    return search_product_docs(q, "USER", TOPK, 0.0)


def load_queries() -> list[dict]:
    path = os.path.join(HERE, "queries.jsonl")
    items = []
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if line:
                items.append(json.loads(line))
    return items


def recall_at_k(retrieved: list, relevant: list, k: int) -> float:
    rel = set(relevant)
    if not rel:
        return 0.0
    hit = len([x for x in retrieved[:k] if x in rel])
    return hit / len(rel)


def mrr(retrieved: list, relevant: list) -> float:
    rel = set(relevant)
    for i, x in enumerate(retrieved, start=1):
        if x in rel:
            return 1.0 / i
    return 0.0


def ndcg_at_k(retrieved: list, relevant: list, k: int) -> float:
    rel = set(relevant)
    dcg = 0.0
    for i, x in enumerate(retrieved[:k], start=1):
        if x in rel:
            dcg += 1.0 / math.log2(i + 1)
    n = min(len(rel), k)
    idcg = sum(1.0 / math.log2(i + 1) for i in range(1, n + 1))
    return dcg / idcg if idcg > 0 else 0.0


def main() -> None:
    queries = load_queries()
    sums = {"r1": 0.0, "r3": 0.0, "r5": 0.0, "mrr": 0.0, "ndcg": 0.0}
    misses = []

    for item in queries:
        q, rel = item["query"], item["relevant"]
        res = retrieve(q)
        retrieved = [r["productId"] for r in res]

        sums["r1"] += recall_at_k(retrieved, rel, 1)
        sums["r3"] += recall_at_k(retrieved, rel, 3)
        sums["r5"] += recall_at_k(retrieved, rel, 5)
        sums["mrr"] += mrr(retrieved, rel)
        sums["ndcg"] += ndcg_at_k(retrieved, rel, 5)

        if recall_at_k(retrieved, rel, TOPK) < 1.0:
            misses.append((q, rel, retrieved))

    n = len(queries)
    print(json.dumps({
        "mode": mode,
        "n": n,
        "Recall@1": round(sums["r1"] / n, 3),
        "Recall@3": round(sums["r3"] / n, 3),
        "Recall@5": round(sums["r5"] / n, 3),
        "MRR": round(sums["mrr"] / n, 3),
        "nDCG@5": round(sums["ndcg"] / n, 3),
        "misses": len(misses),
    }, ensure_ascii=False))

    for q, rel, retrieved in misses:
        print(f"  MISS {q!r} relevant={rel} retrieved={retrieved}")


if __name__ == "__main__":
    main()
