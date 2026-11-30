# ios/

iOS 客户端宿主。当前形态：**SwiftUI 原生四 tab + 夜话页**，RN 容器尚未接入（Android 侧剧场已由 RN 承载，iOS 这一步先用 SwiftUI 还原同一套内容）。

## 模块

| 文件 | 职责 |
|---|---|
| `Gulu/Theme.swift` | 与 `android/.../colors.xml` 一一对应的治愈风 token（颜色、圆角、间距） |
| `Gulu/SessionStore.swift` | `SessionState` / 事件 / `reduce` / `SessionStore`（ObservableObject）；假传输用 `Task` 按时序补事件；`submitText` 与 Android 同语义 |
| `Gulu/NightTalkView.swift` | 夜话页：空态插画、气泡列表、状态行、输入栏、主按钮 |
| `Gulu/OtherTabs.swift` | 长伴 / 剧场 / 我的 |
| `Gulu/RootView.swift` | 单 Window + 底部四 tab 壳 |
| `Gulu/SceneDelegate.swift` | `UIHostingController(rootView: RootView())` 启动入口 |

与 Android 的两处差异（刻意的）：

- **剧场页保留底部 tab**：Android 是独立 `RnActivity` + 悬浮返回按钮；iOS 用 SwiftUI tab 切换，本来就不会离开主壳。接 RN 时若仍用整页容器，返回按钮要照 Android 那样由容器提供。
- **状态文案由 `SessionStore` 计算属性给出**：Android 放在 `NightTalkFragment.bindControl()`，都遵循「桥只传枚举、文案不进协议」。

## 命令

```bash
# 编译 + 安装 + 启动（模拟器需先 boot）
xcodebuild -project Gulu.xcodeproj -scheme Gulu -configuration Debug \
  -sdk iphonesimulator -destination 'id=<simulator-udid>' \
  -derivedDataPath ./build build

xcrun simctl install booted build/Build/Products/Debug-iphonesimulator/Gulu.app
xcrun simctl launch booted com.gulu.app
xcrun simctl io booted screenshot /tmp/gulu_ios.png
```

模拟器没有 GUI 自动化（`simctl` 不能点击），截图/回归靠两个 **仅 DEBUG** 的启动钩子：

```bash
SIMCTL_CHILD_GULU_START_TAB=theater xcrun simctl launch --terminate-running-process booted com.gulu.app
SIMCTL_CHILD_GULU_DEMO_TURN=1   xcrun simctl launch --terminate-running-process booted com.gulu.app   # 自动跑一轮对话
```

`GULU_START_TAB` 取 `night|companion|theater|mine`。两个钩子都在 `#if DEBUG` 里，正式包不生效。

## 工程从 RN 模板裁剪而来（Pods 已摘除）

工程骨架取自 `@react-native-community/cli init`（RN 0.88.1）的 `ios/`，然后**删掉了全部 CocoaPods 依赖**，这样在没有 `pod install` 的情况下也能先跑原生页：

- 删 `PBXShellScriptBuildPhase`：`[CP] Check Pods Manifest.lock`、`Bundle React Native code and images`、`[CP] Embed Pods Frameworks`、`[CP] Copy Pods Resources`
- 删 `baseConfigurationReference`（指向不存在的 `Pods-Gulu.*.xcconfig`）、`libPods-Gulu.a` 的链接与 Pods group
- `SceneDelegate` 从 `RCTDefaultReactNativeFactoryDelegate` 换成纯 SwiftUI 入口

接 RN 时反向操作：`pod install` → 恢复这些项 → `SceneDelegate` 换回 `RCTReactNativeFactory`。

## 三个必须照着做的坑

1. **`SWIFT_ACTIVE_COMPILATION_CONDITIONS = DEBUG` 得自己补** —— 模板只在 C 侧有 `GCC_PREPROCESSOR_DEFINITIONS=DEBUG`，Swift 的 `#if DEBUG` 因此恒假，调试钩子会静默失效。加在 project 级 Debug 配置里。
2. **`onChange(of:)` 双参数版本要 iOS 17** —— deployment target 15.1，用单参数 `onChange(of:) { _ in }`。
3. **新增 `.swift` 必须手工进工程** —— `PBXFileReference` 的 `path` 要写 `Gulu/X.swift`（Gulu group 只有 `name` 没有 `path`，写 `X.swift` 会被解析到 `ios/` 根然后报 `Build input files cannot be found`），同时补 `PBXBuildFile`、group `children`、`Sources` phase 的 `files`。
