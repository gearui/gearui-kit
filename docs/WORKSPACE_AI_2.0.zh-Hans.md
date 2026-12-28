# GearUI Kit 2.0 · Workspace AI 交互

用户在任务对话里应能立即回答三个问题。现在谁在做什么？哪些操作需要我决定？结果在哪里，是否可以验证？

## 首批落点

| 场景 | 控件与接入点 | 行为约定 |
|---|---|---|
| 正在执行 | WorkTaskConversationPage → AgentTrace | 同一标题行控制展开。默认显示最近四步，摘要按已加载记录计算，最多保留 50 行。出现早期失败时不能因截取而显示全成功。实时状态优先显示仍在运行。 |
| 审批 | 任务对话和会话控制台 → PermissionApprovalCard → ApprovalCard | 请求者、动作、命令、目录、警告和决定同卡显示。可用宽度不足 280 dp 时纵排，拒绝在前。无权限只读，未核验禁止允许。保留原确认对话框。 |
| 响应丢失 | 任务对话 → ConsoleIntent | 仅重发原决定，保留命令 ID。执行、权限、摘要、决定、时效或所有权不符时不得提交。服务端接收与执行端确认分开显示。 |

普通折叠、状态、审批布局放在现有组件库，不依赖模型提供方。平台账号、权限、网络和幂等键由业务层持有。后续增量解析与模型协议适配放在可选模块。不得把原始工具数据直接当作公开展示字段。

## 对标与下一批验收

- [ ] **工具详情**。参考 [assistant-ui Tool UI](https://www.assistant-ui.com/docs/tools/tool-ui) 的按工具呈现方式。复用 ToolCallCard 和 AgentStep.detail，默认只显示安全摘要。无结构化参数时回退到文本，不把命令猜成可执行动作。并行任务交错更新时保持各自展开状态。
- [ ] **审批状态**。参考 [AI Elements Confirmation](https://elements.ai-sdk.dev/components/confirmation) 和 [Claude Code 手动确认](https://support.claude.com/en/articles/14552382-your-first-day-in-claude-code)。两窗同时打开，一窗决定后另一窗失效。测试过期、重试、换账号、摘要变化和读屏焦点。仅允许现有协议支持的一次性决定。
- [ ] **过程与长任务**。参考 [AI Elements Task](https://elements.ai-sdk.dev/components/task)。区分已加载步数与任务总数，历史超过 50 行时提供归档入口。补齐隐藏失败定位、暂停后继续、未知终态与中断恢复。只展示可公开的执行事件。
- [ ] **结果审阅**。参考 [Codex Code Review](https://learn.chatgpt.com/docs/code-review?surface=app)。新增 ArtifactPreview，复用 CodeBlock 的差异显示。文件列表、变更摘要、定位到行和证据回链组成一次审阅。手机独立页，宽窗并排。切换布局保持文件、定位行和未发送批注。过期版本禁止确认。
- [ ] **多轮输入**。参考 [AI Elements Prompt Input](https://elements.ai-sdk.dev/components/prompt-input)。组合现有输入、附件、SuggestionChips、Questionnaire，补齐 AIComposer。停止执行和发送追问分别处理。输入法组词时回车只确认组词，切窗保留草稿、附件和选区。
- [ ] **端侧回归**。在 Android、iOS、OHOS 和 Web 检查 240、280、600、1024 dp 可用宽度及大字号。键盘和读屏按请求、详情、拒绝、允许顺序访问。流式更新不得抢焦点或把正在阅读历史的用户拉回底部。记录每次实际触发的请求数与最终决定。

### 2026-12-28 接入边界

- [x] 任务会话使用 AIComposer。宿主管理草稿、暂停、发送和继续，控件沿用 8000 字符上限和焦点请求。归档、控制台共用 WorkspaceRecord，有状态的工具记录用 ToolCallCard，无状态记录保留原文。ArtifactPreview 仅展开已投影文本，不访问文件或链接。
- [x] Android devRelease 隔离页实际点按，空白发送计数为 0，分别展开工具参数与产物说明后收起。软键盘输入后发送，计数 1 且 Running，停止后 Idle 且计数仍为 1。应用 Release 定向测试 35 项、组件定向测试 12 项通过。OHOS 应用及 iOS 模拟器组件库编译通过。
- [ ] 真实任务的暂停、继续、失败重试及历史回放，覆盖长文本与附件、窄窗、不同窗口的展开状态、读屏。iOS 和 OHOS 仍需完整页面操作。

### 2026-12-28 任务服务联调

- [x] 在独立数据库、网关和应用服务上注册两个临时账号。通过设备签名配对本机测试节点，创建项目、员工和任务，正式指派后发送指令，重复暂停只记录一个暂停事件。
- [x] 继续指令到达服务后丢弃 HTTP 响应体，从列表确认已落库，使用同一请求号重试并核对同一记录 ID。同号改正文返回 WORKSPACE_EXECUTION_CONFLICT。全新读取两次时间线，顺序和数量均符合预期。另一账号发送、暂停和读取时间线均返回 WORKSPACE_NOT_FOUND。
- [ ] 节点没有执行模型。仍需验证执行中的取消、恢复后模型输出、执行器故障重试、三端正式页面与工具及产物回放。丢弃响应体只模拟客户端未读取回执。
- 复测入口为 privchat-application-module-workspace/scripts/conversation-e2e.mts。用 start-isolated-room-stack.sh 启动本机隔离服务，加载其 env.sh 后用 privchat-sdk-typescript/node_modules/.bin/tsx 运行，结束后用 stop-isolated-room-stack.sh 清理。

### 2026-12-28 真实执行器的停止与继续

- [x] 在 Mac 上运行 weey-agent/native/tests/acp_live.rs 的 workspace_pause_recovery。通过生产 Rust Engine、SQLite 和本机 codex-acp 2.3.0 使用已登录的 Codex，三轮真实交互。先记住本轮口令，再启动临时目录内的延迟写入。确认开始标记存在才取消，收到 cancelled 后关闭适配器，超过 30 秒仍无延迟写入。
- [x] 以缺失的适配器路径制造一次启动失败，恢复正常配置，重新打开同一账本并恢复原生会话。继续指令不含口令。成功后再投递同一条指令，历史中只有一次助手回复匹配该口令。该用例显式选择运行，会消耗账号额度。
- [x] 修复 Rust 上行协议拒绝成功事件 revisions 的问题。与应用端一致校验成功状态、目录唯一性、最多 17 项及两种互斥版本格式。保留不含版本的旧事件。协议库 87 项、引擎 82 项通过，包括执行器重启期间拒绝新命令并允许恢复后重试、回执丢失不重复执行。
- [ ] 将正式页面、服务端指派与真实执行器串在同一轮验证。核对任务暂停标记、实际停止、失败提示、人工重试、跨窗口历史和产物。当前服务联调和执行器联调分开运行，未验证执行中异常断连后自动恢复。
