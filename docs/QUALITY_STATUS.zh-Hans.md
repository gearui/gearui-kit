# GearUI 质量状态与发布进展

<a id="freeze-11"></a>
## 1.1 功能冻结复验 · 2026-12-21

代码基线 GearUI `da2909b`、PrivChat App `cc7a602`、UI `0a704cb`、SDK Kotlin `2f86d44`。本轮复跑 GearUI，未重跑三个下游仓库。

| 范围 | 结果和复跑入口 |
| --- | --- |
| Android | Debug、Release 各 413 项，均无失败或跳过。运行 `./gradlew :gearui-kit:testDebugUnitTest --rerun :gearui-kit:testReleaseUnitTest --rerun :gearui-kit:apiCheck :gearui-kit:lintDebug` |
| iOS | `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer bash scripts/ios_native_tests.sh`，真实 Pods 宿主，arm64 模拟器 412 项通过 |
| Web | Chrome Headless，`:gearui-kit:jsBrowserTest --rerun` 412 项通过。`:sample:jsBrowserProductionWebpack` 与 `:sample:jsApp:jsBrowserDevelopmentExecutableDistribution` 分别通过。两种模式共享输出目录，同次请求触发 Gradle 依赖校验，须分次运行。离线环境使用系统 Node，在 Gradle init 脚本中设置 `gradle.projectsEvaluated { rootProject.kotlinNodeJsSpec.download.set(false) }` 并传入 `-Pkotlin.js.yarn=false` 和环境变量 `CHROME_BIN` |
| OpenHarmony | `bash scripts/openharmony_sample.sh --offline --max-workers=3`，SDK 26.0.0.38，生成 entry-default-unsigned.hap，未签名、未安装。编译仍有原生代码告警 |
| 脚本 | `python3 -B -m unittest discover -s scripts/tests` 170 项通过，ci 与 guardrails 工作流中的 23 个 check 脚本通过 |

R3 需补签名设备安装与交互。R4 需补同机 Release 性能、TalkBack 与 VoiceOver 实听。记录候选 SHA、制品摘要、设备系统、刷新率、读屏版本、轨迹与判定后再评估 R5。未发布 1.1。

[English](./QUALITY_STATUS.md) | [简体中文](./QUALITY_STATUS.zh-Hans.md)

发布计划：[1.1 稳定性专项](./RELEASE_1.1_TODO.zh-Hans.md) → [2.0 统一迭代](./RELEASE_2.0_TODO.zh-Hans.md)。

对照 1.0.0 目标的当前位置：哪些已验证、由哪个门禁验证、哪些仍然开放。
当前版本：`1.0.0`，2026-10-29 从 tag `v1.0.0` 发布至
Maven Central。发布时仍开放的门禁项见 CHANGELOG 与 RELEASE_1.0_TODO 的「已知限制」。

## 1.1 稳定性专项开发验证（2026-12-19）

**暂不放行。** 移动端制品基线 `3225800`，Web 和兼容性复验 `48e4c3a`，逐项记录见 [1.1 TODO](./RELEASE_1.1_TODO.zh-Hans.md)。下游制品只在隔离 Maven 仓库验证。下列结果不覆盖真实读屏和生产设备。

| 范围 | 结果与复跑方式 |
| --- | --- |
| Android / iOS | `./gradlew :gearui-kit:testDebugUnitTest` 406/406，`bash scripts/ios_native_tests.sh` 405/405。Android 16 模拟器与 iPhone 17 模拟器均通过草稿恢复流程。嵌套焦点归属另有 Web 实测。 |
| API / lint | `./gradlew :gearui-kit:apiCheck :gearui-kit:lintDebug` 成功。与 v1.0.0 快照对照未发现手写 API 删除。对比升级前的 1.1 基线，Android 有 3 个 Compose 合成 getter 更名、5 个无参构造新增，KLib 移除 88 行编译器生成的 stableprop 声明并新增 Input、AutoResizeTextarea、Text 重载。已更新快照。下游须重新编译。AGP 8.13.2 使用实验属性 `android.experimental.lint.version=9.5.3`，Kotlin 2.4 元数据诊断消失。Lint 0 错误、4 条版本更新警告。 |
| 守卫 | Python 单测 149/149，Token、组件规范生成检查和 `scripts/ci/check_*.sh` 全部通过。 |
| Web 单测与打包 | Chrome Headless 156 执行 `:gearui-kit:jsBrowserTest` 405/405，无跳过（修复前失败 68 项）。分别运行 `:sample:jsApp:jsBrowserDevelopmentExecutableDistribution`、`:sample:jsBrowserProductionWebpack` 成功。本机因 Node 下载 TLS 失败，使用系统 Node 26、npm 和离线 Gradle 缓存。 |
| Web 页面 | [复跑命令](../sample/jsApp/README.zh-Hans.md)。开发宿主分别加载开发和生产业务包，草稿 abc 在 390 → 1024 → 390 缩放后保持焦点，可输入至 abcd。Tab 留在确认框内，Escape 保留草稿，放弃后页面只移除一次。BottomSheet → Dialog 两次 Escape 逐层恢复焦点，关闭计数各一次。开发包另通过 ComboBox、Select、Popover 的定位、滚动与回填。 |
| OHOS | `3b31339` 保留 Kotlin `2.0.21-KBA-010` 和 KuiklyUI `2.33.1-2.0.21-ohos`。ohpm 5.0.2 从 `^2.30.0` 解析并安装 `@kuikly-open/render@2.32.0`。Kotlin 共享库、CMake/Ninja、ArkTS、OpenHarmony 未签名 HAP 均通过。未验证本轮 HarmonyOS 产品构建、签名、安装或运行。 |

**R3 · 2026-12-19 构建证据。** macOS arm64、JDK 17、Node 26、OpenHarmony SDK 26.0.0.38、Hvigor 6.26.22。[环境与命令](../sample/ohosApp/README.zh-Hans.md)。SDK 的 x86_64 Ninja 在本机无法执行，独立工具目录使用 1.12.0 arm64。Kotlin 链接已在 API 20 和 26 分别执行。运行 `scripts/openharmony_sample.sh --offline --max-workers=3`，仅 Gradle 离线，ohpm 访问仓库。一次 libpag 请求重试后成功。临时工程设备类型为 default、tablet、2in1，最低 API 12、目标 API 24。36 个 Hvigor 任务全部执行。保留资源重名、ArkTS 和旧版图片适配接口警告，尚未真机确认影响。

- `sample/build/outputs/openharmony/entry-default-unsigned.hap` 约 76 MiB，本次 SHA-256 为 `47fa3907f8eeb3fffbd544939d39be0fc333cf9ceddf04058e234b766a138b88`。校验 ZIP、bundleName、modules.abc、两份图片、六个 arm64 ELF 和本地 libshared.so 一致性。Python 测试 154/154，含 5 项 HAP 检查。
- `hdc list targets` 为 `[Empty]`。当时 adb 无设备，Xcode 列出的 iPhone 离线。真机验收仍开放。

**S1 · PrivChat 编辑页。** GearUI `c0908a4`，Android 16 arm64 只读模拟器，1080 × 2400、420 dpi。使用 privchat-app@a4410d19 的临时副本，DevDebug 直接依赖本地 Kit。在测试入口用 `PrivChatRouteHost` 推入 `WorkspaceRoute.ProjectEdit("42")`，通过 `WorkspaceRouteContent` 渲染原项目编辑页。测试用户和 transport 使用本地数据，只接受 GET /workspace/project/get/42（可编辑、版本 1、名称 Alpha）。未改动 ProjectEditorPage、草稿、退出决策或确认回调。未使用线上登录、保存或真实项目。

- 名称末尾输入 Z，从 (110,1410) 滑至 (940,1410)，550 ms。确认框中执行 `adb shell input text Q`，点继续编辑。修复前草稿变成 AlphaZQ。修复后为 AlphaZ。弹窗期间系统键盘有一次仍可见，未将键盘自动收起列为本页通过项。
- 再聚焦追加 B，500 ms 右滑 140 px，未到 96 dp 阈值，不弹框，保留 AlphaZB。再次长滑，选择放弃修改，重进为 Alpha。未修改时同样长滑直接返回入口。

**S1 回归。** Android 406/406、iOS 模拟器 405/405、Chrome 405/405，无跳过。Android Sample `python3 scripts/acceptance/interactions.py android emulator-5576 --only dirty_editor` 6/6，按钮触发确认后键盘收起，注入 x 并取消仍显示 abc，继续编辑至 abcd，后台恢复后退出一次。Web 开发包复跑编辑与嵌套返回、浮层缩放均通过。Android Sample 在并行编译期间新增的中屏滑动尝试未稳定触发确认，未纳入自动化脚本。项目编辑页手势结果取自上面的 PrivChat 实测。

**Android DEX。** AGP 8.13.2 自带的 D8 8.13.19 在 Sample Debug 构建中报告 958 条 Kotlin 元数据重写异常。主构建单独指定 R8 9.6.3，`./gradlew :sample:dexBuilderDebug --rerun :sample:assembleDebug :gearui-kit:testDebugUnitTest` 通过，未再出现此类警告。未验证混淆后的 Release 包。下游应用自行选择 D8 版本。

**Web 兼容性。** Compose JS 1.7.3 中旧版 AtomicFU 生成的读取函数缺少显式返回，Kotlin 2.4.21 链接后首次读取 Snapshot 得到 undefined。单独升 Runtime 1.8.2 会让 Kuikly 的 ProvidedValue 链接失败。保留原坐标，在最终 JS 链接前校验五个库的 IR 哈希及匹配数，给 Sample 所用的 24 处读取补返回。只写 build 目录副本。升级依赖时需去掉脚本复测。Maven 使用者须自行接入。

**下游复验方法。** 用 `./gradlew -Dmaven.repo.local="$repo" -PPOM_VERSION=1.1.0-local.2 :gearui-kit:publishToMavenLocal` 生成制品。隔离副本使用 privchat-app@e2e1320f、privchat-ui@a7f6366，均移除 Kit 的 includeBuild 并显式依赖本地版本。Android 使用相同的 Maven 路径运行 `:androidApp:dependencyInsight --configuration devDebugRuntimeClasspath --dependency com.gearui:gearui-kit` 与 `:androidApp:assembleDevDebug`。iOS 模拟器使用地图模式 none，PulseKit 关闭本地依赖替换以避开本地 neton-io 的 Kotlin 2.5.0 ABI。最终 `1.1.0-local.2` 验证通过，记录如下。

- Android 16 模拟器的 dependencyInsight 命中 `com.gearui:gearui-kit-android:1.1.0-local.2`，KSP 和 APK 构建成功。安装后冷启动到登录页，未使用账号。
- iPhone 17 模拟器（iOS 27.2）完成 Pod 安装，KuiklyUI 2.33.1 无障碍补丁 6 项测试共 31 个断言通过。分别执行 `:pulsekit:syncFramework`（`-Pnetonstream.local=false`）与 `:privchat:syncFramework`，目标为 iphonesimulator / arm64 / Debug。用已生成的两个框架构建 PrivChat，Xcode 成功，安装后启动并确认进程保持运行。未覆盖真机地图或登录后的业务流程。

### Android Release 配置回归

2026-12-21，JDK 17、Android 16 arm64 只读模拟器，Kit `3ac71ec`，privchat-ui `0a704cb`，privchat-sdk-kotlin `2f86d44`，privchat-app `cc7a6023`。本次验证相邻仓库的源码组合构建，未发布制品。

**单测。** 各仓库执行下列任务，JUnit XML 中 Debug 和 Release 每种配置分别通过 Kit 413、UI 296、App 共享模块 828 项，均无失败或跳过。androidApp 自身没有 localRelease 单测源码。UI 的“管理”断言与导航栏短标题一致，JVM 测试仅替代 Trace 的两个分段方法。App 同步默认纠正轮数断言，传入真实表情、贴纸数据目录。贴纸测试通过 FileChannel 同步目录，先确认生产工厂能读到同一索引版本，再损坏索引并验证回退。Android 设备上的目录同步未在 JVM 测试中覆盖。

```bash
# GearUI
./gradlew :gearui-kit:testDebugUnitTest :gearui-kit:testReleaseUnitTest :sample:assembleRelease :sample:assembleBenchmark
# privchat-ui
./gradlew testDebugUnitTest testReleaseUnitTest
# privchat-app
./gradlew :privchat:testDebugUnitTest :privchat:testReleaseUnitTest
bash scripts/verification/test-android-release-metadata.sh
```

**构建。** 维持 Kotlin 2.4.21 和 AGP 8.13.2。各独立构建显式设置 Lint 9.5.3，App 的 R8 mapping 确认 9.6.3。重跑 SDK、UI、共享模块 Debug Lint 与 App localRelease Lint，Debug APK、压缩 Release APK 和 AAB 构建成功，未再出现 Kotlin 元数据读写错误。仍有 Lint 版本覆盖选项实验性提示、R8 异步解析回退和部分原生库无法剥离符号等警告。

**制品与运行。** PrivChat localRelease 按本机配置使用调试证书。apksigner 验证 APK v2，jarsigner 验证 AAB，AAB 含混淆映射、原生调试符号和 Baseline Profile。APK SHA-256 为 `e7ae3f56e1fe0a302686bcbc8afb64e091a87e4d947d48042298085370d65070`，AAB 为 `18735cfb8e3e1486bf3378d2a528bf24208f5ca38a288d0526381d1886e1db57`。模拟器安装后无 DEBUGGABLE 标记，单次冷启动 832 ms，正常导航进入设置。1080 × 1700 下并行构建时 167 帧，应用与手势内 SF 间隔 P95 为 48.455 / 42.519 ms。构建结束后两轮各四次往返，191 帧 8.549 / 17.941 ms，187 帧 8.270 / 18.238 ms。仅作冒烟检查，不作为真机验收。Sample Release 未签名，安装运行的是继承其配置的 Benchmark 变体，单次冷启动 565 ms。未测试其他品牌包或正式商店签名。

### R4 · 2026-12-21 消息行显示节奏与压力测试

**上次回退。** 重算下节首次测试的四条消息列表 trace，每版在手势内按 SF 结束间隔排序，各取 P94 至 P96 附近的 11 个间隔。显示间隔均值 18.646 → 19.482 ms。对每个间隔，SF 结束间隔等于应用完成间隔加上相邻两帧 finish_gap 的差。应用完成间隔 15.587 → 15.787 ms，后者差值 3.059 → 3.696 ms。两组均没有 App Deadline Missed，Buffer Stuffing 从 0 到 3。主要变化出现在应用完成后的时间差，不能据此把因果归给布局或缓冲区反压。这里比较同一批间隔的均值，不能把各自 P95 相加。

**代码。** MessageRow 为选择气泡样式只需要类型，之前却和 MessageContent 各投影一次完整 ParsedContent，包含系统引用映射。privchat-ui `2550b93` 复用同一类型映射，行布局直接读类型，正文仍按原逻辑生成完整内容。没有按消息 ID 缓存可编辑正文。所有消息类型的撤回态映射和链接定向测试通过。全套 Android 测试 296 项中 3 项失败，在原版 `5cea149` 的 295 项中复现同样的失败。涉及 EmployeeManagementStringsTest 的“管理员工”与“管理”差异，以及 StickerPagRetryStateTest 的两个 Android Trace 未模拟错误。临时 APK 构建成功，lintVital 有 Kotlin 元数据版本不匹配诊断，未计作 lint 验收。

**复测。** 复跑说明在 privchat-app `652765d5` 的 `scripts/verification/README-android-shadow.md`。[逐轮、前后间隔分解和内存采样](./RELEASE_1.1_R4_MESSAGES.json)。Android 16 arm64 只读模拟器，1080 × 1700、420 dpi，不可调试 localDebug 临时包，浅色、关闭阴影缓存。另一模拟器同时滚动。old 为 Kit `813c87b`，before 为 `c2d631d`，二者都用 UI `5cea149`。after 仅替换为新 UI。文本使用三版的全部六种排列，图片交错四组。每轮覆盖安装后启动进程，采集四次往返，不跨手势合并相邻帧。各场景内首屏去掉上下各 100 行后哈希相同。

| 场景 | 版本 | 提交帧 | 合并 SF 间隔 P95（ms） | 单轮 P95 中位数（ms） | 超过 33.33 ms |
| --- | --- | ---: | ---: | ---: | ---: |
| 文本 | old | 1634 | 19.242 | 19.118 | 9 |
| 文本 | before | 1616 | 19.664 | 19.510 | 13 |
| 文本 | after | 1644 | 19.588 | 19.268 | 12 |
| 图片 | before | 1079 | 19.789 | 19.733 | 6 |
| 图片 | after | 1083 | 19.839 | 19.566 | 3 |

文本 before 相对 old 的合并 P95 仍高 0.422 ms，但前帧平均阻塞从 3.399 降至 2.376 ms。手势内预期帧起点间隔超过 25 ms 的次数从 5 增至 19。after 相对 before 在六组中仅两组 P95 更低，图片四组仅一组更低。保留减少内容构造的改动，未确认显示收益，未引入限帧或开放正式包阴影缓存。需真机复核。

**历史与重建。** 新 UI 通过本地稳定键插入测试，列表由 200 条增至 300 条，五次均保持 ID 107、35 px。每次等待 650 ms 后读数，不能排除中途瞬时跳动。同一进程累计 101 次首次定位和 100 次 Activity 销毁。第 10、100 次重建后及静置 30 秒 PSS 分别为 95,506、101,446、95,488 KiB。测试使用真实 MessageRow 与 GearLazyColumn，未覆盖服务端分页、完整聊天路由、已读同步和附件解密。

**图片内存。** after 版本的 200 条图片消息循环使用 32 张 480 × 320 JPEG，本地解码后走真实缩略图路径。连续 10 分钟、490 次往返，逐分钟对比滑动前后的图片代表色，进程未重启。第 1–3 分钟与第 8–10 分钟 PSS 中位数分别为 99,152 和 99,553 KiB，原生堆为 21,140 和 21,560 KiB。采样最高 PSS 为 100,482 KiB，静置 30 秒后为 96,330 KiB。未测试无限新图、原图峰值和 GPU 驻留。

**文本 30 分钟。** 独立模拟器使用上轮列表补丁（App `a6ad5d58`、Kit `c2d631d`、UI `5cea149`，JSON 中 candidate），先于本轮 UI 优化启动。首次尝试在第 2 分钟因精确回顶检查失败而停止，现场首行是第 3 行。改为每分钟比较滑动前后的可见编号，重启进程并从零计时。正式运行 1,801.4 秒、1,385 次往返，30 次位置检查通过，进程未重启。第 1–5 与 26–30 分钟的 PSS 中位数 99,733 → 102,376 KiB，原生堆 19,800 → 20,464 KiB，Java 堆 10,628 → 11,116 KiB。PSS 采样最高 103,852 KiB，静置 30 秒后 99,783 KiB，原生堆 20,448 KiB。末段未见单调增长，不能排除长期泄漏。两项长滚动均不提供 GPU 驻留结论。

### R4 · 2026-12-21 Android 输入、调度与列表定位

**设置页回放。** 用 [dispatch SQL](../scripts/perf/android_dispatch.sql) 重新分析下节独立入口 b5–b8、c5–c8。以主线程 doFrame 的 vsync ID 匹配提交帧，检查相邻提交之间的所有回调。每个回调统计上次回调开始至本次开始之间的触摸投递次数和 HRContextQueueH 的 CPU 时间，统计本次回调内的 traversal。线程 CPU 不能代表状态更新次数。旧 trace 没有 Compose 探针，相关零值不可据此解释为没有重组。

原版与缓存各 675 帧，手势内未匹配到提交的中间回调分别有 23 和 22 次。超过 33.33 ms 的间隔分别有 16 和 21 个，其中 3 和 8 个包含收到输入后没有 traversal 的中间回调。两组都只有 2 个长间隔紧跟至少 4 ms 的缓冲区阻塞。缓存组 8 个中有 6 个集中在 c7，后续提交帧的 flush 为 9.8–25.2 ms。未发现单次 doFrame 多次 traversal。输入可能已到边界或被合并，不能把每个没有 traversal 的回调判为掉帧，也不能据此更改 Kuikly 调度。

**下游列表。** privchat-app `a6ad5d58` 的 `scripts/verification/README-android-shadow.md` 给出临时补丁与复跑步骤。privchat-ui `5cea149` 的 ChannelItem 和 MessageRow 各使用 200 行固定 DTO，模拟器为 Android 16、1080 × 1700、420 dpi。不可调试 localDebug、关闭阴影缓存。两次对照交换版本与场景顺序，每轮 4 次往返。仅测试行组件和 GearLazyColumn，不含完整页面、网络、分页和已读业务。构建成功，lintVital 仍报告 Kotlin 2.4 与分析器 2.2 元数据不匹配。

**优化。** `0dd3176` 将列表原点保存在拖动处理器与布局共享的普通字段，底边变化才写键盘避让状态。连续相同位置原先会调用状态 setter，Compose 已能过滤等值更新，不能将省去的 setter 调用等同于省去重组。SideEffect 仅统计提交，不能识别取消的组合。位置探针在列表外层使用相同的 boundsInRoot 读数，不统计内部测量次数。

[逐轮与慢帧证据](./RELEASE_1.1_R4_DISPATCH.json)。两轮手势内间隔合并取最近秩，单位 ms。应用 P95 按轮列出。

| 场景 | 第一轮应用 P95 | 第二轮应用 P95 | 手势内 SF 间隔 P95 | 超过 33.33 ms |
| --- | --- | --- | --- | --- |
| 会话行 | 19.920 → 9.770 | 9.937 → 10.022 | 19.101 → 18.856 | 3 → 1 |
| 消息行 | 9.967 → 8.292 | 10.230 → 10.118 | 18.652 → 19.539 | 4 → 3 |

共 2,169 帧，2,413 次位置回调中三项边界均保持不变。外层 ProbeRows 无额外提交，行组件提交 266 次，未发现单个 doFrame 重复 traversal。11 个长间隔中 5 个有行提交，无法判定为无效重组。消息行两轮 SF 间隔 P95 均升高，保留真机复查，不判定流畅度通过。Android 单测 413 项、脚本测试 170 项通过。本轮未复测其他平台。

### R4 · PrivChat 跨帧反压与显示间隔复核

复用下节 12 条 Android 16 Perfetto 记录，共 2,109 帧。[分组数据](./RELEASE_1.1_R4_PACING.json) 中 b/c 对应独立入口原版/缓存第 5–8 轮，orig/new 对应正常导航原版/缓存第 1–2 轮。各组按轮次排序。没有新增设备采样。

| SF 结束间隔 P95（ms） | 全部相邻帧 | 同一手势内 | 手势内超过 33.33 ms |
| --- | ---: | ---: | ---: |
| 独立原版 | 41.055 | 27.147 | 16/643 |
| 独立缓存 | 45.339 | 28.122 | 21/643 |
| 正常原版 | 30.401 | 19.894 | 3/358 |
| 正常缓存 | 29.229 | 19.913 | 3/369 |

每轮按触摸事件时间相隔超过 150 ms 划分 8 次滑动，按预期帧起点归入最近已开始的手势。保留手势内所有长间隔。独立入口每组 671 个间隔中，28 个跨手势间隔全部超过 33.33 ms，占总数 4.17%，使原 P95 对尾部极敏感。手势内差距缩至 0.975 ms，四对中仍有三对变差。SF 结束时间仅为显示节奏代理。

按上一帧提交后的 dequeue 阻塞至少 4 ms 分组（诊断阈值）。原版 83 次中 79 次下一帧标记 Buffer Stuffing，缓存版 163 次中 161 次。缓存组此时下一帧 UI 开始到 DrawFrame 平均 5.000 ms，短等待组为 3.755 ms。dequeue 与该窗口平均重叠 3.513 ms，不能将重叠视为全部阻塞。两组各只有 2 个长显示间隔紧跟明显等待。16 → 21 个长间隔中，预期帧起点间隔超过 25 ms 的有 4 → 8 个。下一步在真机区分输入供帧、应用调度与合成延迟。未证明反压直接造成 P95 回退，未加入人为限帧或放开正式包缓存。

复跑使用 GearUI `3a983be` 的 android_scroll.sql 重新导出每条 CSV，按下节宿主包名替换。执行 `python3 scripts/perf/android_pacing.py b{5,6,7,8}.csv`。PrivChat `5d323c85` 也会自动汇总。旧字段保留，禁止混合新旧数据。

### R4 · 2026-12-19 PrivChat Android 下游接入

**范围。** GearUI `0cfd014`、privchat-ui `5cea149`、SDK `76109ae` 源码组合构建。PrivChat 从 `a4410d19` 到 `d41c1e28`，在 MainActivity 同时注册 `GearShadowV1` 并传入 `gearuiShadowV1=nine`，图块共享范围限于单个渲染宿主。宿主实现与 Sample 除包名外一致，修改协议时需同步。其他宿主保持原来的默认行为。

**正常导航。** Android 16 arm64 只读模拟器，420 dpi，浅色中文，缩短视口到 1080 × 1700。两次 localDebug 构建成功，在同一模拟器覆盖安装，从“我”进入设置。每版先滚动 5 分钟，静置 30 秒后各采两轮 Perfetto，每轮四次往返。原版 374 帧，接入版 385 帧。每帧凸路径操作从 13.545 降至 3.709，应用 P95 从 10.076 降至 7.399 ms（−26.6%），App Deadline Missed 从 4 帧降至 2 帧。SF 结束间隔 P95 从 30.401 降至 29.229 ms，但接入版两轮分别为 20.609 和 37.409 ms。此组先测原版，且另有一台模拟器滚动，不能直接推断真机显示流畅度。

**内存。** 两版各 235 次往返，每分钟抽查“通知”从 y=1292 到 404 再回到原位，进程未重启。开始采样 PSS 分别为 214,401 和 255,286 KiB，预热程度不同。第 1 分钟为 216,546 和 215,286 KiB，第 5 分钟为 219,498 和 218,813 KiB。静置后 PSS 为 218,926 和 218,689 KiB，原生堆 47,840 和 48,152 KiB，Java 堆 28,244 和 28,208 KiB。PSS 差值较小，不能据此宣称节省内存。模拟器 Graphics 一直为 0，无法量化 GPU 占用。

**隔离入口。** 临时副本在 PrivChatRuntimeRoot 直接挂载浅色 PrivChatSettingsTab，停用退出和注销回调，同一不可调试 localDebug APK 用 Intent 切换缓存。业务构建没有测试开关或分配日志。临时包组装成功，lintVital 分析报告 Kotlin 元数据 2.4.0 与分析器预期 2.2.0 不兼容，未算作 lint 通过。此页没有正常导航的完整上下文，两组绝对值不可互比。

**同包开关复核。** 双模拟器同时滚动时三对完整样本应用 P95 为 11.037 → 9.719 ms。第四对原版因修改采集脚本中断，未配对的缓存轮单列。关闭另一台模拟器后重新交错采集四对，开关各 675 帧。首屏 162 万像素中 31,527 个发生变化，最大通道差 3/255。四对应用 P95 如下，单位 ms。

| 轮次 | 原画布 | 缓存 |
| --- | ---: | ---: |
| 1 | 10.477 | 16.804 |
| 2 | 17.694 | 18.483 |
| 3 | 32.540 | 33.687 |
| 4 | 15.293 | 11.015 |
| 合并帧 | 22.489 | 21.884 |

**结论。** 单模拟器每帧凸路径操作从 17.911 降至 7.215，渲染线程 CPU 均值从 5.872 降至 4.652 ms。但 Buffer Stuffing 从 123 增至 199 帧，错过应用期限从 25 增至 32 帧，SF 间隔 P95 从 41.055 升至 45.339 ms。两组各取最慢 34 帧，平均 flush 从 18.313 降至 9.894 ms，UI 帧开始至 DrawFrame 从 10.758 增至 12.010 ms，dequeue 阻塞从 0.587 增至 4.177 ms。全部 1,350 帧的 dequeue 均在 queue 之后，不能把等待直接归入当帧提交前耗时。两组轮间波动都很大，整体流畅度收益未证实。privchat-app `bad3db23` 将注册和启用同时限于可调试宿主，非调试构建保留原画布。真机对照需包含相同非调试包的两种路径，复核后续帧调度与显示节奏。

**10 分钟连续滚动。** 接入版独立进程 470 次往返，每分钟抽查位移 779 px。启动至静置结束只记录到一次位图入缓存，216 × 216，186,624 B。起始 PSS 78,060 KiB，第 1 分钟 89,948 KiB，第 2–10 分钟 86,856–88,502 KiB，静置 30 秒后 88,216 KiB。原生堆从 12,860 到 13,876 KiB。未观察到随次数持续增长，不能排除更长时间、多规格淘汰或页面反复重建时的风险。

**最终开关复查。** `bad3db23` 的 localDebug 重新构建安装成功。第二台模拟器覆盖安装后直接进入设置，未做五分钟预热。按最终版、原版、最终版的顺序，应用 P95 分别为 41.479、49.942、11.601 ms。每帧凸路径操作分别为 4.622、13.581、4.000，验证调试路径仍生效。未据此推算收益，未实跑最终非调试包。

**复跑。** 见 privchat-app `bad3db23` 的 `scripts/verification/README-android-shadow.md`。[逐轮结果、内存采样和 APK 校验值](./RELEASE_1.1_R4_PRIVCHAT.json)。应用持续时间按全部帧计算 P95，SF 结束间隔只在同一条 trace 内计算。保留真机性能和读屏门禁。

### R4 · 2026-12-19 Android 静态阴影和九宫格

**适用范围。** Kit 在宿主明确注册 `GearShadowV1` 且传入 `gearuiShadowV1=nine` 时启用。Android Sample 已接入，原生视图见 [ShadowView.kt](../sample/src/androidMain/kotlin/com/gearui/sample/ShadowView.kt)。缓存仅用于内置浅色表面外阴影，要求四角半径相等且留有直边。其他宿主和平台、自定义阴影、不对称圆角、小尺寸和过大的切片均保留原画布路径。

**绘制和内存。** 每个渲染宿主共享一个按位图 allocationByteCount 计量的 512 KiB LRU。键包含像素圆角、密度、外扩和固定边宽，无需按卡片宽高重复存储。将原画布四角直接裁入小图，四角保持 1:1，只拉伸直边与中心。最大图块 256 × 256 ARGB_8888。当前设备的默认卡片固定边宽 107 px，图块 216 × 216，原型记录分配 186,624 B。缓存上限不包含渲染器仍在引用的已淘汰位图、GPU 纹理或临时内存。滚动后 PSS 为单次快照，无法替代长时间内存压力测试。

**首帧和视觉。** 首个原型可能在 Kuikly 命令到达前缓存空画布，浅色 Card 最大通道误差达 14。最终版在未命中时先正常绘制，下一帧检查底边透明度。空白时回退原画布，避免持续重试。1080 × 2400 的 RGBA 截图去掉顶部和底部各 100 px，Performance 额外排除 y=630–664 的动态计时区域。对比原版，浅色 Card 有 30,709 / 2,376,000 个像素不同，最大通道差 3/255，平均绝对通道差 0.013714/255。深色 Card 完全一致。Performance 最大通道差 2/255。允许细微边缘差异是本轮实验的取舍，未做全机型视觉验收。

**复跑。** 继续使用下节相同模拟器、ART 安装方式与 Perfetto 查询，基线为 `33682b6` 对应 APK。逐轮全新安装后核对 speed-profile / install-dm，十次单向手势，滑动结束读取 `adb shell dumpsys meminfo com.gearui.kit.sample`。两个版本各四轮，顺序在下表列出。应用 P95 和 SF 结束间隔 P95 单位为 ms，渲染线程 CPU 为每帧平均执行时间。见[逐轮证据](./RELEASE_1.1_R4_SHADOW.json)。

| 轮次 | 末行 | 帧数 | 应用 P95 | SF 间隔 P95 | RT CPU | 凸路径操作/帧 | 应用超期 | 滚动后 PSS (KiB) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| base1 | 42 | 234 | 10.010 | 19.532 | 3.488 | 6 | 1 | 116738 |
| cache1 | 42 | 240 | 9.182 | 18.795 | 3.161 | 0 | 1 | 116664 |
| cache2 | 42 | 235 | 9.672 | 18.827 | 3.116 | 0 | 0 | 116545 |
| base2 | 42 | 236 | 10.214 | 19.183 | 3.580 | 6 | 1 | 116403 |
| cache3 | 42 | 235 | 9.137 | 19.003 | 3.161 | 0 | 1 | 116567 |
| base3 | 42 | 235 | 10.018 | 18.952 | 3.526 | 6 | 2 | 115712 |
| base4 | 42 | 233 | 10.179 | 19.874 | 3.615 | 6 | 2 | 116551 |
| cache4 | 42 | 233 | 9.740 | 19.939 | 3.157 | 0 | 1 | 115831 |

逐版合并原始帧按 ⌈0.95 × 帧数⌉ 取 P95，base 938 帧为 10.159 ms，cache 943 帧为 9.442 ms，降低 7.1%。四对均下降。RT 每帧 CPU 从 3.552 降至 3.149 ms，flush commands 从 1.202 降至 0.733 ms，AAFlatteningConvexPathOp 从每帧 6 次降至 0。应用超期 6 → 3 帧，缓冲积压 216 → 89 帧。SF 间隔 P95 两对下降、两对上升。滑动后总 PSS 中位数 116,477 → 116,556 KiB，差 79 KiB。模拟器下应用绘制有改善，显示节奏和真机收益仍待验证。

以下命令分别在已安装基线、缓存版的设备上采集。各版本使用不同且尚不存在的输出目录。系统跟踪沿用下节命令。

```sh
python3 scripts/perf/android_shadow.py capture "$ANDROID_SERIAL" /tmp/card-base
# 安装缓存版本后
python3 scripts/perf/android_shadow.py capture "$ANDROID_SERIAL" /tmp/card-cache
python3 scripts/perf/android_shadow.py compare /tmp/card-base /tmp/card-cache
```

**回归。** `cfa1d82` 的两项几何与缓存键测试在三端均通过。Android 412/412，iOS 模拟器与 Chrome 各 411/411，无跳过。Python 167/167，25 项 Shell 检查、lintDebug、apiCheck、benchmark 构建通过。用 `c387607` 的脚本重新采集缓存版，三个对比区域的摘要均与首次测量一致。

### R4 · 2026-12-19 Android 矢量、裁剪和阴影

在同一台 Android 16 arm64 模拟器上复用下节 Perfetto 脚本和十次单向手势。基线为 `195ead0` 对应的 benchmark APK，与上轮 `44ff485` 的 APK 摘要一致。各版使用匹配的 .dm，安装后确认 speed-profile / install-dm。见[逐轮记录与制品摘要](./RELEASE_1.1_R4_DRAW.json)。`498f43e` 增加了 RenderThread 内 Skia 操作计数及 SF 的 gpu_composition 标记。操作次数包含准备和执行阶段，不能换算为路径条数、实际 GPU 栅格化次数或离屏图层数。

**变量排查。** 临时诊断包保持列表尺寸、内容和手势，逐次改变一个条件。以下为每帧平均操作次数，P95 为应用 FrameTimeline 持续时间，单位 ms。表中前六行共用一个 APK。最后一行另用第一版优化包临时覆盖 Performance 页的 LocalSurfaceShadowStyles，将三类阴影列表置空。诊断开关均已移除。

| 条件 | 凸路径 | 图集路径 | 应用 P95 |
| --- | ---: | ---: | ---: |
| 原样首次 | 6 | 4.01 | 11.38 |
| 头像和箭头换为同尺寸空框 | 6 | 2.00 | 10.72 |
| 列表外框改为矩形裁剪 | 6 | 3.98 | 10.86 |
| 去掉列表外框裁剪 | 6 | 4.12 | 10.91 |
| 去掉列表外框背景 | 6 | 3.97 | 11.07 |
| 原样复跑 | 6 | 3.94 | 10.98 |
| 关闭页面表面阴影 | 0 | 3.63 | 10.16 |

关闭阴影后 AAFlatteningConvexPathOp 消失，保留阴影、替换行图标只减少了 DrawAtlasPathOp。图标空框组 243 帧中有 239 帧带 Buffer Stuffing 标记，不能据此估算图标位图缓存的收益。没有引入位图缓存、取消圆角或关闭阴影。

**落地修改。** 第一版 opt 在 Card 正常状态复用已有的父级裁剪，缩放按压时仍裁剪缩小后的形状。跳过恒等缩放、启用态透明度层和透明或零宽边框的前景画布，内阴影仍单独绘制。最终版 final 还去掉了外阴影重复的分带计算、未使用的内缩矩形和裁剪路径，按颜色实际 alpha 跳过透明环带，保留后续环带的覆盖率积累。

**逐版全新安装。** 顺序见下表。RT CPU 为每帧渲染线程平均执行时间，SF 间隔取关联显示帧结束时间之差，时间单位 ms。

| 轮次 | 末行 | 帧数 | 应用 P95 | SF 间隔 P95 | RT CPU | 凸路径次数/帧 | 应用超期 | 缓冲积压 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| opt1 | 42 | 232 | 20.377 | 19.067 | 3.871 | 6 | 1 | 76 |
| base1 | 42 | 234 | 10.355 | 18.476 | 3.580 | 6 | 1 | 16 |
| base2 | 43 | 231 | 15.707 | 21.376 | 4.379 | 6 | 7 | 105 |
| opt2 | 41 | 234 | 10.855 | 18.694 | 3.558 | 6 | 1 | 16 |
| base3 | 42 | 232 | 10.499 | 18.941 | 3.452 | 6 | 1 | 16 |
| final1 | 42 | 236 | 10.789 | 18.812 | 3.421 | 6 | 0 | 0 |
| final2 | 42 | 237 | 10.073 | 18.053 | 3.506 | 6 | 0 | 0 |
| base4 | 43 | 238 | 10.338 | 18.228 | 3.434 | 6 | 1 | 57 |

最终配对 base3、base4 共 470 帧，final1、final2 共 473 帧。分别合并原始帧后按 ⌈0.95 × 帧数⌉ 取应用 P95，10.423 → 10.274 ms，约低 1.4%。单轮对照一升一降，不能宣称稳定改善。应用超期 2 → 0 帧，积压标记 73 → 0 帧。两轮最终版本仍各有 6 次凸路径操作/帧，优化减少了生成绘制命令前的计算，未消除可见阴影的逐帧栅格化。15 轮共 3,539 帧的 SF gpu_composition 标记均为 0，该字段不覆盖应用内部合成，无法推断图层成本为零。保留真机性能项。

**视觉复核。** 逐像素比较基线与最终版 1080 × 2400 RGBA 截图，顶部和底部各排除 100 像素系统区域。Card 首屏明暗两种主题均无差异。Performance 浅色首屏差异仅在启动计时文本所在的 y=631–662。未做全页面视觉验收。

**回归。** `95f9e30` 构建 benchmark APK 成功。Android 410/410、iOS 模拟器和 Chrome 各 409/409，均无跳过。三端运行了不可见边框回归测试。Python 165/165、25 项 Shell 检查、lintDebug 和 apiCheck 通过。

### R4 · 2026-12-19 Android 滚动系统跟踪

**本轮判定。** `44ff485` 让 List 仅在有浮层需要随滚动关闭时订阅位置变化。空栈、仅模态浮层和下拉浮层退出期间不再读取每次偏移。打开下拉浮层时记录当前位置，后续移动才触发关闭。新增测试验证两次打开、移动、关闭、停止读取的过程。Android 409/409，Chrome 与 iOS 模拟器各 408/408，Python 164/164，25 项 Shell 检查、lintDebug 和 apiCheck 通过。确认消除了无效读取，**未证实 P95 改善**。

**实测。** 同一 Android 16 arm64 模拟器，1080 × 2400，420 dpi，Apple M1 Max，宿主 GPU。benchmark APK 配匹配的 .dm，检查 speed-profile / install-dm。每轮在 Performance 页从联系人 0 开始，连续 10 次 320 ms 单向滑动，不开应用内录制。a–d 为探索采样，每版安装一次测两轮，a 的起始行位置偏低。e–h 每轮全新安装，按旧、新、新、旧顺序复验。见[逐轮统计、制品及跟踪摘要](./RELEASE_1.1_R4_SCROLL.json)。时间单位为 ms。

| 轮次 | 版本 | 末行 | 帧数 | 应用 P95 | SF 结束间隔 P95 | 缓冲积压 | 应用超期 | SF CPU 超期 |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| a | `3efb15b` | 43 | 232 | 24.74 | 31.75 | 149 | 12 | 0 |
| b | `3efb15b` | 42 | 235 | 8.20 | 18.11 | 16 | 1 | 0 |
| c | `44ff485` | 43 | 225 | 29.53 | 30.11 | 199 | 15 | 3 |
| d | `44ff485` | 42 | 237 | 8.93 | 18.33 | 57 | 1 | 0 |
| e | `3efb15b` | 42 | 234 | 9.01 | 18.46 | 16 | 1 | 0 |
| f | `44ff485` | 42 | 235 | 10.07 | 18.59 | 7 | 2 | 1 |
| g | `44ff485` | 41 | 212 | 47.41 | 37.05 | 58 | 15 | 13 |
| h | `3efb15b` | 42 | 233 | 9.14 | 18.71 | 18 | 3 | 1 |

应用 P95 取 FrameTimeline 实际 SurfaceFrame 的持续时间。SF 间隔取对应 SurfaceFlinger DisplayFrame 的结束时间差，包括手势间隔。两者均使用向上取整排名，与上次 gfxinfo 和 framestats 口径不同。1,843 个显示帧中有 1,810 个带 Prediction Error，模拟器显示时序不宜外推为真机延迟。

**等待发生在哪里。** 按 vsync ID 关联 doFrame、DrawFrames 与应用帧，按显示令牌匹配 SF。1,843 帧全部匹配，RenderThread 调度状态覆盖完整，未报告跟踪数据丢失。所有帧的 dequeueBuffer 都在同一 DrawFrames 的 queueBuffer 返回后开始。等待发生在当前缓冲区提交后，会占用后续绘制时间。以下为逐帧均值，22 帧同时有两种标记。调度时间与绘制子阶段重叠，不可相加。

| 样本 | 帧数 | doFrame 较预计开始晚 | doFrame 至 DrawFrames 开始 | RT 执行 | RT 就绪待调度 | dequeue 内睡眠或阻塞 | flush commands |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 全部 | 1843 | 1.84 | 3.31 | 4.42 | 0.49 | 2.81 | 1.93 |
| Buffer Stuffing | 520 | 3.20 | 5.45 | 6.05 | 1.17 | 9.93 | 3.24 |
| App Deadline Missed | 50 | 8.02 | 11.52 | 17.32 | 4.38 | 0.80 | 11.74 |

g 轮新包应用 P95 47.41 ms，15 个应用超期帧平均晚启动 12.19 ms，从 doFrame 至开始绘制 18.35 ms。flush commands 平均 11.82 ms，抗锯齿凸路径操作 AAFlatteningConvexPathOp 平均累计 5.68 ms。该轮另有 13 个 SF CPU 超期帧。数据同时指向调度和绘制压力，未能隔离到特定组件或证明新代码引发回退。下一步在真机对照完全相同的滚动内容，分别跟踪路径绘制与合成，确认能否减少重复路径处理。保留抗锯齿和系统缓冲策略。

**复跑。** 专用设备上安装匹配的 APK 与 .dm 后，在仓库根目录设置 ANDROID_SERIAL。脚本限定本轮屏幕尺寸。使用 Perfetto trace_processor v60.0，原始系统跟踪留在本机。

```sh
set -o pipefail
bash scripts/perf/android_scroll.sh /tmp/scroll.perfetto-trace
trace_processor query --format csv -f scripts/perf/android_scroll.sql /tmp/scroll.perfetto-trace |
  python3 scripts/perf/android_scroll.py
```

### R4 · 2026-12-19 Android 启动与 P95 排查

**结论。** 上轮持续滚动 P95 从 97 增至 113 ms，当时位移为 124 和 84 行，且宿主负载走势相反。原始汇总没有逐帧时间戳，无法还原那一轮慢帧的确切原因。本轮在同一模拟器复测同一对 APK，控制位移并反转顺序，未发现方向一致的回退。[复测数据](./RELEASE_1.1_R4_ANDROID.json) 包含制品摘要、执行顺序、各段位移、帧数和尾部阶段。

**固定手势。** Apple M1 Max，Android 16 arm64，1080 × 2400、420 dpi，宿主 GPU。每轮全新安装不可调试的 benchmark 包，冷启动 6 次，去掉第一次。直接打开 Performance，不启动应用内计时器。每轮 6 段，每段清空 gfxinfo 后连续两次从 (540, 2040) 滑至 (540, 983)，每次 320 ms，等待 650 ms 后读 framestats。段间读取首个可见行。完整未标记帧按 FrameCompleted − IntendedVsync 排序，取第 ⌈帧数 × 0.95⌉ 帧作为 P95。此指标与五秒持续滑动的 gfxinfo 直方图分别报告。

| 仅装 APK，ART verify | 首轮 P95 | 反序 P95 | 两轮 gfxinfo 卡顿帧 | 首行 → 末行 |
| --- | ---: | ---: | ---: | ---: |
| `f36e9ab` | 22.86 ms | 25.29 ms | 24/925 | 0 → 64 |
| `64ef0dd` | 25.03 ms | 24.06 ms | 28/923 | 0 → 64 |

四轮各取从 P95 排名至最慢的 24 帧。在 96 帧中的 85 帧，最长阶段是 SwapBuffers 至 FrameCompleted。这一阶段平均 19.65 ms，其中 SwapBuffers 调用至返回 13.02 ms，返回至帧完成 6.64 ms。DequeueBufferDuration 平均 11.00 ms，可能与以上区间重叠，不能相加。UI 阶段 HandleInputStart 至 SyncQueued 平均 3.05 ms。优先在真机用 FrameTimeline、RenderThread 和 SurfaceFlinger 跟踪缓冲区可用时间与显示节奏。模拟器等待包括宿主调度，不能据此断定手机 GPU 满载，Kuikly 的后台工作也不会全部计入 UI 阶段。

**Android Baseline Profile。** `7beb1f1` 在 Kit 的 release AAR 内提供 [26 条规则](../gearui-kit/src/androidMain/baseline-prof.txt)，覆盖通用行、文字、图标、排版与 Kuikly 节点和渲染桥。筛选依据包括 Sample 运行时 ART 热方法。原 APK 直接安装时显示 verify，调用 ProfileInstaller 后仍未进入目标编译状态。下表两版均安装各自对应的 AGP dex metadata，核实 speed-profile / install-dm。新旧 APK 的三个 DEX 内容相同，嵌入的 baseline.prof 从 10,674 增至 11,038 字节。未对整个包强制全量编译。

| 安装匹配的 .dm | Activity 首帧中位数，10 次 | 固定手势两轮 P95 | gfxinfo 卡顿帧 | 两轮末行 |
| --- | ---: | ---: | ---: | ---: |
| 原有依赖规则 | 430.5 ms | 22.95 / 22.02 ms | 20/922 | 63 / 63 |
| 加入 Kit 规则 | 362.5 ms | 24.81 / 19.78 ms | 22/925 | 65 / 64 |

执行顺序为新、旧、旧、新。Activity 首帧中位数缩短 68 ms（15.8%）。固定手势的卡顿率从 2.17% 到 2.38%，未证明滚动改善。

**五秒连续滑动。** 与固定手势分开安装和采样，以原有规则、加入 Kit 规则、加入 Kit 规则、原有规则的顺序复测。每组取 Activity 首帧 5 次、内容首帧 3 次、主题切换 20 次的中位数，时间单位 ms。卡顿与 P95 均取系统 gfxinfo，PSS 为滑动结束后的单次读数。原始数据 continuous_load、reverse_load 按执行顺序各记录两组前后的宿主 1、5、15 分钟负载。

| 顺序与规则 | Activity | 内容 | 页面创建至内容 | 主题 | 末行 | 卡顿帧 | P95 | PSS (KiB) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 正序 · 原有 | 383 | 402 | 298 | 43.7 | 173 | 6/299 | 31 | 124451 |
| 正序 · 加入 Kit | 324 | 353 | 257 | 42.2 | 177 | 2/303 | 18 | 110494 |
| 反序 · 加入 Kit | 327 | 422 | 301 | 45.3 | 167 | 3/303 | 26 | 114836 |
| 反序 · 原有 | 1349 | 1757 | 987 | 187.8 | 147 | 63/220 | 81 | 112181 |

反序最后一组宿主一分钟负载从 6.00 升至 25.04，原包连续滚动 P95 从首轮 31 ms 升至 81 ms，内容首帧也显著变慢。保留该组数据，不合并估算收益。低负载下加入规则后首轮内容首帧缩短 49 ms，反序的对照受干扰，尚不能确认改善幅度。启动收益主要依据固定手势实验前独立采集的 Activity 首帧。连续滑动进度不同，PSS 单次读数不足以判断内存趋势。性能达标仍待真机复核。

**回归。** Android 单测 408/408、Python 161/161、25 项 Shell 检查、lintDebug 和 apiCheck 通过。最终脚本单段冒烟与构建检查有重叠，宿主负载 25.94 → 42.57，仅前进 5 行，gfxinfo 6/6 帧卡顿，P95 约 300 ms。该次仅验证采集链路，未纳入配对结果。按压测试首次截图超出 3.2 秒窗口，临时延长至 15 秒后通过，行和上下分隔线同为 #EBEBEC，相邻行仍为 #FFFFFF。

在专用测试设备上逐版全新安装。以下路径适用于本次 API 36 产物，其他 API 按 output-metadata.json 选择。仅装 APK 的复测省略 .dm，并记录实际 ART 状态。

```sh
./gradlew :gearui-kit:bundleReleaseAar :sample:assembleBenchmark
dir=sample/build/outputs/apk/benchmark
adb install-multiple "$dir/sample-benchmark.apk" "$dir/baselineProfiles/0/sample-benchmark.dm"
adb shell dumpsys package dexopt | grep -A2 '\[com.gearui.kit.sample\]'
python3 scripts/perf/android_frames.py "$ANDROID_SERIAL"
# 持续滑动另行全新安装后单独运行
CONTENT_RUNS=3 bash scripts/perf/android_perf.sh 5
```

### R4 · 2026-12-19 启动与列表复测

对照 `f36e9ab` 与 `64ef0dd`，前者沿用上轮 `ddc92f7` 的 Sample 包，APK 和 iOS 可执行文件 SHA-256 均与上轮一致。见[复测数据](./RELEASE_1.1_R4_FOLLOWUP.json)。两版首页和性能页显示相同内容，保留原来的第二帧打点。

**代码与回归。** 同一 App 内相同矢量路径、视口和像素尺寸共用几何数据，着色仍在绘制时执行。缓存上限 64 项，超过 4,096 字符的路径不保留。首页组件按分类一次分组。普通 Cell 跳过恒为 1 的透明度图层，全宽行跳过缩放动画。无分隔线的列表不再为分隔线订阅按压，有分隔线的行共享按压计时。浮层栈为空时跳过滚动事件筛选。

Android 单测 408/408，iOS 原生与 Chrome 各 407/407，均无跳过，apiCheck、25 项 Shell 守卫和 157 项 Python 测试通过。iOS Release 的 testDirtyEditor 通过。testBottomNavPicker 首次运行时 XCTest 终止旧进程超时，显式终止后单独重跑通过。Android 交互 25/25。长按首页 ButtonGroup 时，上下分隔线从 #E7E7E7 变为 #EBEBEC，行背景同色，两侧相邻行仍为 #FFFFFF。

**Android。** Android 16 arm64，1080 × 2400、420 dpi，benchmark，模拟器 `-gpu host`，Apple M1 Max。相同的优化前 APK 在宿主 GPU 上用上轮往返手势得到 12/259 卡顿帧（4.63%），而上轮 SwiftShader 为 108/111（97.30%）。仅渲染环境及负载差异已足以影响结论。往返手势有时会带动外层页面，因此以下两版统一使用五秒单向连续滑动并核验联系人行号前进。

| Android 指标 | 优化前 | 优化后 |
| --- | ---: | ---: |
| Activity TTID 独立 5 次中位数 | 1,494 ms | 1,165 ms |
| 首页内容首帧 3 次中位数 | 3,974 ms | 1,614 ms |
| 页面创建至内容首帧逐次差值中位数 | 3,141 ms | 1,263 ms |
| 主题切换 20 次中位数 | 216.5 ms | 82.0 ms |
| 首个可见行 | 0 → 124 | 0 → 84 |
| gfxinfo 卡顿率 | 76/166（45.78%） | 67/153（43.79%） |
| gfxinfo P95 | 97 ms | 113 ms |
| 慢 UI 线程 / 慢绘制命令 / 慢位图上传 | 41 / 73 / 11 | 42 / 64 / 9 |
| 滚动后 PSS | 92,564 KiB | 102,064 KiB |

宿主 1 分钟负载在两轮分别为 43 → 106、106 → 43。内容首帧仍高于 1,200 ms 目标，未证明稳定加速。TTID 的计时起点与进程时钟不同，不直接相减。Android 卡顿远超 3% 目标，P95 变差且实际滑动距离不同。慢绘制命令仍最常见，各计数可重叠。真机应优先用系统帧跟踪区分 UI 线程、RenderThread 和 GPU 等待，并在相同滚动距离下复核内存增长。

**iOS。** iPhone 17 / iOS 27.2 模拟器，arm64 Release。先用 simctl 启动，再由 XCTest 激活应用读取首页打点。读取后校验原 PID 仍指向原安装路径，缺少或重复打点都会失败。优化版曾遇到模拟器拒绝启动测试进程（Busy），该轮无有效数据，完整重跑三次。

| iOS 指标 | 优化前 | 优化后 |
| --- | ---: | ---: |
| 三次首页内容首帧（ms） | 798 / 629 / 629 | 628 / 669 / 628 |
| 首页内容首帧中位数 | 629 ms | 628 ms |
| 启动至页面创建中位数 | 482 ms | 484 ms |
| 页面创建至内容逐次差值中位数 | 156 ms | 144 ms |

两版模拟器启动均低于 1,000 ms，整体基本持平。上次 XCTest 直接启动同一优化前包的中位数 3,150 ms 包含自动化启动环境的影响。不能把跨启动方式的差距归因于代码。样本少，宿主负载高，保留真机预算与读屏复核。

复跑时在两版分别构建安装 Sample，使用同一份新脚本。

```sh
python3 scripts/acceptance/interactions.py android "$ANDROID_SERIAL" --only navigation_picker,dirty_editor,dialog,picker
python3 scripts/acceptance/android_row_press.py "$ANDROID_SERIAL"
CONTENT_RUNS=3 bash scripts/perf/android_perf.sh 5
python3 scripts/perf/ios_perf.py "$UDID" --simctl-startup --runs 3 --sample-sha "$SAMPLE_SHA"
```

### R4 · 2026-12-19 编辑页与性能

**编辑页。** Sample 源码 `ddc92f7`。Android 16 arm64 模拟器 benchmark 10/10，iPhone 17 / iOS 27.2 模拟器 Release 的 `testDirtyEditor` 通过。确认框打开时标题和两个操作均可访问，后台输入框和触发按钮隐藏。取消后可以访问草稿 abc，继续输入得到 abcd，切后台再返回后可放弃并回到上页。Android 使用 UIAutomator 压缩树，完整视图树仍包含后台节点。iOS 使用 XCTest 的可访问元素查询。两个测试都主动点回编辑框，无法证明读屏焦点自动恢复。

安装对应 Sample 后复跑。iOS 需要 XcodeGen 和已启动的模拟器。

```sh
python3 scripts/acceptance/interactions.py android "$ANDROID_SERIAL" --only dirty_editor
(
  cd sample/iosApp/AccessibilityAudit
  xcodegen generate --quiet
  xcodebuild test -project GearUIAccessibilityAudit.xcodeproj -scheme AuditUITests \
    -destination "id=$UDID" -parallel-testing-enabled NO \
    -only-testing:AuditUITests/SampleAccessibilityAuditTests/testDirtyEditor
)
```

**同机采集。** Apple M1 Max。对照 `v1.0.0`（`e5e32e9`）与开发版 `ddc92f7`，性能页源码相同。各平台在同一模拟器先装基线，再卸载重装开发版。两轮串行，保留[启动样本、负载、内存及制品摘要](./RELEASE_1.1_R4.json)。下表为本次观测值。宿主负载波动大，样本少，不能据此认定版本间存在稳定差异。内容首帧是启动代理指标，未直接测量首次可交互时间。

| 平台与指标 | 1.0.0 | 1.1 开发版 | 对照预算 |
| --- | ---: | ---: | --- |
| Android 内容首帧中位数，3 次 | 2,191 ms | 1,580 ms | 超出 1,200 ms 目标 380 ms |
| Android Activity 首帧 TTID 中位数，5 次 | 1,279 ms | 2,296 ms | 独立采样，需复核 |
| Android 主题切换中位数，20 次 | 236.7 ms | 85.4 ms | ≤ 120 ms |
| Android gfxinfo 卡顿帧，5 秒 | 18/18（100%） | 108/111（97.30%） | 未达低于 3% 的目标 |
| Android 应用内滚动卡顿率 | 37.5% | 22.1% | 帧时钟对照 |
| Android 滚动后 PSS | 98,099 KiB | 99,392 KiB | 增加 1,293 KiB |
| iOS 内容首帧中位数，5 次 | 3,204 ms | 3,150 ms | 超出 1,000 ms 目标 2,150 ms |
| iOS 进程启动至页面创建中位数 | 2,922 ms | 2,876 ms | 含 XCTest 启动环境影响 |
| iOS 页面创建至内容中位数 | 282 ms | 258 ms | 按每次配对计算 |
| iOS 主题切换中位数，20 次 | 53.1 ms | 38.8 ms | ≤ 120 ms |
| iOS 应用内滚动卡顿率，5 秒 | 0.0% | 0.0% | < 3% |
| iOS 模拟器进程 RSS | 512,592 KiB | 496,096 KiB | 宿主最后一次采样 |

Android 16 arm64，1080 × 2400，420 dpi，ANGLE / SwiftShader 软件渲染。两版使用 `:sample:assembleBenchmark`，沿用 Release 代码，关闭调试和混淆。TTID 来自 `am start -W -S`，丢弃预热一次。开发版 TTID 中位数增加 1,017 ms，五次读数从 4,602 ms 连续降至 1,622 ms。首页内容另做三次冷启动，两组不能相减。软件渲染下两版 gfxinfo 都严重超标，基线只有 18 帧。真机优先复核 TTID 和 RenderThread 帧耗时。

iOS 使用 iPhone 17 / iOS 27.2，arm64 Release，XCUITest 在首页搜索 Performance，读取应用内打点并驱动列表滑动。每 0.5 秒用 `ps` 按安装路径采样。RSS 不等同于 iPhone 的物理内存占用。滚动统计取 Compose 帧时钟，未跟踪 Core Animation 提交。两版启动耗时主要集中于页面创建前，真机应先在无 XCTest 的冷启动下复核。

```sh
# 在各自版本构建并安装 Sample，用包含本次测试的工作区驱动两个版本。
CONTENT_RUNS=3 bash scripts/perf/android_perf.sh 5
python3 scripts/perf/ios_perf.py "$UDID" --xctest --runs 5 --sample-sha "$SAMPLE_SHA"
```

**早期 Android 脚本冒烟。** Android 16 arm64 模拟器，非 debuggable 的 benchmark 包，`CONTENT_RUNS=1 bash scripts/perf/android_perf.sh 2`。修复录制按钮定位和 UI 树读取占用录制窗口的问题后，TTID 两次中位数 3,885 ms，内容首帧单次 5,448 ms，20 次主题切换中位数 693.1 ms，应用内 80 个帧间隔 P95 168.6 ms，gfxinfo 39 帧 P95 350 ms，滚动后 PSS 89,510 KB。并行编译导致宿主重载，未与同机基线比较，不能作为性能达标证据。

**R5 预审。** 暂不发布。S1–S7 和已有 R1/R2 证据来自不同开发提交。`com.gearui:gearui-kit-android:1.1.0-local.2` 只做过隔离消费验证。未确定最终候选 SHA 和正式制品。R3 尚缺 OHOS 签名与设备运行，R4 尚缺真机性能、TalkBack 和 VoiceOver。待这些项通过后，在同一候选提交上复跑发布门禁并更新制品记录。

## 1.1.0-beta1 候选验收（2026-11-25）

候选库来自 `75fd75c0`，由 `publishToMavenLocal` 写入独立的本地 Maven 仓库。
下游验收使用 `privchat-app@acf253f5` 和 `privchat-ui@a1931ca` 的临时检出，
禁用两处 Kit composite substitution，并显式依赖 `com.gearui:gearui-kit:1.1.0-beta1`。

- **Android 组合路径通过**（Galaxy S22，Android 15，Debug Sample）。底栏 → Picker 五项通过：打开、模态背景隐藏、取消保留广州、确认改为深圳、系统返回先关浮层；每种关闭只记一次。另通过表单对话框、Picker、ActionSheet 和 BottomSheet 共 15 项，其中对话框第一次返回只收键盘。
  复跑命令：`python3 scripts/acceptance/interactions.py android <serial> --only navigation_picker,dialog,picker,actionsheet,bottomsheet`。
  模态隔离验证使用 `uiautomator dump --compressed`，未压缩树仍可能包含被排除的背景节点。
- **读屏焦点**：Android Sample 在原生模态层挂载后、隐藏背景前捕获原焦点。挂载前的 `rootView` 可能只是浮层自身，无法从背景找到触发者。
  Android 14 模拟器用触摸探索服务和 `UiAutomation.findFocus(FOCUS_ACCESSIBILITY)` 观察到「选择城市 → 城市选择器 → 选择城市」。
  真人朗读与 VoiceOver 焦点还需单独验收。
- **iOS 组合路径通过**（iPhone 17 Pro 模拟器，iOS 27）。XCUITest 分别通过 `testBottomNavPicker` 和 `testDialogInputAndDismiss`，覆盖模态背景隐藏与恢复、取消保留原值、确认提交新值及回调计数，以及键盘弹出时确认按钮可点击、确认后键盘退出。
  iPhone 16 Pro Max 真机已连接，Xcode 开发描述文件不含该设备，真机验收仍开放。
- **PrivChat Android 候选制品**：`dependencyInsight` 确认解析到 `gearui-kit-android:1.1.0-beta1`，`assembleLocalDebug` 成功。Android 14 模拟器安装后进入本地版登录页，前台进程存活，进程的 AndroidRuntime 日志无启动崩溃。
  使用仓库的隔离 IM/PG/Redis 夹具和新注册的测试账号，进入消息页、关闭首次通知对话框，从真实底栏切到「我」并打开设置和外观页。
  登录页的语言 ActionSheet 可打开，系统返回关闭浮层并保留登录页。测试只连接本地夹具。
- **PrivChat iOS 候选制品**：同一隔离制品配置完成 `:privchat:linkPodDebugFrameworkIosSimulatorArm64`，生成 arm64 模拟器的 `PrivChat.framework`。运行时验收在 iOS Sample 上完成，PrivChat iOS 宿主尚未安装运行。

设备和构建日志保存在本机 `build/acceptance/1.1-75fd75c0/`。候选制品仅写入本地 Maven 仓库。

## 1. 1.0.0 目标

1. **冻结的公开 API。** Token 与组件 API 在 `binary-compatibility-validator`
   下保持稳定；破坏性变更必须附迁移说明。1.0 前的 token API 整合已完成；
   下游消费方（`privchat-ui`、`live-chat`、`lms-app`）已针对冻结形态重新
   编译。
2. **通过验收的、符合 GearUI 自己的
   [VISUAL_SPEC.zh-Hans.md](./VISUAL_SPEC.zh-Hans.md) 的视觉一致性**（iOS 与
   Android），记录在案的偏差是唯一的差异。
3. **通过验收的无障碍**：名称/状态/角色语义用读屏器验证，而不只是
   `idb ui describe-all`。
4. **实测性能**对照预算：Android TTI ≤ 1200 ms、iOS ≤ 1000 ms、
   Web ≤ 1800 ms、滚动掉帧 < 3%、主题切换 ≤ 120 ms——并记录硬件、
   负载与方法。预算是目标，尚不是实测成绩。
5. **四平台证据**：Web 交互验收与 HarmonyOS 真机通过，各自独立于编译。
6. **按计划关闭组件缺口**：[COMPONENT_COVERAGE.zh-Hans.md](./COMPONENT_COVERAGE.zh-Hans.md)
   中的 P2 清单、日期格式国际化、React Aria 风格的无障碍状态模型。

## 2. 当前已验证

`68fc1a4`（2026-09-20，即已发布的 beta3 线）上的本地门禁：

| 门禁 | 结果 |
| --- | --- |
| Android Kotlin 测试 | 198 通过 + lint + apiCheck |
| Chrome Kotlin 测试 | 197 通过（headless） |
| iOS 模拟器 Kotlin 测试 | 197，经 `scripts/ios_native_tests.sh` 链接真实 Kuikly 宿主 |
| Token 编译器测试 | 119 通过；生成默认值与源码一致 |
| Shell 守卫 | 全部 `scripts/ci/check_*.sh` 通过 |
| Sample 构建 | Android / Web / iOS 模拟器构建、安装、启动 |
| Maven staging | 六个模块；AAR 含 97 个图标资源；独立制品消费方编译通过（Android、JS、三个 iOS target） |
| 消费方构建 | privchat-app 的 Android 与 iOS 针对 kit 编译通过 |

真机验收（2026-09-18，iPhone 17 Pro 模拟器 + Android 真机）：关键的
键盘/浮层/主题清单端到端跑完；发现并修复四个缺陷（含一个 iOS
ContextMenu 崩溃）。组件级真机通过：BottomSheet（遮罩/抓手/BACK/
边缘滑动关闭、主题切换）、Dialog（BACK/边缘滑动/点外默认不关闭
ConfirmDialog）、Drawer、ContextMenu、Input（输入、IME 动作、原生
maxLength、暗色主题、Android 字体缩放 1.3）、Popover、Select（开合）。

手势仲裁（2026-09-22，Weey 生产构建，Android 真机）：
Navigator/TabPager 侧滑返回契约——页面优先仲裁、全宽 1:1 卡片跟手、
栈底双向 overscroll 张力、拖动无反向滚动顿挫——逐帧在真机验证。

组件清单中的其余部分**仅静态扫描**：源码已审查、守卫已通过，未经真机
验收。源码扫描不是视觉或行为通过；逐组件验收对照必需检查项跟踪
（默认/长按/空态/大数据、按压/禁用/加载/焦点、亮/暗/强调色/形状实时
切换、浮层生命周期、逐平台证据）。

**性能**（2026-09-28，sample 性能基准页，`scripts/perf/`）。

Android — Xiaomi 12 Pro（2201122G），Android 16，120 Hz，`benchmark` 构建类型
（release 代码、不可调试）：

| 指标 | 结果 | 预算 |
| --- | --- | --- |
| 冷启动到首页内容（应用内打点：进程启动 → 首页列表第一帧），5 次冷启动 | 中位 310 ms（306–357）：到页面 60，页面 → 内容 250 | ≤ 1200 ms |
| Activity 首帧，`am start -W -S` TotalTime，10 次冷启动 | 中位 297 ms（293–304） | — |
| 切换主题，整个 App（本页约 200 个组件）连切 20 次（状态改变 → 其后第二帧） | 中位 36.9 ms，P90 44.5，最大 51.1 | ≤ 120 ms |
| 1000 行 `List` 快速滑动 5 秒，`dumpsys gfxinfo` | 496 帧，卡顿 0.20 %，P50 8 ms，P99 11 ms | < 3 % |
| 同样的滑动，应用内帧间隔 | 589 帧，帧间隔 8.2 ms，卡顿 1.3 % | < 3 % |

同一台设备上 **debuggable** 包首帧 1496 ms、切主题 125 ms——启动慢了五倍。可调试包会关闭
ART 的优化，测的是调试器而不是 kit。请测 `benchmark` 构建。

iOS 26.2 模拟器，Release 包（回归基线——模拟器跑在 Mac 的 CPU 上）：冷启动到首页内容
中位 1030 ms——到页面 764，页面 → 内容 270；切主题中位 36.8 ms；滑动 300 帧、帧间隔
16.6 ms、卡顿 0.0 %。kit 占的那段（页面 → 内容）两端几乎相同（250–270 ms）。iOS 多出来的
部分都在页面创建之前：模拟器上加载 81 MB 静态链接二进制、宿主与 Kuikly 的启动。要在 iOS
真机上测过才能对照 1000 ms 预算下结论。

## 3. 开放风险与限制

逐条的完成条件与状态以下文 §8「1.0 发布门禁」为准；本节只是概览。

- **读屏器与焦点遍历**：语义已实现并有 Android 节点树与 iOS 无障碍审计的自动证据（beta8：180/180
  页面×主题，对比度 0），但没有记录过 TalkBack / VoiceOver 的人工通过。
- **性能**：Android 2022 旗舰（小米 12 Pro，benchmark 构建）全部达标；iOS 只有模拟器 Release
  数字（冷启动中位约 1030 ms，主要耗在 Kotlin 页面创建之前）；未测中低端安卓；nightly 未实现。
- **Web**：全部示例页亮暗加载/滚动/缩放（beta8：180/180）与 320 宽窄屏（88/88）通过；键盘操作、
  焦点顺序与 Safari/WebKit 未验收。
- **HarmonyOS**：构建证据（kit 编译、sample 链接）；无运行时验收。
- **渲染器限制**：模糊因四个上游缺口默认关闭（[VISUAL_SPEC.zh-Hans.md](./VISUAL_SPEC.zh-Hans.md) §5）；
  iOS 不跟随 Dynamic Type（Kuikly 默认关闭字号缩放）；Android 系统键盘配色只随系统深浅色
  （平台无接口）；Kuikly 文本框焦点偶发串扰登记为已知限制（kit 侧 5 处规避，见 E3）。
- **已关闭的 beta3 携带决策**：原生字号刻度（beta4 定为参考刻度默认、`Typographies.Platform`
  可选）与 iOS 密码可见切换（beta3 实现）已在 E3 关闭，不再是开放项。
- **RTL**：类型化语言包已有；Kuikly 不转发布局方向，不支持（D4）。
- 视觉：两端首屏亮暗、页尾、交互路径与窄屏已有验收记录（D2、beta8 窄屏）；完整状态覆盖
  （按下/禁用/加载/焦点/错误、长文/空/大数据、亮暗与强调色热切换）尚未逐组件完成。

## 4. 发布流程

候选门禁——未提交源码上的本地成功不算批准：

1. 提交完整的候选（token 源码、生成代码、测试、API 基线、迁移说明、
   资源）。绝不发布部分跟踪的树。
2. 运行 [COMPONENT_SPEC.zh-Hans.md §8](./COMPONENT_SPEC.zh-Hans.md) 的
   全部检查，并要求该确切提交上的远程 CI 绿灯。生成 API dump 不等于
   校验它。
3. 检查受支持的消费方、完整 iOS 宿主、Android/Web sample 与关键的
   键盘/浮层/主题路径；显式记录未测试的目标。
4. 在 macOS 上 stage 全部六个 Maven 模块；检查资源、元数据、KLib 与
   sources。composite 源码构建不能测试 Maven 消费。
5. 审查破坏性变更与渲染器限制，获得批准，然后设定版本/tag 并对该确切
   候选签名上传。

发布（Central Portal，经 `com.vanniktech.maven.publish`）：

```bash
export ORG_GRADLE_PROJECT_mavenCentralUsername=<token_name>
export ORG_GRADLE_PROJECT_mavenCentralPassword=<token_secret>
export ORG_GRADLE_PROJECT_signingInMemoryKey=<base64_gpg_private_key>
export ORG_GRADLE_PROJECT_signingInMemoryKeyPassword=<passphrase>
./gradlew :gearui-kit:publishToMavenCentral
```

必须在 macOS 上发布——三个 iOS target 在别处构建不出来，在 Linux 上它们
会被静默地从上传中缺失。除非明确要用特定子密钥，否则不要设置
`signingInMemoryKeyId`；在那里放主密钥 id 会让所有签名任务以
"no configured signatory" 失败。以 Portal 为准而不是相信 Gradle 的退出
码：beta1 的 `publishToMavenCentral` 报了 BUILD SUCCESSFUL 却没有上传
（bundle 只能直接 POST 到 Portal API，`publishingType=USER_MANAGED`，
它会停在 VALIDATED，让最终发布保持为人工决策）。仅本地 staging：

```bash
./gradlew :gearui-kit:publishToMavenLocal \
  -Dmaven.repo.local=/tmp/gearui-staging \
  -PPOM_VERSION=<version> -PsigningInMemoryKey=
```

Beta 限制必须披露；已知的崩溃/数据丢失/输入阻塞回归不是可接受的 beta
注意事项。

## 5. 复现门禁

```bash
./gradlew :gearui-kit:cleanTestDebugUnitTest :gearui-kit:testDebugUnitTest \
  :gearui-kit:apiCheck :gearui-kit:lintDebug :sample:assembleDebug \
  :sample:jsApp:jsBrowserDevelopmentWebpack
CHROME_BIN='/Applications/Google Chrome.app/Contents/MacOS/Google Chrome' \
  ./gradlew :gearui-kit:jsBrowserTest
python3 -m unittest discover -s scripts/tests -p 'test_*.py'
python3 scripts/generate_tokens.py --check
for check in scripts/ci/check_*.sh; do bash "$check" || exit; done
bash scripts/ios_native_tests.sh   # needs -PgearuiIosTestHostDir host
```

## 6. 维护

门禁重跑或组件获得真机验收时更新 §2；发现新限制时把条目移入 §3，移出
§3 必须有记录在案的证据。过期的里程碑报告直接删除，不堆积——git 历史
就是档案。

## 7. beta7 发布门禁（2026-09-29 立项）

beta7 不是「修几个 bug 再发」。§1 目标、§3 开放风险、[COMPONENT_COVERAGE.zh-Hans.md](./COMPONENT_COVERAGE.zh-Hans.md)
§3 缺口和已采纳的移动业务能力，全部并入本门禁。历史竞品对照已完成决策并删除，以本表为唯一验收依据。
每一项以证据判定完成：单测、sample 路径、真机截图或日志、脚本输出，逐项写进 §2。编译通过不算任何一项的验收。
做不到的项写明缺什么（设备、上游、决策），标「外部阻断」，发布前由维护者逐条放行或推迟，不能静默略过。

状态：☐ 未开始 · ◐ 进行中 · ☑ 完成（附证据） · ⛔ 外部阻断 · ⏸ 维护者推迟

### A. 发布卫生

| 编号 | 内容 | 验收证据 | 状态 |
| --- | --- | --- | --- |
| A1 | 推送主线；候选提交上远程 CI 全绿（含 iOS job） | CI run 链接与各 job 结论 | ☑ 候选代码 db346b3：CI（含 iOS job）与 Guardrails 全绿；本记录提交的 CI 见 BETA7_ACCEPTANCE |
| A2 | 下游迁移：privchat-ui、live-chat、lms-app 对候选提交编译通过；privchat-app Android/iOS 编译 | 各仓迁移提交与构建日志 | ☑ 以 db346b3 代码重编：privchat-ui、privchat-app、lms-app、live-chat Android 编译通过；iOS 此前 privchat-app/live-chat/lms-app 链接通过（本轮无下游所用签名变更）；Weey 正式包真机验证 |
| A3 | 历史竞品对照的已采纳事项归入 B/C 组，删除过时对照文档 | B/C 门禁与文档清理提交 | ☑ B/C 条目已列全；历史比较留在 git 历史，不再作为发布规范 |

### B. 移动业务能力补强

| 编号 | 内容 | 验收证据 | 状态 |
| --- | --- | --- | --- |
| B1 | 协议同意行：Text 支持内联可点链接片段；默认不勾选的 Checkbox；点链接只打开链接、不勾选；读屏可达 | 单测 + sample 页 + 双端真机点击验证 | ☑ `LinkPiecesTest` 7 例；sample `agreement`；iOS 与 Android 真机点击：点《用户协议》只弹出打开、勾选不变，点其余文字切换勾选；iOS 读屏：勾选框读整句加状态，每个链接为独立按钮。注：Kuikly 不分发 `LinkAnnotation` 点击、不给字符位置，故 `LinkedText` 逐字排版 |
| B2 | LoadMore 列表尾：idle/loading/error/exhausted，停留底部不连发，失败可重试，文案进语言包 | 状态单测 + sample 订单列表 + 真机滚动 | ☑ `LoadMoreTest` 6 例（仅空闲且尾部可见才请求、加载中不重发、失败等用户、追加页推出尾部不连发）；sample `loadmore`；iOS 截图失败态；Android 真机点重试后第 3 页加载 |
| B3 | Input 格式化层：原始值/显示值/光标映射分离；手机号 3-4-4、银行卡四位分组、身份证末位 X | 纯函数单测 + 真机粘贴、中间插删、中文输入法 | ◐ 自动部分真机通过（逐位输入、跨分隔符删除、未满时中间插入）；发现快速连发按键丢字、满号用方向键插入偏一位；中文输入法组字/粘贴/选区替换待人工（见 BETA7_ACCEPTANCE 人工检查） |
| B4 | Calendar 周起始由语言包决定，简体默认周一、繁体按香港惯例默认周日 | 单测 + 截图 | ☑ 简体周一、繁体按香港惯例周日；FormatStringsTest 与 iOS 日历证据 |
| B5 | 数字缩写（万/亿，随语言包）与中文相对时间，放在 i18n 格式化层 | 单测（边界值、四语言） | ☑ `FormatStringsTest`（万/亿边界、向下取整、负数、K/M/B、相对时间六档含跨年与时钟超前）；语言包现为简体、繁体、英文三种，没有第四种 |
| B6 | Picker 稳定 ID 与 label 分离；Cascader 区分叶子/未加载/加载中/失败/空；地址三级联动示例 | 单测（同名节点、改父项、过期结果丢弃）+ 真机 | ☑ 稳定值 Picker 与可取消 Cascader 有单测；Android 真机：联动选到无下级的「香港特别行政区」可确认，同名节点按 value 区分 |
| B7 | DatePicker 最小/最大日期、年/月/日与时间精度、分钟步长与过滤 | 单测（闰日、月末、跨年、过滤后空列）+ 真机 | ☑ 上下界、精度、过滤、步长有边界单测；按列按需计算（默认区间几百次检查）；Android 真机：10 月 31 日滚回 9 月落到 30 日，确定写回 2026-09-30 |
| B8 | Form：类型化字段值、dirty/touched/validating、触发策略、异步校验版本保护、服务端字段错误注入 | 单测（慢请求不覆盖新值、离开组合不写回）+ sample 表单 | ☑ 类型化异步表单有单测（含同值校验合并、初始值变化保留输入）；Android 真机：taken 离焦后显示「用户名已被使用」，改值后旧结果不覆盖新值，注入服务端错误显示，提交输出类型化值 |
| B9 | NumberField 精确十进制（对称 parser/formatter、暂态输入）；Stepper 可选输入（`editable`，默认关） | 单测 + 真机 | ☑ 精确十进制有单测；Android 真机读 inputType：非负整数字段为数字键盘（0x2），小数/负数字段为文本键盘（0x1，Kuikly 无小数键盘）；Stepper 默认只读，`editable` 可开 |

### C. 组件覆盖（来源：COMPONENT_COVERAGE §3）

| 编号 | 内容 | 验收证据 | 状态 |
| --- | --- | --- | --- |
| C1 | P2：独立 ListBox、YearPicker、日期/时间分段字段与本地化格式、Toolbar、SubMenu、IndexBar | 每个组件：API 基线、单测、sample 页、双端真机截图 | ☑ 全部 P2 入口已进 API、注册表、sample；Android 亮暗逐页判定并修复（见 BETA7_ACCEPTANCE D2）。维护者 2026-10-01 决定：分段日期时间（DateField/TimeField）是桌面键盘录入模式、YearPicker 与 DatePicker 年精度重复，二者在发布前删除；SubMenu（逐级进入的操作面板）与 ActionSheet、Cascader 重叠，一并删除；选型见 COMPONENT_SPEC「选择类组件选型」 |
| C2 | P3：Kbd、ColorPicker 家族、Meter、User、Code/Snippet | 同上 | ☑ 全部 P3 入口已进 API、注册表、sample；Kbd/Code 文字错位已修；ColorPicker 滑条为纯色登记为偏差 |
| C3 | 注册表、README 索引、COMPONENT_COVERAGE、语言包、API 基线同步 | 守卫全绿 | ☑ 注册表、README 索引、语言包、API 基线同步；门禁全绿 |

### D. 运行时验收

| 编号 | 内容 | 验收证据 | 状态 |
| --- | --- | --- | --- |
| D1 | 读屏：Android TalkBack 真机逐页遍历，记录朗读文本；iOS 以 XCUITest `performAccessibilityAudit` 审计全部页，关键家族 VoiceOver 真机抽检 | TalkBack 朗读日志、审计报告、问题清单与修复提交 | ◐ 对比度已修（色板+组件+品牌派生，PaletteContrastTest 守护）；点击区域按规范与 iOS 27（HIG 44×44）落地，真机实测 44，iOS 审计无点击区域问题；iOS 审计/Android 节点树在候选上重跑；TalkBack/VoiceOver 需人工 |
| D2 | 视觉：全部 sample 页 × 亮/暗 × Android 真机与 iOS 截图归档，对照 VISUAL_SPEC 逐页判定 | 截图目录 + 逐页结论 + 偏差登记 | ☑ 两端首屏亮暗 + 滚动到底审查并修复；两端交互验收（表单/选择器/下拉/弹层/键盘避让）Android 41/41、iOS 36/36（含软键盘）；Web 182 页冒烟与弹层缩放全过；偏差已登记 |
| D3 | 大字号/适老化：Android 字号 1.3 与最大、iOS 最大动态字号，全部页截断/溢出 | 截图 + 问题清单与修复 | ⏸ 维护者决定推迟到下一阶段（2026-09-29） |
| D4 | RTL：Android 强制 RTL 布局方向逐页检查 | 截图 + 问题清单 | ⛔ 不支持：Kuikly 不转发系统 RTL，根部提供 RTL 布局方向也不镜像；已记为上游问题；kit 无从右到左语言包 |
| D5 | 性能：iOS 真机（iPhone 16 Pro Max）冷启动、切主题、滚动，对照 §1 预算 | `scripts/perf` 输出 | ◐ 模拟器 Release 20 次冷启动（主机负载 36–49，结果偏保守）：中位 989.5 ms（预算 1000）、p90 1082；切主题 46.1 ms；滚动 p95 16.9 ms、掉帧 0.3%；原始数据已存；真机数字待维护者 iPhone |
| D6 | Web：浏览器自动化逐页交互与 viewport 缩放 | 脚本与结果 | ☑ 186 页亮暗冒烟（加载/滚动/缩放）与弹层缩放确定性测试通过；Kuikly Web 运行时依赖 jsdelivr CDN 已记录 |
| D7 | HarmonyOS：DevEco 模拟器运行 sample 全部页；真机验收 | 模拟器截图；真机为外部阻断 | ⛔ 共享库及 unsigned HAP 构建通过；缺签名模拟器与真机运行环境 |
| D8 | 国产 ROM 矩阵：小米已有；华为、OPPO、vivo | 各机型截图 | ⛔ 缺设备 |

### E. 已知限制处置

| 编号 | 内容 | 验收证据 | 状态 |
| --- | --- | --- | --- |
| E1 | 圆角↔直角热切换原生边框不刷新：kit 侧能规避则修，否则登记并附最小复现 | 修复提交或复现工程 | ☑ 3ef6158 的装饰层按尺寸/形状/描边重建；Android 真机与 iOS 模拟器材质页圆角↔直角热切换边框与阴影即时刷新 |
| E2 | 模糊的四个上游缺口：整理成可直接提交的 Kuikly issue | issue 草稿；提交由维护者决定 | ◐ 上游 issue 草稿（模糊 4 项 + RTL、iOS 省略号、最小触摸目标、iOS 自动更正、Web CDN）待维护者审阅后提交 |
| E3 | beta3 携带决策：原生字号刻度、iOS 密码可见切换、Kuikly 文本框焦点串扰——给出决策与实现，或登记为已知限制 | 决策记录与提交 | ☑ 原生字号刻度 beta4 已定（参考刻度默认、Platform 可选）；iOS 密码可见 beta3 已实现（单行限制已记）；焦点串扰登记为已知限制（kit 侧 5 处规避） |

### F. 发布

F1：[COMPONENT_SPEC.zh-Hans.md §8](./COMPONENT_SPEC.zh-Hans.md) 全部门禁与远程 CI 在确切候选提交上通过；六模块 staging 检查；
发布到 Central 并以 Portal 核对；tag `v1.0.0-beta7`；官网同步；下游切到 beta7。A–E 全部 ☑，或 ⛔ 项经维护者逐条放行。

2026-10-01 状态：维护者批准按现状发布 beta7——B3、D1 的人工检查与 D5 真机数字在 CHANGELOG
中列为未验证，D3/D4/D7/D8 不在本 beta 覆盖范围，E2 草稿留在本地。已从 release 提交发布到
Central 并打 tag `v1.0.0-beta7`。官网同步与下游切到 beta7 另行进行。

## 8. 1.0 发布门禁（2026-10-05 立项）

唯一的 1.0 未完成清单。每项写明完成条件；☐ 未开始，◐ 部分，☑ 完成，⊘ 限定支持（不做，但对外承诺一致）。
1.0 不再新增组件；补的是稳定性证据与对外承诺。API、视觉默认值、行为契约分开评审：
尺寸、间距等默认值变化记为「视觉」，不当作 API 破坏；字符串图标改 `IconSource`（beta8）这类才是源码兼容性变化。

### G. 契约冻结

| 编号 | 内容 | 完成条件 | 状态 |
| --- | --- | --- | --- |
| G1 | 公开 API 冻结 | 全部公开组件逐个评审（参数名、默认值、命名一致性），改动一次做完；RC1 时保存冻结基线（API dump 与 tag 绑定），RC 之后任何删除、改签名、改默认行为都要有逐条审查记录，不能靠「改代码再刷新 dump」保持绿灯；`enabled`/`disabled` 的家族边界按规范保留，不机械统一 | ☐ |
| G2 | 公开行为契约冻结 | 写明并测到：受控值与回调的时序、确认/取消、关闭原因、异步结果晚到与取消、焦点恢复、禁用与只读的区别；关键行为有回归测试（`apiCheck` 查不到这些） | ☐ |
| G3 | 主题与 Token 契约 | 关键色、亮暗、圆角、字体可独立切换，打开中的弹层同步更新；DTCG 支持范围、单位映射、错误处理写明，不支持的数据报错，不静默忽略 | ◐ 圆角↔直角热切换已修（E1）；其余未验收 |

### H. 必须修的缺陷（可达即修）

| 编号 | 内容 | 完成条件 | 状态 |
| --- | --- | --- | --- |
| H1 | 输入丢字 | 普通与格式化输入框在连发、逐字、粘贴、选区替换、中文 IME 组字下都不丢字 | ◐ 格式化连发已修（a939c9d：Android 40/40、iOS 10/10）；普通输入框连发 10/10；粘贴 6/6；选区替换与 IME 组字未测 |
| H2 | 光标错位 | 已填满的格式化号码中用方向键移到中间插入，光标与插入位置一致（beta7 记录：落在左边一位） | ☐ |
| H3 | 大字号裁字 | Android 字号 2.0、iOS 最大字号下无文字被裁 | ◐ 行高不随字号已修（36bde64）；固定高度的小号 Tag 等仍裁字 |
| H4 | 错误焦点 | 焦点不落到错误的输入框；弹层关闭后焦点回到触发处 | ◐ Kuikly 焦点串扰登记为限制（E3，kit 侧 5 处规避）；焦点恢复未验收 |
| H5 | 点击区重叠 | Android 节点树审计无相邻可点区域重叠（测量假象需逐条说明） | ◐ 可编辑 Stepper 已修（6a854ac）；SearchBar 一处待复核；ComboBox 两处为展开面板覆盖的测量假象 |

### J. 验收

| 编号 | 内容 | 完成条件 | 状态 |
| --- | --- | --- | --- |
| J1 | 读屏人工验收 | TalkBack 与 VoiceOver 走完主要组件：朗读名称/角色/状态、阅读顺序、弹层内焦点与关闭后焦点回归；问题入 H 或 G2 | ☐ |
| J2 | 中文 IME | 搜狗与系统拼音下：组字、候选上屏、选区替换、粘贴，覆盖普通、格式化、多行输入 | ☐ |
| J3 | 真机性能 | iPhone 真机与一台中低端安卓按 §1 预算测量，记录设备、负载与方法 | ◐ Android 旗舰已达标；其余未测 |
| J4 | 生命周期与组合场景 | 输入框＋滚动列表＋弹层＋键盘＋返回手势同时使用；后台再回、旋转/窗口变化、离开页面、异步晚返回：无残留遮罩、错误焦点、重复回调、状态丢失 | ☐ |
| J5 | 完整状态覆盖 | 每个组件的按下/禁用/加载/焦点/错误、长文/空/大数据、亮暗/强调色/圆角热切换两端截图与结论；已有 D2 与窄屏证据保留 | ◐ |
| J6 | 制品消费验收 | 六模块 staging 后，用独立项目只从 Maven 制品消费（不用源码 composite）：Android Release 开 R8、iOS 真机链接、Web production 构建通过，重点核对矢量图标 | ☐（beta3 时做过一次独立编译） |
| J7 | Web 键盘与焦点 | 键盘可完成主要交互，焦点可见、顺序正确；如对外声明支持 Safari，补 WebKit 验收 | ☐ |

### K. 支持范围与对外承诺

| 编号 | 内容 | 完成条件 | 状态 |
| --- | --- | --- | --- |
| K1 | 平台与浏览器支持矩阵 | 写明最低 Android/iOS 版本、Kotlin 与 KuiklyUI 版本、支持的浏览器及各自验证等级；README、官网、发布说明一致 | ☐ |
| K2 | 限定支持项 | RTL（不支持）、HarmonyOS（构建级，运行时未验收）、iOS Dynamic Type（不跟随）三处在 README、官网、发布说明说法一致；朋友早先在鸿蒙上的测试只算历史证据，不替代最终候选验收 | ⊘ 待落文 |
| K3 | Android 最小点击区 | 维护者决定统一 44（规范兼容 iOS 设计）：记为设计选择与对 Android 48dp 规范的平台偏差，写入设计规范；以 H5 保证相邻点击区不重叠 | ⊘ 待落文 |
| K4 | 上游问题 | 模糊 4 项、行高、焦点串扰、iOS 单行省略号、RTL 等附最小复现后提交；提交不替代 kit 当前行为的验证 | ◐ 草稿在 `docs/upstream/`（本地） |

### R. RC 与 1.0 退出条件

| 编号 | 内容 | 完成条件 | 状态 |
| --- | --- | --- | --- |
| R1 | RC1 | G1–G3 冻结、H 全部 ☑、J6 通过后发 `1.0.0-rc1`，冻结基线随 tag 保存 | ☐ |
| R2 | 观察期 | RC 在 PrivChat 与 Weey 生产使用不少于 14 天，按 §5 回归清单每周回归一次；期间只修缺陷，不改 API | ☐ |
| R3 | 1.0 | 最终候选 CI 全绿；无未关闭的严重缺陷（崩溃、数据丢失、无法完成主要操作）；J1–J3 人工记录齐全；K 项文档一致 | ☐ |

执行顺序：①统一台账（本节）并定位输入丢字；②并行做 G1/G2 评审与 J1–J3 人工验收（人工问题可能要求改 API，不能等冻结后再发现）；
③完成 J6 制品消费与 J4 组合场景，发 RC1；④RC 按 R2/R3 收口后发 1.0。
