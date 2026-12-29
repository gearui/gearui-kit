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

### 2026-12-28 Android 正式任务页与真实节点

- [x] API 36 模拟器 localPlatformRelease 使用隔离平台、真实网关、PostgreSQL 和独立设备身份。通过 API 注册临时账号、授权节点、绑定临时空项目并创建未指派任务。通过登录表单进入「我 → 工作空间」，选择开发员工与手动验收，确认指派。执行器使用本机 Codex ACP 2.3.0。首次回复在会话页可见。
- [x] 从同一任务输入框发出延时命令。确认本机 sleep 90 子进程存在才点击停止。进程提前退出，服务端由 running 转 cancelled，只有一条 pause。补充指令后收到不同回复，服务端 succeeded。重装保留数据的验收包后，重进任务读到已取消、已暂停和继续后的结果。展开工具卡核对命令参数。
- [x] 在临时节点上让适配器启动返回 71。探测失败期间结果为 unknown，客户端显示未确认。原服务首次后续请求 403，已写入指令和未交付的执行关联。同 ID 再送只得到成功的 pending，输入框清空。修复只重查当前指令对应且未取得执行 ID 的关联，不代用户决定要不要继续。PostgreSQL 和任务阶段筛选测试共 11 项通过。
- [x] 同库升级服务，两次重复请求都返回 AGENT_PREVIOUS_RESULT_UNKNOWN。隔离账号 API 显式选择 inspect 并重放相同确认，只有一个执行 ID。该轮交付后失败，节点没有故障轮次的执行记录。未将此项算作界面确认成功。
- [x] 修正派单后的短暂空员工提示。确认后直接替换为执行记录页，按一次返回即回到任务对话。单独查看历史仍保留原路由。重开同一条取消记录，工具卡从旋转的运行中变为静态等待，沿用会话页对缺少工具终态的处理。未推断命令执行成功。
- [x] 重编节点后在另一条任务重做同一故障。第 7 轮成功。第 8 轮发现调用前缺少执行器，拒绝且未建立本地执行记录，界面提示执行器不可用。恢复节点并确认能力在线，手动从输入框重发相同指令。第 9 轮返回 W65FIX，平台与节点均成功。数据库核实第 9 轮直接续接第 7 轮，native_session_id 和 session_key 均相同。手工重发是新指令，未自动重放失败命令。
- [ ] 已留存的 unknown 且本地无对应执行记录的旧任务如何恢复，仍需独立验证。界面选择 inspect、调用中途断连、跨窗口审批、产物回放和其他平台未验收。

### 2026-12-28 执行中断与审批竞争

- [x] weey-agent 的 workspace_disconnect_recovery 使用真实 Codex ACP，延时命令写入启动标记后中断事件消费并关闭适配器，不发取消命令。重新打开 SQLite 账本并执行恢复，运行中变为 unknown。新指令未包含原口令，原会话返回了正确口令，重复投递后历史仅一条匹配回复，等待超过延时时间后没有迟到写入。该测试覆盖本地节点和适配器中断，不覆盖手机丢网。
- [x] module-agent 的 legacyMissingContinuation 回归使用临时 PostgreSQL 和模拟节点。未知结果阻止未确认请求。明确选择 inspect 后，节点报告引用的执行不存在。相同请求重放保持原执行 ID，新请求才开启新会话。旧结果保持 unknown，不承诺恢复丢失的本地上下文。
- [x] conflictingApprovalWindowsIssueOnlyOneDecision 从两个服务实例并发提交同一权限请求的允许和拒绝，仅一个成功。败方重试得到冲突，胜方重试后仍仅一条权限命令。含原有相关用例，数据库筛选测试共 20 项通过。
### Android 双窗审批与断连（12 月 28 日）

隔离 PostgreSQL、真实网关及模块服务，模拟签名节点仅产生无副作用的权限事件。API 36 模拟器 localPlatformRelease 从正式入口登录，同账号两个独立自由窗并排打开同一任务。应用的网关和 API 连接均走可断开的本机 TCP 转发，节点直连。以权限表和命令表复核，不记录账号、令牌或消息内容。

- [x] 两窗分别打开同一请求的仅批准本次和拒绝对话框。并发发出两次点击后左窗先批准，右窗仍有旧确认框，再点拒绝。最终两窗均为已批准、等待电脑确认，权限为 submitted / allow_once，仅一条 permission.resolve。仅证明旧确认不能改写结果，不据此认定两个请求同时到达服务端。
- [x] 转发层切断 5 条连接，两窗均提示断连。节点在断连期间发出下一请求。恢复转发后无需重开页面，两窗均补读新请求，连接提示随后恢复。
- [x] 再断开转发，在左窗确认拒绝，显示失败及重试，数据库仍为 pending，命令总数未增加。恢复后右窗确认仅批准本次，左窗自动清除旧重试，两窗一致。两条不同请求共两条审批命令，均为 allow_once。
- [ ] 冲突原因提示、同一窗口主动重试去重、真实执行器消费至终态、旧任务正式页面确认和物理手机换网仍需验收。

### 12 月 29 日 审批反馈与执行器终态

- [x] 正式任务页以执行 ID、权限 ID、摘要共同区分重试意图，避免前一请求的网络失败挡住同执行的下一请求。服务端已提交或已解决且选择相反时，保留冲突提示并展示服务端结果。相同决定、无决定、过期和仍提交中均不报冲突。五种语言已补文案。ApprovalSubmissionsTest 在 Android 上 9/9 通过。
- [x] weey-agent 原生 acp_codex_engine_live 使用真实 Codex ACP 和临时 SQLite，178 秒完成四轮交互。批准产生预期文件，拒绝未写文件，取消后无迟到写入，重启后历史可续且没有重复副作用。
- [x] 12 月 29 日真实闭环。独立网关、模块服务、PostgreSQL、Weey Agent 和 Codex ACP，临时账号和测试目录。API 建立并指派任务，Android localPlatformRelease 正式入口登录，双自由窗打开同一任务。左窗仅批准本次，约 250 ms 后右窗确认拒绝，右窗出现冲突警告。服务端仅一条 permission.resolve，resolved / allow_once，执行 succeeded。两窗均显示已完成及 READY。
- [x] 停止 App 与 Agent，重启原账本并覆盖安装 KuiklyUI 2.34.0 包。手动重开两窗进入同一任务，均读回 READY 和已完成，追加文件仍为 8 字节，审批命令仍为一条。审批发生在 2.33.1，重读发生在 2.34.0。未验证自动路由恢复。
- [ ] 断连后同一执行的旧请求与新请求独立、主动重试去重仍待正式页面验证。
- [ ] 清理旧的 Workspace Python 源码检查。42 项中 24 项失败、3 项报错，未修改的 eaf3050b 副本复跑得到相同失败清单。需逐项核对资源页和任务页现有行为，不能以字符串断言失败代替交互结论。

### 12 月 29 日 · 建议发送、回执丢失与进程重建

- [x] 隔离网关、应用服务、Redis 和 PostgreSQL。使用 conversation-e2e.mts 的临时账号、授权节点和任务流程，另经 login-username 登录，创建并暂停任务。将临时登录会话交给一次性模拟器验收入口，使用正式 Conversation、PlatformWorkspaceApi 和真实服务端数据。没有经过正式登录界面或接入实时房间，因此截图有离线提示。
- [x] 从[暂停任务](evidence/workspace-retry/before.png)点选“总结进度”并发送。仅在第一条发送请求已经返回成功后，本地代理向客户端返回 503。[原稿保留并显示重试](evidence/workspace-retry/retry.png)。再点一次后两次请求的 ID 和正文一致，服务端均返回成功。指令列表和时间线各只有一条该建议，暂停后新增一条 requirement。
- [x] 进程 6585 → 6753，验收入口重新打开同一任务，正式页面[重新读取](evidence/workspace-retry/restored.png)后草稿为空，历史中建议仍只有一条。
- [ ] 节点本轮未连接模型。仍需核对真实执行器继续工作、终态恢复、正式登录界面和自动路由恢复。不得用页面“正在开发”作为执行完成的证据。

### 12 月 29 日 · 实时连接断开时取回执行终态

Android 模拟器使用隔离账号的会话文件直达正式任务页，HTTP 连接本地服务，实时房间未连接。原生 Weey Agent 与 Codex ACP 真实执行。任务 1 的第一轮运行中由 API 暂停，执行取消。页面发送建议后第二轮在节点和服务端均成功，界面仍显示工作中，重启才能读到回复。

修复后再次通过 API 暂停，进程 4182 内依次验证[暂停页](evidence/workspace-terminal/paused.png)、[点选建议并编辑](evidence/workspace-terminal/filled.png)、[手动发送一次](evidence/workspace-terminal/running.png)、[自动退出工作中](evidence/workspace-terminal/terminal.png)和[最终回复](evidence/workspace-terminal/result.png)。执行 3 在节点 SQLite 与服务端均为 succeeded，只有一条新增指令。任务执行成功与用户确认项目完成分开处理。

前台且实时连接异常时，按 3、6、12、24、45 秒间隔通知原有串行读取器，切后台、重连或进入终态即取消。90 秒后仍无终态时依赖后续重连或重新进入页面。未验证正式登录和物理断网。另跑原生 acp_live 的 workspace_disconnect_recovery，通过工具中断、未知状态续跑及历史重放。页面复测后补充的 AIComposer 延迟点击保护单独通过单测构建，尚未重新装包验收。

### 12 月 30 日 · 正式登录后执行中断连

在 Android 16 隔离模拟器运行 localPlatformDebug。应用源码不加验收入口，不写入登录态。隔离服务注册临时账号，使用应用账号密码页登录、设置昵称，从「我 → 工作空间」打开 Network recovery。测试前通过服务端建立项目、配对节点并指派首轮任务。节点为真实 Weey Agent，执行器为 Codex ACP。

1. [首轮 READY](evidence/workspace-login/ready.png) 后，从 [AIComposer 输入框](evidence/workspace-login/draft.png) 提交一次等待 30 秒后回复 DONE89 的指令，页面进入[工作中](evidence/workspace-login/running.png)。
2. 00:11:30 撤销该模拟器的 HTTP 和 IM 反向端口并重连 ADB，核对转发列表为空，19880 拒绝连接。此时服务端继续运行。00:12:16 节点账本与服务端均为 succeeded，页面仍显示[连接中断及工作中](evidence/workspace-login/offlineDone.png)。
3. 00:12:23 恢复 HTTP、IM 端口，00:12:39 已显示 [DONE89 和评审入口](evidence/workspace-login/recovered.png)。进程始终为 5051，无重新登录、重新打开页面、点击刷新或重发。时间线恰好两次指令、两次执行，节点与服务端均无第三次执行。

该用例覆盖正式登录后应用到服务端的断连，不包含手机物理切网、节点断电或项目人工验收。第二轮使用键盘输入，建议芯片续跑仍以上一节为准。

### 12 月 30 日 · 小米 13 实体 Wi-Fi 断连与建议芯片续跑

独立 localPlatformDebug 使用隔离服务，按手机 IP 限制局域网转发，未使用 adb reverse。临时账号在正式登录页输入账号密码，经「我 → 工作空间」进入任务。首轮通过服务端指派并在成功后调用暂停接口。节点使用 Weey Agent 与真实 Codex ACP，执行目录独立。

1. [暂停页](evidence/workspace-wifi/paused.png)选择「总结进度」，[草稿填入且光标位于末尾](evidence/workspace-wifi/filled.png)。节点和服务端仍只有首轮记录，未自动发送。
2. 点击发送一次，确认第二轮 running。00:43:19 关闭手机 Wi-Fi，系统报告无默认网络，局域网服务不可达，[页面显示断连及工作中](evidence/workspace-wifi/disconnected.png)。
3. 离线时节点 SQLite 和服务端均已确认第二轮 succeeded。00:43:53 开启 Wi-Fi，重新获得默认网络。00:44:03 同一进程 26364 [显示最终回复](evidence/workspace-wifi/terminal.png)。无需点刷新，时间线只有两条指令和两轮执行。

手机无 SIM，覆盖同一 Wi-Fi 断开和重连。跨热点、蜂窝网络、节点断电与审批中断仍需独立验证。
