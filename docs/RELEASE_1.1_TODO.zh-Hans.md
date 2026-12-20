# GearUI 1.1 稳定性专项 TODO

**发布顺序为 1.1 → [2.0](./RELEASE_2.0_TODO.zh-Hans.md)。** 1.1 收敛已有能力，修复缺陷、补回归测试、验证升级兼容性。发布后 1.1.x 只维护缺陷和兼容性。新增能力统一进入 2.0。

## 功能冻结 · 2026-12-21

- [x] 冻结 1.1 功能范围。运行时代码基线为 `da2909b`，仅接受阻断缺陷修复、兼容修复、验证与文档。每次修复附失败复现、回归结果和受影响平台。2.0 实验与发布构建隔离。
- [x] [冻结基线自动复验](./QUALITY_STATUS.zh-Hans.md#freeze-11)通过。真机结果与最终发布判定仍待补齐。

评审基线为 `a25f83c`。已有 Android 单测 394 项、Python 测试 149 项通过。复现 S1–S3 的用例已纳入 commonTest。[旧 beta 验收](./QUALITY_STATUS.zh-Hans.md) 对应另一提交。勾选时附修复提交、测试或设备记录，候选版按同一提交复验。

## 验收记录

修复提交 `3225800`、`48e4c3a`，详见[开发验证记录](./QUALITY_STATUS.zh-Hans.md)。以下为开发分支验证，候选版仍需按 R1–R5 复验。Android 单测 406/406，iOS 模拟器原生测试 405/405，均无跳过。复跑命令为 `./gradlew :gearui-kit:testDebugUnitTest` 和 `bash scripts/ios_native_tests.sh`。

- [x] S1 单测 `swipePending`、`swipeChecksOnceOnlyAtCommit`。PrivChat 隔离副本的 `ProjectUIStateTest` 17/17，覆盖 ProjectEdit 的所有 PopReason 与草稿。因 `WorkspaceLabelsTest.kt:63` 引用了已不存在的 unlimited，仅在临时副本排除该文件后运行，已还原。`c0908a4` 在 PrivChat 项目编辑页用只读测试数据实测短滑、长滑、弹窗期间按键、继续编辑、放弃和无修改返回。Android Sample `dirty_editor` 6/6。未覆盖线上登录和保存。
- [x] S2 单测 `backOneLayer`、`manualOverlayBlocksBackToSheet`、`backUsesVisualOrderEvenWhenASheetMountsLater`。Android 模拟器 `interactions.py android <serial> --only navigation_picker,dialog,picker,actionsheet,bottomsheet` 20/20，覆盖键盘优先。`dialogReturnsFocusOnlyToItsExposedParent` 验证焦点归属，Chrome 实测连续两次独立 Escape，依次回到面板按钮和页面入口，确认框与面板各关闭一次。读屏实听另见 R4。
- [x] S3 `deniedPopKeepsOverlay`、`routeChangesDismissOnlyOnCommit`、`aLateConfirmationDoesNotPopSomeOtherPage`。
- [x] S4 Android 模拟器 `interactions.py android <serial> --only dirty_editor` 6/6，iPhone 17 模拟器 `SampleAccessibilityAuditTests.testDirtyEditor`。main → dirty_editor，输入 abc 唤起键盘，确认框出现时收起键盘，继续编辑后可重新聚焦并输入至 abcd，放弃后回 main，移除 dirty_editor#1 一次。
- [x] S5 `retainedWorkUsesHostDispatcherAndOutlivesHiddenTab` 验证宿主调度、独立 Job、失败隔离、取消、迟到任务与逆序关闭。
- [x] S6 `repeatedNavigationAndOverlaysReleaseEveryInstance` 各 10,000 次。历史去重集合已移除。
- [x] S7 `resetDuringExitDoesNotClearTheNextPush`、`detachBeforeFirstFrameSettlesOnlyCommittedExits` 覆盖重复返回、重置、迟到清理和首帧前卸载。Android 与 iOS Sample 均实测切后台再恢复，草稿保留，返回可用。
- [x] R1 API 快照、Token、组件规范、架构守卫、149 项 Python 测试通过。lint 9.5.3 能读取 Kotlin 2.4 元数据，0 错误、4 条版本更新警告。iOS 资源守卫已改读 sample.podspec，缺失时失败。
- [x] R1/R3 Web。Chrome 156 单测 405/405，开发包与生产业务包通过 [编辑与嵌套返回](../scripts/acceptance/web_interactions.mjs)，开发包另通过 ComboBox、Select、Popover 缩放与滚动验收。独立应用须按 [Web 接入说明](../sample/jsApp/README.zh-Hans.md) 配置最终链接模块。
- [x] R2 `1.1.0-local.2` 已在隔离 Maven 仓库生成，Android dependencyInsight、KSP、assembleDevDebug、安装与登录页冷启动通过。iOS Pod 安装、arm64 模拟器框架链接、Xcode 整包与独立模拟器启动均通过（地图模式 none）。
- [x] R2 KuiklyUI 2.33.1 无障碍补丁测试 6 项、31 个断言通过，显式设置 `KUIKLY_TEST_VERSION=2.33.1`。
- [x] R4 Android 模拟器 benchmark 采集脚本已跑通，包含启动、主题、滚动帧间隔和 PSS。此结果只验脚本，仍需真机同条件对照。
- [x] R4 Android 无障碍树。Android 16 arm64 模拟器，`ddc92f7` benchmark，`python3 scripts/acceptance/interactions.py android <serial> --only dirty_editor` 10/10。压缩树中确认框标题和两个操作各出现一次，后台编辑器隐藏，取消后草稿和返回按钮恢复。
- [x] R4 iOS 无障碍树。iPhone 17 / iOS 27.2 模拟器，XCUITest `testDirtyEditor` 验证确认框标题和操作、后台输入框和触发按钮隔离、取消恢复、继续编辑、重新激活及放弃返回。
- [x] R4 Android 同机 benchmark 采集。5 次 TTID、3 次内容首帧、20 次主题切换、5 秒滚动及 PSS 已[归档](./RELEASE_1.1_R4.json)。内容首帧和滚动超预算，TTID 中位数升高，留待真机复核。
- [x] R4 iOS 模拟器 Release 同机采集。5 次冷启动、20 次切换、5 秒滚动及宿主 RSS 均有记录。首页内容中位数 3,150 ms 超出目标，详见[质量记录](./QUALITY_STATUS.zh-Hans.md)。
- [x] R4 列表与首页优化。`64ef0dd` 复用同一 App 内的图标路径，去掉全宽行的缩放动画、默认列表的分隔线监听和重复按压计时。Android 单测 408/408、iOS 407/407、Chrome 407/407、apiCheck 及 25 项脚本守卫通过。
- [x] R4 Android 按压回归。`python3 scripts/acceptance/android_row_press.py <serial>` 实测高亮覆盖按下行与两侧分隔线，相邻行不变。选择器、对话框和草稿编辑 25/25。
- [x] R4 iOS Release 交互复测。编辑页、底栏选择器均通过，选择器在清理旧进程后单独复跑。
- [x] R4 Android 同机复测。启动按进程配对，滚动校验可见联系人行号，记录 gfxinfo 分类。`64ef0dd` 内容首帧 1,614 ms、卡顿率 43.79%，均超预算。P95 增至 113 ms，性能达标仍开放。
- [x] R4 iOS 模拟器独立启动。simctl 启动后 XCTest 附加，校验原 PID。两版各 3 次，内容首帧中位数 629 → 628 ms。[双端复测数据](./RELEASE_1.1_R4_FOLLOWUP.json)。
- [x] R4 Android P95 分段排查。原 APK 按旧、新、新、旧复跑，四轮均前进 64 行，未稳定复现 97 → 113 ms 的升幅。96 个尾部帧里 85 个以 SwapBuffers 至帧完成为最长阶段。[分段数据](./RELEASE_1.1_R4_ANDROID.json)。
- [x] R4 Android 启动。`7beb1f1` 的 release AAR 内 26 条 Baseline Profile 规则与源码一致，Sample 以 speed-profile 安装。相同 DEX 交叉测试每版 10 次冷启动，Activity 首帧中位数 430.5 → 362.5 ms。
- [x] R4 Android 持续滑动复测。两轮均核对位移和 ART 状态，原包与加入规则后 P95 分别为 31 → 18 ms、81 → 26 ms。反序原包受宿主负载干扰，固定手势未证实滚动收益。[完整对照](./QUALITY_STATUS.zh-Hans.md)。
- [x] R4 Android 模拟器系统跟踪。`b2d1bfa` 关联 8 轮 1,843 帧，分离缓冲区阻塞、RenderThread 执行与调度、SurfaceFlinger 超期。[复测数据](./RELEASE_1.1_R4_SCROLL.json)。
- [x] R4 List 空转。`44ff485` 仅在有浮层随滚动关闭时订阅位置。Android、iOS 模拟器、Chrome 测试验证下拉浮层关闭后停止读取。新包有一轮应用 P95 升至 47.41 ms，尚未证明滚动改善。
- [x] R4 Android 绘制排查。`498f43e` 统计 Skia 操作与 SF 合成标记。15 轮 3,539 帧，关闭页面表面阴影后每帧凸路径操作从 6 降至 0。仅诊断包关闭阴影。[逐轮数据](./RELEASE_1.1_R4_DRAW.json)。
- [x] R4 Card 与表面绘制。`95f9e30` 复用裁剪、跳过不可见边框并消除重复阴影计算。Card 明暗首屏像素一致，三端单测通过。最终配对应用 P95 合并后 10.423 → 10.274 ms，单轮方向不一致，真机性能仍开放。
- [x] R4 Android 静态阴影九宫格复用。`cfa1d82` 在 Sample 宿主启用，普通宿主默认沿用原画布。模拟器 8 轮 1,881 帧，四对应用 P95 均下降，合并后 10.159 → 9.442 ms。SF 间隔改善不一致。[记录](./RELEASE_1.1_R4_SHADOW.json)。
- [x] R4 阴影内存与像素复核。缓存每宿主 512 KiB，滚动后 PSS 中位数增加 79 KiB。`c387607` 复拍 Card 明暗首屏最大通道差分别为 3/255 和 0。真机显示节奏和长期内存仍待复测。
- [x] R4 PrivChat Android 宿主接入。privchat-app `d41c1e28` 注册每宿主共享的九宫格缓存。正常导航进入设置，前后各两轮 759 帧，模拟器应用 P95 从 10.076 降至 7.399 ms，SF 间隔未稳定改善。[记录](./RELEASE_1.1_R4_PRIVCHAT.json)。
- [x] R4 PrivChat 正常导航滚动压力。前后各 5 分钟、235 次往返，抽查位移 888 px，静置 30 秒后接入版 PSS 低 237 KiB，原生堆高 312 KiB。复跑脚本在 privchat-app `591a7a2e`。
- [x] R4 PrivChat 设置页图块复用压力。隔离入口连续 10 分钟、470 次往返，记录到 1 次 186,624 B 图块入缓存。第 2–10 分钟 PSS 在 86,856–88,502 KiB 间波动。未覆盖多规格淘汰和 GPU 驻留。
- [x] R4 PrivChat 同包开关与回退复核。单模拟器 4 对 1,350 帧，应用 P95 有三对升高，SF 间隔合并 P95 从 41.055 升至 45.339 ms。privchat-app `bad3db23` 将启用范围收至可调试构建，已重跑正常导航。真机收益待验。
- [x] R4 Android 反压与显示间隔诊断。12 条 trace 按触摸序列和上一帧等待重算，独立入口手势内 P95 为 27.147 → 28.122 ms，正常导航 19.894 → 19.913 ms。[分组证据](./RELEASE_1.1_R4_PACING.json)。正式包维持原画布。
- [x] R4 输入与帧调度关联。复核 8 条设置页 trace，逐帧关联触摸投递、doFrame、上下文线程 CPU、视图遍历和 RenderThread。[逐帧证据](./RELEASE_1.1_R4_DISPATCH.json)。
- [x] R4 PrivChat 会话行与消息行。固定数据、8 轮模拟器测试，验证 `0dd3176` 过滤不变的列表底边写入。消息行显示间隔 P95 两轮均上升，真机需复查。
- [x] R4 消息行 P95 诊断。三版六种顺序，18 轮 4,894 帧。privchat-ui `2550b93` 移除行布局重复的完整内容投影，显示间隔 P95 19.664 → 19.588 ms。逐轮结果方向不一致，未确认流畅度改善。[数据](./RELEASE_1.1_R4_MESSAGES.json)。
- [x] R4 历史消息头插。固定消息列表每次插入 20 条，共 5 次，锚点 ID 107 和 35 px 偏移保持不变。
- [x] R4 图片气泡滚动。32 张本地 JPEG 驱动 200 行，8 轮 2,162 帧，P95 19.789 → 19.839 ms，超过 33.33 ms 的间隔 6 → 3。
- [x] R4 页面反复重建。模拟器同一进程内 100 次 Activity 销毁、101 次首次定位，静置 30 秒 PSS 为 95,488 KiB。
- [x] R4 图片列表连续滚动。10 分钟 490 次往返，逐分钟抽查不同 JPEG 色块，静置后 PSS 96,330 KiB。
- [x] R4 文本消息列表 30 分钟压力测试。UI `5cea149`、Kit `c2d631d` 连续 1,385 次往返，30 次位移抽查通过，静置 PSS 99,783 KiB。本轮 UI 变更单独跑过图片长滚动和交错对照。
- [x] R1 Android 单测收尾。修复 privchat-ui 的三项失败及 PrivChat 共享模块测试环境。Debug 和 Release 各通过 GearUI 413、UI 296、共享模块 828 项，无跳过。
- [x] R3 Kotlin 2.4 元数据。App、UI、SDK 对齐 Lint 9.5.3，App 对齐 R8 9.6.3。强制重跑原报错的 Lint 分析，日志检查通过。
- [x] R4 Android Release 配置回归。PrivChat localRelease APK、AAB 构建与签名校验、模拟器启动和设置页滚动通过。GearUI Sample Release 构建与 Benchmark 启动通过。[记录](./QUALITY_STATUS.zh-Hans.md#android-release-配置回归)。仅开发签名，真机与正式发布保持开放。
- [ ] R4 真机性能。按相同条件复测基线和候选包，记录启动、主题、滚动与内存。记录 ART 状态，启动超预算时拆分页面创建前后耗时。Android 用 FrameTimeline 复核缓冲区等待与持续滑动 P95。
- [ ] R4 真机读屏。分别开启 TalkBack 和 VoiceOver，按 S4 实听标题、正文、操作名称和顺序。确认焦点留在弹窗内，取消后回到触发控件，放弃后回到上页，记录系统、读屏版本和实际落点。
- [x] R3 OHOS 原生构建。Kit、Sample 均编译出 ohosArm64 KLIB，Kotlin/Native 链接生成 libshared.so 和 libshared_api.h。ohpm 5.0.2 实际安装 render 2.32.0。
- [x] R3 OpenHarmony HAP。`3b31339` 使用 [命令行构建脚本](../scripts/openharmony_sample.sh)，SDK 26.0.0.38，36 个任务通过。未签名 Debug 包已校验 ArkTS、图片、六个 arm64 库及本地 Kotlin 产物一致性。
- [ ] R3 真机。为目标设备签名、安装、启动 MainDemo，复验编辑页和浮层。当前 hdc 无目标，本轮未在 DevEco 的 HarmonyOS 产品上复验。
- [x] R5 开发版预审。已记录开发 SHA、隔离制品坐标、复跑命令及未通过项。最终发布判定保持开放。

## 第一批 · 先复现，再修复

- [x] **S1 · P0 · 侧滑保护未保存内容。** 在 `NavigatorStateTest` 补 `swipePending`。编辑页返回 Pending，提交侧滑后仍停在编辑页并等待确认。让 [Navigator](../gearui-kit/src/commonMain/kotlin/com/gearui/navigation/Navigator.kt) 在提交阈值调用一次 `onPopRequest(EdgeSwipe)`。Allow 完成退出，Deny 回弹，Pending 回弹并允许确认或取消。未过阈值不触发确认。用 PrivChat 项目编辑页复验草稿保留。
- [x] **S2 · P1 · 一次返回只处理一层。** 在 `OverlayContractTest` 补 `backOneLayer`。Sheet 上打开 Dialog，第一次返回只关闭 Dialog，第二次才关闭 Sheet。键盘展开时先收键盘。覆盖顶层禁止返回、Toast 穿透、退出动画中重复返回，检查焦点和每层回调次数。[浮层分发](../gearui-kit/src/commonMain/kotlin/com/gearui/overlay/OverlayController.kt)
- [x] **S3 · P1 · 导航成功后才清理浮层。** 补 `deniedPopKeepsOverlay`。拒绝、等待确认、取消侧滑和无效操作均保留原浮层。确认、普通返回、侧滑提交、replace、popTo、forcePop、resetTo 和 push 成功时统一触发一次路由变化。保留强制登出的中断语义，验证迟到确认不会弹出新页面。
- [x] **S4 · 组合回归。** 将上述用例写入[行为契约](./BEHAVIOR_CONTRACT.md)，在 Android 与 iOS Sample 跑通“编辑 → 键盘 → 确认框 → 继续编辑 → 再次退出”。记录页面栈、焦点、输入值与回调次数。

## 第二批 · 生命周期和长期运行

- [x] **S5 · P1 · 页面协程。** 核实 [RetainedEntry](../gearui-kit/src/commonMain/kotlin/com/gearui/navigation/RetainedEntryState.kt) 的实际调度上下文，绑定宿主 UI 调度器。验证子任务失败隔离、切 Tab 保活、移除后取消、迟到结果丢弃和资源逆序释放。
- [x] **S6 · P1 · 限制历史状态增长。** 处理 Navigator 的 `removedKeys` 和 OverlayHost 的 `handledIds`。循环进出页面、开关浮层各 10,000 次，确认集合规模随活跃实例收敛，清理与回调仍只执行一次。
- [x] **S7 · P1 · 动画中断。** 覆盖退出中 resetTo 后立即 push、旧动画 finally 迟到、连续点击返回和后台恢复。旧动画不得清掉新转场，页面栈与触控均可继续使用。

## 第三批 · 候选版放行

- [x] **R1 · 兼容性。** 在候选提交跑 Android 单测、lint、JS 浏览器测试、iOS 原生测试、apiCheck、Token 和架构守卫。对照 1.0 公开 API 与现有 1.1 beta 用法，记录行为修正和升级说明。
- [x] **R2 · 制品。** 发布至隔离的本地 Maven 仓库，关闭下游源码替换。用 dependencyInsight 证明 PrivChat 消费候选制品，重跑 KSP、Android APK 安装启动、iOS Pod 安装与模拟器链接启动，复验无障碍补丁。
- [ ] **R3 · 平台。** Android、iOS、Web 使用 Kotlin 2.4.21 和 KuiklyUI 2.33.1-2.1.21。验证 Web 打包、键盘和焦点。OHOS 使用 2.0.21-KBA-010 和 2.33.1-2.0.21-ohos，单独记录 ohpm 渲染包版本、HAP 构建和真机结果。缺设备或依赖时明确标记受限范围。
- [ ] **R4 · 性能和读屏。** 复用 [Android](../scripts/perf/android_perf.sh) 与 [iOS](../scripts/perf/ios_perf.py) 脚本，保存同机 Release 基线、启动、滚动、主题切换与内存结果。按[质量预算](./QUALITY_STATUS.zh-Hans.md)记录偏差。用 TalkBack 和 VoiceOver 验证 S4 的朗读和焦点恢复。
- [ ] **R5 · 发布判定。** S1–S7 通过，阻断缺陷清零，支持范围内门禁通过。把候选 SHA、制品坐标、设备、复跑命令、证据和已知限制写入质量状态与 CHANGELOG，再发布 1.1。
