# AI Demo API

## Python 原始接口

```http
POST /api/v1/demo/run
X-Service-Token: optional
Content-Type: application/json
```

该接口不写数据库，返回题目结构化、知识点匹配、推荐排序、教师报告、家长报告和待确认入库载荷。

最小请求：

```json
{
  "subject": "数学",
  "grade": "九年级",
  "markdown": "1. 解方程 x²-5x+6=0。\n答案：x=2 或 x=3"
}
```

完整示例位于 `ai-service/examples/demo_request.json`。

## Java 业务入口

客户端应用应优先调用 Spring Boot：

```http
GET  /api/ai/demo/status
POST /api/ai/demo/run
Authorization: Bearer <jwt>
```

Java 负责用户认证、权限和业务边界，再调用 Python。Python 不直接保存题目，响应中的 `persistencePayload` 必须经过教师确认后由 Java 事务入库。

## 请求追踪

Python 接受并返回：

```text
X-Request-ID
X-Process-Time-Ms
```

Java 每次调用 Python 时会自动生成 `X-Request-ID`。生产环境可进一步将前端、Java 和 Python 的请求 ID 统一贯通。

## 错误响应

Python 参数或运行错误统一返回：

```json
{
  "success": false,
  "message": "Request validation failed.",
  "error": {
    "code": "VALIDATION_ERROR",
    "details": []
  },
  "request_id": "request-id"
}
```

## 降级策略

- Python 未启用：Java 返回 503，并保留旧业务逻辑的调用空间；
- 模型未导入：使用规则 Demo；
- Milvus 未启用：跳过向量检索；
- LLM 未配置：使用模板教师/家长报告；
- 题目结构置信度不足：标记 `manualReviewRequired=true`。
