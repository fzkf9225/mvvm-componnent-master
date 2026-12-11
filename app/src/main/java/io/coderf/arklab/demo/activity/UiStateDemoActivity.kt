package io.coderf.arklab.demo.activity

import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.BaseViewHolder
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.common.base.viewbinding.BaseVbRecyclerViewAdapter
import io.coderf.arklab.core.ui.state.UiState
import io.coderf.arklab.core.ui.state.collectUiState
import io.coderf.arklab.demo.R
import io.coderf.arklab.demo.databinding.ActivityUiStateDemoBinding
import io.coderf.arklab.demo.databinding.ItemUiStateTextBinding
import io.coderf.arklab.demo.viewmodel.UiStateDemoViewModel

/**
 * UiState 用法演示：整页内容状态 vs RequestUi 遮罩。
 *
 * - 上方内容区由 [UiState] 驱动（Loading / Success / Empty / Error）
 * - 「仅 RequestUi 遮罩」走 ViewModel [UiStateDemoViewModel.demoRequestUiMask]，不改变 UiState
 */
@AndroidEntryPoint
class UiStateDemoActivity : BaseVbActivity<UiStateDemoViewModel, ActivityUiStateDemoBinding>() {
private val listAdapter = SimpleStringAdapter()

    override fun getLayoutId(): Int = R.layout.activity_ui_state_demo

    override fun setTitleBar(): String = "UiState 演示"

    override fun initView(savedInstanceState: Bundle?) {
        binding.recycler.layoutManager = LinearLayoutManager(this)
        binding.recycler.adapter = listAdapter

        binding.btnSuccess.setOnClickListener { mViewModel.loadSuccess() }
        binding.btnEmpty.setOnClickListener { mViewModel.loadEmpty() }
        binding.btnError.setOnClickListener { mViewModel.loadError() }
        binding.btnRetry.setOnClickListener { mViewModel.loadSuccess() }
        binding.btnRequestUi.setOnClickListener { demoRequestUiOnly() }

        collectUiState(mViewModel.uiState) { state ->
            render(state)
        }
    }

    override fun initData(bundle: Bundle?) {
        // 仅在尚未有业务数据时拉一次（配置变更后 ViewModel 仍在，不重复请求）
        if (mViewModel.uiState.value is UiState.Loading) {
            mViewModel.loadSuccess()
        }
    }

    private fun render(state: UiState<List<String>>) {
        binding.tvState.text = "当前 UiState：${mViewModel.currentStateLabel()}"
        when (state) {
            is UiState.Loading -> {
                binding.progress.visibility = View.VISIBLE
                binding.recycler.visibility = View.GONE
                binding.emptyPanel.visibility = View.GONE
                binding.errorPanel.visibility = View.GONE
            }
            is UiState.Success -> {
                binding.progress.visibility = View.GONE
                binding.recycler.visibility = View.VISIBLE
                binding.emptyPanel.visibility = View.GONE
                binding.errorPanel.visibility = View.GONE
                listAdapter.submit(state.data)
            }
            is UiState.Empty -> {
                binding.progress.visibility = View.GONE
                binding.recycler.visibility = View.GONE
                binding.emptyPanel.visibility = View.VISIBLE
                binding.errorPanel.visibility = View.GONE
                binding.tvEmpty.text = state.message ?: "暂无数据"
            }
            is UiState.Error -> {
                binding.progress.visibility = View.GONE
                binding.recycler.visibility = View.GONE
                binding.emptyPanel.visibility = View.GONE
                binding.errorPanel.visibility = View.VISIBLE
                binding.tvError.text = state.message ?: "加载失败"
                binding.btnRetry.visibility =
                    if (state.retryable) View.VISIBLE else View.GONE
            }
        }
    }

/**
     * 只走 RequestUi：遮罩 Loading，内容区 UiState 不变。
     * 演示可取消遮罩：系统返回 / 手势返回会 cancelUiRequests，留在本页（点外侧不取消）。
     */
    private fun demoRequestUiOnly() {
        mViewModel.demoRequestUiMask {
            showToast("遮罩已关闭，UiState 未变：${mViewModel.currentStateLabel()}")
        }
    }

    /** 演示用列表，走框架 [BaseVbRecyclerViewAdapter]。 */
    private class SimpleStringAdapter :
        BaseVbRecyclerViewAdapter<String, ItemUiStateTextBinding>() {

        fun submit(data: List<String>) {
            setList(data)
        }

        override fun onBindHolder(holder: BaseViewHolder<ItemUiStateTextBinding>, pos: Int) {
            holder.binding.tvText.text = getItem(pos)
        }
    }
}
