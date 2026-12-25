package io.coderf.arklab.demo.activity

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textview.MaterialTextView
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.core.ui.state.ContentState
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.demo.R
import io.coderf.arklab.demo.state.UiStateDemoUiState
import io.coderf.arklab.demo.databinding.ActivityUiStateDemoBinding
import io.coderf.arklab.demo.viewmodel.UiStateDemoViewModel

/**
 * UiState 用法演示：本页自定义 [UiStateDemoUiState]，只在 [render] 里画业务字段。
 *
 * - 点击只调 ViewModel，不在页面里直接改状态
 * - chrome（遮罩 / Toast）由基类处理
 * - 内容区四态是 uiState 里的一个字段
 *
 * @author fz
 * @version 3.0
 * @since 1.0
 * @updated 2026/12/23 11:41
 */
@AndroidEntryPoint
class UiStateDemoActivity : BaseVbActivity<UiStateDemoViewModel, ActivityUiStateDemoBinding>() {

    override fun getLayoutId(): Int = R.layout.activity_ui_state_demo

    override fun setTitleBar(): String = "UiState 演示"

    override fun initView(savedInstanceState: Bundle?) {
        binding.editKeyword.doAfterTextChanged { text ->
            val value = text?.toString().orEmpty()
            if (value != currentDemoState()?.keyword) {
                mViewModel.updateKeyword(value)
            }
        }
        binding.btnLike.setOnClickListener { mViewModel.incrementLike() }
        binding.btnSuccess.setOnClickListener { mViewModel.loadSuccess() }
        binding.btnEmpty.setOnClickListener { mViewModel.loadEmpty() }
        binding.btnError.setOnClickListener { mViewModel.loadError() }
        binding.btnRetry.setOnClickListener { mViewModel.loadSuccess() }
        binding.btnOverlay.setOnClickListener { mViewModel.demoOverlayMask() }
        binding.btnToast.setOnClickListener { mViewModel.demoToast() }
    }

    override fun initData(bundle: Bundle?) {
        val content = currentDemoState()?.content
        if (content is ContentState.Loading) {
            mViewModel.loadSuccess()
        }
    }

    override fun render(state: ScreenUiState) {
        val demo = state as? UiStateDemoUiState ?: return
        binding.tvSnapshot.text = buildSnapshot(demo)
        syncKeyword(demo.keyword)
        binding.tvLikeCount.text = "点赞 ${demo.likeCount}"
        binding.chipContent.text = UiStateDemoViewModel.contentLabel(demo.content)
        renderContent(demo.content)
    }

    /**
     * 按内容区四态切换可见性，数据来自 [UiStateDemoUiState.content]。
     *
     * @param content 当前页的内容区状态
     */
    private fun renderContent(content: ContentState<List<String>>) {
        binding.progress.visibility = View.GONE
        binding.successPanel.visibility = View.GONE
        binding.emptyPanel.visibility = View.GONE
        binding.errorPanel.visibility = View.GONE
        when (content) {
            is ContentState.Loading -> binding.progress.visibility = View.VISIBLE
            is ContentState.Success -> {
                binding.successPanel.visibility = View.VISIBLE
                bindSuccessLines(content.data)
            }
            is ContentState.Empty -> {
                binding.emptyPanel.visibility = View.VISIBLE
                binding.tvEmpty.text = content.message ?: "暂无数据"
            }
            is ContentState.Error -> {
                binding.errorPanel.visibility = View.VISIBLE
                binding.tvError.text = content.message ?: "加载失败"
                binding.btnRetry.visibility =
                    if (content.retryable) View.VISIBLE else View.GONE
            }
        }
    }

    /**
     * 把 Success 列表画进内容区；文案未变时跳过，避免输入关键字时反复重建。
     *
     * @param lines 成功态要展示的说明行
     */
    private fun bindSuccessLines(lines: List<String>) {
        val panel = binding.successPanel
        if (panel.childCount == lines.size &&
            (0 until panel.childCount).all { index ->
                (panel.getChildAt(index) as? MaterialTextView)?.text == lines[index]
            }
        ) {
            return
        }
        panel.removeAllViews()
        val density = resources.displayMetrics.density
        lines.forEach { line ->
            panel.addView(
                MaterialTextView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    text = line
                    textSize = 14f
                    setPadding(0, (6 * density).toInt(), 0, (6 * density).toInt())
                }
            )
        }
    }

    /**
     * 把 uiState.keyword 同步到输入框；本地已一致则不改光标。
     *
     * @param keyword 状态中的关键字
     */
    private fun syncKeyword(keyword: String) {
        val edit = binding.editKeyword
        if (edit.text?.toString() == keyword) {
            return
        }
        edit.setText(keyword)
        edit.setSelection(keyword.length)
    }

    /** 读取当前演示页状态；类型不匹配时返回 null。 */
    private fun currentDemoState(): UiStateDemoUiState? =
        mViewModel.uiState.value as? UiStateDemoUiState

    /**
     * 生成实时快照文案，方便对照字段如何跟着 uiState 变化。
     *
     * @param state 当前演示页状态
     */
    private fun buildSnapshot(state: UiStateDemoUiState): String = buildString {
        appendLine("lastAction = ${state.lastAction}")
        appendLine("keyword = \"${state.keyword}\"")
        appendLine("likeCount = ${state.likeCount}")
        appendLine("content = ${UiStateDemoViewModel.contentLabel(state.content)}")
        append("chrome.overlay = ${if (state.chrome.overlay.visible) "显示" else "隐藏"}")
    }
}
