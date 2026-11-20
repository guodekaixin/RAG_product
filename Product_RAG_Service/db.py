import os
from typing import Any, Optional

import pymysql
from dotenv import load_dotenv
from pymysql.cursors import DictCursor


# 读取当前目录下的 .env 文件，把里面的配置加载到环境变量中
load_dotenv()


def get_mysql_connection():
    """
    创建 MySQL 连接。

    作用：
    1. 从 .env 读取数据库连接信息
    2. 返回一个可用于查询 product_rag_doc 的连接对象
    """
    return pymysql.connect(
        host=os.getenv("MYSQL_HOST", "localhost"),
        port=int(os.getenv("MYSQL_PORT", "3306")),
        user=os.getenv("MYSQL_USER", "rag_reader"),
        password=os.getenv("MYSQL_PASSWORD", ""),
        database=os.getenv("MYSQL_DATABASE", "fullstack_demo"),
        charset="utf8mb4",
        cursorclass=DictCursor,
        autocommit=True,
    )


def find_product_rag_doc(product_id: int) -> Optional[dict[str, Any]]:
    """
    根据商品 ID 查询 product_rag_doc。

    作用：
    FastAPI 后续同步 Qdrant 前，需要先拿到 source_text、source_hash、visibility_scope。
    """
    sql = """
        SELECT
            product_id,
            source_text,
            source_hash,
            visibility_scope,
            sync_status,
            embedding_model,
            qdrant_point_id,
            last_error
        FROM product_rag_doc
        WHERE product_id = %s
    """

    # with 会在查询结束后自动关闭连接和 cursor，避免连接泄漏
    with get_mysql_connection() as connection:
        with connection.cursor() as cursor:
            cursor.execute(sql, (product_id,))
            return cursor.fetchone()