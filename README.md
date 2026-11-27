# 在线考试系统（exam-system）

《计算机系统综合开发实训》课程项目（2026—2027 学年第一学期，第 1 周 11.23—11.27）。

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Java 17 + Spring Boot 3.2.5 |
| 持久层 | MyBatis-Plus 3.5.5 + MySQL 8.0 |
| 缓存 | Redis 7.2（令牌白名单、开考锁） |
| 文件存储 | MinIO（S3 兼容） |
| 前端 | Vue 3.4 + Element Plus 2.7 + Vite 5 |
| 接口文档 | Knife4j 4.4.0（OpenAPI 3） |

## 目录

```
docs/   需求清单、技术选型与否决理由、数据模型与接口清单
sql/    建表脚本（13 张表）
```

## 第 1 周进度

- 需求：13 条（R-01～R-07）
- 数据模型：13 张表，见 `sql/schema.sql`
- 接口：41 个，按 6 组划分，见 `docs/03-数据模型与接口.md`
- 代码骨架与业务实现自第 2 周起入库

## 约定

- 分层：`controller` / `service` / `mapper`，业务逻辑不写在 controller 或 mapper。
- 提交信息用 Conventional Commits 前缀：`feat` / `fix` / `docs` / `test` / `chore`。
- 配置与凭据不入库：数据库口令、MinIO、Redis 连接串走环境变量，仓库只保留 `.env.example`。
