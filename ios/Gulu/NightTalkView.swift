import SwiftUI

/// 夜话：核心页。状态只有一份在 SessionStore，这里只订阅与派发动作。
struct NightTalkView: View {
  @ObservedObject var store: SessionStore

  @State private var draft = ""
  @State private var breathing = false
  @State private var busyNotice = false

  var body: some View {
    VStack(spacing: 0) {
      header
      content
      bottomBar
    }
    .background(Theme.bg)
    .onAppear(perform: runDemoTurnIfNeeded)
  }

  /// 仅 DEBUG：命令行截图/回归时自动跑一轮「开始聊 → 说完了」，模拟器无 GUI 也能验证渲染。
  private func runDemoTurnIfNeeded() {
    #if DEBUG
    guard ProcessInfo.processInfo.environment["GULU_DEMO_TURN"] == "1" else { return }
    guard store.state == .idle else { return }
    store.dispatch(.startRequested)
    Task {
      try? await Task.sleep(nanoseconds: 700_000_000)
      store.dispatch(.audioStop)
    }
    #endif
  }

  // MARK: - 头部

  private var header: some View {
    HStack(alignment: .top, spacing: 12) {
      VStack(alignment: .leading, spacing: 6) {
        Text("呼噜")
          .font(.system(size: 26, weight: .bold))
          .foregroundColor(Theme.text)
        Text("我在这儿，慢慢说")
          .font(.system(size: 13))
          .tracking(0.8)
          .foregroundColor(Theme.textSecondary)
      }
      Spacer()
      Text(store.pillText)
        .font(.system(size: 12))
        .foregroundColor(Theme.primaryDark)
        .padding(.horizontal, 14)
        .padding(.vertical, 7)
        .background(Theme.primaryPale)
        .clipShape(Capsule())
        .padding(.top, 4)
    }
    .padding(.horizontal, Theme.gutter)
    .padding(.top, 28)
  }

  // MARK: - 中间：空态插画 / 气泡列表

  @ViewBuilder
  private var content: some View {
    if store.hasChat {
      chatList
    } else {
      emptyState
    }
  }

  private var emptyState: some View {
    VStack(spacing: 26) {
      Image("gulu_seal")
        .resizable()
        .scaledToFill()
        .frame(width: 200, height: 200)
        .clipShape(RoundedRectangle(cornerRadius: Theme.cardRadius, style: .continuous))
        .scaleEffect(breathing ? 1.045 : 1)
        .animation(.easeInOut(duration: 2.2).repeatForever(autoreverses: true), value: breathing)
        .onAppear { breathing = true }

      Text(store.hintText)
        .font(.system(size: 14))
        .foregroundColor(Theme.textSecondary)
    }
    .frame(maxWidth: .infinity, maxHeight: .infinity)
  }

  private var chatList: some View {
    ScrollViewReader { proxy in
      ScrollView {
        LazyVStack(spacing: 10) {
          ForEach(store.messages) { message in
            BubbleRow(message: message)
              .id(message.id)
          }
        }
        .padding(.horizontal, Theme.gutter)
        .padding(.top, 18)
        .padding(.bottom, 8)
      }
      .onChange(of: store.messages.count) { _ in
        guard let last = store.messages.last else { return }
        withAnimation(.easeOut(duration: 0.2)) {
          proxy.scrollTo(last.id, anchor: .bottom)
        }
      }
    }
  }

  // MARK: - 底部：状态 + 输入 + 主按钮

  private var bottomBar: some View {
    VStack(spacing: 12) {
      if store.hasChat {
        HStack(spacing: 10) {
          Image("gulu_seal")
            .resizable()
            .scaledToFill()
            .frame(width: 32, height: 32)
            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))

          Text(busyNotice ? "等呼噜说完这句，再说下一句" : store.hintText)
            .font(.system(size: 13))
            .foregroundColor(Theme.textSecondary)

          if store.state == .listening || store.isBusy {
            VoiceBars()
          }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
      }

      HStack(spacing: 10) {
        TextField("不想说话，也可以打字", text: $draft)
          .font(.system(size: 14))
          .foregroundColor(Theme.text)
          .padding(.horizontal, 18)
          .frame(height: 46)
          .background(Theme.card)
          .clipShape(Capsule())
          .overlay(Capsule().stroke(Theme.divider, lineWidth: 1))
          .submitLabel(.send)
          .onSubmit(send)

        Button(action: send) {
          Image(systemName: "arrow.up")
            .font(.system(size: 18, weight: .semibold))
            .foregroundColor(Theme.card)
            .frame(width: 46, height: 46)
            .background(Theme.primary)
            .clipShape(Circle())
        }
      }

      Button(action: store.primaryAction) {
        Text(store.actionText)
          .font(.system(size: 17, weight: .bold))
          .foregroundColor(Theme.card)
          .frame(maxWidth: .infinity)
          .frame(height: Theme.buttonHeight)
          .background(Theme.primary)
          .clipShape(Capsule())
          .opacity(store.state == .connecting ? 0.55 : 1)
      }
      .disabled(store.state == .connecting)
    }
    .padding(.horizontal, Theme.gutter)
    .padding(.bottom, 12)
  }

  private func send() {
    let accepted = store.submitText(draft)
    busyNotice = !accepted
    if accepted { draft = "" }
  }
}

private struct BubbleRow: View {
  let message: ChatMessage

  var body: some View {
    HStack {
      if message.role == .me { Spacer(minLength: 44) }
      Text(message.text)
        .font(.system(size: 15))
        .lineSpacing(4)
        .foregroundColor(Theme.text)
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .background(message.role == .gulu ? Theme.card : Theme.primaryPale)
        .clipShape(RoundedRectangle(cornerRadius: Theme.bubbleRadius, style: .continuous))
      if message.role == .gulu { Spacer(minLength: 44) }
    }
  }
}

/// 四根竖条错峰跳动，表示「正在收音 / 正在播放」。
private struct VoiceBars: View {
  @State private var on = false

  var body: some View {
    HStack(spacing: 3) {
      ForEach(0..<4, id: \.self) { index in
        Capsule()
          .fill(Theme.primaryLight)
          .frame(width: 3, height: 7)
          .scaleEffect(y: on ? 1 : 0.42, anchor: .center)
          .animation(
            .easeInOut(duration: 0.42 + Double(index) * 0.11)
              .repeatForever(autoreverses: true)
              .delay(Double(index) * 0.07),
            value: on
          )
      }
    }
    .frame(height: 20)
    .onAppear { on = true }
  }
}
