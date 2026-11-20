# 商品管理系统 API 接口文档

## 1. 文档说明

| 项目 | 内容 |
| --- | --- |
| Spring Boot Base URL | `http://localhost:8080` |
| FastAPI Base URL | `http://localhost:8001` |
| Spring Boot 统一响应 | `Result<T>` |
| 鉴权方式 | `Authorization: Bearer <JWT>` |
| 文档日期 | 2026-06-11 |

本文档覆盖当前项目已实现接口，包括 Spring Boot 主业务接口和 FastAPI RAG 服务接口。

## 2. Spring Boot 通用约定

### 2.1 统一响应格式

除少量调试接口外，Spring Boot 业务接口统一返回：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

### 2.2 常用状态码

| code | message 默认含义 | 说明 |
| --- | --- | --- |
| `200` | `success` | 成功 |
| `400` | 请求参数错误 | 参数校验失败 |
| `401` | 未登录或认证失败 | 未携带 token、token 无效、登录失败 |
| `403` | 无权限访问 | 非管理员执行管理操作 |
| `404` | 资源不存在 | 商品、分类、用户等不存在 |
| `409` | 数据冲突 | 用户名重复、分类下仍有商品等 |
| `500` | 服务端内部异常 | 兜底异常 |

### 2.3 鉴权请求头

除免登录接口外，请求头必须携带：

```http
Authorization: Bearer <JWT>
```

### 2.4 免登录接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `POST` | `/users/register` | 用户注册 |
| `POST` | `/users/login` | 用户登录 |
| `GET` | `/hello` | 连通性测试 |
| `GET` | `/uploads/**` | 静态文件访问 |
| `GET` | `/api/cache/simple-status` | 缓存简易状态 |

### 2.5 角色说明

| 角色 | 权限 |
| --- | --- |
| `USER` | 查询商品、查询分类、语义搜索 |
| `ADMIN` | `USER` 权限 + 商品写操作 + 分类写操作 + 文件上传 + RAG 调试/重建 |

## 3. 用户接口

### 3.1 用户注册

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| 路径 | `/users/register` |
| 是否登录 | 否 |
| 权限 | 公开 |
| Content-Type | `application/json` |

请求示例：

```json
{
  "username": "user01",
  "password": "123456",
  "nickname": "普通用户",
  "phone": "13800000000",
  "status": 1
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `username` | string | 是 | 用户名，最大 50 字符 |
| `password` | string | 是 | 密码，长度 6-100 |
| `nickname` | string | 是 | 昵称，最大 50 字符 |
| `phone` | string | 否 | 手机号，最大 20 字符 |
| `status` | integer | 是 | 用户状态，通常传 `1` |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": "注册成功"
}
```

业务说明：

- 注册用户默认角色为 `USER`。
- 请求中的 `roleCode` 不作为可信输入，后端会覆盖为 `USER`。
- 密码使用 BCrypt 加密后入库。
- 用户名已存在时返回 `409`。

### 3.2 用户登录

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| 路径 | `/users/login` |
| 是否登录 | 否 |
| 权限 | 公开 |
| Content-Type | `application/json` |

请求示例：

```json
{
  "username": "user01",
  "password": "123456"
}
```

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "userId": 1,
    "username": "user01",
    "nickname": "普通用户",
    "roleCode": "USER"
  }
}
```

失败情况：

- 用户不存在：`401`
- 密码错误：`401`
- 用户 `status` 不是 `1`：`403`

### 3.3 查询当前用户

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/users/me` |
| 是否登录 | 是 |
| 权限 | `USER` 或 `ADMIN` |

请求头：

```http
Authorization: Bearer <JWT>
```

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "username": "user01",
    "password": null,
    "nickname": "普通用户",
    "phone": "13800000000",
    "status": 1,
    "roleCode": "USER",
    "createTime": "2026-06-11T10:00:00",
    "updateTime": "2026-06-11T10:00:00"
  }
}
```

业务说明：

- 返回当前 JWT 对应用户。
- 后端会将 `password` 设置为 `null`，避免密码散列泄露。

## 4. 商品接口

### 4.1 分页查询商品

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/products` |
| 是否登录 | 是 |
| 权限 | `USER` 或 `ADMIN` |

Query 参数：

| 参数 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `pageNum` | long | 否 | `1` | 页码 |
| `pageSize` | long | 否 | `5` | 每页数量 |
| `name` | string | 否 | 无 | 商品名称模糊搜索 |
| `status` | integer | 否 | 无 | 商品状态筛选 |
| `categoryId` | long | 否 | 无 | 分类筛选 |

请求示例：

```http
GET /products?pageNum=1&pageSize=5&name=手机&status=1&categoryId=2
Authorization: Bearer <JWT>
```

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1001,
        "name": "智能手机",
        "price": 3999.00,
        "stock": 20,
        "status": 1,
        "categoryId": 2,
        "categoryName": "电子产品",
        "imageUrl": "http://localhost:8080/uploads/demo.png",
        "description": "高性能手机",
        "createTime": "2026-06-11T10:00:00",
        "updateTime": "2026-06-11T10:00:00"
      }
    ],
    "total": 1,
    "size": 5,
    "current": 1,
    "pages": 1
  }
}
```

业务说明：

- 返回 MyBatis-Plus `Page<ProductVO>`。
- 查询结果会使用 `productPage` 缓存。

### 4.2 查询商品详情

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/products/{id}` |
| 是否登录 | 是 |
| 权限 | `USER` 或 `ADMIN` |

路径参数：

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| `id` | long | 商品 ID |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1001,
    "name": "智能手机",
    "price": 3999.00,
    "stock": 20,
    "status": 1,
    "categoryId": 2,
    "categoryName": "电子产品",
    "imageUrl": "http://localhost:8080/uploads/demo.png",
    "description": "高性能手机",
    "createTime": "2026-06-11T10:00:00",
    "updateTime": "2026-06-11T10:00:00"
  }
}
```

失败情况：

- 商品不存在：`404`

### 4.3 新增商品

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| 路径 | `/products` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |
| Content-Type | `application/json` |

请求示例：

```json
{
  "name": "智能手机",
  "price": 3999.00,
  "stock": 20,
  "status": 1,
  "categoryId": 2,
  "imageUrl": "http://localhost:8080/uploads/demo.png",
  "description": "高性能手机"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `name` | string | 是 | 商品名称，最大 100 字符 |
| `price` | decimal | 是 | 商品价格，必须大于 `0` |
| `stock` | integer | 是 | 库存，不能小于 `0` |
| `status` | integer | 是 | 商品状态，通常 `1` 表示上架 |
| `categoryId` | long | 是 | 分类 ID |
| `imageUrl` | string | 否 | 图片 URL，最大 255 字符 |
| `description` | string | 否 | 描述，最大 255 字符 |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": "新增商品成功"
}
```

业务副作用：

- 写入 `product` 表。
- 自动填充 `createTime`、`updateTime`、`createBy`、`updateBy`。
- 清空 `productPage` 缓存。
- 生成或更新 `product_rag_doc`。
- 尝试调用 FastAPI 同步 Qdrant。
- RAG 同步失败不会阻断商品新增主流程，但会记录同步失败状态或日志。

### 4.4 修改商品

| 项目 | 内容 |
| --- | --- |
| 方法 | `PUT` |
| 路径 | `/products/{id}` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |
| Content-Type | `application/json` |

路径参数：

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| `id` | long | 商品 ID |

请求体同新增商品。

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": "修改商品成功"
}
```

业务副作用：

- 校验商品存在。
- 更新 `product` 表。
- 更新 `updateTime`、`updateBy`。
- 删除当前商品 `productDetail` 缓存，清空 `productPage` 缓存。
- 重新生成 `product_rag_doc`。
- 尝试重新同步 Qdrant point。

### 4.5 删除商品

| 项目 | 内容 |
| --- | --- |
| 方法 | `DELETE` |
| 路径 | `/products/{id}` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": "删除商品成功"
}
```

业务副作用：

- 校验商品存在。
- 调用 FastAPI 删除 Qdrant point。
- 删除 `product` 表记录。
- 删除 `product_rag_doc` 记录。
- 删除当前商品 `productDetail` 缓存，清空 `productPage` 缓存。

## 5. 分类接口

### 5.1 查询分类列表

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/categories` |
| 是否登录 | 是 |
| 权限 | `USER` 或 `ADMIN` |

Query 参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `name` | string | 否 | 分类名称模糊筛选 |
| `status` | integer | 否 | 分类状态筛选 |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 2,
      "name": "电子产品",
      "sort": 1,
      "status": 1,
      "createTime": "2026-06-11T10:00:00",
      "updateTime": "2026-06-11T10:00:00",
      "createBy": 1,
      "updateBy": 1
    }
  ]
}
```

业务说明：

- 按 `sort` 升序、`id` 降序排序。
- 查询结果会使用 `categoryList` 缓存。

### 5.2 查询分类详情

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/categories/{id}` |
| 是否登录 | 是 |
| 权限 | `USER` 或 `ADMIN` |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 2,
    "name": "电子产品",
    "sort": 1,
    "status": 1,
    "createTime": "2026-06-11T10:00:00",
    "updateTime": "2026-06-11T10:00:00",
    "createBy": 1,
    "updateBy": 1
  }
}
```

失败情况：

- 分类不存在：`404`

### 5.3 新增分类

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| 路径 | `/categories` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |
| Content-Type | `application/json` |

请求示例：

```json
{
  "name": "电子产品",
  "sort": 1,
  "status": 1
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `name` | string | 是 | 分类名称，最大 50 字符 |
| `sort` | integer | 是 | 排序值，不能小于 `0` |
| `status` | integer | 是 | 分类状态 |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": "新增分类成功"
}
```

业务副作用：

- 写入 `category` 表。
- 清空 `categoryList`、`productDetail`、`productPage` 缓存。

### 5.4 修改分类

| 项目 | 内容 |
| --- | --- |
| 方法 | `PUT` |
| 路径 | `/categories/{id}` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |

请求体同新增分类。

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": "修改分类成功"
}
```

业务副作用：

- 校验分类存在。
- 更新 `category` 表。
- 清空 `categoryList`、`productDetail`、`productPage` 缓存。
- 查询该分类下商品。
- 重新生成该分类下商品的 `product_rag_doc`。
- 逐个尝试同步到 Qdrant。

### 5.5 删除分类

| 项目 | 内容 |
| --- | --- |
| 方法 | `DELETE` |
| 路径 | `/categories/{id}` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": "删除分类成功"
}
```

失败情况：

- 分类不存在：`404`
- 分类下仍有商品：`409`

## 6. 文件接口

### 6.1 上传文件

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| 路径 | `/files/upload` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |
| Content-Type | `multipart/form-data` |

表单参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `file` | file | 是 | 上传文件 |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": "http://localhost:8080/uploads/716a6dc0-a1ac-4be4-b4cb-3b042a0f114e.png"
}
```

限制：

- 最大 5MB。
- 允许扩展名：`.jpg`、`.jpeg`、`.png`、`.gif`、`.webp`、`.pdf`、`.doc`、`.docx`。

### 6.2 访问上传文件

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/uploads/{filename}` |
| 是否登录 | 否 |
| 权限 | 公开 |

示例：

```http
GET http://localhost:8080/uploads/716a6dc0-a1ac-4be4-b4cb-3b042a0f114e.png
```

## 7. RAG 搜索接口

### 7.1 商品语义搜索

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/rag/search` |
| 是否登录 | 是 |
| 权限 | `USER` 或 `ADMIN` |

Query 参数：

| 参数 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `query` | string | 是 | 无 | 自然语言搜索词 |
| `topK` | integer | 否 | `5` | 最多召回数量 |
| `minScore` | double | 否 | `0.4` | 最低相似度分数 |

请求示例：

```http
GET /rag/search?query=适合办公的笔记本电脑&topK=5&minScore=0.4
Authorization: Bearer <JWT>
```

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "success": true,
    "message": "找到 2 条相关商品",
    "query": "适合办公的笔记本电脑",
    "minScore": 0.4,
    "items": [
      {
        "product": {
          "id": 1001,
          "name": "轻薄办公笔记本",
          "price": 4999.00,
          "stock": 10,
          "status": 1,
          "categoryId": 2,
          "categoryName": "电脑",
          "imageUrl": "http://localhost:8080/uploads/demo.png",
          "description": "适合办公和学习",
          "createTime": "2026-06-11T10:00:00",
          "updateTime": "2026-06-11T10:00:00"
        },
        "score": 0.72,
        "visibilityScope": "PUBLIC"
      }
    ]
  }
}
```

权限差异：

- `USER` 只返回 `PUBLIC` 商品。
- `ADMIN` 可以返回 `PUBLIC` 和 `ADMIN_ONLY` 商品。

业务说明：

- Spring Boot 不直接访问 Qdrant。
- Spring Boot 会调用 FastAPI `/api/rag/search` 获取向量检索结果。
- Spring Boot 再根据 `productId` 查询 MySQL，返回完整商品对象。

## 8. RAG 调试与维护接口

以下接口位于 Spring Boot，主要用于开发、调试、手动修复 RAG 数据，全部要求 `ADMIN`。

### 8.1 手动同步单个商品

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| 路径 | `/debug/rag/sync-product/{productId}` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "success": true,
    "message": "商品 1001 已写入 Qdrant",
    "qdrantPointId": "1001",
    "embeddingModel": "paraphrase-multilingual-MiniLM-L12-v2"
  }
}
```

业务说明：

- 调用 `ProductRagSyncService.syncProduct(productId)`。
- 成功后会更新 `product_rag_doc.sync_status=SUCCESS`。
- 失败后会更新 `product_rag_doc.sync_status=FAILED` 和 `last_error`。

### 8.2 重试待处理和失败的 RAG 文档

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| 路径 | `/debug/rag/retry` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 3,
    "successCount": 2,
    "failedCount": 1,
    "failedProductIds": [1003]
  }
}
```

业务说明：

- 查询 `product_rag_doc.sync_status in ('PENDING', 'FAILED')`。
- 逐个调用 FastAPI 同步。
- 用于 RAG 服务临时不可用后的人工修复。

### 8.3 全量重建所有商品 RAG 索引

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| 路径 | `/debug/rag/rebuild-all-products` |
| 是否登录 | 是 |
| 权限 | `ADMIN` |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 20,
    "successCount": 20,
    "failedCount": 0,
    "failedProductIds": []
  }
}
```

业务说明：

- 先遍历 `product` 表所有商品并重新生成 `product_rag_doc`。
- 再逐个调用 FastAPI 同步到 Qdrant。
- 适用于首次接入 RAG、embedding 模型变更、Qdrant 数据丢失后的重建。

## 9. 缓存与测试接口

### 9.1 查询缓存状态

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/api/cache/status` |
| 是否登录 | 是 |
| 权限 | `USER` 或 `ADMIN` |

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "cacheManagerType": "RedisCacheCircuitBreakerCacheManager",
    "isRedisCache": false,
    "cacheNames": [
      "categoryList",
      "productDetail",
      "productPage"
    ]
  }
}
```

说明：

- 用于查看当前 Spring Cache 管理器类型和缓存空间。
- 由于当前使用自定义包装类，`isRedisCache` 的字符串判断结果可能不是严格的 Redis 可用性判断。

### 9.2 查询缓存简易状态

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/api/cache/simple-status` |
| 是否登录 | 否 |
| 权限 | 公开 |

响应示例：

```json
{
  "cacheManagerType": "RedisCacheCircuitBreakerCacheManager",
  "isRedisCache": false,
  "cacheNames": [
    "categoryList",
    "productDetail",
    "productPage"
  ]
}
```

## 10. 基础测试接口

### 10.1 Hello

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| 路径 | `/hello` |
| 是否登录 | 否 |

响应：

```text
hello spring boot
```

## 11. FastAPI RAG 服务接口

FastAPI 接口默认由 Spring Boot 内部调用。当前未实现接口级鉴权，不建议直接暴露到公网。

### 11.1 健康检查

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| URL | `http://localhost:8001/health` |

响应示例：

```json
{
  "status": "ok"
}
```

### 11.2 同步单个商品到 Qdrant

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| URL | `http://localhost:8001/api/rag/sync/product` |
| Content-Type | `application/json` |

请求示例：

```json
{
  "productId": 1001
}
```

响应示例：

```json
{
  "success": true,
  "message": "商品 1001 已写入 Qdrant",
  "qdrantPointId": "1001",
  "embeddingModel": "paraphrase-multilingual-MiniLM-L12-v2"
}
```

失败响应示例：

```json
{
  "success": false,
  "message": "product_rag_doc 不存在，productId=1001",
  "qdrantPointId": null,
  "embeddingModel": null
}
```

业务说明：

- FastAPI 不接收完整商品对象，只接收 `productId`。
- FastAPI 使用 MySQL 只读连接读取 `product_rag_doc`。
- FastAPI 使用 `source_text` 生成 embedding。
- Qdrant point ID 使用商品 ID。

### 11.3 语义搜索

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| URL | `http://localhost:8001/api/rag/search` |
| Content-Type | `application/json` |

请求示例：

```json
{
  "query": "适合办公的笔记本电脑",
  "roleCode": "USER",
  "topK": 5,
  "minScore": 0.4
}
```

字段说明：

| 字段 | 类型 | 必填 | 默认值 | 限制 | 说明 |
| --- | --- | --- | --- | --- | --- |
| `query` | string | 是 | 无 | 非空 | 搜索词 |
| `roleCode` | string | 否 | `USER` | 无 | 用户角色 |
| `topK` | integer | 否 | `5` | 1-20 | 最大召回数量 |
| `minScore` | float | 否 | `0.4` | 0-1 | 最低分数 |

响应示例：

```json
{
  "success": true,
  "message": "找到 1 条相关商品",
  "query": "适合办公的笔记本电脑",
  "minScore": 0.4,
  "items": [
    {
      "productId": 1001,
      "score": 0.72,
      "visibilityScope": "PUBLIC",
      "sourceTextPreview": "商品ID：1001\n商品名称：轻薄办公笔记本..."
    }
  ]
}
```

空结果响应：

```json
{
  "success": true,
  "message": "未找到相似度超过 0.4 的商品",
  "query": "不存在的搜索词",
  "minScore": 0.4,
  "items": []
}
```

业务说明：

- `query` 为空或全空格时返回 HTTP `400`。
- `USER` 只能检索 `visibilityScope=PUBLIC`。
- `ADMIN` 不加可见范围过滤。
- FastAPI 只返回命中的 `productId` 和向量检索信息，不查询完整商品详情。
- Spring Boot `/rag/search` 会基于这些 `productId` 回查 MySQL 并返回完整商品对象。

### 11.4 删除商品 Qdrant Point

| 项目 | 内容 |
| --- | --- |
| 方法 | `POST` |
| URL | `http://localhost:8001/api/rag/delete/product` |
| Content-Type | `application/json` |

请求示例：

```json
{
  "productId": 1001
}
```

响应示例：

```json
{
  "success": true,
  "message": "商品 1001 已从 Qdrant 删除",
  "qdrantPointId": "1001",
  "embeddingModel": null
}
```

业务说明：

- 该接口只删除 Qdrant point。
- 不删除 MySQL `product`。
- 不删除 MySQL `product_rag_doc`。
- MySQL 删除由 Spring Boot 商品删除流程负责。

### 11.5 调试查询 product_rag_doc

| 项目 | 内容 |
| --- | --- |
| 方法 | `GET` |
| URL | `http://localhost:8001/debug/product-rag-doc/{product_id}` |

响应示例：

```json
{
  "productId": 1001,
  "sourceHash": "9d6f...",
  "visibilityScope": "PUBLIC",
  "syncStatus": "SUCCESS",
  "lastError": null,
  "sourceTextPreview": "商品ID：1001\n商品名称：轻薄办公笔记本..."
}
```

失败情况：

- 记录不存在：HTTP `404`

业务说明：

- 该接口只验证 FastAPI 是否能读取 MySQL。
- 不生成 embedding。
- 不写入 Qdrant。

## 12. 当前预留但未实现接口

Spring Boot RAG 客户端中存在以下配置和方法：

| 方法 | 路径 | 当前状态 |
| --- | --- | --- |
| `POST` | `/api/rag/sync/category` | Spring Boot 客户端已预留，FastAPI 当前未实现 |

当前分类修改时，并不依赖 FastAPI 分类同步接口，而是 Spring Boot 自己找出分类下商品后，逐个调用商品同步接口。

## 13. Postman 调用建议

建议按以下顺序创建 Postman Collection：

1. `POST /users/login` 获取 `ADMIN` token。
2. 在 Collection Authorization 中设置 `Bearer Token`。
3. 调用 `POST /products` 新增商品。
4. 调用 `GET /products/{id}` 验证商品。
5. 调用 FastAPI `/debug/product-rag-doc/{productId}` 验证 RAG 文档。
6. 调用 Qdrant 查询 point 验证向量写入。
7. 调用 `GET /rag/search` 验证 Spring Boot 语义搜索。
8. 切换 `USER` token，验证搜索结果权限差异。
9. 调用 `DELETE /products/{id}`，验证 Qdrant point 和 `product_rag_doc` 被清理。

## 14. 安全与生产化建议

- 生产环境不要使用文档中的默认 MySQL、JWT 密钥和 RAG 只读账号密码。
- FastAPI 应增加 API Key、内网访问控制或服务间认证。
- Spring Boot 应将 JWT 密钥移入环境变量或配置中心。
- 文件上传建议增加 MIME 校验、病毒扫描、对象存储和访问权限控制。
- RAG 同步建议后续改为消息队列或任务表异步消费，避免外部服务慢请求影响主业务响应时间。
- Qdrant collection 和 embedding 模型版本应纳入版本化管理，例如 `product_zh_v1`、`product_zh_v2`。
