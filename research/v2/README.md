# 自适应布局对照实验

[规范 G4](../../docs/ADAPTIVE_SPEC_2.0.zh-Hans.md) 的最小样例。研究工程通过独立入口运行，不加入 Kit 的 Gradle settings、制品或 Sample。2026-12-21 使用下列版本。

| 工程 | 实测 | 边界 |
| --- | --- | --- |
| KMP 2.4.21 | commonMain 纯函数在 JVM 执行 11 例，JS 编译成功 | 未测试 Compose 或 Kuikly UI，JS 仅编译 |
| Flutter 3.50.3 stable，Dart 3.14.3 | Widget Test 测量列表与编辑器矩形，连续调整窗口后草稿保留 | 合成 MediaQuery，未连接系统折叠事件 |
| React / React DOM 19.3.1 | Chromium Headless 156.0.8078.4 通过 ResizeObserver 观察父容器，核对实际 DOM 位置与输入值 | 铰链数据由夹具注入，未测试 Safari |

[共同数据](cases.csv) 每行表示已选中详情、辅助栏关闭时的内容区，已扣除导航和边距。left、right 为竖直遮挡区间，均为 -1 表示无缝。列表隐藏时 x=-1、宽 0。rtl=1 表示从右向左。每行最后四列是人工指定的物理横坐标和宽度，三个实现独立计算。两个 UI 样例首行输入 draft，最后回到首行并逐步断言。没有测量焦点、选区、原生性能或设备接续。

从仓库根目录运行。使用 JDK 17、Flutter SDK、Node 和本地 Chromium 可执行文件。CHROME_BIN 需为完整路径。

```sh
./gradlew -p research/v2/kotlin study compileKotlinJs
(cd research/v2/flutter && flutter --version && flutter pub get --enforce-lockfile && flutter test -r expanded)
(cd research/v2/react && npm ci && npm test)
```

Flutter 立项基线取自[官方 macOS 发布清单](https://storage.googleapis.com/flutter_infra_release/releases/releases_macos.json)的 current_release.stable，提交 `493b58a7f990b9f69491a0116208c713946ece77`，arm64 压缩包 SHA-256 为 `2a6c9fef5472d4edf8ca56ac32ba9b09220146c10e07ca219cd4b7d65cb981ae`。RC 时按[官方归档](https://docs.flutter.dev/install/archive)复核最新 stable，保留本次锁文件与结果，另跑新版本并注明差异。不能从这些几何断言推断帧率优劣。
