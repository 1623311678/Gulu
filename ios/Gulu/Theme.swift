import SwiftUI

/// 与 android/app/src/main/res/values/colors.xml 一一对应的治愈风 token。
/// 改色两边一起改，别在某端单独调。
enum Theme {
  static let bg = Color(hex: 0xFAF7F2)
  static let bgDeep = Color(hex: 0xF1ECE3)
  static let card = Color(hex: 0xFFFDFA)

  static let primary = Color(hex: 0x7C9EA8)
  static let primaryLight = Color(hex: 0xAFC6CC)
  static let primaryPale = Color(hex: 0xE4EDEF)
  static let primaryDark = Color(hex: 0x5E818C)

  static let text = Color(hex: 0x3F4E56)
  static let textSecondary = Color(hex: 0x8C9AA2)
  static let divider = Color(hex: 0xEAE4DB)

  static let cardRadius: CGFloat = 28
  static let bubbleRadius: CGFloat = 18
  static let gutter: CGFloat = 24
  static let buttonHeight: CGFloat = 56
  static let tabBarHeight: CGFloat = 88
}

extension Color {
  init(hex: UInt32) {
    self.init(
      .sRGB,
      red: Double((hex >> 16) & 0xFF) / 255,
      green: Double((hex >> 8) & 0xFF) / 255,
      blue: Double(hex & 0xFF) / 255,
      opacity: 1
    )
  }
}
