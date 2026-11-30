package com.gulu.app

import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.gulu.app.chat.ChatMessage
import com.gulu.app.chat.ChatRole
import com.gulu.app.chat.FakeScript
import com.gulu.app.session.SessionEvent
import com.gulu.app.session.SessionHolder
import com.gulu.app.session.SessionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 夜话：核心页，原生。状态只有一份在 SessionController，这里只订阅与派发动作。
 * 对话文本目前来自 FakeScript —— ASR/TTS 接上后换成真实转写即可，气泡渲染不用动。
 */
class NightTalkFragment : Fragment() {

    private var scope: CoroutineScope? = null
    private var breathing: ValueAnimator? = null
    private var barAnimators: List<ValueAnimator> = emptyList()

    private lateinit var statePill: TextView
    private lateinit var emptyState: View
    private lateinit var emptyHint: TextView
    private lateinit var chatScroll: ScrollView
    private lateinit var messageList: LinearLayout
    private lateinit var statusRow: View
    private lateinit var statusText: TextView
    private lateinit var voiceBars: View
    private lateinit var chatInput: EditText
    private lateinit var action: TextView

    private val messages = mutableListOf<ChatMessage>()
    private var exchangeIndex = 0
    private var pendingReply: String? = null
    private var lastState: SessionState? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = inflater.inflate(R.layout.fragment_night_talk, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        statePill = view.findViewById(R.id.state_pill)
        emptyState = view.findViewById(R.id.empty_state)
        emptyHint = view.findViewById(R.id.empty_hint)
        chatScroll = view.findViewById(R.id.chat_scroll)
        messageList = view.findViewById(R.id.message_list)
        statusRow = view.findViewById(R.id.status_row)
        statusText = view.findViewById(R.id.status_text)
        voiceBars = view.findViewById(R.id.voice_bars)
        chatInput = view.findViewById(R.id.chat_input)
        action = view.findViewById(R.id.primary_action)

        val seal = view.findViewById<ImageView>(R.id.seal)
        val miniSeal = view.findViewById<ImageView>(R.id.mini_seal)
        seal.clipToOutline = true
        miniSeal.clipToOutline = true

        breathing = startBreathing(seal)

        action.setOnClickListener { dispatchFor(SessionHolder.require().state.value) }

        view.findViewById<View>(R.id.send_button).setOnClickListener { sendTyped() }
        chatInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendTyped()
                true
            } else {
                false
            }
        }

        val current = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = current
        current.launch {
            SessionHolder.require().state.collect { onStateChanged(it) }
        }
    }

    override fun onDestroyView() {
        breathing?.cancel()
        breathing = null
        stopBars()
        scope?.cancel()
        scope = null
        super.onDestroyView()
    }

    private fun dispatchFor(state: SessionState) {
        val controller = SessionHolder.require()
        when (state) {
            SessionState.IDLE -> controller.dispatch(SessionEvent.StartRequested)
            // 已连上时「继续聊」只是重新开麦，不能再发 session.start
            SessionState.READY -> controller.dispatch(SessionEvent.AudioStart)
            SessionState.LISTENING -> controller.dispatch(SessionEvent.AudioStop)
            SessionState.THINKING, SessionState.SPEAKING -> controller.dispatch(SessionEvent.Interrupt)
            SessionState.CONNECTING -> Unit
        }
    }

    private fun sendTyped() {
        val text = chatInput.text?.toString().orEmpty().trim()
        if (text.isEmpty()) return
        if (SessionHolder.require().submitText(text)) {
            chatInput.setText("")
        } else {
            statusText.text = getString(R.string.chat_input_busy)
        }
    }

    private fun onStateChanged(state: SessionState) {
        val previous = lastState
        lastState = state

        if (state == SessionState.LISTENING && previous != SessionState.LISTENING) {
            if (messages.isEmpty()) {
                appendMessage(ChatMessage(ChatRole.GULU, FakeScript.OPENING))
            }
            // 打字进来的人不必等麦克风，立刻算「说完了」
            val controller = SessionHolder.require()
            if (controller.hasQueuedText()) {
                controller.dispatch(SessionEvent.AudioStop)
            }
        }
        if (state == SessionState.THINKING && previous != SessionState.THINKING) {
            val exchange = FakeScript.next(exchangeIndex)
            val mine = SessionHolder.require().takeQueuedText() ?: exchange.mine
            appendMessage(ChatMessage(ChatRole.ME, mine))
            pendingReply = exchange.reply
        }
        if (state == SessionState.SPEAKING && previous != SessionState.SPEAKING) {
            pendingReply?.let { appendMessage(ChatMessage(ChatRole.GULU, it)) }
            if (pendingReply != null) {
                exchangeIndex++
            }
            pendingReply = null
        }

        bindControl(state)
    }

    private fun bindControl(state: SessionState) {
        val hasChat = messages.isNotEmpty()
        val copy = when (state) {
            SessionState.IDLE -> Triple("我在", "想聊的时候，就从这儿开始", "开始聊")
            SessionState.CONNECTING -> Triple("正在靠近…", "马上就好", "连接中")
            // READY 是「已连上但没开麦」，聊过一轮后按钮得能继续下一轮
            SessionState.READY -> if (hasChat) {
                Triple("我在", "想接着说，点一下就好", "继续聊")
            } else {
                Triple("准备好了", "点一下，我们就开始", "开始聊")
            }
            SessionState.LISTENING -> Triple("我在听", "说完了就点下面", "说完了")
            SessionState.THINKING -> Triple("让我想想", "这句话我想慢慢回", "打断")
            SessionState.SPEAKING -> Triple("我在说", "听着就好", "打断")
        }
        statePill.text = copy.first
        emptyHint.text = copy.second
        statusText.text = copy.second
        action.text = copy.third
        action.isEnabled = state != SessionState.CONNECTING
        action.alpha = if (state == SessionState.CONNECTING) 0.55f else 1f

        val active = state == SessionState.LISTENING ||
            state == SessionState.THINKING ||
            state == SessionState.SPEAKING
        voiceBars.visibility = if (active) View.VISIBLE else View.GONE
        if (active) startBars() else stopBars()

        // 空态时中间的大提示已经说过一遍，底部不再重复
        statusRow.visibility = if (messages.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun appendMessage(message: ChatMessage) {
        messages += message

        val layoutRes = if (message.role == ChatRole.ME) {
            R.layout.item_bubble_me
        } else {
            R.layout.item_bubble_gulu
        }
        val bubble = layoutInflater.inflate(layoutRes, messageList, false)
        bubble.findViewById<TextView>(R.id.bubble_text).text = message.text

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = if (messages.size == 1) 0 else dp(10)
        }
        messageList.addView(bubble, params)

        val hasChat = messages.isNotEmpty()
        emptyState.visibility = if (hasChat) View.GONE else View.VISIBLE
        chatScroll.visibility = if (hasChat) View.VISIBLE else View.GONE

        chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
    }

    /** 呼吸：慢速放大再缩回，让静止的插画像在喘气。 */
    private fun startBreathing(seal: ImageView): ValueAnimator {
        val animator = ValueAnimator.ofFloat(1f, 1.045f).apply {
            duration = 2200
            startDelay = 300
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                val scale = it.animatedValue as Float
                seal.scaleX = scale
                seal.scaleY = scale
            }
        }
        animator.start()
        return animator
    }

    /** 四根竖条错峰跳动，表示「正在收音 / 正在播放」。 */
    private fun startBars() {
        if (barAnimators.isNotEmpty()) return
        val bars = BAR_IDS.mapNotNull { view?.findViewById<View>(it) }
        barAnimators = bars.mapIndexed { index, bar ->
            ValueAnimator.ofFloat(0.3f, 1f).apply {
                duration = 420L + index * 110
                startDelay = index * 70L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { bar.scaleY = it.animatedValue as Float }
                start()
            }
        }
    }

    private fun stopBars() {
        barAnimators.forEach { it.cancel() }
        barAnimators = emptyList()
        BAR_IDS.forEach { view?.findViewById<View>(it)?.scaleY = 1f }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        val BAR_IDS = listOf(R.id.bar1, R.id.bar2, R.id.bar3, R.id.bar4)
    }
}
