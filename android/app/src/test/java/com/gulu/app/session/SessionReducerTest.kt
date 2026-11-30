package com.gulu.app.session

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionReducerTest {

    @Test
    fun `happy path walks through every state`() {
        var state = SessionState.IDLE
        state = SessionReducer.reduce(state, SessionEvent.StartRequested)
        assertEquals(SessionState.CONNECTING, state)
        state = SessionReducer.reduce(state, SessionEvent.Ready)
        assertEquals(SessionState.READY, state)
        state = SessionReducer.reduce(state, SessionEvent.AudioStart)
        assertEquals(SessionState.LISTENING, state)
        state = SessionReducer.reduce(state, SessionEvent.AudioStop)
        assertEquals(SessionState.THINKING, state)
        state = SessionReducer.reduce(state, SessionEvent.FirstDownlinkFrame)
        assertEquals(SessionState.SPEAKING, state)
        state = SessionReducer.reduce(state, SessionEvent.PlaybackDrained)
        assertEquals(SessionState.READY, state)
    }

    @Test
    fun `downlink frame during listening is dropped`() {
        val state = SessionReducer.reduce(SessionState.LISTENING, SessionEvent.FirstDownlinkFrame)
        assertEquals(SessionState.LISTENING, state)
    }

    @Test
    fun `interrupt returns to ready from thinking and speaking`() {
        assertEquals(SessionState.READY, SessionReducer.reduce(SessionState.THINKING, SessionEvent.Interrupt))
        assertEquals(SessionState.READY, SessionReducer.reduce(SessionState.SPEAKING, SessionEvent.Interrupt))
    }

    @Test
    fun `interrupt outside thinking or speaking is a no-op`() {
        assertEquals(SessionState.LISTENING, SessionReducer.reduce(SessionState.LISTENING, SessionEvent.Interrupt))
        assertEquals(SessionState.IDLE, SessionReducer.reduce(SessionState.IDLE, SessionEvent.Interrupt))
    }

    @Test
    fun `failure and disconnect fall back to idle`() {
        assertEquals(SessionState.IDLE, SessionReducer.reduce(SessionState.THINKING, SessionEvent.Failed(4001, "boom")))
        assertEquals(SessionState.IDLE, SessionReducer.reduce(SessionState.SPEAKING, SessionEvent.Disconnected))
    }

    @Test
    fun `out of order events do not corrupt state`() {
        assertEquals(SessionState.IDLE, SessionReducer.reduce(SessionState.IDLE, SessionEvent.Ready))
        assertEquals(SessionState.READY, SessionReducer.reduce(SessionState.READY, SessionEvent.AudioStop))
        assertEquals(SessionState.THINKING, SessionReducer.reduce(SessionState.THINKING, SessionEvent.AudioStart))
    }
}
