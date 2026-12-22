package io.coderf.arklab.demo.fragment

import android.os.Bundle
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.BaseSmartPagingFragment
import io.coderf.arklab.common.widget.dialog.ConfirmDialog
import io.coderf.arklab.demo.adapter.DemoSmartPagingRatioHeaderAdapter
import io.coderf.arklab.demo.adapter.PagingDemoAdapter
import io.coderf.arklab.demo.bean.NotificationMessageBean
import io.coderf.arklab.demo.viewmodel.DemoPagingViewModel
import kotlinx.coroutines.launch

/**
 * 在 [DemoSmartPagingFragment] 基础上增加列表头（示例为 16:9 图片），分页与空态逻辑一致。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/4
 */
@AndroidEntryPoint
class DemoSmartPagingHeaderFragment :
    BaseSmartPagingFragment<DemoPagingViewModel, NotificationMessageBean>() {

    override fun getRecyclerAdapter() = PagingDemoAdapter().apply {
        pagingHeaderAdapter = DemoSmartPagingRatioHeaderAdapter()
    }

    override fun initData(bundle: Bundle?) {
        super.initData(bundle)
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mViewModel.dataFlow.collect { pagingData ->
                    adapter?.submitData(viewLifecycleOwner.lifecycle, pagingData)
                }
            }
        }
        refreshLayout?.let { onRefresh(it) }
    }

    override fun onItemClick(view: View?, item: NotificationMessageBean?, position: Int) {
        super.onItemClick(view, item, position)
        val data = item ?: return
        showToast("点击的是第${position}行，内容是：${data.title}")
    }

    override fun onItemLongClick(view: View?, item: NotificationMessageBean?, position: Int) {
        super.onItemLongClick(view, item, position)
        //不可以这样删除，因为这样只删除了列表项，但是真实数据没有删除
        ConfirmDialog(requireContext())
            .setPositiveText("确认删除")
            .setMessage("是否确认删除此行？")
            .setOnPositiveClickListener {
                adapter?.notifyItemRemoved(position)
            }
            .builder()
            .show()
    }
}
