package com.gulu.app.audio

/**
 * 二进制帧头：1 byte 类型 + 2 bytes 序号（大端）+ payload。
 * 见 docs/protocol.md §2。
 */
object AudioFrame {

    const val TYPE_UPLINK = 0x01
    const val TYPE_DOWNLINK = 0x02

    fun pack(type: Int, seq: Int, payload: ByteArray): ByteArray =
        ByteArray(payload.size + 3).also { out ->
            out[0] = type.toByte()
            out[1] = (seq shr 8 and 0xFF).toByte()
            out[2] = (seq and 0xFF).toByte()
            payload.copyInto(out, 3)
        }

    fun seqOf(frame: ByteArray): Int = (frame[1].toInt() and 0xFF shl 8) or (frame[2].toInt() and 0xFF)
}
