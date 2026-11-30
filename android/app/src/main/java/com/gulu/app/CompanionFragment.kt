package com.gulu.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment

/**
 * 长伴：养成数据。服务端未接，先展示本地假数据把版式定下来。
 * 接上后端后只换数据源，布局不用动。
 */
class CompanionFragment : Fragment() {

    private companion object {
        const val BOND_PERCENT = 68
        const val STREAK_DAYS = 12
        const val TODAY_MINUTES = 23
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = inflater.inflate(R.layout.fragment_companion, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<ImageView>(R.id.bond_seal).clipToOutline = true
        view.findViewById<View>(R.id.bond_bar).clipToOutline = true

        view.findViewById<TextView>(R.id.bond_percent).text = "$BOND_PERCENT%"
        view.findViewById<TextView>(R.id.stat_streak).text = "$STREAK_DAYS 天"
        view.findViewById<TextView>(R.id.stat_today).text = "$TODAY_MINUTES 分钟"
        view.findViewById<TextView>(R.id.bond_note).text = buildNote()
    }

    private fun buildNote(): String = when {
        STREAK_DAYS >= 7 -> "你已经连着来 $STREAK_DAYS 天了\n呼噜开始记住你的声音了"
        else -> "再陪呼噜几天\n它就会记住你的声音"
    }
}
