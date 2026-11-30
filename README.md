# 呼噜 / Gulu

情感陪伴 App。四端同仓，协议先行。

## 目录

| 目录 | 内容 | 技术栈 | 状态 |
|---|---|---|---|
| `docs/` | 协议、端形态分层、状态机、记忆 schema | Markdown | 起草中 |
| `android/` | Android 客户端（原生核心 + RN 容器） | Kotlin 2.x + Coroutines/Flow | 四 tab 可运行，RN 已接入 |
| `ios/` | iOS 客户端（SwiftUI 原生核心，RN 容器待接） | Swift | 四 tab 可运行，RN 待接 |
| `server/` | 服务端 | Java | 待定 |
| `frontend/web/` | WebView 形态前端 | 待定 | 待定 |
| `frontend/rn/` | 非核心页面（嵌入原生壳） | bare React Native + TurboModule | 待定 |

> 个人学习项目：只用社区原版 React Native（bare，公共 npm），不引 Expo、不引任何私有包，RN 集成方式见 `docs/app-architecture.md` §4.1。

## 原则

- **核心页面原生，非核心 RN**：实时音频 / 首屏时延 / 资金链路走原生，其余用 RN 覆盖两端。边界与桥接契约见 `docs/app-architecture.md`。
- **协议层平台无关**：WebSocket 帧格式、会话状态机、记忆 schema 由服务端定义，四端不各自发挥。
- **AudioEngine 契约先行**：`start / stop / interrupt / onFrame`，Android 先实现，iOS 照同一契约对齐。
- **会话状态只有一份**：在原生侧持有，RN 通过桥读快照，不直连 WS。
- **计量在服务端**：时长与成本按 turn 结算，客户端不记账。
- **编解码下沉**：仅音频底层用 C/C++（libopus、WebRTC AEC），上层编排全 Kotlin / Swift；JNI 边界只传字节数组。

## 本地环境

已就绪（2026-11-28）：

- Android：Android Studio 2026.2 + SDK android-37.0 + build-tools 36.0.0 + AVD `Medium_Phone_API_37.0`（arm64-v8a）
- iOS：Xcode 27.2 + iOS 27.2 模拟器运行时 + CocoaPods
- 通用：Node 20.20.2 / yarn 1.22.22 / JDK 17.0.21 / Maven 3.9.16

详见 `docs/protocol.md`。
