package io.coderf.arklab.demo.fragment

import android.app.Dialog
import android.os.Bundle
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.textview.MaterialTextView
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.BaseSmartPagingFragment
import io.coderf.arklab.common.widget.dialog.ConfirmDialog
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.demo.R
import io.coderf.arklab.demo.adapter.PagingDemoAdapter
import io.coderf.arklab.demo.bean.NotificationMessageBean
import io.coderf.arklab.demo.state.DemoFlowPagingUiState
import io.coderf.arklab.demo.viewmodel.DemoFlowPagingViewModel
import kotlinx.coroutines.launch

/**
 * Smart + Flow Paging Demo。
 *
 * 分页 [DemoFlowPagingViewModel.dataFlow] 在 Fragment collect；
 * 选中行由 [DemoFlowPagingUiState] 驱动顶部提示。
 * 带遮罩 Loading 的详情请求必须由 ViewModel
 * [DemoFlowPagingViewModel.loadInfoById] 发起。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2023/12/1 16:40
 * @updated 2026/12/23
 */
@AndroidEntryPoint
class DemoSmartFlowPagingFragment :
    BaseSmartPagingFragment<DemoFlowPagingViewModel, NotificationMessageBean>() {

    /** 顶部选中提示；[initView] 之后可用。 */
    private var tvSelected: MaterialTextView? = null

    override fun getLayoutId(): Int = R.layout.fragment_demo_smart_flow_paging

    override fun getRecyclerAdapter() = PagingDemoAdapter()

    override fun initView(savedInstanceState: Bundle?) {
        super.initView(savedInstanceState)
        tvSelected = getContentRoot().findViewById(R.id.tvSelected)
    }

    override fun initData(bundle: Bundle?) {
        super.initData(bundle)
        // 分页数据：无遮罩 Loading，可继续在 Fragment collect
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mViewModel.dataFlow.collect { pagingData ->
                    adapter?.submitData(viewLifecycleOwner.lifecycle, pagingData)
                }
            }
        }
    }

    override fun render(state: ScreenUiState) {
        val paging = state as? DemoFlowPagingUiState ?: return
        val title = paging.selectedTitle
        tvSelected?.text = if (title.isNullOrBlank() || paging.selectedPosition < 0) {
            "点选一行后，标题会写进 uiState"
        } else {
            "已选中第${paging.selectedPosition}行：$title"
        }
    }

    override fun onItemClick(view: View, item: NotificationMessageBean?, position: Int) {
        super.onItemClick(view, item, position)
        val data = item ?: return
        mViewModel.selectItem(data.title, position)
        mViewModel.loadInfoById(data.id, position)
    }

    override fun onItemLongClick(view: View, item: NotificationMessageBean?, position: Int) {
        super.onItemLongClick(view, item, position)
        //不可以这样删除，因为这样值删除了列表项，但是真是数据没有删除
        ConfirmDialog(requireContext())
            .setPositiveText("确认删除")
            .setMessage("是否确认删除此行？")
            .setOnPositiveClickListener { dialog: Dialog? ->
                adapter?.notifyItemRemoved(position)
            }
            .builder()
            .show()
    }

    override fun onDestroyView() {
        tvSelected = null
        super.onDestroyView()
    }
}
