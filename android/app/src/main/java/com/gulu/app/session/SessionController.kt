package com.gulu.app.session

import com.gulu.app.audio.AudioEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SessionController(
    private val engine: AudioEngine,
    private val scope: CoroutineScope,
) {

    private val _state = MutableStateFlow(SessionState.IDLE)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private var uplinkJob: Job? = null
    private var queuedText: String? = null

    fun dispatch(event: SessionEvent) {
        val previous = _state.value
        val next = SessionReducer.reduce(previous, event)
        if (next == previous) return
        _state.value = next
        onEnter(previous, next)
    }

    /**
     * 打字输入：一次文本就是一次发言，复用 audio 事件把状态推到 THINKING ——
     * 不为文本另造事件，状态机因此不会分叉成「语音一套、文字一套」。
     *
     * @return 文本被接收返回 true；呼噜正在想/说时拒绝，由 UI 提示用户等一等。
     */
    fun submitText(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        // 先排队再推进状态：LISTENING 的收集方会立刻检查队列，倒过来就来不及了
        when (_state.value) {
            SessionState.IDLE -> {
                queuedText = trimmed
                dispatch(SessionEvent.StartRequested)
            }
            SessionState.READY -> {
                queuedText = trimmed
                dispatch(SessionEvent.AudioStart)
            }
            SessionState.LISTENING -> {
                queuedText = trimmed
                dispatch(SessionEvent.AudioStop)
            }
            SessionState.CONNECTING, SessionState.THINKING, SessionState.SPEAKING -> return false
        }
        return true
    }

    /** 排队中的文本：进入 LISTENING 时要立刻「说完」，进入 THINKING 时作为这一轮的问句。 */
    fun hasQueuedText(): Boolean = queuedText != null

    fun takeQueuedText(): String? = queuedText.also { queuedText = null }

    private fun onEnter(previous: SessionState, next: SessionState) {
        when (next) {
            SessionState.LISTENING -> {
                uplinkJob?.cancel()
                // 传输层未接，上行帧先丢弃
                uplinkJob = scope.launch { engine.start { _ -> } }
            }
            SessionState.THINKING -> {
                uplinkJob?.cancel()
                scope.launch { engine.stop() }
            }
            SessionState.READY -> if (previous == SessionState.SPEAKING) {
                scope.launch { engine.interrupt() }
            }
            SessionState.IDLE -> {
                uplinkJob?.cancel()
                scope.launch {
                    engine.stop()
                    engine.interrupt()
                }
            }
            SessionState.CONNECTING, SessionState.SPEAKING -> Unit
        }
    }
}
