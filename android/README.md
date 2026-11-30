# android/

Android 客户端宿主：核心页面原生，非核心页面由 `../frontend/rn` 以 RN 容器嵌入。

## 模块

| 包 | 职责 |
|---|---|
| `com.gulu.app.audio` | `AudioEngine` 契约、二进制帧头、`FakeAudioEngine`（假引擎，不碰麦克风） |
| `com.gulu.app.session` | `SessionState` / `SessionEvent` / `SessionReducer`（纯函数）/ `SessionController` / `FakeTransport`（传输层替身） |
| `com.gulu.app.bridge` | `GuluModule`（TurboModule，转发动作 / 读快照 / 广播状态）、`GuluPackage` |
| `com.gulu.app.chat` | `ChatMessage` / `ChatRole`、`FakeScript`（假剧本：ASR 与回复都还没接） |
| `com.gulu.app` | `GuluApplication`、`MainActivity`（底部四 tab 壳）、`NightTalkFragment`（夜话，核心）、`CompanionFragment`（长伴）、`MineFragment`（我的）、`RnActivity`（RN 容器，自带悬浮返回按钮） |

`FakeTransport` 是 WebSocket 未实现期间的替身：监听状态，在 `CONNECTING` / `THINKING` / `SPEAKING` 上补发本应由服务端驱动的事件。原生页与 RN 桥共用这一份，所以两边行为一致；接上真实传输层后整个类删掉即可。`LISTENING` 时采集到的上行帧暂时丢弃。

## UI 骨架

治愈风规范在 `res/values/colors.xml`（奶油米白底 + 低饱和灰蓝）与 `res/drawable/`（圆角卡片、胶囊、按钮）。RN 侧的同一套 token 在 `frontend/rn/src/theme.ts`，改色两边一起改。

```
MainActivity（单 Activity）
├── 夜话  NightTalkFragment    原生  对话气泡 + 小海豹呼吸 + 状态胶囊 + 主按钮
├── 长伴  CompanionFragment    原生  亲密度进度、连续天数、今日时长
├── 剧场  → RnActivity         RN    场景卡片列表 + 呼噜状态 chip
└── 我的  MineFragment         原生  头像卡 + 历史/记忆/设置入口（待迁 RN）
```

夜话页现在是真对话界面：没聊过时是空态（大海豹 + 一句提示），`LISTENING` 时追加呼噜开场白，`THINKING` 时落一条用户气泡，`SPEAKING` 时落呼噜回复。气泡是 `LinearLayout` 动态 `addView`，末条之后 `fullScroll(FOCUS_DOWN)`；`ChatMessage` 只在 Fragment 内存里，切 tab 会重建。

**语音和打字走同一套状态机**：`SessionController.submitText(text)` 把文本排进 `queuedText`，再按当前状态发现有事件（`IDLE→StartRequested`、`READY→AudioStart`、`LISTENING→AudioStop`）——不新增 `SessionEvent`，也就不会分叉出「语音一套、文字一套」。Fragment 进入 `LISTENING` 时若发现队列非空就立刻 `AudioStop`（打字的人不必等麦克风），进入 `THINKING` 时用 `takeQueuedText()` 作这一轮问句，否则退回 `FakeScript` 的假 ASR 文本。呼噜正在想/说时 `submitText` 返回 false，输入栏下方提示「等呼噜说完这句」。

主按钮文案随状态切换（`我在` → `开始聊`；`我在听` → `说完了`；`让我想想/我在说` → `打断`；已聊过一轮回到 `READY` → `继续聊`），映射集中在 `NightTalkFragment.bindControl()`，桥只传状态枚举 —— 治愈感由 UI 层负责，不进协议。

注意 `READY` 是「连接在但没开麦」：`PlaybackDrained` 之后按协议回 `READY` 而非 `LISTENING`，所以点 `继续聊` 只能发 `audio.start`（`AudioStart`），发 `session.start` 会被 reducer 当 no-op 丢掉、按钮变死键。

**返回按钮由容器给，不由 RN 页面画**：`RnActivity.onCreate` 往 `android.R.id.content` 叠一个 38dp 圆形按钮（`ic_back` + `bg_round_card`），`finish()` 退出。这样任何 RN 页接进来都自动有退路。代价是 RN 页面必须把顶部内容从状态栏下约 48dp 之后开始排（`frontend/rn/App.tsx` 的 `paddingTop: 64`），否则按钮会压住标题。按钮位置靠 `WindowInsetsCompat.Type.statusBars()` 让开状态栏 —— edge-to-edge 下 content 从屏幕顶端开始，写死 `topMargin` 会被状态栏吃掉。

长伴与我的目前是本地假数据（`CompanionFragment` 顶部常量、`MineFragment` 的 `COMPANY_DAYS`），服务端接上后只换数据源，布局不动。

## 命令

```bash
./gradlew :app:testDebugUnitTest    # 状态机单测（9 条：reducer 6 + 打字输入 3）
./gradlew :app:assembleDebug        # 产物 app/build/outputs/apk/debug/app-debug.apk

# RN 页面需要 Metro 在跑
cd ../frontend/rn && npx react-native start     # 端口 8081
adb reverse tcp:8081 tcp:8081                  # 重装/重启设备后必须重跑
```

## 构建栈（与 RN 0.88 对齐）

| 项 | 值 |
|---|---|
| Gradle | 9.4.1（与 RN 模板同版本） |
| AGP | 由 `com.facebook.react.rootproject` 托管（9.2.x） |
| Kotlin | 2.2.0，`org.jetbrains.kotlin.android` 插件 |
| compileSdk / targetSdk | 37 / 37（minSdk 29） |
| NDK | 27.1.12297006 |
| 新架构 / Hermes | `newArchEnabled=true` / `hermesEnabled=true` |

## 七个必须照着做的坑

1. **`android.builtInKotlin=false` + `android.newDsl=false`** —— AGP 9 默认内置 Kotlin，与 RN 侧的 kotlin 插件冲突会直接失败。这两行在 `gradle.properties`，AGP 会告警 deprecated，但别删。
2. **`autolinkLibrariesWithApp()`** —— 只在 `settings.gradle` 注册子工程不够，`app/build.gradle` 的 `react {}` 块内必须再调一次，否则 `PackageList.java` 报「程序包不存在」。
3. **`frontend/rn/android` 是软链** —— RN CLI 从 `<rnRoot>/android/app/build.gradle` 读 `namespace` 作为 `project.android.packageName`。删掉 RN 独立壳后必须保留这条指向 `../../android` 的软链，否则报 `Could not find project.android.packageName in react-native config output`。
4. **`android:usesCleartextTraffic="${usesCleartextTraffic}"`** —— RN 插件注入的 manifest 占位符，写死 `false` 或漏掉，debug 包连不上 Metro，红屏 `Unable to load script`。
5. **主题必须是 AppCompat 主题** —— RN 的 `ReactActivity` 继承 `AppCompatActivity`，用 `@android:style/Theme.Material.*` 会崩在 `You need to use a Theme.AppCompat theme`。见 `res/values/styles.xml`。
6. **必须有 Application 类调 `loadReactNative(this)`** —— 否则第一次进 RN 页崩在 `SoLoader.init() not yet called`。
7. **键盘会盖住底部输入栏** —— targetSdk 35 起强制 edge-to-edge，`android:windowSoftInputMode="adjustResize"` 不再压缩窗口，IME 直接叠在内容上面。必须自己听 IME inset：`MainActivity.listenKeyboardInsets()` 给 `main_root` 加 `paddingBottom = ime`，并在键盘弹出时收起底部 tab 栏（`screen_container.bottomMargin` 归零）。只加 `adjustResize` 的话表现为「点了输入框，键盘弹出来，输入框被挡住」。

## 自写 TurboModule 的坑（最难的一个）

`TurboModuleRegistry.getEnforcing('NativeGulu')` 报 `could not be found`，而 Java 侧 `GuluPackage.getModule` 明明被调用、模块也创建成功了 —— **问题不在 Java，在 C++ 的 module provider**。

RN 0.88 新架构下，`javaModuleProvider` 由 `cmake-utils/default-app-setup/OnLoad.cpp` 的 `JNI_OnLoad` 注入，而它只会查 `FBReactNativeSpec_ModuleProvider` + `autolinking_ModuleProvider`。**app 自己 codegen 出的 `GuluSpecs_ModuleProvider` 要靠 `ReactNative-application.cmake` 里的 `REACT_NATIVE_APP_MODULE_PROVIDER` 编译宏接进来**，该宏的判断条件是：

```cmake
if(EXISTS ${PROJECT_BUILD_DIR}/generated/source/codegen/jni/CMakeLists.txt)
```

即 **`package.json` 加 `codegenConfig` 后，必须在 codegen 产物已经生成的情况下重新跑一次 CMake configure**；否则宏未定义、`libappmodules.so` 里没有 `GuluSpecs`，provider 链条断掉，Java 侧的模块永远拿不到。

验证：

```bash
grep -c GuluSpecs app/.cxx/Debug/*/arm64-v8a/build.ninja   # 应 > 0
```

修复：`rm -rf app/.cxx && ./gradlew :app:assembleDebug`（只改 Kotlin 不会触发 reconfigure）。

另外 `GuluModule` 构造期（`init {}`）不能订阅 `SessionHolder.state` —— 此时 JS 尚未就绪，`emitDeviceEvent` 会失败导致模块创建失败。改成 JS 首次调用时才 `ensureStreaming()`。

