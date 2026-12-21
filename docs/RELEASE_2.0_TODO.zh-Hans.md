# GearUI 2.0 统一迭代 TODO

[1.1 稳定版](./RELEASE_1.1_TODO.zh-Hans.md)之后直接进入 2.0。运行时、实时列表、AI 组件、质量工程和开发工具共同设计、共同验收。以下阶段均为 2.0 内部里程碑，不安排 1.2–1.5 功能版本。

## 首要目标 · 一套交互全端可用

- [ ] **跨设备连续性。** 共享业务状态、导航意图和交互语义。按窗口可用空间、折痕、铰链和输入方式适配单栏、双栏、双屏与可调整桌面窗口。覆盖 Android 手机与折叠屏、iPhone、iPad 分屏、macOS、Windows PC、Web 和 HarmonyOS。逐端列出原生宿主、Web 宿主、上游缺口和实测支持等级。
- [ ] **切换验收。** 同一示例从列表进入详情，输入草稿，切换单屏与双屏、旋转、拖动分屏、外接显示器和缩放窗口。检查选中项、草稿、滚动锚点、焦点、返回栈与浮层归属。覆盖触控、鼠标、触控板、键盘快捷键和读屏。
- [ ] **对标最新 Flutter stable。** 立项及 RC 时按 [SDK 归档](https://docs.flutter.dev/install/archive) 锁定当时最新稳定版及提交，参考[自适应设计指南](https://docs.flutter.dev/ui/adaptive-responsive/best-practices)。用相同数据、设备、Release 模式和下列三个场景，比较切换丢状态次数、首个可交互帧、P95 帧耗时、内存、平台专用代码与接入步骤。公开可复跑样例、差距、补齐计划和未支持项。
- [ ] **代码规范与评审。** 在 A1 前盘点公开 API、命名、模块依赖、线程与取消、异常处理、无障碍和测试可读性。组件直接使用 Timeline 等领域名。对照 Flutter 与 Compose 同类 API 给出正反例。将格式化、静态分析、依赖边界、API 差异和示例编译接入 CI，新增违规清零，存量逐模块清理，例外附原因和移除条件。

## 自适应专项 · A1 到 C 的验收清单

按 [GearUI 自适应 Spec](./ADAPTIVE_SPEC_2.0.zh-Hans.md) 编号验收。每次勾选附复跑入口、版本、结果与未覆盖范围。设计稿、算法、渲染、实机分别记录。

### D0 · 预研

- [x] 形成 Spec 0.1，列出 KMP / Compose、Flutter、React 的取舍、尺寸策略、输入映射、生命周期和 V1–V6 验收条件。
- [x] 锁定 Flutter stable 3.50.3。用[相同 11 组几何数据](../research/v2/README.md)验证 KMP JVM、Flutter Widget 与 React Chromium，KMP JS 编译通过。两个 UI 原型另验草稿往返。
- [ ] 以相同夹具完成 Kuikly Compose 实际渲染，比较各栏 bounds、草稿、选区和焦点。附截图和结构化失败差异。
- [ ] 原生桌面分别在 macOS、Windows 验证窗口创建、中文输入、焦点、辅助技术、分发与许可，给出后端选择及维护成本。单独维护 Web 支持表。

### 首批实现与分项验证 · 2026-12-21

- [x] [AdaptiveScaffold](../gearui-kit/src/commonMain/kotlin/com/gearui/components/scaffold/AdaptiveScaffold.kt) 实现会话模板的单栏、双栏、资料停靠与覆盖模式。[AdaptiveScaffoldTest](../gearui-kit/src/commonTest/kotlin/com/gearui/AdaptiveScaffoldTest.kt) 验证 720、1040 两侧 ±1 往返 100 次的纯决策，真实渲染次数另计。
- [x] [GearWindow](../gearui-kit/src/commonMain/kotlin/com/gearui/runtime/GearRuntime.kt) 为每次挂载提供运行时、尺寸与协程作用域。迁移 ListScroll 与 SwipeCell。双实例单测检查滚动计数互不影响，取消后的迟到尺寸被丢弃。
- [x] Android 好友单聊返回测试 AdaptiveChatTest 通过。系统返回、提交侧滑与程序返回各先关闭本路由资料，第二次允许离开，保留另一路由与搜索锚点。
- [x] Android 模拟器使用 privchat-app `f9f29407`、privchat-ui `f7a042f` 和合成单聊数据。按 App 的 `scripts/verification/adaptive-chat.md` 复跑 390 → 800 → 1100 → 800 → 390 三轮。详情宽度 390 / 480 / 460 / 480 / 390，列表与资料各 320。仅一次挂载和一次加载。上翻后首项索引 26、偏移 1px 保持不变。覆盖期间硬件注入未改写草稿。此项只验收等高消息容器切换。
- [x] 回归通过。Kit Android Debug / Release 各 415、JS 浏览器与 iOS 模拟器各 414，apiCheck、lintDebug、23 项脚本检查通过。App DevDebug 常规包构建通过，Android Debug / Release 下共享层各 829、UI 各 296。未在其他平台运行 PrivChat 三栏页面。
- [x] Android 资料覆盖期间的 IME 回归。privchat-app `7557e22b` 的 `scripts/verification/android-window-ime.sh` 在 Android 16 模拟器通过。首次显示 → 注入 zzz 后隐藏 → 关闭资料后隐藏 → 再点显示。草稿匹配，阅读索引 26、偏移 22px 保持不变。
- [x] 变高文本列表。privchat-ui `fb5481b` 按窗口、频道、消息键和条内偏移保存位置，单测覆盖同频道隔离和锚点删除。Android 16 的 `adaptive-history.patch` 首次载入 10000 条消息，前插 100 条后消息 5131 的下标 5030 → 5130。第二窗口复用缓存时消息 5031 的下标保持 5030。两轮都是偏移 9 px，插入前后漂移 0 px。每轮继续采样 15 秒，栏数往返时键不变且偏移误差 ≤ 2 px。
- [x] Android 16 真实 MessagePage 异步缩略图。用 `adaptive-images.patch` 延迟三批交付本地文件，`android-image-display.sh` 核验 240 条图片消息中锚点 221。首屏行高 208 → 185 px，虚拟外屏 312 → 278 px，三批内每轮键与偏移稳定。下载与解密不在此用例内。
- [x] Android 单任务虚拟显示器往返。1400×1000 / 160 dpi → 1200×800 / 240 dpi → 原显示器。同进程同任务，Activity 两次重建均从窗口记录恢复，偏移 9 → 14 → 9 px。测试固定进入同一会话，未覆盖生产路由栈恢复。
- [x] Android 16 模拟器同一任务迁移。用 App 的 `adaptive-recovery.patch` 与 `android-chat-recovery.sh` 在真实 Navigator 和 MessagePage 上验证 1400×1000 / 160 dpi → 2100×1500 / 240 dpi → 主屏。两次重建均恢复标签 1、第二个会话 1000、资料页、编辑后草稿、反向选区 14 → 13 和键盘焦点。系统输入法与编辑器选区一致。
- [x] 同一验收包进入后台后终止进程，重新聚焦任务 51，PID 4446 → 4674，ActivityRecord 保持不变。核对全部上述字段和栈顶，返回依次收起键盘、关闭资料、返回标签 1。使用合成数据，不依赖实际登录。
- [x] 恢复专项回归。App `73b005f3` 正常 DevDebug 打包通过，App 与 UI `70a0e0d` 的 Android Debug / Release 各 835 / 300 项通过，覆盖不同账号、已切换页面、频道类型不匹配、同频道不同窗口、再次重建。
- [x] GearUI `db40aba` 提供独立的根至栈顶路由列表。API 检查通过，Kit Android Debug / Release 各 421 项通过。
- [x] 同进程独立 Android 任务移交。按 `android-window-transfer.sh` 运行，任务 57 → 58，PID 3490。目标激活后再挂载编辑器，恢复原标签、会话 1000、资料、草稿和 14 → 13 反向选区，输入 z 精确替换原选区，源退回原标签。使用合成数据。
- [x] v2 聊天快照回归。任务 59 跨虚拟显示器往返并后台重建进程，PID 3695 → 3903。恢复草稿、选区、焦点、会话和资料页，三级返回通过。
- [x] 会话代次和允许路径的单测。相同 UID 新代次拒绝旧快照，旧窗口退出不清理新会话，旧草稿变动撤销移交。覆盖全局和会话内搜索、聊天设置、应用设置及四个子页。App Android DevDebug 构建通过，Debug / Release 各 842 项通过。
- [x] 原生宿主局部验收。iPad 模拟器 Swift 双场景焦点探针通过。OHOS `ohos-window-insets.mjs` 验证同一 WindowStage 重挂载和重复 ID 的不同窗口不串用槽，使用宿主替身。公共层测试覆盖旧宿主迟到销毁。
- [x] App `82b64d13` 的 `android-navigation-recovery.sh`。Android 16 模拟器任务 60 复原全局搜索，任务 61 复原设置 → 外观并逐级返回，任务 62 在解码前轮换代次，确认旧 Bundle 存在且被拒绝。均验证原 Activity 记录与新 PID。使用真实 Navigator、空白页面和合成账号。
- [x] 本轮原生构建。PrivChat `compileKotlinIosSimulatorArm64` 通过，OpenHarmony 26.0.0.38 完整未签名 Debug HAP 通过包校验，SHA-256 `e37d3d53127d521e90074fd148e7af296670b3d8e0f8754f2f4005c93ea752e7`。
- [x] App `7d42d667` 在 Android 专用模拟器执行 `android-account-isolation.sh`。本地服务实际注册 A、退出、重登 A，换 B 注册、退出、重登 B。验证 SDK 当前用户、同 UID 旧代次失效、跨 UID 即使代次匹配也拒绝恢复。UI `89c7666` 验证同频道草稿和回复引用隔离。
- [x] `android-navigation-recovery.sh` 改用实际业务页面。任务 66 全局搜索、67 设置 → 外观通过进程重建和逐级返回，68 拒绝失效 Bundle。验收用合成账号，搜索词不保存。
- [x] 原生快照编解码、一次性消费和代次测试。Android App Debug / Release 各 846 项，UI 各 301 项，全部通过。OHOS 宿主替身验证仅系统恢复可接收合法 UUID，普通启动和畸形参数无法复用槽。
- [x] App `7d42d667` 的 `ios-window-recovery.sh`。iPad 模拟器使用合成账号，场景 A 移交设置 → 外观后回到根，场景 B 接收标签 2 与原路径。后台终止后 PID 82167 → 82298，钥匙串可读、目标场景槽匹配、未重新预置路径，截图确认外观页。
- [x] 启用恢复回调后，OpenHarmony 26.0.0.38 未签名 Debug HAP 构建与包校验通过，SHA-256 `ee90dce408bebf2c95bb0cc518f3f587fafe2944d8d64fb7de5a4e1bfb01e578`。未连接设备。
- [x] App `7c8a4c30`。修复 Android 次窗口重新应用清单默认环境导致的重登失败。正式 DevDebug 和 `compileKotlinIosSimulatorArm64` 构建通过，App Debug / Release 各 848 项，UI 各 301 项通过。覆盖对端迟到退出和切号后下一帧前的失效判定。
- [x] App 验收脚本 `d7508d89` 使用 Android 本地服务与真实 SDK，PID 6295。任务 86 退出后激活 85，验证旧路由、账号、编辑器记录、移交引用清空。同账号重登后旧代次仍失效。任务 87 在移交已发出、目标未激活时退出，确认移交立即失效，85 回到根页。
- [x] 同一轮注册并重登 B，同频道不继承 A 的草稿和回复。任务 88 向 85 移交设置 → 隐私，核对 B 的路径和服务端读取结果，截图确认开关已加载。85 退出后再次激活 88，确认对端清理。
- [x] App `d7508d89` 的 `android-navigation-recovery.sh` 在最终验收包完成八组跨进程测试。任务 90 会话内搜索、91 聊天设置均恢复频道 1000 并返回消息页。92 通知、93 隐私、94 关于、95 全局搜索、96 设置 → 外观均核对标签、挂载、原任务、新 PID 和逐级返回。97 拒绝代次失效的旧 Bundle。页面重建用合成账号，隐私页离线时显示重试，联网读取由上述 B 账号移交用例单独验证。
- [x] Android 16 独立 DevDebug 包，App `9551c570`、验收脚本 `65bdf830`。无入口补丁，通过本地 BUILTIN 服务的实际注册和登录表单创建 A/B、互加好友、退出和双向换号。修复主动退出 RPC 早于本地清理引发的过期弹窗，复测 B → A、A → B 未误弹。
- [x] 任务 104 的真实私聊，PID 5320 → 5551。重建后键盘仍显示，反向选区 14 → 13，直接输入 z 后 WindowDraftabc 变为 WindowDraftabz。启动通知引导推迟到根页。任务 105 从 A 换 B，重新激活旧任务 104，PID 5551 → 5759。首页和“我”页属于 B，同一私聊输入框为空，键盘关闭，无 A 的选区或草稿。B 再次执行编辑器脚本，PID 5759 → 5940，通过。
- [x] B 修改“隐藏消息预览”和“允许通过群聊添加我”，PID 5940 → 6154 后通知页和两项修改均保留。仅核对应用内设置，未验实际推送投递。
- [x] 任务 106，PID 6482 → 6659。全局搜索 → 私聊 → 会话内搜索，重建后搜索词为空，重新输入命中本地服务测试消息，逐级返回至首页。好友资料 → 私聊，PID 6659 → 6857，反向选区替换通过，逐级返回好友资料、联系人标签。常规 DevDebug 构建成功，App 和 UI 的 Android Debug / Release 各 850 和 301 项通过。
- [x] Android 16 模拟器，隔离服务 BUILTIN 真账号从实际表单注册。设置页从任务 A 移到 B，B 发起反向移交后在 A 激活前退出，两端均回登录页，同账号重登不回放旧请求。代次切换时立即解除双向引用，覆盖两窗口均未重组的单测。App 与 UI 的 Debug、Release 分别通过 851 + 301 项，共 2,304 项。
- [x] Android 16 模拟器最近任务隐私。用 android-handoff-logout.sh 复跑并人工核对两张任务卡均为空白、前台可截图、移交及退出页正确。
- [ ] API 32 及以下截图与投屏兼容性、厂商最近任务真机验证。
- [x] iPad 模拟器真实 SDK 账号双场景移交与进程重建。privchat-app 8a075a8e、d4534d27，android-account-isolation.sh --ipad。临时服务仅注册一次，源回根页，目标收到设置 → 外观及标签 2。PID 17975 → 18190，Keychain 读取成功，目标窗口标识一致，无页面预置恢复，前后截图一致。测试服务配置只写入临时签名包，系统重建场景时不能依赖首次启动的环境变量。
- [x] iPad 模拟器 BUILTIN 注册与同账号重登。privchat-app af0c9910，IOS_SESSION=1，通过正式表单状态和按钮回调执行校验、认证与同步。隔离服务仅注册一个账号，未替换应用根节点。
- [x] iOS 冷启动在线鉴权。两轮 PID 35752 → 35892、41876 → 42048。新进程达到 SYNC_READY，服务端在旧进程结束后再次验证原账号令牌并完成连接。重登独立复核。日志校验反例覆盖过期证据、错误账号、混合账号、顺序错误和未完成连接。
- [x] iOS 设置页移交途中退出。确认源、目标均有待处理请求，目标接收前退出，两端立即撤销，随后均处于登录入口。源窗口同账号重登回到根页，目标仍在登录入口，无旧设置页回放。
- [x] iPad 模拟器 XCUITest，无登录回调或应用探针注入。privchat-app 4fe7fda7、f4887e54，IOS_UI=1。系统输入框、按钮和软键盘注册 A，重启后在原场景恢复隐私设置。⌘N 打开独立场景，退出 A 并注册 B。
- [x] 跨账号旧场景进程重建。再次终止并启动，通过系统窗口菜单重开另一场景，分别核对两个原场景标识和 B 的账号资料，均未回放 A 的隐私路径。退出 B 后用密码重登，两次独立运行均通过（118.550 秒、117.727 秒），每轮服务端确认两个注册账号。
- [ ] 真机输入、硬件键盘及系统授权验收。
- [x] OHOS 已失焦窗口隐藏时再次保存最新路径。ohos-window-insets.mjs 验证独立隐藏回调，OpenHarmony 26.0.0.38 未签名 HAP 构建通过（renderer 2.32.0，SHA-256 前缀 3a457caa506a）。
- [x] iOS / OHOS 共享归档回归。消费或退出写盘失败后清除专用旧记录，重开归档验证旧场景不可用。隐私路径在同账号恢复，跨账号和过期代次拒绝。无后台回调时验证快照重开、重复写入去重和返回根页清除。App Debug 和 Release 各 854 项通过。
- [x] OHOS 主窗口与私有 PeerAbility 双向激活。宿主替身验证失焦拒绝、启动参数无账号和槽标识、两个 Ability 逆序重建。OpenHarmony 26 未签名 HAP 构建通过，校验包内两个 singleton 和导出策略，SHA-256 前缀 964ba1a13943。
- [ ] OHOS 真账号双窗口移交、退出和进程重建，待可用 hdc 目标。
- [ ] PLATFORM 认证和系统推送投递。继续保留真机项目。
- [x] 原生窗口归档回归（privchat-app 5070a8ed）。移交时一次写入两个窗口的变更。冷启动鉴权前读取不消费，旧代次不能移除新账号的记录。App Debug、Release 各 858 项通过，OHOS 宿主替身与 OpenHarmony 26 未签名 HAP 构建通过（SHA-256 前缀 09dd2f37a318）。
- [x] iOS 无注入跨窗口移交（privchat-app 973ca681）。用 IOS_UI=1 IOS_HANDOFF=1 在 iPad 模拟器从第二场景移交设置页，接收后不再打开源窗口即终止进程。重启后仅接收方恢复设置，源窗口回到根页。
- [x] iOS 移交中退出。完整流程用时 203.617 秒，隔离服务端确认 2 个注册账号。在接收方反向发起移交并退出，核对代次变化撤销请求、两窗回到登录页、换账号重启后两个原场景均展示新账号及密码重登。日志须按顺序出现 OFFERED、COMPLETED、OFFERED、REVOKED，且两次发起分属不同进程。
- [ ] OHOS 完整应用的宿主重建、后台进程恢复及硬件键盘。

#### Android 会话窗口恢复扩展（2.0）

用 Android 16 专用模拟器和合成账号验收。实现见 privchat-ui 79b4cbf、privchat-app ebbcbf1a、ef1677da。复现步骤见 privchat-app 的 scripts/verification/adaptive-chat.md。

- [x] 超长草稿同进程移交。原生编辑器 35,000 个 UTF-16 单元，接收方全文一致，系统输入法获得焦点，反向选区 35000 → 34998。单测另覆盖 66,000 个单元及归档 32,768 / 32,769 边界。
- [x] Android 原生组合文本。用 InputConnection 在批量编辑中替换选区，超过 400 ms 后草稿文件逐字节未变。组词时移交无效，提交后重新发起成功，只有一次有效请求。
- [x] 群资料。会话 → 聊天设置 → 群成员在独立任务间移交。杀进程后恢复接收任务并逐级返回根页。频道不符、账号变化或群列表缺失时拒绝。
- [x] 私聊非好友资料。移交与进程重建均重新解析对端，核对更新后的昵称和已清除的搜索会话标识。离线夹具替代用户查询，实际页面挂载并返回原会话。
- [x] 图片延迟交付。通过本机 HTTP 三批下载，240 条合成图片消息。独立任务移交前后 8 次采样和跨显示器往返 12 次采样均锚定消息 221，行高变化后偏移分别为 9 px 和 9 → 14 → 9 px。
- [x] Android 超限草稿进程重建。接收任务退到后台并终止进程，原任务新 PID 重新读取账号草稿。正文 35,000 个单元、反向选区、焦点和图片锚点均恢复。缺失、同长度内容变化、无效端点均拒绝旧选区。实例状态只添加 32 字节摘要和选区、焦点字段。
- [x] Android 导航回归 10 个场景。两条新增资料路径另验双窗口移交。App Debug / Release 各 863 项、UI 库各 304 项通过。
- [x] 共享恢复代码编译回归。iOS Simulator arm64 Kotlin 编译通过，OpenHarmony 26.0.0.38 未签名 HAP 构建通过（SHA-256 前缀 7e26d8652b19）。

#### Android 隔离服务联调

使用独立验收包、正式 SDK 和临时本地服务，两轮各注册两个账号。登录和页面入口由测试驱动，未使用线上账号。实现见 privchat-app 7c04c16e 和 privchat-sdk-kotlin fa69450，复现见 privchat-app/scripts/verification/android-account-isolation.sh。

- [x] 群成员权限。建群人和入群账号均可在线验证成员身份，退群账号不再通过恢复检查，建群人重登后仍可访问。群成员页移交与重建由上面的离线用例覆盖。
- [x] 私聊非好友资料。SDK 会话列表出现真实频道后发起跨任务移交，接收窗口按会话 ID 在线刷新，核对对端、可见用户名、旧昵称替换和搜索标识清除。随后再次移交隐私页并跨窗口退出。
- [x] 加密附件。发送侧通过 SDK 上传 49,157 字节，接收侧按消息文件 ID 取得下载地址并解密，逐字节核对。隔离存储有 HTTP GET 记录，数据库核对加密对象大小、密钥编号和明密文摘要差异。仅验证本地存储后端。
- [x] Debug 和 Release 各通过 App 866 项、SDK 52 项单测。iOS Simulator arm64 框架同步和 OpenHarmony 26 未签名 HAP 构建通过（SHA-256 前缀 525bb47b9f61）。
- [x] Android 模拟器，隔离服务注册两个非好友账号。接收端按群上下文在线恢复成员资料，丢弃旧昵称及搜索标识。再次发起移交，发送端在请求仍挂起时退群，接收端激活后拒绝旧路径并保持根页。
- [x] Android 同进程双任务，接收账号同步群消息后由 MediaDownloadManager 发起下载。移交后接收窗口核对同一消息由 Downloading 变为 Done。回环服务发出 128 字节后阻塞，接收端恢复资料才放行，检查单次 GET 和解密后 49,157 字节内容。
- [x] OHOS 宿主快捷键回归。用两个窗口替身执行 Index.ets 的按键回调，验证失焦及已解绑窗口不发起移交，只有当前焦点窗口可发空载荷事件。
- [x] Android 离线群内非好友资料。跨任务移交后终止进程，恢复同一任务并逐级返回群成员、聊天设置、聊天和根页。
- [x] App ee330f62 回归。Debug、Release 各 872 项通过，新增鉴权等待、超时、短暂失焦、权限撤销及账号切换覆盖。Android 三组资料页及双账号流程通过。iOS arm64 已重新同步无探针框架。OHOS 6 组宿主回归与 OpenHarmony 26 未签名 HAP 构建通过（SHA-256 前缀 c3b72bb2142c），不代表设备交互通过。
- [x] Android 模拟器真实 SDK 账号，群内非好友与私聊非好友分别移交至接收任务后杀进程。最终验收包任务 76（8821 → 9061）、任务 80（9205 → 9525）均从系统保存状态进入正式应用，在线鉴权后重新挂载原账号、原目标的资料。
- [x] Android 私聊资料返回压力回归。每次同时核对页面挂载、当前完整路径、转场结束和无待确认返回，连续 5 轮跨任务移交、杀进程重建与逐级返回通过（任务 56、58、60、62、64）。历史超时未稳定复现，不能据此判定已排除所有设备端卡顿。
- [ ] iOS 和 OHOS 真实账号资料页杀进程重建、生产对象存储及第三方中文输入法候选窗。
- [x] iPad 模拟器无注入回归（App 1957229e）。完整应用双场景移交设置页、进程重建、反向移交期间登出、跨账号隔离与同账号重登通过。日志核对首次完成、反向请求因退出撤销。此项不覆盖群或附件业务。
- [x] iPad 模拟器双场景群资料专项。隔离服务注册两账号，移交群内非好友资料时附件仍在下载，恢复后放行并校验完整字节和单次 GET。第二次请求挂起时退群，接收场景保持根页。进程 48260 记录 OFFERED → COMPLETED、OFFERED → CANCELLED。验收包驱动导航和 UIKit 场景，两次使用临时输入框获取原生焦点。
- [ ] iOS 正式界面无辅助焦点切换复验群资料、附件和退群。
- [ ] OHOS 完整应用重复群内非好友资料、移交期间退群和附件下载中移交的交互验收。
- [ ] 窗口移屏、平台分屏、铰链和跨窗口审批仍按后续门禁验收。

### D1 · A1 契约评审后进入 A3

- [ ] 固化 WindowSnapshot、PanePolicy、LayoutPlan、Intent 的兼容性与线程约束。模拟两窗口不同 DPI，销毁后旧代次事件不得写入。
- [ ] 实现 G1–G3，覆盖零尺寸、非整数比例、嵌套安全区、浮动 IME、横纵铰链和无能力降级，逐例核对可用矩形。
- [ ] 实现 G4–G5 与 V1，补齐三栏、底栏、导航轨和侧栏，临界值 ±1 往返 100 次。嵌入区缩放无需改变浏览器窗口。
- [ ] 用 PrivChat 搜索、会话列表、消息、资料页跑 V2，确认同一套槽和 Intent，无机型分叉，旋转、分屏和跨显示器不丢阅读位置。
- [ ] 将表单、工具栏、弹窗、图片网格纳入 Sample，覆盖长文案、200% 字号、RTL、最小窗口和高对比。提供可复制的布局示例。

### D2 · B1–B4 集成后进入 C

- [ ] 按 B1–B3 行为契约回放 V3–V5，覆盖触摸切外接键鼠、中文组合输入、浏览器后退、模态与手势竞争。逐端核对事件次数及无障碍树。
- [ ] 对 iPhone、iPad 分屏与台前调度、Android 折叠与双屏、OHOS、PC Web 分别建档。区分模拟窗口、物理屏幕、原生桌面与浏览器，缺项明确标为未验证。
- [ ] 在 CI 运行几何夹具、状态回放、API 检查与示例编译。加入负例证明能拦截全局屏宽依赖、同一事件重复提交和隐藏栏仍可聚焦。
- [ ] RC 复核 Flutter 最新 stable，按 V6 在同一设备复跑旧锁定版与新版，比较 1.1、2.0 和 Flutter。报告每个场景的失败、额外适配代码与可复现数据，无法对齐的项目单列。

## 先用三个场景确定跨模块契约

| 场景 | 共同验收结果 |
| --- | --- |
| 从搜索进入消息流，向上翻历史，图片加载时收到流式回复 | 阅读锚点稳定，用户回到底部才恢复跟随，键盘升降不抢滚动 |
| 在 Sheet 中编辑，打开确认框，切后台后侧滑，再强制登出 | 键盘、焦点、手势和返回顺序可预测，草稿受保护，退出后无残留任务 |
| 两个宿主同时运行，Agent 请求审批，用户重试后切换窗口 | 浮层与输入互不干扰，审批只提交一次，迟到结果无效，Inspector 能回放事件 |

## A · 统一设计，先打通一个端到端样例

- [ ] **A1** 明确宿主、页面、浮层、列表项和任务的身份、所有权、取消与恢复规则。确定公开 API、模块依赖方向和 1.1 迁移路径。
- [ ] **A2** 用 PrivChat 与独立 Sample 建立相同场景夹具，冻结记录规模、更新频率、设备、测量口径和 1.1 对照结果。标出 Kuikly 上游限制与降级方式。
- [ ] **A3** 先跑通“流式回复 → 上翻历史 → 键盘输入 → 审批 → 返回恢复”，让运行时、列表、AI 和诊断工具共享事件标识。通过后再扩展各模块。

## B · 同步推进，按场景集成

### B1 · 多宿主运行时

- [x] 框架窗口作用域。OverlayManager 事件、RuntimeInsetsBridge 边距、ListScroll 与 LastActivated 改为按所在窗口或其浮层宿主持有。[WindowIsolationTest](../gearui-kit/src/commonTest/kotlin/com/gearui/WindowIsolationTest.kt) 四项通过，覆盖返回、外部点击、滚动、导航、旧宿主解绑、边距清理与焦点目标单次领取。
- [x] Android 双宿主。privchat-app `7557e22b` 的 android-windows.patch 同时挂载两套窗口，注入不同边距与键盘高度，卸载左侧后过期返回不影响右侧。主显示器和 1200×800 虚拟显示器各一个 Activity，同进程两个任务均为 Resumed，均输出 WindowCheck PASS。
- [x] 本轮回归。Kit Android Debug / Release 各 419，Web 和 iOS 模拟器各 418，API、Lint 和 23 个 CI 脚本通过。PrivChat 共享层 Debug / Release 各 830，UI 各 296，常规 DevDebug APK 构建成功。
- [x] 失焦窗口延迟归还浮层焦点，路由换代和解绑取消旧请求。Kit Android Debug / Release 各 420 项，JS 与 iOS 模拟器各 419 项通过。API、Lint 和 23 项脚本检查通过。
- [x] Android 16 模拟器原生双任务。privchat-app 的 `android-task-focus.sh` 在同一进程的两个 Activity 分别唤起键盘并输入，第二个任务关闭后系统焦点回到第一个窗口。两个窗口依次前台运行。
- [x] iPad Pro 11 模拟器 Swift 宿主探针。两个 UIKit 场景分别注册独立 ID，观察到 A 获焦、A 失焦、B 获焦。使用替身页面与回调记录器。PrivChat Kotlin 的 iosSimulatorArm64 编译另行通过。
- [x] OpenHarmony 26 编译检查。PrivChat 按 UIAbility 主窗口读取键盘避让区并通过本页面发送。通过 `scripts/verification/openharmony-app.sh` 构建实际 App，Kotlin/Native、ArkTS、未签名 Debug HAP 通过。已校验包名、字节码、arm64 库、CRC 和本地 libshared.so 一致性，包内无 .ets 源码。
- [x] Android 常规 DevDebug 构建通过。App Debug / Release 各 831 项，UI 各 298 项通过，包含 OHOS 平台地址解析回归。
- [x] OHOS ArkTS 回调级双窗口验证。运行 App 的 `ohos-window-insets.mjs`，在生产监听方法中注入两个独立 UIAbility 窗口替身，验证按窗口换算、焦点交错、隐藏后事件丢弃和销毁后另一窗口仍可更新。
- [x] OpenHarmony 26.0.0.38 完整 App Debug 未签名 HAP 构建与包校验通过。App `74fe5bfa`、UI `98972e9`，SHA-256 `36beddb966d4dee0dd7309369a83083c4cfd590fbc3e88f13db3fbd257ec5b6e`。
- [x] iPad Pro 11 模拟器完整 PrivChat Debug 登录页。用 `ios-app-scenes.sh` 让两个真实 KRTextFieldView 按 A → B → 关闭 B → A 交接，逐事件核对桥接值，同屏没有双焦点，失焦高度为零，A 恢复键盘。验收包使用独立 ID，关闭 Pulse 启动检查和地图提供方。
- [x] Android DevDebug 构建和单测回归。App Debug / Release 各 832 项，UI 各 299 项，覆盖重建后旧代次写入、密度换算和 OHOS 双页面回调隔离。
- [ ] 跨系统宿主验收。保留同时可见的分屏输入、iOS 登录后业务场景与浮动键盘、OHOS 两窗口独立边距实测、物理屏幕迁移、读屏实听。
- [ ] 统一导航、手势、浮层、键盘、焦点和生命周期的决策顺序。验证父子浮层、横滑删除与返回冲突、旋转、分屏、后台恢复和强制登出。
- [ ] 明确返回、外部点击、滚动、超时和锚点卸载的事件目标，为取消、拦截和焦点恢复提供可追踪原因。

### B2 · Timeline 实时列表

- [ ] 基于现有 [Timeline](../gearui-kit/src/commonMain/kotlin/com/gearui/components/timeline/Timeline.kt) 评审兼容重载和迁移方案，保留静态时间轴用法。从 PrivChat 提炼稳定 Key、双向分页、可见位置保持、动态高度缓存与失效、图片加载补偿、跳转高亮和位置恢复。消息权限、未读业务规则留给应用。
- [ ] 实现近底跟随、主动上滑暂停、回底恢复，协调流式更新、输入区伸缩与键盘。与 B1 共用手势和窗口信息。
- [ ] 在中端 Android 设备上验证 10,000 条混合高度记录、头部插入 100 条后锚点偏移 ≤ 2dp、滚动掉帧率 < 3%。分别记录 iOS、Web、OHOS 结果与长时内存曲线。

### B3 · 可选 AI 组件

- [ ] 建立可选 gearui-ai 模块，保证基础库可独立使用。实现 StreamingText、StreamingMarkdown 增量更新，验证长文本、代码块、表格和局部重组成本。
- [ ] 复用 AgentTrace，补齐 ThinkingIndicator、ToolCallCard、ApprovalCard、ArtifactPreview、AgentTimeline。覆盖并行执行、审批、取消、失败重试、恢复与过期结果。
- [ ] 建设 AIComposer、SuggestionBar，覆盖附件、引用、多模态输入、键盘和读屏。用 B2 验证用户阅读历史时内容持续增长。

### B4 · 质量工程与开发工具

- [ ] 建立可重放的状态机随机测试，每晚至少 10 万次状态转换。保存失败种子和最小操作序列，检查页面栈、资源释放、交互权和回调次数。
- [ ] 持续采集首帧、可交互时间、P50/P95/P99 帧耗时、重组与布局次数、内存、导航与键盘延迟、各端包体。按设备对比 A2 基线，在 CI 报告回退。
- [ ] 开发 Inspector，展示组件树、布局、Token、重组、导航与浮层栈、手势归属、键盘、安全区和页面任务。可直接打开失败用例的回放记录。
- [ ] 建设 CLI 的 doctor、init、preview、inspect、benchmark、verify 命令。让 MCP 与现有 Skill 共用版本化组件清单、参数类型、设计 Token、示例、平台限制与验收命令。用生成样例编译验证 API 正确性。

## C · 统一放行

- [ ] 在 Android 中低端及 60/120Hz 设备、iOS 真机、Web Chrome/Safari、HarmonyOS 真机复跑三个场景。记录触摸、键盘、读屏、输入法和性能差异。
- [ ] 让 PrivChat 从 1.1 制品迁移到 2.0 候选制品，独立 Sample 同时验证核心库及可选模块。提供 API 差异、迁移示例、兼容期和回退步骤。
- [ ] 发布同一候选提交的质量报告，列出各端实测指标、上游限制和支持范围。跨设备切换、Flutter 对照报告、代码规范门禁和所有工作流通过联合验收后发布 2.0。
