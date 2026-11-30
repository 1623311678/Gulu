import SwiftUI
import UIKit

/// 纯 SwiftUI 启动入口。接 RN 容器时这里换回 RCTReactNativeFactory，
/// 并把 RootView 的剧场 tab 指向 RN 页面。
class SceneDelegate: UIResponder, UIWindowSceneDelegate {
  var window: UIWindow?

  func scene(
    _ scene: UIScene,
    willConnectTo session: UISceneSession,
    options connectionOptions: UIScene.ConnectionOptions
  ) {
    guard let windowScene = scene as? UIWindowScene else {
      return
    }

    let window = UIWindow(windowScene: windowScene)
    window.overrideUserInterfaceStyle = .light
    window.rootViewController = UIHostingController(rootView: RootView())
    self.window = window
    window.makeKeyAndVisible()
  }
}
