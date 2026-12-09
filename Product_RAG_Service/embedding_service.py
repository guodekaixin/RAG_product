import os
from threading import Lock

from dotenv import load_dotenv
from sentence_transformers import SentenceTransformer

# 读取配置文件中的环境配置
load_dotenv()

# 当前使用的 embedding 模型名称
EMBEDDING_MODEL = os.getenv("EMBEDDING_MODEL", "BAAI/bge-small-zh-v1.5")

# bge 中文模型推荐的检索查询前缀：查询和文档用不同方式编码，检索效果更好
QUERY_INSTRUCTION = "为这个句子生成表示以用于检索相关文章："

# 模型加载比较耗时，这里用模块级变量缓存，保证整个进程只加载一次
_model: SentenceTransformer | None = None
_model_lock = Lock()


def get_model() -> SentenceTransformer:
    """
    懒加载 embedding 模型。

    作用：
    第一次调用时才加载 BAAI/bge-small-zh-v1.5，之后复用同一个模型对象，
    避免每次 import 或每次编码都重新加载模型。
    """
    global _model

    if _model is None:
        with _model_lock:
            # 加锁后再判断一次，防止多个线程同时初始化
            if _model is None:
                _model = SentenceTransformer(EMBEDDING_MODEL)

    return _model


def _encode(text: str, is_query: bool) -> list[float]:
    """
    编码文本并返回 512 维向量。

    normalize_embeddings=True 会把向量归一化为单位长度，
    这样 Qdrant 使用 Cosine 距离时结果更稳定。
    """
    if not text or not text.strip():
        # 空文本无法生成有意义的向量，这里明确抛异常，避免把无效数据写入 Qdrant
        raise ValueError("待编码文本不能为空")

    encoded_text = f"{QUERY_INSTRUCTION}{text}" if is_query else text
    vector = get_model().encode(encoded_text, normalize_embeddings=True)

    return vector.tolist()


def encode_document(text: str) -> list[float]:
    """
    把商品文档文本编码成 512 维向量，写入 Qdrant 时使用。
    """
    return _encode(text, is_query=False)


def encode_query(text: str) -> list[float]:
    """
    把用户查询编码成 512 维向量，检索 Qdrant 时使用。

    bge 中文模型建议在查询前加检索指令前缀，和文档编码方式区分开。
    """
    return _encode(text, is_query=True)
