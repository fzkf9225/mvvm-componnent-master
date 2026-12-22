package io.coderf.arklab.demo.fragment

import android.os.Bundle
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.LoadState
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.scwang.smart.refresh.layout.api.RefreshLayout
import com.scwang.smart.refresh.layout.listener.OnLoadMoreListener
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.BaseSmartPagingFragment
import io.coderf.arklab.common.base.host.BaseHostPagingAdapter
import io.coderf.arklab.common.widget.dialog.ConfirmDialog
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.demo.R
import io.coderf.arklab.demo.adapter.PagingLocalChatAdapter
import io.coderf.arklab.demo.bean.LocalChatMessage
import io.coderf.arklab.demo.viewmodel.DemoLocalChatPagingViewModel
import kotlinx.coroutines.launch

/**
 * Room + Paging3 本地发消息演示：历史分页 + reverse 贴底；发送 = insert + refresh。
 *
 * 布局：[R.layout.demo_smart_paging_reverse]。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/4
 */
@AndroidEntryPoint
class DemoSmartPagingLiveFragment :
    BaseSmartPagingFragment<DemoLocalChatPagingViewModel, LocalChatMessage>(),
    OnLoadMoreListener {

    private var pendingScrollToNewest = false

    override fun getLayoutId(): Int = R.layout.demo_smart_paging_reverse

    override fun getRecyclerAdapter(): BaseHostPagingAdapter<LocalChatMessage, *> {
        return PagingLocalChatAdapter()
    }

    override fun createLayoutManager(): RecyclerView.LayoutManager {
        return LinearLayoutManager(requireContext()).apply {
            // 仅 reverse：数据 index0=最新 → 视觉底部
            reverseLayout = true
        }
    }

    override fun hideRecycleViewDivider(): Boolean = true

    override fun initView(savedInstanceState: Bundle?) {
        super.initView(savedInstanceState)
        refreshLayout?.setEnableRefresh(false)
        refreshLayout?.setEnableLoadMore(true)
        refreshLayout?.setEnableAutoLoadMore(false)
        refreshLayout?.setOnLoadMoreListener(this)

        adapter?.addLoadStateListener { states ->
            when (states.refresh) {
                is LoadState.NotLoading -> {
                    refreshLayout?.finishLoadMore()
                    if (pendingScrollToNewest) {
                        pendingScrollToNewest = false
                        scrollToNewest()
                    }
                }
                is LoadState.Error -> {
                    refreshLayout?.finishLoadMore(false)
                    pendingScrollToNewest = false
                }
                else -> Unit
            }
        }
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
        mViewModel.ensureSeedHistory(
            onReady = {
                mViewModel.refreshData()
                adapter?.refresh()
            },
            onError = {
                showToast("初始化本地消息失败")
            }
        )
    }

    /** 新消息后贴视觉底部（reverse 下 position 0）。 */
    private fun scrollToNewest() {
        val recycler = mRecyclerView ?: return
        recycler.post {
            if ((recycler.adapter?.itemCount ?: 0) > 0) {
                recycler.scrollToPosition(0)
            }
        }
    }

    /**
     * 本地发送：Room insert → refreshData → adapter?.refresh → 贴底。
     */
    fun sendLocalMessage(text: String) {
        mViewModel.sendMessage(
            text,
            onSuccess = {
                pendingScrollToNewest = true
                adapter?.refresh()
            },
            onError = {
                showToast("发送失败")
            }
        )
    }

    override fun onLoadMore(refreshLayout: RefreshLayout) {
        // Demo：底部上拉 = 从 Room 重新拉分页（本地数据不会丢）
        mViewModel.refreshData()
        adapter?.refresh()
    }

    override fun onRefresh(refreshLayout: RefreshLayout) {
        onLoadMore(refreshLayout)
    }

    override fun onItemClick(view: View?, item: LocalChatMessage?, position: Int) {
        super.onItemClick(view, item, position)
        val data = item ?: return
        val side = if (data.isMine) "我" else "对方"
        showToast("$side：${data.content}")
    }

    override fun onItemLongClick(view: View?, item: LocalChatMessage?, position: Int) {
        super.onItemLongClick(view, item, position)
        val data = item ?: return
        ConfirmDialog(requireContext())
            .setPositiveText("删除")
            .setMessage("从本地 Room 删除这条消息？")
            .setOnPositiveClickListener {
                mViewModel.deleteMessage(data) { result ->
                    if (result is RequestResult.Success) {
                        mViewModel.refreshData()
                        adapter?.refresh()
                        showToast("已删除")
                    } else {
                        showToast("删除失败")
                    }
                }
            }
            .builder()
            .show()
    }
}
