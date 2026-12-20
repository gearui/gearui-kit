# GearUI 2.0 自适应布局与交互规范

草案 0.1 · 2026-12-21 · 面向组件、宿主、PrivChat 和测试团队。以下“必须”用于 2.0 验收。“建议”允许宿主有记录地替换。[对照原型](../research/v2/README.md)与第 07 节列出已实现范围。1.1 API 保持冻结。

## 01 · 同一任务可连续完成

用户在 iPhone 选中会话，上翻阅读、输入草稿。将同一页面放到 iPad 分屏、PC 桌面或 Web 面板时，应用只提供一次内容、动作与状态定义。可用空间决定同时看见哪些内容，输入能力决定如何触发动作。窗口变宽显示列表，缩窄优先显示正在编辑的详情。反复切换不得提交草稿、复制路由、重播动效、移动阅读位置或创建第二个订阅。

同一窗口内必须连续。两个独立窗口默认各有选中项与焦点。跨设备接续由应用明确授权并提供同步数据，本规范不承诺设备间自动同步。

### 借鉴与取舍

| 参照 | 采用 | GearUI 自己的约束 |
| --- | --- | --- |
| [KMP / Compose Multiplatform 自适应](https://kotlinlang.org/docs/multiplatform/compose-adaptive-layouts.html) 与 [Compose 列表详情](https://developer.android.com/develop/ui/compose/layouts/adaptive/list-detail) | 共享布局决策，平台适配器提供能力，列表与详情是有身份的内容槽 | 窗口等级只给默认值。嵌套槽二次测量，仅用自己的约束。Kuikly 后端不要求链接 Android Material 组件 |
| [Flutter 约束与窗口](https://docs.flutter.dev/ui/adaptive-responsive/best-practices)、[输入](https://docs.flutter.dev/ui/adaptive-responsive/input) | LayoutBuilder 局部测量与 MediaQuery 环境分离，动作与快捷键分离 | 用同一快照计算所有区域，不假设每个后端都有 [displayFeatures](https://api.flutter.dev/flutter/widgets/MediaQueryData/displayFeatures.html) |
| [React 状态身份](https://react.dev/learn/preserving-and-resetting-state)、[外部快照](https://react.dev/reference/react/useSyncExternalStore)、[ResizeObserver](https://developer.mozilla.org/en-US/docs/Web/API/ResizeObserver) | 订阅不可变快照，观察容器，明确销毁边界 | 跨父级搬移时仅有 key 不足以保留局部状态。将编辑状态提升到页面，节点只持有可丢弃的渲染资源 |

各框架的默认断点和组件外观不作为通过条件。比较时固定任务、数据、容器序列和可观察结果，分别报告框架默认能力与样例补充代码。

## 02 · 数据流与所有权

宿主采样 → WindowSnapshot → 容器测量 → resolve → LayoutPlan → 内容槽渲染。用户输入 → Intent → 窗口内串行归约 → 新任务状态与一次性副作用。布局函数必须纯净，不能发导航、请求、埋点或写入业务状态。

```kotlin
// 设计签名，名称与可见性待 API 评审
internal fun resolve(
    window: WindowSnapshot,
    container: LocalBounds,
    policy: PanePolicy,
    task: TaskSnapshot
): LayoutPlan

// 应用示意，内容只声明一次
AdaptiveScaffold(
    state = conversationState,
    onIntent = ::dispatch,
    list = { ConversationList() },
    detail = { id -> Conversation(id) },
    supporting = { id -> ConversationInfo(id) }
)
```

| 作用域 | 数据与释放 |
| --- | --- |
| SessionId + epoch | 应用拥有授权、消息数据和审批幂等键。强制登出递增 epoch，取消任务、清空受保护的路由、持久草稿引用与恢复缓存。旧结果一律丢弃 |
| WindowId + generation | 每次挂载新建运行时，提供尺寸、输入、浮层、焦点与返回调度。窗口关闭取消作用域，解绑观察者。移动到另一显示器只更新比例与约束 |
| RouteEntryId + 业务 ID | 拥有选中项、草稿、选区、逻辑焦点、阅读锚点、单次请求。槽折叠不销毁页面。提交退出才释放，切会话不得复用上一会话的输入 |
| OverlayId + owner | 锚点用语义 ID，重排后重新定位。锚点消失则关闭非模态菜单，确认框仍归原页面。父页销毁时关闭子层且不执行确认 |
| ItemKey | Timeline 保存首个可见稳定键及相对偏移。宽度、字体、方向或内容版本变化使高度缓存失效。键删除时选原顺序的后继，再前驱，最后空态 |

每个事件带窗口、代次、路由、序号。仅同一帧的连续几何采样可合并，点击、返回、文本组合与审批不得合并。先验证所有权，再提交状态，最后执行副作用。异步完成再验证代次与请求 ID。跨窗口审批由应用按操作 ID 原子去重。系统重建仅恢复版本、账户和权限匹配的允许字段，禁止把消息正文写入诊断日志。

## 03 · 几何与布局算法

G1. 快照包含窗口逻辑矩形、安全区、已消费边距、IME 遮挡、分隔区域、比例、字体倍率、方向、输入能力、减少动态效果偏好与版本号。原生像素除以宿主比例，Web 直接取 CSS 像素，禁止再次除以 DPR。使用半开区间，最后在渲染边界统一舍入共享边。未测量或零尺寸暂停绘制并保留状态。

G2. 容器与窗口可用区取交集，安全区只消费一次。IME 与底部安全区重叠取并集。键盘只缩短可见高度并滚动输入点入视，不能独自改变列数。Web 在父容器观察尺寸，避免观察自身写入的尺寸。窗口大小不等于嵌入区域大小。

G3. 先裁掉遮挡，再分栏。贯穿高度的实体铰链形成左右两区，贯穿宽度则形成上下两区。零宽折痕只有宿主标记 separating 才分区。局部缺口不能遮挡操作，未知复杂形状退到最大已知安全矩形。横向分隔默认选择可容纳编辑器的较大区域，等大取上侧。没有拓扑信号时只按宿主报告的安全容器布局，并标注避让能力未知。

G4. 下表为会话模板默认值，单位为逻辑像素。W 为扣除外层导航与固定边距后的内容宽。列表 L=320、详情 D=400、辅助 S=320，均含内边距及内绘分隔线。大字号或本地化使关键操作容不下时提高对应最小宽，重算下表。最低宽度约束用于并排，单栏必须允许换行和纵向滚动。

| 可用条件 | 默认投影 | 收缩规则 |
| --- | --- | --- |
| W < L+D | 单栏，已选择显示详情，未选择显示列表 | 辅助内容用独立层，返回先关层 |
| L+D ≤ W < L+D+S | 起始侧列表 L，其余详情，未选择显示空态 | 辅助信息以抽屉打开 |
| W ≥ L+D+S | 有辅助内容且用户已打开时，末侧保留 S，其余同双栏 | 收窄时已打开的辅助内容转换为同一抽屉，关闭状态不自动开启 |
| 两块竖直安全区 | 起始区 ≥ L 且末区 ≥ D 时各占一区，禁止跨缝，不展开第三栏 | 否则仅用较宽区，等宽取末区。RTL 反转起始侧，物理缝坐标不镜像 |

G5. 根导航与内容模板分开求解。建议按根可用宽 <600 使用底栏，600–1199 使用 80 宽导航轨，≥1200 使用 240 宽侧栏。先固定根导航再传剩余约束，避免循环切换。窄高不足时允许折叠为菜单。弹窗按所属安全区居中，内容超高时正文滚动，确认和取消始终可达。表单按字段最小宽与间距决定列数，阅读和 Tab 顺序跟随逻辑顺序。工具栏放不下时保留主动作，次要动作进入有名称的更多菜单。图片网格列数为 max(1, floor((W + gap)/(minCell + gap)))，缩放后锚点按键恢复。

例如 1024 宽的 iPad 窗口减去 80 得 944，显示双栏。拖成 507 后显示正在编辑的单栏。1440 宽 PC 减去 240 得 1200，可展开第三栏。相同 PC 上 390 宽的嵌入区仍显示单栏。以上为合成尺寸，不按机型分支。

## 04 · 行为契约

| 意图 | 触控 | PC / Web / 外接键盘 | 必须观察到的结果 |
| --- | --- | --- | --- |
| 打开会话 | 点击行 | 主键点击、聚焦后 Enter 或读屏激活 | 同一 ID 重入不重复压栈，双栏替换详情，单栏进入详情 |
| 查看操作 | 长按、更多按钮 | 右键、菜单键、更多按钮 | 同一权限与动作集，菜单限于安全区。悬停不能成为唯一入口 |
| 编辑与发送 | 输入法确认、显式发送 | 默认多行 Enter 换行，Cmd/Ctrl+Enter 发送 | 组合输入期间确认键交给 IME。显式动作按操作 ID 最多发送一次 |
| 阅读 | 拖动、滑动 | 滚轮、触控板、PageUp/Down | 命中区域先消费，父容器只接剩余量。上翻暂停跟随，重排不抢回底部 |
| 退出一层 | 系统返回、边缘手势 | Esc 关闭临时层，浏览器 Back 处理历史，桌面提供返回按钮 | 一个事件最多提交一次退出。Esc 不直接退出应用，窗口关闭走独立的未保存确认 |

B1. 返回优先交给正在组合的 IME 或已消费返回的系统键盘，再交顶层浮层、辅助层、选中详情、页面、宿主。阻止关闭的模态必须消费本次请求。详情退出时单栏回列表，双栏保留列表并清空详情。未保存拦截仅在真正离开任务时运行。横向拖动开始后锁定获胜者，手势取消还原预览。浏览器重排不得 pushState，直接深链无站内前项时提供显式返回列表动作。

B2. 由语义焦点键跟随内容，先定位当前控件，再找所属栏标题或列表选中行。窗口未激活不得抢焦点。模态打开时锁定遍历，关闭后恢复触发点。隐藏栏退出命中、Tab 与读屏树。支持字体 200%、RTL、减少动画、高对比、键盘全流程。触控目标建议至少 48×48 逻辑单位。触控与鼠标可同时使用，连接键盘不改变任务。

B3. 正在编辑的页面搬移时保留草稿、光标与选区。平台无法保持组合文本时延后重新挂载编辑器至组合结束，禁止隐式确认。窗口销毁后恢复已提交的编辑文本须由应用提供安全存储策略。后台恢复先校验会话，再重算布局，最后恢复有效焦点。

## 05 · 平台接入与失效路径

| 宿主 | 必测输入与转换 | 能力缺失时 |
| --- | --- | --- |
| iPhone / Android 手机 | 旋转、手势取消、键盘、刘海、读屏 | 可见安全区单栏，提供按钮替代手势 |
| iPad | 分屏、台前调度、浮动键盘、指针、外接屏新窗口 | 无遮挡矩形时使用系统可见区并确保输入点可滚入 |
| Android 折叠与双屏 | 展合、跨铰链、桌面窗口、显示器迁移 | 区分单窗跨屏与两个独立宿主，不按屏幕数量拼接 |
| Web / PC 浏览器 | 父容器缩放、浏览器缩放、历史、Tab、RTL、鼠标与触屏 | 不依赖设备识别，缺少分区信息记录为未验证 |
| macOS / Windows 原生 | 多窗口、多 DPI、菜单、窗口关闭、快捷键 | 当前单列为后端可行性预研。浏览器结果只计 Web，原生需独立可运行制品 |
| OHOS | 独立工具链、窗口事件、安全区、返回、读屏 | 适配层不支持时记录原因，保留现有可用单窗路径 |

## 06 · 迁移与验证

先在 commonMain 定义不可变模型、归约器和纯布局函数。宿主依赖模型，组件通过 CompositionLocal 读取窗口作用域，应用持有业务状态，AI 组件可选。禁止组件读取全局屏宽或按 iPad、Windows 做内容分支。允许平台适配器上报能力。禁止用栏序号作为页面 key，使用 RouteEntryId 与业务 ID。

按顺序迁移 RuntimeInsetsBridge（环境快照）、OverlayManager（窗口显示栈）、LastActivated（焦点）、ListScroll（列表注册表）。兼容入口只在唯一宿主时代理，多宿主调用无归属时拒绝并报告。每步比对旧单窗行为，保留应用级切回旧宿主的开关。旧静态 Timeline 继续可用。先出 API 差异和迁移样例，再决定移除时间。

| ID | 重放 | 放行条件 |
| --- | --- | --- |
| V1 | 内容宽 719↔720、1039↔1040，根宽 599↔600、1199↔1200，往返 100 次 | 矩形匹配，无重叠、越界、断点振荡、重复导航和订阅增长 |
| V2 | 选中、输入、上翻，窗口缩放、跨屏、重排、回窄屏 | 选中项、草稿、选区与焦点键相同，稳定后锚点偏移 ≤2 逻辑单位 |
| V3 | 模态中触发返回、取消、重排、再确认，切换触摸和键盘 | 每次最多关闭一层，取消零副作用，恢复到有效目标，读屏无隐藏副本 |
| V4 | 双窗同账户，关闭 A 后旧结果到达，B 登出再登录 | 无串窗、过期回写、重复审批和敏感信息恢复，销毁后注册表回到初值 |
| V5 | 文字 200%、RTL、软键盘、分隔缝、零尺寸恢复 | 主操作全部可达，组合输入不误发，触控与读屏目标不落在遮挡内 |
| V6 | 同数据、同设备、同刷新率、Release 配置重复跑 5 轮 | 每轮输出样本数、可交互时间、显示间隔及帧耗时 P50/P95/P99、峰值内存、代码量和接入步骤。分开报告冷暖启动与平台差异 |

每次验证附代码 SHA、工具链、宿主、输入轨迹、预期与实际矩形、匿名状态差异和限制。性能按[2.0 清单](./RELEASE_2.0_TODO.zh-Hans.md)门槛验收，模拟结果不能替代设备性能或读屏实听。

## 07 · 首个可运行切片 · 2.0 开发分支

[GearWindow](../gearui-kit/src/commonMain/kotlin/com/gearui/runtime/GearRuntime.kt) 在每个宿主根创建独立运行时，跟随组合取消协程。窗口尺寸只供窗口级功能观察，嵌套 [AdaptiveScaffold](../gearui-kit/src/commonMain/kotlin/com/gearui/components/scaffold/AdaptiveScaffold.kt) 使用自己的有界约束。每个窗口的列表滚动信号单独分发，未迁移的单窗入口继续使用兼容默认值。窗口身份目前由运行时实例表示，复用宿主时调用方必须按窗口身份 key。

```kotlin
key(windowId) {
    GearWindow {
        AdaptiveScaffold(
            selected = selectedId != null,
            list = { ConversationList(listState, onSelect) },
            detail = { ConversationOrPlaceholder(selectedId) },
            supporting = if (showProfile) ({ Profile(onClose) }) else null,
            onDismissSupporting = onClose,
        )
    }
}
```

示例中的业务组件由调用方实现。与第 02 节目标签名相比，首版由应用持有选择和资料开关。宽度变化只投影已有路由。无选择时宽屏由 detail 提供空态，窄屏由 list 占满。折叠时列表可能退出组合，需要保留的状态由外层持有。覆盖层必须提供不透明背景、关闭入口和宿主返回策略。自定义输入框通过 isEditorBlockedByModal() 暂停接收编辑，同时将控制器保留在可编辑节点之外。

边界包括各系统原生窗口事件、折叠遮挡、动态字体最小宽度和应用重建。窗口作用域的接入条件与验证范围见下节。

## 08 · 窗口事件与焦点边界

每个宿主创建自己的 WindowInsetsState，并将同一实例传给原生监听器和 GearWindow。GearWindow 必须位于 App、ProvideRuntimeEnvironment、导航控制器和 OverlayRoot 外层。宿主重建时换实例，旧实例只清理自己的数据。仅改变尺寸时沿用实例，避免重建页面。

```kotlin
GearWindow(hostInsets) {
    val runtime = LocalGearRuntime.current
    App {
        // 组件在此作用域内获取浮层与导航控制器。
        WindowContent(runtime)
    }
}
```

- 事件从 LocalGearRuntime.current.overlays 或组件所在的 CompositionLocal 分发。列表滚动、返回、外部点击和路由提交仅影响对应窗口。旧的静态 OverlayManager 面向未接入 GearWindow 的旧宿主，不会自动选择某个已接入窗口。
- 每个 OverlayController 独立保存最近激活的原生控件。领取一次后清空，超过一秒、控件卸载或宿主解绑后失效。浮层退出仍需通过本控制器的父层身份检查。
- Android 通过页面参数中的窗口 ID 查找宿主。资料覆盖只在当前前台路由阻止编辑，晚到的 IME 可见事件由持有焦点的 Activity 处理。销毁时取消监听并注销 ID。没有匹配项时禁止选用其他 Activity。
- 未传入原生边距的 GearWindow 默认创建独立空状态。RuntimeInsetsBridge 仍保留单宿主入口。PrivChat 非 Android 路径当前显式使用 legacy，iOS 多场景键盘归属及 OHOS 宿主接入尚未验收。

[窗口隔离回归](../gearui-kit/src/commonTest/kotlin/com/gearui/WindowIsolationTest.kt) 覆盖交错事件、迟到解绑、安全区与焦点目标。Android 夹具的按键、双根与虚拟显示器复跑步骤见 privchat-app 的 scripts/verification/adaptive-chat.md。
