package com.gulu.app.session

import com.gulu.app.audio.FakeAudioEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionControllerTextTest {

    private fun controller(): Pair<SessionController, CoroutineScope> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        return SessionController(FakeAudioEngine(frameIntervalMs = 1000), scope) to scope
    }

    @Test
    fun `typing from idle connects first and queues the text`() {
        val (controller, scope) = controller()

        assertTrue(controller.submitText("  hi  "))
        assertEquals(SessionState.CONNECTING, controller.state.value)
        assertTrue(controller.hasQueuedText())

        controller.dispatch(SessionEvent.Ready)
        controller.dispatch(SessionEvent.AudioStart)
        assertEquals(SessionState.LISTENING, controller.state.value)

        // 进入 THINKING 的人负责把文本取走，并只取一次
        assertEquals("hi", controller.takeQueuedText())
        assertNull(controller.takeQueuedText())

        scope.cancel()
    }

    @Test
    fun `typing while gulu is busy is rejected`() {
        val (controller, scope) = controller()
        controller.dispatch(SessionEvent.StartRequested)
        controller.dispatch(SessionEvent.Ready)
        controller.dispatch(SessionEvent.AudioStart)
        controller.dispatch(SessionEvent.AudioStop)
        assertEquals(SessionState.THINKING, controller.state.value)

        assertFalse(controller.submitText("are you there"))
        assertFalse(controller.hasQueuedText())

        scope.cancel()
    }

    @Test
    fun `blank text is ignored`() {
        val (controller, scope) = controller()

        assertFalse(controller.submitText("   "))
        assertEquals(SessionState.IDLE, controller.state.value)

        scope.cancel()
    }
}
