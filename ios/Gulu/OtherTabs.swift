import SwiftUI

// MARK: - 长伴

/// 养成数据目前是本地假常量，服务端接上后只换数据源，布局不动。
struct CompanionView: View {
  private let intimacy: Double = 0.68
  private let streakDays = 12
  private let todayMinutes = 23

  var body: some View {
    ScrollView {
      VStack(alignment: .leading, spacing: 18) {
        Text("长伴")
          .font(.system(size: 26, weight: .bold))
          .foregroundColor(Theme.text)
        Text("和呼噜一起，慢慢长大")
          .font(.system(size: 13))
          .tracking(0.8)
          .foregroundColor(Theme.textSecondary)

        VStack(alignment: .leading, spacing: 14) {
          HStack {
            Text("亲密度")
              .font(.system(size: 14))
              .foregroundColor(Theme.text)
            Spacer()
            Text("\(Int(intimacy * 100))%")
              .font(.system(size: 14, weight: .semibold))
              .foregroundColor(Theme.primaryDark)
          }

          GeometryReader { geo in
            ZStack(alignment: .leading) {
              Capsule().fill(Theme.bgDeep)
              Capsule()
                .fill(Theme.primary)
                .frame(width: geo.size.width * intimacy)
            }
          }
          .frame(height: 10)

          Text("再陪我聊几天，我们就更熟了")
            .font(.system(size: 12))
            .foregroundColor(Theme.textSecondary)
        }
        .padding(22)
        .background(Theme.card)
        .clipShape(RoundedRectangle(cornerRadius: Theme.cardRadius, style: .continuous))

        HStack(spacing: 14) {
          StatCard(title: "连续陪伴", value: "\(streakDays)", unit: "天")
          StatCard(title: "今天", value: "\(todayMinutes)", unit: "分钟")
        }
      }
      .padding(.horizontal, Theme.gutter)
      .padding(.top, 28)
      .padding(.bottom, 24)
    }
    .background(Theme.bg)
  }
}

private struct StatCard: View {
  let title: String
  let value: String
  let unit: String

  var body: some View {
    VStack(alignment: .leading, spacing: 8) {
      Text(title)
        .font(.system(size: 12))
        .foregroundColor(Theme.textSecondary)
      HStack(alignment: .firstTextBaseline, spacing: 4) {
        Text(value)
          .font(.system(size: 26, weight: .bold))
          .foregroundColor(Theme.text)
        Text(unit)
          .font(.system(size: 12))
          .foregroundColor(Theme.textSecondary)
      }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .padding(20)
    .background(Theme.card)
    .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
  }
}

// MARK: - 剧场

/// 场景消费页。Android 侧已由 RN 承载，iOS 这一步先用 SwiftUI 还原同一套内容，
/// 接上 RN 容器后整页替换，原生壳不用改。
struct TheaterView: View {
  @State private var toast: String?

  private let scenes: [Scene] = Scene.all

  var body: some View {
    ZStack(alignment: .bottom) {
      ScrollView {
        VStack(alignment: .leading, spacing: 0) {
          Text("剧场")
            .font(.system(size: 26, weight: .bold))
            .foregroundColor(Theme.text)
          Text("和呼噜一起演点什么")
            .font(.system(size: 13))
            .tracking(0.8)
            .foregroundColor(Theme.textSecondary)
            .padding(.top, 6)

          Text("本期推荐")
            .font(.system(size: 12))
            .foregroundColor(Theme.textSecondary)
            .padding(.top, 26)

          if let featured = scenes.first {
            SceneCardView(scene: featured, featured: true, onTap: open)
          }

          Text("全部场景")
            .font(.system(size: 12))
            .foregroundColor(Theme.textSecondary)
            .padding(.top, 12)

          ForEach(scenes.dropFirst()) { scene in
            SceneCardView(scene: scene, featured: false, onTap: open)
          }

          Text("还有几出在排练，慢慢来")
            .font(.system(size: 12))
            .foregroundColor(Theme.textSecondary)
            .frame(maxWidth: .infinity)
            .padding(.top, 14)
        }
        .padding(.horizontal, Theme.gutter)
        .padding(.top, 28)
        .padding(.bottom, 96)
      }

      if let toast {
        Text(toast)
          .font(.system(size: 13))
          .foregroundColor(Theme.card)
          .padding(.vertical, 13)
          .padding(.horizontal, 20)
          .frame(maxWidth: .infinity)
          .background(Theme.primary)
          .clipShape(Capsule())
          .padding(.horizontal, Theme.gutter)
          .padding(.bottom, 34)
          .transition(.opacity)
      }
    }
    .background(Theme.bg)
    .animation(.easeInOut(duration: 0.22), value: toast)
  }

  private func open(_ scene: Scene) {
    toast = "「\(scene.title)」还在排练，先给你记下"
    Task {
      try? await Task.sleep(nanoseconds: 2_200_000_000)
      toast = nil
    }
  }
}

struct Scene: Identifiable {
  let id: String
  let emoji: String
  let title: String
  let desc: String
  let minutes: Int
  let tint: Color

  /// 与 frontend/rn/src/data/scenes.ts 同一份假数据，服务端接上后两边都换。
  static let all: [Scene] = [
    .init(id: "rain", emoji: "🌧️", title: "雨天的窗边", desc: "雨声和翻页声，慢慢待一会儿", minutes: 30, tint: Color(hex: 0xDCE6EA)),
    .init(id: "radio", emoji: "📻", title: "深夜电台", desc: "呼噜在读收到的信", minutes: 20, tint: Color(hex: 0xE9E3DA)),
    .init(id: "moon", emoji: "🌙", title: "一起看月亮", desc: "不说话也行，就待着", minutes: 15, tint: Color(hex: 0xE2E5EC)),
    .init(id: "tea", emoji: "🍵", title: "睡前一杯茶", desc: "聊几句，然后好好睡", minutes: 10, tint: Color(hex: 0xEDE7DE)),
  ]
}

private struct SceneCardView: View {
  let scene: Scene
  let featured: Bool
  let onTap: (Scene) -> Void

  var body: some View {
    Button { onTap(scene) } label: {
      HStack(spacing: 16) {
        Text(scene.emoji)
          .font(.system(size: featured ? 30 : 24))
          .frame(width: featured ? 64 : 52, height: featured ? 64 : 52)
          .background(scene.tint)
          .clipShape(RoundedRectangle(cornerRadius: featured ? 22 : 18, style: .continuous))

        VStack(alignment: .leading, spacing: 5) {
          Text(scene.title)
            .font(.system(size: featured ? 19 : 16, weight: .semibold))
            .foregroundColor(Theme.text)
          Text(scene.desc)
            .font(.system(size: 13))
            .foregroundColor(Theme.textSecondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)

        Text("\(scene.minutes) 分钟")
          .font(.system(size: 12))
          .foregroundColor(Theme.primary)
      }
      .padding(featured ? 22 : 18)
      .background(Theme.card)
      .clipShape(RoundedRectangle(cornerRadius: Theme.cardRadius, style: .continuous))
      .padding(.bottom, 14)
    }
    .buttonStyle(.plain)
  }
}

// MARK: - 我的

struct MineView: View {
  private let companyDays = 12

  var body: some View {
    VStack(alignment: .leading, spacing: 18) {
      Text("我的")
        .font(.system(size: 26, weight: .bold))
        .foregroundColor(Theme.text)
      Text("一个安静的地方")
        .font(.system(size: 13))
        .tracking(0.8)
        .foregroundColor(Theme.textSecondary)

      HStack(spacing: 16) {
        Image("gulu_seal")
          .resizable()
          .scaledToFill()
          .frame(width: 72, height: 72)
          .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))

        VStack(alignment: .leading, spacing: 6) {
          Text("呼噜")
            .font(.system(size: 20, weight: .bold))
            .foregroundColor(Theme.text)
          Text("陪伴第 \(companyDays) 天")
            .font(.system(size: 13))
            .foregroundColor(Theme.textSecondary)
        }
        Spacer()
      }
      .padding(20)
      .background(Theme.card)
      .clipShape(RoundedRectangle(cornerRadius: Theme.cardRadius, style: .continuous))

      VStack(spacing: 0) {
        MineRow(emoji: "⏰", title: "历史对话")
        Divider().background(Theme.divider).padding(.horizontal, 18)
        MineRow(emoji: "🗂️", title: "记忆库")
        Divider().background(Theme.divider).padding(.horizontal, 18)
        MineRow(emoji: "⚙️", title: "设置")
      }
      .background(Theme.card)
      .clipShape(RoundedRectangle(cornerRadius: Theme.cardRadius, style: .continuous))

      Spacer()
      Text("呼噜 v0.1.0 · 还在长大")
        .font(.system(size: 12))
        .foregroundColor(Theme.textSecondary)
        .frame(maxWidth: .infinity)
    }
    .padding(.horizontal, Theme.gutter)
    .padding(.top, 28)
    .padding(.bottom, 10)
    .background(Theme.bg)
  }
}

private struct MineRow: View {
  let emoji: String
  let title: String

  var body: some View {
    HStack(spacing: 12) {
      Text(emoji).font(.system(size: 17))
      Text(title)
        .font(.system(size: 15))
        .foregroundColor(Theme.text)
      Spacer()
      Image(systemName: "chevron.right").font(.system(size: 13))
        .foregroundColor(Theme.textSecondary)
    }
    .padding(.horizontal, 18)
    .padding(.vertical, 20)
  }
}
