package com.gulu.app.chat

enum class ChatRole {
    ME,
    GULU,
}

/** 一轮对话里的一句话。ASR/TTS 未接，文本先来自 FakeScript。 */
data class ChatMessage(
    val role: ChatRole,
    val text: String,
)
