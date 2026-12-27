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
