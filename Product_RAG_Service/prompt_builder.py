def build_prompt(query: str, items: list, texts: dict) -> str:
    """
    RAG 生成 prompt 模板（统一入口）。

    把召回商品拼成编号上下文，约束模型：
    1. 只依据给定商品信息作答，不编造；
    2. 中文简洁；
    3. 末尾用 [1][2] 列出引用编号，且编号必须来自下面清单。
    """
    blocks = []
    for idx, item in enumerate(items, start=1):
        pid = item["productId"]
        text = texts.get(int(pid), "")
        blocks.append(f"[{idx}] 商品ID {pid}（相似度 {item['score']:.3f}）:\n{text}")

    context = "\n\n".join(blocks)
    return (
        "你是商品导购助手。只能依据下面提供的商品信息回答用户问题，不要编造不存在的商品或参数。"
        "用中文简洁回答，并在末尾用 [1][2] 的形式列出你引用的商品编号，编号必须来自下面清单。\n\n"
        f"【商品信息】\n{context}\n\n【用户问题】\n{query}"
    )


def build_messages(query: str, items: list, texts: dict, history: list | None = None) -> list:
    """
    构造多轮对话 messages：历史(user/assistant) + 当前"带检索上下文的用户消息"。
    history 形如 [{"role":"user","content":...},{"role":"assistant","content":...}, ...]
    """
    messages = []
    for msg in (history or []):
        role = (msg.get("role") or "").strip()
        content = msg.get("content") or ""
        if role in ("user", "assistant") and content:
            messages.append({"role": role, "content": content})
    messages.append({"role": "user", "content": build_prompt(query, items, texts)})
    return messages
