# 通信协议（草案 v0.1）

状态：**草案**，服务端未实现。标注「待确认」的条目是客户端侧假设，落定前不要按此写死代码。

## 1. 传输

- 单连接 WebSocket（`wss`），全双工。
- 一个连接内串行多个 **turn**，不并发。
- **控制帧**走 WebSocket text message（JSON UTF-8）。
- **音频帧**走 WebSocket binary message（opus 裸帧，无容器封装）。

## 2. 音频帧格式

```
+--------+--------+--------+-----------------+
| type   | seq (uint16 BE) | opus payload ... |
| 1 byte |    2 bytes      |    N bytes       |
+--------+--------+--------+-----------------+
```

| type | 方向 | 含义 |
|---|---|---|
| `0x01` | 客户端 → 服务端 | 上行麦克风 opus 帧 |
| `0x02` | 服务端 → 客户端 | 下行 TTS opus 帧 |

- opus：48 kHz、单声道、20 ms/帧（待确认）。
- `seq` 每帧自增回绕；服务端可据此做丢帧检测，客户端**不重传**。
- 编解码两端都用 libopus，参数由 `session.ready` 下发，客户端不自行决定。

## 3. 控制帧

### 3.1 客户端 → 服务端

```jsonc
{ "t": "session.start", "sessionId": "<uuid>", "client": { "platform": "android", "appVersion": "0.1.0" } }
{ "t": "audio.start" }                       // 开始上行
{ "t": "audio.stop" }                        // 用户说完了，不再上行
{ "t": "interrupt" }                         // 打断当前回复
{ "t": "turn.commit", "turnId": "<string>", "reason": "user_stop" }
```

### 3.2 服务端 → 客户端

```jsonc
{ "t": "session.ready", "turnId": "<string>",
  "audio": { "codec": "opus", "sampleRate": 48000, "frameMs": 20, "channels": 1 } }

{ "t": "turn.end", "turnId": "<string>", "billing": { "turns": 1 } }

{ "t": "error", "code": 4001, "message": "<human readable>" }
```

- `audio.*` 参数以服务端下发为准，客户端只做能力校验（不支持则发 `error` 并断开）。
- `turn.end` 是计费锚点：**一次 turn = 一次完整问答**，客户端不本地记账。

## 4. 会话状态机

```
IDLE ──session.start──> CONNECTING ──session.ready──> READY
READY ──audio.start──> LISTENING
LISTENING ──audio.stop / VAD 静音──> THINKING
THINKING ──首个下行音频帧──> SPEAKING
SPEAKING ──播放队列空──> READY
THINKING / SPEAKING ──interrupt──> READY（并 flush 下行播放；其余状态为 no-op）
任意状态 ──网络断开 / error──> IDLE（重连见 §6）
```

约束：

- `LISTENING` 期间收到的下行帧属于上一个 turn，直接丢弃。
- `SPEAKING` 期间用户再次开口，客户端主动发 `interrupt` 再进 `LISTENING`。
- 状态迁移只由**协议事件**驱动，UI 层不得直接改状态。

## 5. 打断语义

`interrupt` 是**唯一**的打断入口，客户端不做「软暂停」：

1. 立即 `AudioTrack.flush()` / `AVAudioPlayer` 清空播放队列。
2. 停止消费下行帧（服务端可能仍在推，直接丢弃到下一 `turn.end`）。
3. 状态回 `READY`，等待下一次 `audio.start`。

## 6. 断线与重连

- 客户端指数退避重连（1s / 2s / 4s / 8s，上限 30s），最多 5 次。
- 重连成功后必须重新走 `session.start`，**不复用** 旧 `sessionId`。
- 未收到 `turn.end` 的 turn 不重放，服务端按未结算处理（待确认）。

## 7. 记忆 schema（草案）

服务端持有，客户端只读摘要用于渲染：

```jsonc
{
  "memoryId": "<string>",
  "kind": "fact | preference | event",     // 待确认是否够用
  "summary": "<一句话，用于列表展示>",
  "content": "<完整内容>",
  "createdAt": 1764300000000,
  "weight": 0.8                              // 召回权重，服务端算
}
```

客户端**不做** normalize 与字段兜底：服务端下发什么就渲染什么，缺字段即视为 bug。

## 8. 待确认清单

- [ ] opus 采样率 / 帧长是否固定 48k / 20ms
- [ ] 是否需要上行 AEC 标记位（服务端做 AEC 还是客户端做）
- [ ] `turn` 结算口径：按用户说话时长还是按模型输出 token
- [ ] 未结算 turn 的补偿策略
- [ ] `memory.kind` 枚举是否与产品对齐
