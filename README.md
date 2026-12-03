# 在线考试系统（exam-system）

《计算机系统综合开发实训》课程项目（2026—2027 学年第一学期，11.23—12.18）。

## 技术栈

| 层 | 选型 | 本机实际 |
|---|---|---|
| 后端 | Spring Boot 3.2.5 / Java 17 | JDK 17.0.2、Maven 3.9.16 |
| 持久层 | MyBatis-Plus 3.5.5 + MySQL 8 | MySQL 8.0.29（3306 被既有实例占用，项目跑 3307） |
| 缓存 | Redis | 5.0.14.1（Windows 构建，命令语义同 7.2） |
| 前端 | Vue 3.4 + Element Plus + Vite 5 | 未开始（第 3 周） |
| 文件存储 | MinIO | 未安装（下载源不可达，暂无文件存储需求） |

## 目录

```
backend/   Spring Boot 后端（controller / service / mapper 三层）
docs/      需求、选型、数据模型与接口、测试与性能
sql/       建表脚本（13 张表）
```

## 构建与运行

```powershell
. ..\..\tools\env.ps1
cd exam-system\backend
mvn -s ..\..\tools\maven\settings.xml -Dmaven.repo.local=..\..\tools\m2 package
java -Djava.io.tmpdir=..\..\tools\tmp -jar target\exam-backend-0.1.0.jar
```

健康检查：`GET http://127.0.0.1:8080/api/v1/health`

默认账号（seed 数据）：`admin` / `teacher` / `student`，口令均为 `123456`（BCrypt 存储，仅本机演示用）。

## 进度

- 第 1 周：13 条需求、13 张表、41 个接口清单
- 第 2 周：题目管理（含 1000 条导入）、按比例抽题、客观题判分、JWT + Redis 令牌失效、场次统计；30 个单测通过，见 `docs/04-测试与性能.md`
- 第 3 周：考试与作答闭环、前端页面
- 第 4 周：部署、压测、验收

## 约定

- 分层：`controller` / `service` / `mapper`，业务逻辑不写在 controller 或 mapper。
- 提交信息用 Conventional Commits 前缀：`feat` / `fix` / `docs` / `test` / `chore`。
- 配置与凭据不入库：数据库口令、Redis 连接、JWT 密钥走环境变量。
