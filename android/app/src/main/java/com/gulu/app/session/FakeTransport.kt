package com.gulu.app.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 传输层（WebSocket）未实现期间的替身：按协议时序补齐本应由服务端驱动的事件，
 * 让状态机可以自己走完一整轮。原生页与 RN 桥共用这一份，行为不会分叉。
 *
 * 接上真实传输层后整个类删掉即可，业务代码不用改。
 */
class FakeTransport(
    private val controller: SessionController,
    private val scope: CoroutineScope,
) {

    fun attach() {
        scope.launch {
            controller.state.collectLatest { state ->
                when (state) {
                    SessionState.CONNECTING -> {
                        delay(300)
                        controller.dispatch(SessionEvent.Ready)
                        controller.dispatch(SessionEvent.AudioStart)
                    }
                    SessionState.THINKING -> {
                        delay(800)
                        controller.dispatch(SessionEvent.FirstDownlinkFrame)
                    }
                    SessionState.SPEAKING -> {
                        delay(1200)
                        controller.dispatch(SessionEvent.PlaybackDrained)
                    }
                    else -> Unit
                }
            }
        }
    }
}
