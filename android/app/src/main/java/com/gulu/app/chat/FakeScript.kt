package com.gulu.app.chat

/**
 * ASR 与 TTS 都还没接，先用成对的假对话把界面跑完整。
 * 接上真实链路后删掉这个文件，只保留 ChatMessage。
 */
object FakeScript {

    data class Exchange(val mine: String, val reply: String)

    const val OPENING = "嗯，我在。想说什么都行。"

    private val exchanges = listOf(
        Exchange("今天有点累", "辛苦了。今天已经很长了，先歇一会儿吧。"),
        Exchange("睡不着", "那就不睡，我陪你待一会儿。"),
        Exchange("想找人说说话", "嗯，我在。慢慢说，我不着急。"),
        Exchange("今天还挺好的", "那真好呀。哪一件最让你开心？"),
        Exchange("不知道说什么", "什么都不用说。就这样待着也很好。"),
    )

    fun next(index: Int): Exchange = exchanges[index % exchanges.size]
}
