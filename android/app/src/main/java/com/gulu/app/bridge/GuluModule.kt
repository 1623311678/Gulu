package com.gulu.app.bridge

import android.util.Log
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.annotations.ReactModule
import com.gulu.app.session.SessionEvent
import com.gulu.app.session.SessionHolder
import com.gulu.app.session.SessionState
import com.gulu.app.specs.NativeGuluSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * 桥只做三件事：转发动作、读快照、广播状态。所有会话语义都在 SessionController 里。
 */
@ReactModule(name = NativeGuluSpec.NAME)
class GuluModule(reactContext: ReactApplicationContext) : NativeGuluSpec(reactContext) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var sessionId: String? = null
    private var streaming = false

    // 构造期不订阅：此时 JS 侧尚未就绪，emit 会失败。等 JS 首次调用时再开。
    private fun ensureStreaming() {
        if (streaming) return
        streaming = true
        scope.launch {
            SessionHolder.require().state.collect { emitState(it) }
        }
    }

    override fun startSession(sessionId: String) {
        ensureStreaming()
        this.sessionId = sessionId
        SessionHolder.require().dispatch(SessionEvent.StartRequested)
    }

    override fun stopSession() {
        ensureStreaming()
        SessionHolder.require().dispatch(SessionEvent.AudioStop)
    }

    override fun interrupt() {
        SessionHolder.require().dispatch(SessionEvent.Interrupt)
    }

    override fun getSessionSnapshot(): String {
        ensureStreaming()
        val state = SessionHolder.tryGet()?.state?.value ?: SessionState.IDLE
        return JSONObject()
            .put("state", state.name)
            .put("sessionId", sessionId ?: JSONObject.NULL)
            .toString()
    }

    override fun addListener(eventName: String) = Unit

    override fun removeListeners(count: Double) = Unit

    override fun invalidate() {
        scope.cancel()
        super.invalidate()
    }

    private fun emitState(state: SessionState) {
        try {
            reactApplicationContext.emitDeviceEvent(
                "GuluEvent",
                Arguments.createMap().apply {
                    putString("type", "state")
                    putString("state", state.name)
                },
            )
        } catch (e: Throwable) {
            Log.w("GuluBridge", "emitState($state) failed", e)
        }
    }
}
