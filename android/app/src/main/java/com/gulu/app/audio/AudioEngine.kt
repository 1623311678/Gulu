package com.gulu.app.audio

/**
 * 平台音频引擎契约。Android 先实现，iOS 照同一契约对齐。
 * 只负责采集 / 编码 / 播放，不理解会话语义。
 */
interface AudioEngine {

    /** 开始采集，每编码出一帧就回调一次。 */
    suspend fun start(onFrame: (ByteArray) -> Unit)

    /** 停止采集，但保留播放队列。 */
    suspend fun stop()

    /** 清空播放队列并停止播放（打断语义）。 */
    suspend fun interrupt()

    /** 写入一帧下行 opus 数据。 */
    fun enqueuePlayback(frame: ByteArray)
}
