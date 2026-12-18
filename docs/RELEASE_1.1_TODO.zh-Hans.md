# GearUI 1.1 稳定性专项 TODO

**发布顺序为 1.1 → [2.0](./RELEASE_2.0_TODO.zh-Hans.md)。** 1.1 收敛已有能力，修复缺陷、补回归测试、验证升级兼容性。发布后 1.1.x 只维护缺陷和兼容性。新增能力统一进入 2.0。

评审基线为 `a25f83c`。已有 Android 单测 394 项、Python 测试 149 项通过。另有三个临时用例复现下列 S1–S3，尚未纳入仓库。[旧 beta 验收](./QUALITY_STATUS.zh-Hans.md) 对应另一提交。勾选时附修复提交、测试或设备记录，候选版按同一提交复验。

## 第一批 · 先复现，再修复

- [ ] **S1 · P0 · 侧滑保护未保存内容。** 在 `NavigatorStateTest` 补 `swipePending`。编辑页返回 Pending，提交侧滑后仍停在编辑页并等待确认。让 [Navigator](../gearui-kit/src/commonMain/kotlin/com/gearui/navigation/Navigator.kt) 在提交阈值调用一次 `onPopRequest(EdgeSwipe)`。Allow 完成退出，Deny 回弹，Pending 回弹并允许确认或取消。未过阈值不触发确认。用 PrivChat 项目编辑页复验草稿保留。
- [ ] **S2 · P1 · 一次返回只处理一层。** 在 `OverlayContractTest` 补 `backOneLayer`。Sheet 上打开 Dialog，第一次返回只关闭 Dialog，第二次才关闭 Sheet。键盘展开时先收键盘。覆盖顶层禁止返回、Toast 穿透、退出动画中重复返回，检查焦点和每层回调次数。[浮层分发](../gearui-kit/src/commonMain/kotlin/com/gearui/overlay/OverlayController.kt)
- [ ] **S3 · P1 · 导航成功后才清理浮层。** 补 `deniedPopKeepsOverlay`。拒绝、等待确认、取消侧滑和无效操作均保留原浮层。确认、普通返回、侧滑提交、replace、popTo、forcePop、resetTo 和 push 成功时统一触发一次路由变化。保留强制登出的中断语义，验证迟到确认不会弹出新页面。
- [ ] **S4 · 组合回归。** 将上述用例写入[行为契约](./BEHAVIOR_CONTRACT.md)，在 Android 与 iOS Sample 跑通“编辑 → 键盘 → 确认框 → 继续编辑 → 再次退出”。记录页面栈、焦点、输入值与回调次数。

## 第二批 · 生命周期和长期运行

- [ ] **S5 · P1 · 页面协程。** 核实 [RetainedEntry](../gearui-kit/src/commonMain/kotlin/com/gearui/navigation/RetainedEntryState.kt) 的实际调度上下文，绑定宿主 UI 调度器。验证子任务失败隔离、切 Tab 保活、移除后取消、迟到结果丢弃和资源逆序释放。
- [ ] **S6 · P1 · 限制历史状态增长。** 处理 Navigator 的 `removedKeys` 和 OverlayHost 的 `handledIds`。循环进出页面、开关浮层各 10,000 次，确认集合规模随活跃实例收敛，清理与回调仍只执行一次。
- [ ] **S7 · P1 · 动画中断。** 覆盖退出中 resetTo 后立即 push、旧动画 finally 迟到、连续点击返回和后台恢复。旧动画不得清掉新转场，页面栈与触控均可继续使用。

## 第三批 · 候选版放行

- [ ] **R1 · 兼容性。** 在候选提交跑 Android 单测、lint、JS 浏览器测试、iOS 原生测试、apiCheck、Token 和架构守卫。对照 1.0 公开 API 与现有 1.1 beta 用法，记录行为修正和升级说明。
- [ ] **R2 · 制品。** 发布至隔离的本地 Maven 仓库，关闭下游源码替换。用 dependencyInsight 证明 PrivChat 消费候选制品，重跑 KSP、Android APK 安装启动、iOS Pod 安装与模拟器链接启动，复验无障碍补丁。
- [ ] **R3 · 平台。** Android、iOS、Web 使用 Kotlin 2.4.21 和 KuiklyUI 2.33.1-2.1.21。验证 Web 打包、键盘和焦点。OHOS 使用 2.0.21-KBA-010 和 2.33.1-2.0.21-ohos，单独记录 ohpm 渲染包版本、HAP 构建和真机结果。缺设备或依赖时明确标记受限范围。
- [ ] **R4 · 性能和读屏。** 复用 [Android](../scripts/perf/android_perf.sh) 与 [iOS](../scripts/perf/ios_perf.py) 脚本，保存同机 Release 基线、启动、滚动、主题切换与内存结果。按[质量预算](./QUALITY_STATUS.zh-Hans.md)记录偏差。用 TalkBack 和 VoiceOver 验证 S4 的朗读和焦点恢复。
- [ ] **R5 · 发布判定。** S1–S7 通过，阻断缺陷清零，支持范围内门禁通过。把候选 SHA、制品坐标、设备、复跑命令、证据和已知限制写入质量状态与 CHANGELOG，再发布 1.1。
