# 部署与本地基础设施

当前项目拆成两组 Compose：

- `docker-compose.yml`：Java 业务主系统依赖，包含 PostgreSQL、Redis、Neo4j、MinIO。
- `docker-compose.ai.yml`：Python AI Service 依赖，包含 Milvus、etcd、AI MinIO、Attu。

## 启动业务基础设施

```bash
docker compose up -d
```

服务端口：

| 服务 | 地址 | 说明 |
|---|---|---|
| PostgreSQL | `localhost:5432` | 业务权威库 |
| Redis | `localhost:6379` | 缓存、任务状态、推荐候选池 |
| Neo4j HTTP | `http://localhost:7474` | 知识图谱管理 |
| Neo4j Bolt | `bolt://localhost:7687` | 后端连接地址 |
| MinIO API | `http://localhost:9000` | 对象存储 |
| MinIO Console | `http://localhost:9001` | 对象存储控制台 |

## 启动 AI 基础设施

```bash
docker compose -f docker-compose.ai.yml up -d
```

服务端口：

| 服务 | 地址 | 说明 |
|---|---|---|
| Milvus | `localhost:19531` | 向量数据库 |
| Attu | `http://localhost:30000` | Milvus 可视化 |
| AI MinIO API | `localhost:9010` | Milvus 对象存储 |
| AI MinIO Console | `http://localhost:9011` | AI 对象存储控制台 |

## 常用操作

```bash
docker compose ps
docker compose logs -f postgresql
docker compose down
docker compose -f docker-compose.ai.yml down
```

## 数据备份

```bash
docker exec business-postgresql pg_dump -U business_user business_integration > backup.sql
```

生产环境请替换默认密码、使用固定数据卷路径，并配置备份、监控和访问控制。
