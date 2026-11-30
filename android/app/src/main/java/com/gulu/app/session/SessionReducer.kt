package com.gulu.app.session

import com.gulu.app.session.SessionEvent.AudioStart
import com.gulu.app.session.SessionEvent.AudioStop
import com.gulu.app.session.SessionEvent.Disconnected
import com.gulu.app.session.SessionEvent.Failed
import com.gulu.app.session.SessionEvent.FirstDownlinkFrame
import com.gulu.app.session.SessionEvent.Interrupt
import com.gulu.app.session.SessionEvent.PlaybackDrained
import com.gulu.app.session.SessionEvent.Ready
import com.gulu.app.session.SessionEvent.StartRequested
import com.gulu.app.session.SessionState.CONNECTING
import com.gulu.app.session.SessionState.IDLE
import com.gulu.app.session.SessionState.LISTENING
import com.gulu.app.session.SessionState.READY
import com.gulu.app.session.SessionState.SPEAKING
import com.gulu.app.session.SessionState.THINKING

/** 纯函数：状态只由协议事件驱动，UI 不得直接改状态。 */
object SessionReducer {

    fun reduce(state: SessionState, event: SessionEvent): SessionState = when (event) {
        StartRequested -> if (state == IDLE) CONNECTING else state
        Ready -> if (state == CONNECTING) READY else state
        AudioStart -> if (state == READY) LISTENING else state
        AudioStop -> if (state == LISTENING) THINKING else state
        // LISTENING 期间到达的下行帧属于上一轮，丢弃
        FirstDownlinkFrame -> if (state == THINKING) SPEAKING else state
        PlaybackDrained -> if (state == SPEAKING) READY else state
        Interrupt -> if (state == THINKING || state == SPEAKING) READY else state
        Disconnected, is Failed -> IDLE
    }
}
