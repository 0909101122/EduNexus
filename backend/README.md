# EduNexus Java 后端

`backend/` 是教育业务主系统，负责稳定、可审计、强一致的业务数据和权限流程。AI 相关能力逐步迁移到 `ai-service/`，Java 后端只通过内部接口调用 AI Service，不再把 OCR、题目结构化、推荐模型和 Agent 编排直接写在业务服务里。

## 职责边界

Java 后端负责：

- 用户、角色、权限、登录认证。
- 机构、班级、教师、学生、家长等业务实体。
- 题库正式数据、答题记录、错题本、作业和测评。
- PostgreSQL 事务写入。
- Neo4j 知识点关系的业务同步入口。
- 文件上传记录、教师确认流程和操作审计。

Python AI Service 负责：

- MinerU/OCR 适配。
- 题目结构化。
- 知识点候选链接。
- Milvus 向量化与检索。
- 推荐候选生成和排序。
- 教师、学生、家长 Agent。

## 启动

启动前至少配置 `JWT_SECRET`。需要调用 Python 时同时配置 `AI_SERVICE_ENABLED=true`、
`AI_SERVICE_BASE_URL` 和可选的 `AI_SERVICE_TOKEN`。

```bash
cd backend
mvn spring-boot:run
```

生产构建：

```bash
cd backend
mvn clean package
java -jar target/business-integration-1.0.0.jar --spring.profiles.active=prod
```

## 目录约定

```text
backend/
  pom.xml
  README.md
  src/
    main/
      java/com/business/integration/
        config/
        controller/
        service/
        mapper/
        entity/
        dto/
        vo/
        common/
      resources/
        mapper/
        application.yml
        application-dev.yml
        application-prod.yml
    test/
```

## 开发规则

- Service 层沿用当前项目约定，不强制抽接口。
- ID 继续使用 `String`，数据库字段使用 `VARCHAR(50)`，避免 UUID 类型转换问题。
- Controller 不直接返回 Entity，统一转换为 VO。
- 修改多表数据时使用 `@Transactional`。
- Neo4j 调试、修复接口只允许在 `dev/local` profile 暴露。
- AI 调用新增时优先封装到独立 Client，不把提示词、模型细节和 HTTP 调用散落在业务 Service 中。

## 与 AI Service 的集成方向

后续建议新增统一客户端层：

```text
service/
  ai/
    AiServiceClient.java
    QuestionImportAiClient.java
    RecommendationAiClient.java
```

Java 只关心“发起任务、查询状态、接收结构化结果、人工确认后入库”，模型选择、Prompt、RAG、Agent 状态机都放到 `ai-service/`。
