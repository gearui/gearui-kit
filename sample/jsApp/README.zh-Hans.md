# GearUI Sample — Web (H5) 宿主

[English](./README.md) | 简体中文

通过 KuiklyUI 的 web 渲染器在浏览器里运行 GearUI sample。改编自 KuiklyUI 仓库的官方
`h5App` 模板；`src/jsMain/kotlin` 下的宿主代码刻意与模板保持接近，便于把上游修复 diff 过来。

## 运行

```bash
# 在仓库根目录
./gradlew :sample:jsApp:jsBrowserDevelopmentRun
# 然后打开 http://localhost:8081/
```

就这一条命令。sample 的 JS bundle 和图标资源由 Gradle 任务（`copySampleJsBundle`、
`copySampleAssets`）暂存到宿主资源目录，**不需要手工拷任何文件**。

dev server 用 8081 而不是 webpack 默认的 8080——后者被占用的概率高到值得避开；
用 `-PwebPort=9000` 可以改。

只要产物、不起 dev server：

```bash
./gradlew :sample:jsApp:jsBrowserDevelopmentWebpack
# 把这些放到同一目录下提供静态服务：
#   sample/jsApp/build/processedResources/js/main/       index.html、gearui_sample.js、assets/
#   sample/jsApp/build/kotlin-webpack/js/developmentExecutable/jsApp.js
```

## 语言与外观

不带 `lang` 参数时，Web 宿主按 `navigator.language` 选择 sample 的初始语言：
`zh-Hant`、`zh-TW`、`zh-HK`、`zh-MO` 使用繁体中文，其他 `zh` 使用简体中文，
其余语言使用英文。`?lang=en-US`（或 `zh-Hans`、`zh-Hant`）可覆盖初始选择；
进入 sample 后仍可在设置页切换。主题为「跟随系统」时，Web sample 会读取并监听
`(prefers-color-scheme: dark)`；在设置页明确选择浅色或深色后则以手动选择为准。
官网首页的 iframe 会传入所在页面的语言，更新方式见
[`gearui.github.io/README.md`](https://github.com/gearui/gearui.github.io/blob/main/README.md)。

## 各部分如何拼接

- `:sample` 编译成 JS 产物 `gearui_sample.js`。它只包含 sample 注册的那**一个** Kuikly 页面
  `@Page("MainDemo")`；76 个组件演示之间的跳转发生在 Compose 内部，不走页面路由。
- `jsApp` 是宿主，负责启动 web 渲染器并挂载 `MainDemo`。
- 图片把 `assets://<路径>` 解析成 `/assets/<路径>`，所以 sample 的资源必须和 bundle
  放在一起。GearUI 的图标是矢量绘制，不需要资源文件。

## 两个会咬人的点

**宿主不能带 UMD wrapper。** `webpack.config.d/output.js` 设置 `iife` 并清空 `library`。
没有它的话，kotlin-webpack 的 UMD 尾部会把宿主的顶层导出逐个挂到 `window`，而宿主里含有
core-render-web 的 `@JsExport` 文件、会产生一个 `com` 键——于是 `window.com` 被整体替换，
抹掉业务 bundle 刚刚装上的桥接函数。症状是 `registerCallNative error` 接着
`callNative is not defined`，看起来像缺依赖，实际是打包冲突。

**Compose 需要为该目标显式开启实验开关。** `gradle.properties` 里设了
`org.jetbrains.compose.experimental.jscanvas.enabled=true`；没有它构建会直接拒绝 JS 目标。

## 现状

sample 每个页面在明暗两种主题下都能加载、滚动、缩放（`scripts/acceptance/web_pages.mjs`）。`Table`
曾在这里因 sample 演示文件的 Kotlin/JS 部分链接错误而失败，现在明暗两种主题下渲染正常、无页面错误
（2026-10-28 复核）。键盘操作、焦点顺序和 Safari/WebKit 尚未验收。

开发版 bundle 为 23MB，production 体积尚未测量。

## Kotlin 2.4.21 与 Compose JS 1.7.3

旧版 AtomicFU 生成的部分 getter 在 Kotlin 2.4.21 链接后返回 undefined，导致首次读取 Snapshot 时页面无法启动。Kit 浏览器测试和 Sample 业务包已应用 [compat.gradle](../../gradle/compose-js/compat.gradle)。独立 Web 应用须复制整个 `gradle/compose-js` 目录，并在**最终链接 Compose 的 JS 模块**的 `build.gradle.kts` 末尾加上以下配置。Maven 依赖不会传递这段构建逻辑。

```kotlin
apply(from = rootProject.file("gradle/compose-js/compat.gradle"))
```

使用 JDK 17。脚本核对 IR 的 SHA-256 和修复数量，只修改 build 下的 JS KLIB 副本。升级 Kotlin、Kuikly 或 Compose 时先移除该配置，复跑浏览器单测与以下页面验收。若仍失败，重新分析新版本 IR，避免直接放宽校验。

启动 Sample 后在仓库根目录运行。需要 Playwright 1.59.1 和 Chromium，可用 PLAYWRIGHT_PATH 指定 playwright 包目录，用 CHROME_BIN 指定浏览器路径。

```bash
./gradlew :gearui-kit:jsBrowserTest
node scripts/acceptance/web_interactions.mjs http://localhost:8081
node scripts/acceptance/web_overlay_resize.mjs http://localhost:8081
```
