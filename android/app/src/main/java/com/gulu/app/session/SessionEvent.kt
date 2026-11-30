package com.gulu.app.session

sealed interface SessionEvent {

    /** 用户发起会话（等价 session.start）。 */
    data object StartRequested : SessionEvent

    /** 收到 session.ready。 */
    data object Ready : SessionEvent

    /** 开始上行（audio.start）。 */
    data object AudioStart : SessionEvent

    /** 用户说完或 VAD 静音（audio.stop）。 */
    data object AudioStop : SessionEvent

    /** 本 turn 首个下行音频帧到达。 */
    data object FirstDownlinkFrame : SessionEvent

    /** 播放队列排空。 */
    data object PlaybackDrained : SessionEvent

    /** 打断（唯一打断入口）。 */
    data object Interrupt : SessionEvent

    /** 连接断开。 */
    data object Disconnected : SessionEvent

    /** 协议错误帧。 */
    data class Failed(val code: Int, val message: String) : SessionEvent
}
