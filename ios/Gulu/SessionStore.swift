import SwiftUI

/// 与 docs/protocol.md §4 一一对应。状态只由协议事件驱动，UI 不得直接改。
enum SessionState {
  case idle, connecting, ready, listening, thinking, speaking
}

enum SessionEvent {
  case startRequested
  case ready
  case audioStart
  case audioStop
  case firstDownlinkFrame
  case playbackDrained
  case interrupt
  case disconnected
}

/// 纯函数：与 Android 侧 SessionReducer 同一份迁移表，改一处两边都要改。
func reduce(_ state: SessionState, _ event: SessionEvent) -> SessionState {
  switch event {
  case .startRequested: return state == .idle ? .connecting : state
  case .ready: return state == .connecting ? .ready : state
  case .audioStart: return state == .ready ? .listening : state
  case .audioStop: return state == .listening ? .thinking : state
  // LISTENING 期间到达的下行帧属于上一轮，丢弃
  case .firstDownlinkFrame: return state == .thinking ? .speaking : state
  case .playbackDrained: return state == .speaking ? .ready : state
  case .interrupt: return (state == .thinking || state == .speaking) ? .ready : state
  case .disconnected: return .idle
  }
}

struct ChatMessage: Identifiable, Equatable {
  enum Role { case me, gulu }

  let id = UUID()
  let role: Role
  let text: String
}

/// ASR / TTS 都还没接，先用成对的假对话把界面跑完整。接真链路后删掉。
enum FakeScript {
  static let opening = "嗯，我在。想说什么都行。"

  struct Exchange {
    let mine: String
    let reply: String
  }

  static let exchanges: [Exchange] = [
    .init(mine: "今天有点累", reply: "辛苦了。今天已经很长了，先歇一会儿吧。"),
    .init(mine: "睡不着", reply: "那就不睡，我陪你待一会儿。"),
    .init(mine: "想找人说说话", reply: "嗯，我在。慢慢说，我不着急。"),
    .init(mine: "今天还挺好的", reply: "那真好呀。哪一件最让你开心？"),
    .init(mine: "不知道说什么", reply: "什么都不用说。就这样待着也很好。"),
  ]

  static func next(_ index: Int) -> Exchange { exchanges[index % exchanges.count] }
}

/// 会话的唯一一份状态（桥/RN 接进来时也只读这里）。
/// 传输层未实现期间用 Task 按协议时序补事件，接上 WebSocket 后删掉 onEnter 里那三支。
@MainActor
final class SessionStore: ObservableObject {
  @Published private(set) var state: SessionState = .idle
  @Published private(set) var messages: [ChatMessage] = []

  private var pendingReply: String?
  private var exchangeIndex = 0
  private var queuedText: String?
  private var transport: Task<Void, Never>?

  // MARK: - 状态文案（治愈感由 UI 层负责，不进协议）

  var pillText: String {
    switch state {
    case .idle: return "我在"
    case .connecting: return "正在靠近…"
    case .ready: return hasChat ? "我在" : "准备好了"
    case .listening: return "我在听"
    case .thinking: return "让我想想"
    case .speaking: return "我在说"
    }
  }

  var hintText: String {
    switch state {
    case .idle: return "想聊的时候，就从这儿开始"
    case .connecting: return "马上就好"
    case .ready: return hasChat ? "想接着说，点一下就好" : "点一下，我们就开始"
    case .listening: return "说完了就点下面"
    case .thinking: return "这句话我想慢慢回"
    case .speaking: return "听着就好"
    }
  }

  var actionText: String {
    switch state {
    case .idle, .connecting: return "开始聊"
    case .ready: return hasChat ? "继续聊" : "开始聊"
    case .listening: return "说完了"
    case .thinking, .speaking: return "打断"
    }
  }

  var hasChat: Bool { !messages.isEmpty }

  var isBusy: Bool { state == .thinking || state == .speaking }

  // MARK: - 动作

  func dispatch(_ event: SessionEvent) {
    let previous = state
    let next = reduce(previous, event)
    guard next != previous else { return }
    state = next
    onEnter(from: previous, to: next)
  }

  func primaryAction() {
    switch state {
    case .idle: dispatch(.startRequested)
    // 已连上时「继续聊」只是重新开麦，不能再发 session.start
    case .ready: dispatch(.audioStart)
    case .listening: dispatch(.audioStop)
    case .thinking, .speaking: dispatch(.interrupt)
    case .connecting: break
    }
  }

  /// 打字输入：一次文本就是一次发言，复用 audio 事件把状态推到 THINKING，
  /// 不为文本另造事件，状态机因此不会分叉成「语音一套、文字一套」。
  func submitText(_ text: String) -> Bool {
    let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
    guard !trimmed.isEmpty else { return false }

    switch state {
    case .idle:
      queuedText = trimmed
      dispatch(.startRequested)
    case .ready:
      queuedText = trimmed
      dispatch(.audioStart)
    case .listening:
      queuedText = trimmed
      dispatch(.audioStop)
    case .connecting, .thinking, .speaking:
      return false
    }
    return true
  }

  // MARK: - 内部

  private func onEnter(from previous: SessionState, to next: SessionState) {
    transport?.cancel()
    transport = nil
    switch next {
    case .connecting:
      transport = Task { [weak self] in
        try? await Task.sleep(nanoseconds: 300_000_000)
        guard !Task.isCancelled else { return }
        self?.dispatch(.ready)
        self?.dispatch(.audioStart)
      }
    case .thinking:
      transport = Task { [weak self] in
        try? await Task.sleep(nanoseconds: 800_000_000)
        guard !Task.isCancelled else { return }
        self?.dispatch(.firstDownlinkFrame)
      }
    case .speaking:
      transport = Task { [weak self] in
        try? await Task.sleep(nanoseconds: 1_200_000_000)
        guard !Task.isCancelled else { return }
        self?.dispatch(.playbackDrained)
      }
    default:
      break
    }
    settleMessages(from: previous, to: next)
  }

  private func settleMessages(from previous: SessionState, to next: SessionState) {
    if next == .listening {
      if messages.isEmpty {
        messages.append(.init(role: .gulu, text: FakeScript.opening))
      }
      // 打字进来的人不必等麦克风，立刻算「说完了」
      if queuedText != nil {
        DispatchQueue.main.async { [weak self] in self?.dispatch(.audioStop) }
      }
    }
    if next == .thinking {
      let exchange = FakeScript.next(exchangeIndex)
      let mine = takeQueuedText() ?? exchange.mine
      messages.append(.init(role: .me, text: mine))
      pendingReply = exchange.reply
    }
    if next == .speaking, let reply = pendingReply {
      messages.append(.init(role: .gulu, text: reply))
      exchangeIndex += 1
      pendingReply = nil
    }
  }

  private func takeQueuedText() -> String? {
    defer { queuedText = nil }
    return queuedText
  }
}
