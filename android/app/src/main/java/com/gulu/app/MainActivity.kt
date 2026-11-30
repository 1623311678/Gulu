package com.gulu.app

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment

/**
 * 单 Activity + 底部四 tab 的壳。核心页（夜话 / 长伴）是原生 Fragment，
 * 剧场 / 我的 属于非核心页，后续换成 RN 容器（见 RnActivity）。
 */
class MainActivity : AppCompatActivity() {

    private data class Tab(
        val labelRes: Int,
        val iconRes: Int,
        val opensReact: Boolean = false,
        val create: () -> Fragment = { Fragment() },
    )

    private val tabs = listOf(
        Tab(R.string.tab_night, R.drawable.ic_tab_night) { NightTalkFragment() },
        Tab(R.string.tab_companion, R.drawable.ic_tab_companion) { CompanionFragment() },
        // 剧场整页交给 RN：点进去直接打开 RnActivity
        Tab(R.string.tab_theater, R.drawable.ic_tab_theater, opensReact = true),
        Tab(R.string.tab_mine, R.drawable.ic_tab_mine) { MineFragment() },
    )

    private lateinit var tabBar: LinearLayout
    private lateinit var tabIconViews: List<ImageView>
    private lateinit var tabLabelViews: List<TextView>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        buildTabBar()
        listenKeyboardInsets()
        selectTab(0)
    }

    /**
     * targetSdk 35 起强制 edge-to-edge，`adjustResize` 不再压缩窗口，键盘会直接盖住底部输入栏。
     * 这里按 IME inset 把内容整体抬起来，并在键盘弹出时收起 tab 栏腾地方。
     */
    private fun listenKeyboardInsets() {
        val root = findViewById<View>(R.id.main_root)
        val divider = findViewById<View>(R.id.tab_divider)
        val screen = findViewById<View>(R.id.screen_container)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            view.setPadding(0, 0, 0, keyboard)
            val open = keyboard > 0
            tabBar.visibility = if (open) View.GONE else View.VISIBLE
            divider.visibility = if (open) View.GONE else View.VISIBLE
            (screen.layoutParams as FrameLayout.LayoutParams).bottomMargin =
                if (open) 0 else resources.getDimensionPixelSize(R.dimen.tab_bar_height)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun buildTabBar() {
        tabBar = findViewById(R.id.tab_bar)
        val icons = mutableListOf<ImageView>()
        val labels = mutableListOf<TextView>()

        tabs.forEachIndexed { index, tab ->
            val item = LayoutInflater.from(this).inflate(R.layout.item_tab, tabBar, false)
            val icon = item.findViewById<ImageView>(R.id.tab_icon)
            val label = item.findViewById<TextView>(R.id.tab_label)
            icon.setImageResource(tab.iconRes)
            label.setText(tab.labelRes)
            item.setOnClickListener { selectTab(index) }
            tabBar.addView(item)
            icons += icon
            labels += label
        }

        tabIconViews = icons
        tabLabelViews = labels
    }

    private fun selectTab(index: Int) {
        val tab = tabs[index]
        if (tab.opensReact) {
            startActivity(Intent(this, RnActivity::class.java))
            return
        }

        val active = ContextCompat.getColor(this, R.color.gulu_primary)
        val inactive = ContextCompat.getColor(this, R.color.gulu_text_secondary)

        tabIconViews.forEachIndexed { i, icon ->
            icon.setColorFilter(if (i == index) active else inactive)
        }
        tabLabelViews.forEachIndexed { i, label ->
            label.setTextColor(if (i == index) active else inactive)
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.screen_container, tabs[index].create())
            .commit()
    }
}
