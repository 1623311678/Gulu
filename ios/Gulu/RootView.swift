import SwiftUI

/// 单 Window + 底部四 tab 的壳，与 android MainActivity 同构。
struct RootView: View {
  enum Tab: String, CaseIterable {
    case night, companion, theater, mine

    var title: String {
      switch self {
      case .night: return "夜话"
      case .companion: return "长伴"
      case .theater: return "剧场"
      case .mine: return "我的"
      }
    }

    var icon: String {
      switch self {
      case .night: return "moon.stars.fill"
      case .companion: return "heart.fill"
      case .theater: return "play.fill"
      case .mine: return "person.fill"
      }
    }

    /// 仅 DEBUG：让命令行能直接打开某个 tab 截图/回归，不影响正式包。
    static var initial: Tab {
      #if DEBUG
      if let raw = ProcessInfo.processInfo.environment["GULU_START_TAB"],
         let tab = Tab(rawValue: raw) {
        return tab
      }
      #endif
      return .night
    }
  }

  @StateObject private var store = SessionStore()
  @State private var tab: Tab = Tab.initial

  var body: some View {
    VStack(spacing: 0) {
      ZStack {
        switch tab {
        case .night: NightTalkView(store: store)
        case .companion: CompanionView()
        case .theater: TheaterView()
        case .mine: MineView()
        }
      }
      .frame(maxWidth: .infinity, maxHeight: .infinity)

      tabBar
    }
    .background(Theme.bg)
  }

  private var tabBar: some View {
    VStack(spacing: 0) {
      Rectangle().fill(Theme.divider).frame(height: 1)
      HStack(spacing: 0) {
        ForEach(Tab.allCases, id: \.self) { item in
          Button { tab = item } label: {
            VStack(spacing: 6) {
              Image(systemName: item.icon).font(.system(size: 19))
              Text(item.title).font(.system(size: 11))
            }
            .frame(maxWidth: .infinity)
            .foregroundColor(tab == item ? Theme.primary : Theme.textSecondary)
          }
          .buttonStyle(.plain)
        }
      }
      .padding(.top, 26)
      .padding(.bottom, 52)
    }
    .background(Theme.card.opacity(0.92))
  }
}

#Preview {
  RootView()
}
