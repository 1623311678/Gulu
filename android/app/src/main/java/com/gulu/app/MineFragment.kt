package com.gulu.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment

/** 我的：非核心页，后续整体迁到 RN。现在先给原生版把结构和跳转占位立住。 */
class MineFragment : Fragment() {

    private companion object {
        const val COMPANY_DAYS = 12
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = inflater.inflate(R.layout.fragment_mine, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<ImageView>(R.id.mine_seal).clipToOutline = true
        view.findViewById<TextView>(R.id.mine_subtitle).text = "陪伴第 $COMPANY_DAYS 天"

        bindPlaceholder(view, R.id.row_history, "历史对话")
        bindPlaceholder(view, R.id.row_memory, "记忆库")
        bindPlaceholder(view, R.id.row_settings, "设置")
    }

    private fun bindPlaceholder(root: View, id: Int, name: String) {
        root.findViewById<View>(id).setOnClickListener {
            Toast.makeText(requireContext(), "$name 还没开放，先别急", Toast.LENGTH_SHORT).show()
        }
    }
}
