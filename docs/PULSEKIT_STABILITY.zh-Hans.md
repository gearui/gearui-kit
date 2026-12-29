# PulseKit 0.3.1 与 Neton 服务生命周期验收

2026-12-30，2.0 开发线。后端采用本机独立端口、临时 PostgreSQL 库及独立 Redis。使用 macOS arm64 Native 应用、真实 msgtrans TCP 连接及持久化路径。测试版本只在隔离数据库发布，不触发真实升级下载。

## 关停缺陷与复验

沿 privchat-application 的组合构建确认实际依赖。neton-application-module-pulse 的 PulseIngestServer 使用 `@Service("pulse-msgtrans-ingest")`，生成的 PulseModuleManifest 负责注册。PulseListener 在专用线程运行 msgtrans-kotlin reactor，数据库和 Redis 由服务内的协程处理。

原先 beforeDrain 只通知监听器退出，Neton 在钩子返回后取消服务，连接关闭回调及排队写入可能来不及完成。前两次 TERM 各有 5 条旧连接要等客户端重连才标记为 replaced_by_reconnect。如果只查重启后的在线数，这个问题会被掩盖。

修复后先通知监听器，等待会话结束和处理协程退出，再让 Neton 继续停止服务，超时由监督器控制。第三次 TERM 后、服务重启前，逐一核对 5 条原连接，全部已标记 socket_closed，再启动后 5 个客户端均恢复。单独验证同端口连续三代收发、关闭和重新绑定。

| 测试 | 客户端与中断 | PostgreSQL 核对 |
|---|---|---|
| 10 分钟交错重启 | 3 个 JVM 客户端，服务重启 3 次，过程中切换修复版 | 1,800 / 1,800 |
| 15 分钟修复版连续运行 | 3 个 JVM 客户端，停止后无未关闭会话 | 2,700 / 2,700 |
| 首次独立回归 | 60 秒，正常关停 | 180 / 180 |
| 正常关停复验 | 75 秒，先查断开原因再重启 | 225 / 225 |
| 异常退出复验 | 75 秒，只强制终止测试子进程，3 条旧连接由重连清理 | 225 / 225 |

每个 JVM 客户端独立项目、包名和存储目录，每秒 1 条。按项目、包名及事件序号核对完整集合，另查重复名称及事件 ID。每轮开始和结束均检查 1 个强制升级、2 个可选升级决策。两轮 75 秒测试最终均无开放会话。合计 5,130 条为分轮样本，未证明传输有全局恰好一次语义或任意崩溃点都能恢复。

## 复现

在 privchat-application 中按 smoke-stack.sh 准备已编译的测试服务、可新建临时库的 PostgreSQL 及本机 Redis。通过 PULSEKIT_DIR 指向带 tools/ingest 的 PulseKit。下面两轮依次执行，脚本只向自己拉起的应用子进程发信号。

```sh
PULSE_TEST_SECONDS=75 PULSE_TEST_STOP=term bash scripts/pulse-recovery-smoke.sh
PULSE_TEST_SECONDS=75 PULSE_TEST_STOP=kill bash scripts/pulse-recovery-smoke.sh
```

回归套件覆盖 Pulse 模块 84 项、Neton 服务 29 项、msgtrans JVM 和 macOS arm64 各 54 项。共享 Native 构建目录须串行运行，避免 cinterop 输出竞争。

## 后续边界

- 继续验证超过 1,024 个连接集中断开时的关闭记录。当前回调使用有界通道 trySend，容量耗尽时仍可能漏记。五连接通过只能覆盖小规模关停。
- 待测 Linux Release、多小时运行、真实移动设备后台挂起和物理切网、Redis 或数据库长时间不可用及积压恢复。

## 移动宿主观测

Android 16 arm64 模拟器独立 Release 包及 iPhone 17 模拟器分别保持同一进程。每端跨 4 代服务连接，首连到最后心跳分别为 1,861.193 秒、1,861.009 秒。各收到 31 条 memory_footprint，首尾跨度均超过 30 分钟，Android 110–120 MiB，iOS 75–76 MiB。数值为 SDK 自报口径，不能当成整机内存。Android 模拟器从开机到收尾没有 ANR 记录。

上述两端与 10、15 分钟 JVM 测试共用的隔离库收尾时有 4,582 条记录，事件 ID 全部唯一，其中 4,500 条是显式序号测试事件。Redis 入队与消费计数均为 4,572，计数对象和 SQL 行不同，只在同口径内比较。HTTP 根路径约每两秒探测 911 次，10 次未连通集中在三次计划重启。该测试允许短暂断连，验证的是恢复和持久化，不单独推导服务可用率。
