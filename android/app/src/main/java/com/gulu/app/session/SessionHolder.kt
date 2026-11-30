package com.gulu.app.session

/**
 * 全局唯一的会话控制器持有者：原生 UI 与 RN 桥必须看到同一份状态，
 * 所以控制器不放在 Activity 里。
 */
object SessionHolder {

    private var controller: SessionController? = null

    fun install(instance: SessionController) {
        controller = instance
    }

    fun require(): SessionController =
        controller ?: error("SessionController 未初始化：应由 GuluApplication 调用 install()")

    fun tryGet(): SessionController? = controller
}
