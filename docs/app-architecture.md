# 端形态与分层（草案 v0.1）

状态：**草案**。核心结论已定（核心页面原生、非核心 RN），具体边界清单待产品确认。

## 1. 决策

**核心链路页面用原生（Kotlin / Swift），非核心页面用 RN 嵌入。**

理由：核心链路对启动时延、实时音频稳定性、动效一致性要求高，这些是 RN 的弱点；非核心页面迭代频繁、交互简单，用 RN 一套代码覆盖两端，省一半人力。

代价明确接受：多维护一层 RN ↔ 原生桥，调试链路更长。

## 2. 三层结构

```
┌──────────────────────────────────────────────┐
│ 原生壳 Host（Kotlin / Swift）                 │
│  生命周期、路由分发、鉴权、AudioEngine、        │
│  麦克风焦点、前台服务                          │
├──────────────────────────────────────────────┤
│ 核心页面（原生 View）    │  RN 容器（非核心）   │
│  语音会话主界面          │   ReactRootView     │
├──────────────────────────────────────────────┤
│ 共享协议层 docs/protocol.md（WS 帧 + 状态机）  │
│  native 各自实现，RN 不直连 WS                 │
└──────────────────────────────────────────────┘
```

三条硬约束：

- **RN 不直连 WebSocket**。会话状态只有一份，在原生侧；RN 通过桥读快照，避免出现两套状态机语义。
- **桥的事件形状对齐 `protocol.md` 的状态机**，不为 RN 另造词汇。
- **RN 加载失败必须有原生兜底页**，不允许白屏。

## 3. 判定标准

| 归属 | 页面 | 判据 |
|---|---|---|
| 原生 | 语音会话主界面（按住说话 / 打断 / 波形） | 实时音频、首屏 1s 内可交互、强动效 |
| 原生 | 首次启动引导、权限申请 | 与系统能力强耦合 |
| 原生 | 订阅 / 支付 | 资金链路，不做二次封装 |
| RN | 设置、历史会话列表、记忆库浏览 | 迭代频繁、无实时性要求 |
| RN | 帮助反馈、活动页、关于页 | 同上 |

判定规则（写进评审 checklist）：

> 涉及**实时音频**、**首屏可交互时延**、**资金**任一项 → 原生；其余默认 RN。拿不准就按 RN 起步，跑不动再下沉原生。

## 4. 桥接契约

JS 调原生（唯一入口，不接受零散方法）：

```kotlin
// Android 侧接口草案，iOS 同名对齐
interface GuluBridge {
    fun startSession(sessionId: String)
    fun stopSession()
    fun interrupt()
    fun getSessionSnapshot(): String   // JSON，形状见 protocol.md §4
}
```

原生调 JS：

```js
// 单一事件通道，payload 对齐 protocol.md 的状态与错误码
onGuluEvent({ type: 'state' | 'error' | 'turnEnd', payload })
```

版本纪律：桥方法**只增不改**；要删先标 deprecated 并跨两个原生版本，RN bundle 可能比原生包旧。

### 4.0.1 落地状态（Android）

已按上面的契约实现，**双向通**（模拟器截图验证：点「开始会话」RN 页状态 IDLE → LISTENING）。

| 层 | 文件 | 职责 |
|---|---|---|
| TS 契约 | `frontend/rn/specs/NativeGulu.ts` | `TurboModule` 接口 + `getEnforcing('NativeGulu')`，codegen 据此生成 Java spec |
| TS 封装 | `frontend/rn/src/native/gulu.ts` | `start/stop/interrupt/snapshot/onState`，状态只订阅不自算 |
| 原生入口 | `android/.../bridge/GuluPackage.kt` | `BaseReactPackage`，`isTurboModule=true` |
| 原生实现 | `android/.../bridge/GuluModule.kt` | 转发动作到 `SessionController`；`collect(controller.state)` → `emitDeviceEvent('GuluEvent')` |
| 状态持有 | `android/.../session/SessionHolder.kt` | 单例，让宿主 Activity 与桥共用同一份 controller |

传输层未接，`startSession` 用 `delay(300)` 模拟 `session.ready` 握手，`stopSession` 用 `delay(800)+delay(1200)` 模拟首个下行帧与播放排空。

两点实现约束（踩过坑，细节见 `android/README.md`）：

1. **`codegenConfig` 加完必须重跑 CMake configure**（`rm -rf android/app/.cxx`）。RN 0.88 的 app 级 `*_ModuleProvider` 靠 `REACT_NATIVE_APP_MODULE_PROVIDER` 宏接入，而这个宏的判断是「codegen 目录是否存在」——只在 `package.json` 加配置而不 reconfigure，Java 侧模块能创建成功但 JS 永远拿不到。
2. **桥模块不要在构造期订阅 StateFlow**。`init {}` 时 JS 侧未就绪，`emitDeviceEvent` 失败会让模块创建失败，退化为 `could not be found`。改为 JS 首次调用时 `ensureStreaming()`。


## 4.1 RN 集成方式：bare RN + TurboModule

**决策（2026-11-28）：个人学习项目，不依赖任何私有基建，用社区原版 React Native（bare）+ TurboModule 写桥。**

排除的方案：

| 方案 | 排除理由 |
|---|---|
| Expo Modules | 原生壳要引整个 Expo runtime，包体变大；个人项目用不到 EAS / OTA 那套 |
| 宿主内嵌 RN 容器方案（如 App 内置 bundle 那类） | 只能跑在既定宿主 App 内，独立 App 完全用不了，与「个人项目」定位冲突 |

因此 `frontend/rn` 是标准 `@react-native-community/cli` 工程，桥用 TurboModule（RN 新架构），不引 Expo、不引任何私有包。

npm 源：`frontend/rn/.npmrc` 已固定为公共源 `https://registry.npmjs.org`，`package-lock.json` 里的 `resolved` 也全部指向公共源，工程内不含任何内网地址。

## 5. 发布与兼容

- RN bundle 独立发布，不跟随原生发版节奏。
- 需要维护「RN bundle 版本 ↔ 最低原生版本」矩阵，原生侧 `GuluBridge` 能力探测（`getBridgeVersion()`）。
- 能力缺失时 RN 必须降级隐藏，不允许调用不存在的方法。

## 6. 对本地开发流程的影响

这条推翻了此前「Expo Go 扫码即看」的设想：

| 场景 | 之前设想 | 现在 |
|---|---|---|
| RN 页面预览 | 手机装 Expo Go，扫码 | ❌ 不适用（brownfield 嵌入，Expo Go 装不下原生壳） |
| 现在的做法 | — | 原生 debug 包 + metro dev server，App 内跳 RN 页面 |
| 前置条件 | 无需原生工具链 | **必须有 Xcode / Android Studio**（已就绪 2026-11-28） |

原生的那 30 GB 工具链，正是因为要做混合架构才必须装。

## 7. 当前工程形态（2026-11-29 已跑通）

| 工程 | 路径 | 作用 | 状态 |
|---|---|---|---|
| 原生宿主 | `android/` | 唯一发版工程，原生核心页 + RN 容器 | ✅ 可构建可运行，RN 页已嵌入 |
| RN JS 工程 | `frontend/rn/` | 只提供 JS（页面代码）与 Metro，不再含 `android/`、`ios/` 子工程 | ✅ Metro 出包正常，TurboModule 桥双向通 |
| iOS 宿主 | `ios/` | SwiftUI 四 tab + 夜话页；RN 容器与 TurboModule 桥未接 | ✅ 模拟器可运行，页面与 Android 对齐 |

RN 独立壳（`@react-native-community/cli init` 生成的 android/ios）已删除：原生宿主接通 RN 之后，两个 Android 工程只会让 `project.android.packageName` 打架。现在 RN 页面一律在宿主里预览。

```
frontend/rn/android -> ../../android   # 软链，仅供 RN CLI 读取 namespace
```

构建栈统一为 RN 0.88 模板那套（Gradle 9.4.1 + AGP 由 RN 插件托管 + Kotlin 2.2.0 + NDK 27.1）。踩坑清单在 `android/README.md`。

调试命令（已实测）：

```bash
cd frontend/rn && npx react-native start        # Metro，端口 8081
cd ../../android && ./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb reverse tcp:8081 tcp:8081                   # 重装/重启设备后必须重跑
adb shell am start -n com.gulu.app/.MainActivity # 底部 tab 切换页面
```

首次构建额外需要：NDK 27.1.12297006（836 MB，已装到 `~/Library/Android/sdk/ndk/`）。若 NDK 目录只剩 `.installer`，说明安装被中断，Gradle 会报 `[CXX1101] NDK ... did not have a source.properties file`，需重装。

## 8. UI 骨架与信息架构

单 Activity + 底部四 tab。四个 tab 正好演示第 3 节的分层判定：

| tab | 实现 | 分层理由 |
|---|---|---|
| 夜话 | 原生 `NightTalkFragment` | 实时音频、首屏、状态机都在原生侧 |
| 长伴 | 原生 `CompanionFragment` | 养成数据与实时会话强耦合，先留原生 |
| 剧场 | → `RnActivity`（RN 页面） | 纯内容消费，迭代频繁，不涉及音频 |
| 我的 | 原生 `MineFragment` | 待迁 RN（历史会话、记忆库、设置） |

剧场页是 RN 侧第一个真页面（`frontend/rn/App.tsx`）：场景卡片列表、点击后底部胶囊反馈、右上角「呼噜在听」状态 chip。chip 直接读原生桥快照，所以**在原生夜话页开始会话后切到剧场，能立刻看到状态变化** —— 混合架构「一份状态、两套 UI」最直接的证据。

`RnActivity` 是独立 Activity，会盖掉主壳的底部 tab，因此**返回按钮由容器提供**：容器往 `android.R.id.content` 叠一颗悬浮圆形按钮，点 `finish()`。RN 页面不需要知道返回这回事，以后接新页面也不用手写退路；代价只是页面顶部要留出按钮位置（`paddingTop: 64`）。

夜话页已从「状态胶囊 + 一个按钮」长成对话界面：空态大插画 → `LISTENING` 落呼噜开场白 → `THINKING` 落用户气泡（`chat/FakeScript` 的假转写，或用户直接打进来的文字）→ `SPEAKING` 落呼噜回复 → 播完回 `READY`，按钮变「继续聊」发下一轮 `audio.start`。气泡列表与滚动都在 Fragment 内，`ChatMessage` 不跨页面留存 —— 真实会话历史属于服务端，客户端不抢这份账。

输入方式语音 + 打字并存，但**只有一份状态机**：文本由 `SessionController.submitText` 排队，再复用现有 `audio.*` 事件推进状态，不给文本另造事件类型。这样「打字」不会长成第二条链路，将来接 ASR 时也不需要为文本再补一套状态迁移。

视觉规范（治愈风）落成资源而非代码常量：

- `res/values/colors.xml`：奶油米白底 `#FAF7F2`、低饱和灰蓝 `#7C9EA8`、正文 `#3F4E56`。刻意避开纯白纯黑的高对比。
- `res/drawable/`：`bg_card`（28dp 圆角卡）、`bg_pill`（胶囊）、`bg_button_primary` / `bg_button_ghost`（999dp 全圆角）、`bg_page`（渐变底）。
- 小海豹 `drawable-nodpi/gulu_seal.png` 走「卡片 + `clipToOutline`」裁掉方边；插画慢速缩放（2.2s、`AccelerateDecelerateInterpolator`）模拟呼吸。

**状态文案由 UI 层决定，不进协议**：桥只传 `SessionState` 枚举，`NightTalkFragment.bindControl()` 负责把它翻成「我在 / 我在听 / 让我想想 / 我在说」。改口径不用动原生桥和 RN 契约。

`FakeTransport`（`session/FakeTransport.kt`）是传输层替身，原生页与 RN 桥共用同一份，两处看到的时序因此完全一致。接上真 WebSocket 后整类删除。

**iOS 侧是同一套页面与规则的 SwiftUI 重写**（`ios/Gulu/`）：`Theme.swift` 与 `colors.xml` 一一对应，`SessionStore.swift` 的 `reduce` 与 `SessionReducer` 同一份迁移表，`submitText` 同一套「文本复用 audio 事件」语义，假传输用 `Task` 复刻同样的 300/800/1200ms。两处差异只有两个，且都出于平台特性：iOS 的剧场页在 tab 内切换（不离开主壳，无需返回按钮）、状态文案由 `SessionStore` 计算属性给出。RN 容器与 TurboModule 桥在 iOS 尚未接入。


