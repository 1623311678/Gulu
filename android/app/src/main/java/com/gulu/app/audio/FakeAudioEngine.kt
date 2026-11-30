package com.gulu.app.audio

import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.currentCoroutineContext

/**
 * 假引擎：不碰麦克风和扬声器，按 20ms 一帧吐空 payload，用于状态机与 UI 联调。
 * 真引擎（AudioRecord + libopus）替换它即可，契约不变。
 */
class FakeAudioEngine(
    private val frameIntervalMs: Long = 20,
    private val payloadSize: Int = 40,
) : AudioEngine {

    private var seq = 0

    override suspend fun start(onFrame: (ByteArray) -> Unit) {
        while (currentCoroutineContext().isActive) {
            onFrame(AudioFrame.pack(AudioFrame.TYPE_UPLINK, seq++, ByteArray(payloadSize)))
            delay(frameIntervalMs)
        }
    }

    override suspend fun stop() = Unit

    override suspend fun interrupt() = Unit

    override fun enqueuePlayback(frame: ByteArray) = Unit
}
