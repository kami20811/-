# 第 3 周测试脚本与数据

三个脚本都直接打本机运行的接口（默认 `http://127.0.0.1:8080`），跑之前先启动 MySQL(3307)、Redis(6379) 与后端。

| 文件 | 用途 | 命令 |
|---|---|---|
| `probe_edges.py` | 12 条异常/边界用例（E-01～E-12），打印状态码与响应片段 | `python probe_edges.py` |
| `soak_test.py` | 5 线程混合压测 + 稳定性，采样 DB 连接，结果写 `train/soak.json` | `python soak_test.py 660` |
| `make_fixtures.py` | 生成导入样本（1000 条 / 6 行含 1 重复） | `python make_fixtures.py` |

## 依赖

只用到标准库 `urllib`；`soak_test.py` 额外调 `jcmd` 与 `mysql.exe` 采内存与连接数，路径写死在脚本顶部，按自己的环境改。

## 结果

`soak.json` 是 2026-12-11 那次 11 分钟压测的原始结果：

- 662 s，5 线程，135,976 次请求，0 错误
- 分页 50 条：P50 4.3 ms / P95 5.3 ms
- 抽题：P50 4.3 ms；判分：P50 2.2 ms；统计：P50 2.9 ms
- DB 连接峰值 8（池上限 10）

## 说明

`EXAM_HOME` 环境变量用于定位输出目录，默认取当前工作目录。脚本里的 JDK / MySQL 绝对路径是作者机器的位置，换机器需要改。
