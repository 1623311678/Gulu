package com.gulu.app.session

/** 与 docs/protocol.md §4 一一对应。 */
enum class SessionState {
    IDLE,
    CONNECTING,
    READY,
    LISTENING,
    THINKING,
    SPEAKING,
}
