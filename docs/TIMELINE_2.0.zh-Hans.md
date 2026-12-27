# Timeline 实时列表迁移

## 第一阶段接口

原有 `Timeline(items, modifier, mode, reverse)` 和 `TimelineCustom` 保持签名和布局。物流进度、审批历史等静态内容不需要迁移。实时列表使用单独的首参类型，避免泛型列表擦除、默认参数和空列表导致的调用歧义。

```kotlin
val page = remember(messages) { TimelinePage(messages) { it.id.toLong() } }
val state = rememberLazyListState()
Timeline(page, state, avoidKeyboard = false) { message ->
    MessageRow(message)
}
```

示例假定输入区已处理键盘，消息按从旧到新排序，列表为不可变快照。页面必须给列表有限高度。同一条消息在本地发送、收到回执、图片就绪期间使用相同键。若服务端替换 ID，应用先映射到稳定的本地键。时间分割线若独立占行，也需要独立键。行级内容变化优先在行内订阅，避免按流式片段重建索引。

## 从 PrivChat 迁移

对照 privchat-ui 的 MessagePage.kt。现有逻辑从实际可见项取得键、索引和像素偏移，切换会话后按密度还原。先保留现有业务页面，分步接入。

1. 应用按账号、会话、窗口和会话代次隔离阅读位置。权限、撤回状态、未读分割线和网络游标由应用决定。退出销毁位置和在途请求。
2. 首尾分页分别去重并合并为新快照。替换前确认实际可见键与旧快照相符，调用 `position(index, offsetPx, density)`。替换后按 `resolve` 查找。键尚未载入时保留请求，只在确认删除后允许按原索引回退。恢复调用 `scrollToItem(index, position.offsetAt(density))`。用户已拖动、跳转或切换窗口时取消旧恢复。
3. 主动上滑立即暂停跟随，即使离底只有 1dp。向底部滚动至阈值内或明确点击回底才恢复。键盘、输入区和流式内容改变高度不能覆盖用户意图。`TimelineFollow` 仅负责决策。宿主仍需接入窗口焦点、拖动来源和布局完成信号。
4. 后续高度缓存按稳定键、行内容版本、可用宽度、密度和字号隔离。图片完成后只补偿锚点之前的实际高度差，先扣除列表自身已做的补偿。显式跳转高于位置恢复，待目标真正可见后才高亮。缓存需限量并在窗口销毁时释放。

## 验收边界

共享测试覆盖一万条记录前插一百条、尾部追加、缺页、删除、重复键、跨密度偏移和跟随意图。索引命中不证明像素偏移达标。原生测试需记录同一键插入前后在视口内的 Y 坐标、密度、刷新率、丢帧比例和内存曲线。中端 Android 目标为偏移不超过 2dp、掉帧率低于 3%。另外记录 iOS、Web、OHOS 实测值。

## 消息页与测量边界

PrivChat 的 MessagePage 使用带索引及尾项的重载。分隔线仍属于对应消息，TypingBubble 独占末项，分页、阅读位置存储和跳转高亮仍由应用负责。ListState 与原实现共用，回调中的 index 仅指消息。原有 LazyColumn 的稳定键保位优先。

TimelineMeasurements 按可见项的实际布局高度记录最近 256 个键。它不约束行高，图片解码后的真实高度优先。宽度、密度、字号、窗口手势代次或焦点变化会清空历史。滚动期间不发起校正，结束后重新取样。上一锚点仍可见且索引或高度有变化时，仅校正列表没有自行消除的偏移。若行收缩到比原裁剪量还矮，裁剪量最多为新高度减一。锚点离开可见范围后不强制回跳。

## Android 复测

在专用设备安装非调试基准包后执行以下命令。脚本重启样例进程，读取消息 5000 的顶部偏移，分别在头插和延迟增高后复测。随后执行预热和六轮滑动，使用 Android gfxinfo 的 Janky frames 计数和有效帧的 IntendedVsync 到 FrameCompleted 耗时。输出中的首尾标签用于排除没有实际滚动的情况。

```sh
./gradlew :sample:assembleBenchmark
adb -s "$ANDROID_SERIAL" install -r sample/build/outputs/apk/benchmark/sample-benchmark.apk
python3 -B scripts/perf/android_timeline.py "$ANDROID_SERIAL"
```

样例通过延迟改变媒体区域高度模拟重排。此处不测下载速度。实际图片投递与聊天页切换的复测入口为 privchat-app 的 scripts/verification/adaptive-chat.md。模拟器采样仅用于排查，不能替代中端手机的验收。

### 2026-12-27 模拟器记录

Android 16 arm64，720 × 1600，280 dpi，benchmark APK SHA-256 前缀 82df1afccff7。每轮消息 5000 的三次列表坐标均为 −17 px，最大漂移 0 dp。表中为样例列表，PrivChat 业务页面另用 adaptive-history.patch 和 adaptive-images.patch 验证。

| 轮次 | 滑动后首个可见标签 | Android 卡顿帧 / 总帧 | 比例 | P95 帧耗时 |
|---|---:|---:|---:|---:|
| 构建期间初测 | 5022（树复查） | 29 / 32 | 90.63% | 511.63 ms |
| 构建后 1 | 5039 | 23 / 334 | 6.89% | 42.93 ms |
| 构建后 2 | 5036 | 15 / 343 | 4.37% | 40.36 ms |
| 构建后 3 | 5020 | 29 / 39 | 74.36% | 795.18 ms |

后 3 轮宿主机一分钟平均负载分别为 145、130、275，滑动距离和有效帧数波动明显。前两轮复测的尾部 17 和 18 帧中，分别有 11 和 14 帧耗时最大的阶段为 SwapBuffers 到 FrameCompleted，尾部平均出队等待 11.13 和 13.72 ms。这些阶段存在重叠，不能直接相加或据此归因于列表。全部轮次未达 3% 目标。下一步用相同设备、数据和输入，对照原始 GearLazyColumn 与 Timeline 并采集实际呈现时间。

## 2026-12-27 同包对照与显示调度

样例的 `timeline-control` 直接使用 GearLazyColumn，`timeline-10k` 使用 Timeline。两页共用同一行内容、稳定键、列表尺寸、头插、异步增高、预热和滑动距离。脚本读取启动日志中的分支标记并验证键 5000 的裁剪量，避免打开错误页面时误报成功。先在不追踪时跑 gfxinfo 门槛，再单独录制四次手势。返回码 1 时查看输出以区分超标和无效采样。

```sh
cd scripts/perf
python3 -B android_timeline.py "$ANDROID_SERIAL" --baseline
python3 -B android_timeline.py "$ANDROID_SERIAL"
python3 -B android_timeline.py "$ANDROID_SERIAL" --trace timeline.pf
python3 -B android_timeline.py "$ANDROID_SERIAL" --baseline --trace control.pf
for name in timeline control; do
    trace_processor_shell --no-agent query -f android_scroll.sql "$name.pf" > "$name.csv"
    python3 -B android_pacing.py --gestures 4 "$name.csv"
done
```

Perfetto 以 vsync 标识关联 Choreographer、RenderThread 和 FrameTimeline，通过 display token 找到 SurfaceFlinger 对应帧的完成时间。按单次手势统计相邻帧间隔，排除两次滑动之间的停顿。仅接受帧能一对一匹配、调度时间覆盖完整、无追踪数据丢失的样本。提交前从 doFrame 开始算到 queueBuffer 入口。提交跨度取最外层 queueBuffer 起止时间。提交后到显示取其结束至 SurfaceFlinger 帧结束的时间差，这是系统时间线指标，不等同于屏幕实测发光时间。

若 dequeueBuffer 在本帧提交后才开始，等待下一块缓冲区可能与本帧合成和下一帧 UI 工作并行。以阻塞 4 ms 分组，核对下一显示间隔与超过 33.33 ms 的次数。各阶段分位数不能相加。gfxinfo 的 Janky frames 是 Android 的应用帧统计，不与显示间隔超过阈值的次数混用。

本轮改动将稳定键与索引合并到一次遍历中，未变化的可见项复用测量对象，复用的采样列表仅供当前协程使用。JDK 17 上复用同一份 10,000 个整数的输入，使用 ThreadMXBean 读取当前线程分配量，循环 5 组、每组构造 100 个快照并写入 volatile 字段。预热后每次分配由 769,360 降到 623,656 字节。该结果仅衡量 JVM 快照构造，不能推算 Android 的滚动收益。

Android 16 arm64 模拟器，720 × 1600，280 dpi。下表按原始列表 / Timeline 的顺序列出各项。第 1–5 轮为优化前包 d4bd29302621，第 6–8 轮为优化后包 f52618dc06bf。第 3 轮 Timeline 与 Gradle 编译时间重叠。第 4–5 轮顺序为 Timeline、原始、原始、Timeline。第 6–8 轮为原始、Timeline、Timeline、原始、Timeline、原始。每次从标签 5000 开始，头插和媒体增高的偏移均为 0 px。

| 轮次 | 原始卡顿帧 | Timeline 卡顿帧 | 原始 / Timeline P95 ms | 首个可见标签终值 | 宿主一分钟负载 |
|---|---:|---:|---:|---:|---:|
| 1 | 29/325 (8.92%) | 6/349 (1.72%) | 34.02 / 18.28 | 5039 / 5039 | 242 / 134 |
| 2 | 7/348 (2.01%) | 6/349 (1.72%) | 22.33 / 18.21 | 5039 / 5039 | 92 / 112 |
| 3 | 7/348 (2.01%) | 48/270 (17.78%) | 18.25 / 72.72 | 5039 / 5036 | 74 / 66 |
| 4 | 7/347 (2.02%) | 10/343 (2.92%) | 19.06 / 21.91 | 5039 / 5039 | 47 / 47 |
| 5 | 6/348 (1.72%) | 13/342 (3.80%) | 19.37 / 24.55 | 5039 / 5039 | 49 / 42 |
| 6 | 8/342 (2.34%) | 7/346 (2.02%) | 19.59 / 22.18 | 5039 / 5039 | 38 / 32 |
| 7 | 6/348 (1.72%) | 8/345 (2.32%) | 20.74 / 20.88 | 5039 / 5039 | 24 / 27 |
| 8 | 6/347 (1.73%) | 8/345 (2.32%) | 20.87 / 21.95 | 5039 / 5038 | 13 / 14 |

追踪 1 为优化前包，2 和 3 为优化后包。时间栏为 P95 毫秒，显示间隔仅统计手势内部。

| 追踪 | 帧数 | 提交前 | 提交跨度 | 提交至显示 | 出队阻塞 | 显示间隔 | 超过 33.33 ms |
|---|---:|---:|---:|---:|---:|---:|---:|
| 原始 1 | 204 | 5.487 | 0.698 | 17.005 | 0.0 | 18.922 | 0/200 |
| Timeline 1 | 204 | 8.931 | 0.987 | 31.309 | 14.62 | 19.178 | 0/200 |
| 原始 2 | 204 | 6.043 | 0.569 | 16.982 | 0.0 | 19.161 | 0/200 |
| Timeline 2 | 204 | 5.978 | 0.49 | 17.64 | 0.0 | 19.275 | 0/200 |
| 原始 3 | 204 | 5.214 | 0.558 | 17.291 | 0.0 | 19.415 | 0/200 |
| Timeline 3 | 205 | 5.188 | 0.554 | 17.371 | 0.0 | 19.061 | 0/201 |

优化后的三轮合计，Timeline 为 23/1036（2.22%），原始列表为 20/1037（1.93%）。两者相差 0.29 个百分点。样本少、宿主负载变化明显，无法把改善幅度归因于代码或证明两者存在稳定差距。模拟器不代替中端真机。

追踪 1 的 Timeline 有 46 帧带 Buffer Stuffing 标记。204 帧均先提交再取下一块缓冲区。上帧出队阻塞至少 4 ms 的 43 个手势内相邻帧，显示间隔 P95 为 17.573 ms，其余 157 个为 19.610 ms。阻塞增加和延迟显示并不一一对应。追踪 2、3 的 Timeline 没有 Buffer Stuffing 标记，401 个手势内间隔均未超过 33.33 ms。当前证据不足以支持修改系统缓冲区数量或强制调度帧。保留中端机实测，重点复核真实图片滚动时的延迟和丢帧。

## PrivChat 双向补页与跟随

每个消息列表各自持有 `TimelinePaging<ULong>`。旧页用首条服务端消息调用 `fetchOlderHistory`。搜索、置顶或引用跳到未加载的消息时，先用 `getMessagesAround` 回填，再以 `getLocalMessagesAround` 的显示顺序和本地键渲染。新页只从这次返回的后文中选取续页游标，不使用缓存末条或最大 ID。接近后文边界时再取下一页。每个方向只允许一个在途请求，失败后离开边界再进入可重试。新跳转窗口会重置票据，过期请求不能改变新窗口的续页状态。

`MessagePage` 以本地行键确认目标已出现在可见布局中，才开始 800 ms 高亮。定位和历史阅读暂停跟随。用户朝尾部滑到 24 dp 内或点击回底后恢复。跟随依据列表可用高度和尾行实测尺寸，因此同一 ID 的流式更新、输入区伸缩、正在输入提示均可触发。窗口失焦、被模态浮层覆盖或正在拖动时禁止自动滚动。

### Android 复测

使用临时并排工作树，在它们的父目录运行以下命令。验收补丁替换应用入口和数据来源，只用于隔离模拟器。准备已启动、已解锁的 Android 16 模拟器并设置 `ANDROID_SERIAL`。生产包不能应用此补丁。

```sh
git apply privchat-app/scripts/verification/adaptive-timeline.patch
adb -s "$ANDROID_SERIAL" shell wm size 1400x1000
adb -s "$ANDROID_SERIAL" shell wm density 160
adb -s "$ANDROID_SERIAL" shell settings put secure show_ime_with_hard_keyboard 1
(cd privchat-app && ./gradlew -PprivchatAcceptance=true :androidApp:assembleDevDebug)
adb -s "$ANDROID_SERIAL" install -r privchat-app/privchat/androidApp/build/outputs/apk/dev/debug/androidApp-dev-debug.apk
python3 privchat-app/scripts/verification/check-android-timeline.py
```

验收包初始缓存为 101–150。跳转 50 时回填 25–75，到顶补 1–24，再以 75 为游标补到 100。检查 1–150 无缺失或重复，并在同一行持续变高时操作系统键盘与真实滑动。脚本使用固定坐标，键盘和系统栏配置改变后需重新标定。合成数据不覆盖在线服务端、账号权限、网络延迟或跨端输入法差异。

### 在线验收边界

2026-12-27 使用 privchat-app 的 `scripts/verification/timeline-native/README.md` 和 `online-timeline.patch`，与上面的合成流式验收分包。两个一次性账号通过 Kotlin/Native SDK 登录独立服务，建立临时群。Android 使用重建的 ARM64 Rust 库、真实 SDK 和实际搜索页及消息页。测试启动器负责登录与页面连接，未覆盖正式登录导航。客户端主动断开连接，待补页失败后重新登录并发布连接状态，期间不再滑动。这验证了同游标重试，未模拟操作系统网络切换。

最后一轮按顺序观察到搜索目标可见、迟到旧页隔离、置顶目标可见、断开、重新鉴权、原游标重试、两段后文回填、引用目标可见。旧页测试主动将另一会话置于前台并延迟提交网络结果，检查前台列表和缓存不变。两段后文分别为 51、27 行，彼此含重叠上下文。修复前发送端本地引用正常，另一端从历史回填后缺少卡片。Rust 历史转换保留十进制字符串引用 ID 后，原缓存和全新安装均可点卡片回到原文。一次高负载下置顶滚到目标但未采到高亮信号，之后完整在线复测通过，尚未验证高负载下的稳定性。

### 12 月 27 日系统网络与高亮复验

使用独立的 network-timeline.patch 和 timeline-native/check-network.py。Android 16 模拟器直连临时服务，复用已构建的 Rust 库。三轮均通过，首轮人工补点搜索结果，后两轮自动完成。Wi-Fi 切移动网络后拉取 15 条历史，模拟器配置双向 473600 bps 和 200–300 ms 延迟，未测实际 RTT。关闭最后一条网络后确认无默认路由，补页失败。恢复 Wi-Fi 后无需拖动，重新鉴权并按原游标重试。末轮仅从最后断网时开始匹配恢复事件，避免误用切网时的瞬断。每轮搜索一次、置顶三次、引用一次均收到五组可见、高亮帧和清除事件。正式入口、丢包及实体网卡切换待验。

此前目标可见即开始消耗 800 ms 高亮时间，慢布局也会挤占滚动确认时间。现分开等待布局与可见确认，等高亮层透明度大于零并收到帧信号后再计时。Android 合成流式用例延迟挂载高亮层，末轮目标可见后 1490 ms 收到高亮帧，再过 819 ms 清除。该用例覆盖时序风险，不能断定此前漏报的唯一原因，也不代表物理屏幕呈现时长。

Android 双任务切换后，81 字符草稿保留 81→79 选区，系统 IME 范围一致，直接输入一个字符后长度和光标均为 80。iPad 模拟器 SceneProbe 使用模拟控制器和定时更新，两个原生文本框分别选择 (2,3) 和 (5,3)，返回首窗后保留第一响应者和原选区，直接替换成功。OHOS 仅复跑宿主边距、焦点及取证脚本，保留真机后台现场。

### 12 月 27 日正式登录入口回归

使用 privchat-app/scripts/verification/timeline-native/README.md 中的表单流程。隔离的 Android 16 AVD 使用正式 PrivChatApp、登录表单、系统网络监听和消息页。仅为 MessagePage 增加取证日志和游标断言。服务、数据库和群均为一次性环境，复用 ARM64 Rust 库。复测从清除测试包数据重新登录开始，通知弹窗关闭后由 check-network.py --forms 驱动。

| 检查 | 首轮 | 自动复跑 |
|---|---|---|
| wlan0 出方向 netem 延迟 120 ms、丢包 8%、乱序 35% | 100 次 ICMP 缺 7，30 次相邻逆序 | 缺 9，27 次相邻逆序 |
| 全局搜索第 40 条、置顶、恢复网络后引用 | 三次目标可见、高亮帧、清除 | 三次均通过 |
| 无默认网络时加载后文，恢复移动网络后无新手势 | 原游标重试，返回 51、27 行 | 同一顺序，再切回 Wi-Fi |

两段返回含重叠上下文。ICMP 只验证故障条件，不能用作业务 TCP 丢包率或消息乱序率。未覆盖下行故障、真实多窗手动切会话迟到响应和实体基带切换。

### iPad 双场景编辑器

12 月 27 日在专用 iPad Pro 11 M4 模拟器运行完整 Debug 应用，临时地图配置 google-only，使用实际 Kuikly MessagePage 和原生 UITextView，合成消息及模拟器原生探针。首轮原生替换成功但共享层 active=false，副窗同时停在第 75 条。两个场景共享频道时，单窗分页用例的失败前置条件不再可靠。新增 stream-only.patch 将流式更新与单窗缺页故障分开。iOS 宿主收到本窗登记的第一响应者文本变化时，若缺少焦点归属则重新检查前台和关键窗口条件。两项变更同时复测，不能据此单独归因。

ios-app-scenes.sh --timeline 通过。两个场景的 25 字符编辑器分别选中 [2,5) 和 [4,7)，两次切窗期间活动列表尾行高度持续变化。首窗恢复 active=true、focus=true 和 [2,5)，不重设焦点直接输入 Z，原生文本匹配预期，共享层长度 23、光标 3。负例检查覆盖静态尾行、非活动窗口、错误选区及替换失败。保留 OHOS 真机后台窗口，不把 inspector 解析测试计为真机验收。
