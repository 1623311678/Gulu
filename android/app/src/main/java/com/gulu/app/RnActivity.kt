package com.gulu.app

import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.facebook.react.ReactActivity
import com.facebook.react.ReactActivityDelegate
import com.facebook.react.defaults.DefaultNewArchitectureEntryPoint.fabricEnabled
import com.facebook.react.defaults.DefaultReactActivityDelegate

/**
 * RN 容器页：承载 frontend/rn 里的非核心页面。
 *
 * 返回按钮由容器提供，而不是各 RN 页面自己画 —— 换任何一个 RN 页都自带退路。
 * RN 页面顶部内容从状态栏下约 56dp 之后开始排（见 frontend/rn/App.tsx 的 paddingTop），
 * 悬浮按钮因此不会盖住标题。
 */
class RnActivity : ReactActivity() {

    override fun getMainComponentName(): String = "GuluRN"

    override fun createReactActivityDelegate(): ReactActivityDelegate =
        DefaultReactActivityDelegate(this, mainComponentName, fabricEnabled)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        attachBackButton()
    }

    private fun attachBackButton() {
        val size = dp(38)
        val params = FrameLayout.LayoutParams(size, size).apply {
            gravity = Gravity.TOP or Gravity.START
            leftMargin = dp(18)
        }
        val button = ImageButton(this).apply {
            setImageResource(R.drawable.ic_back)
            background = ContextCompat.getDrawable(this@RnActivity, R.drawable.bg_round_card)
            contentDescription = "返回"
            setOnClickListener { finish() }
        }
        findViewById<ViewGroup>(android.R.id.content).addView(button, params)

        // edge-to-edge 下 content 从屏幕顶端开始，要自己躲开状态栏
        ViewCompat.setOnApplyWindowInsetsListener(button) { view, insets ->
            params.topMargin = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top + dp(10)
            view.layoutParams = params
            insets
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
