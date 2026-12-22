package io.coderf.arklab.common.base.host

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Observer
import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.scwang.smart.refresh.layout.SmartRefreshLayout
import com.scwang.smart.refresh.layout.api.RefreshLayout
import com.scwang.smart.refresh.layout.constant.RefreshState
import com.scwang.smart.refresh.layout.listener.OnRefreshListener
import io.coderf.arklab.common.R
import io.coderf.arklab.common.adapter.PagingFooterAdapter
import io.coderf.arklab.common.listener.PagingAdapterListener
import io.coderf.arklab.common.utils.theme.ThemeAttrs
import io.coderf.arklab.common.viewmodel.BasePagingViewModel
import io.coderf.arklab.common.widget.empty.EmptyLayout
import io.coderf.arklab.common.widget.recyclerview.RecycleViewDivider
import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.utils.DensityUtil

/**
 * SmartRefresh + Paging3 列表 Host：无 DataBinding / ViewBinding 类型依赖。
 *
 * 默认壳 [R.layout.base_smart_paging]（普通布局）。自定义壳请去掉 `<layout>`，
 * 或重写 [inflateContent]。
 *
 * 列表控件在 [initView] 之后可用。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseHostSmartPagingFragment<VM : BasePagingViewModel, T : Any> :
    BaseHostFragment<VM>(),
    PagingAdapterListener<T>,
    EmptyLayout.OnEmptyLayoutClickListener,
    OnRefreshListener {

    /** 列表 RecyclerView；[initView] 之后可用。 */
    protected var mRecyclerView: RecyclerView? = null

    /** 空态布局；[initView] 之后可用。 */
    protected var emptyLayout: EmptyLayout? = null

    /** 下拉刷新布局；[initView] 之后可用。 */
    protected var refreshLayout: SmartRefreshLayout? = null

    /** 分页 Adapter；[initView] 之后可用。 */
    var adapter: BaseHostPagingAdapter<T, *>? = null

    /** 正文根 View；[inflateContent] 时缓存，供 [getContentRoot] 与控件查找使用。 */
    private var contentRoot: View? = null

    /** Paging 加载状态 Footer；[createdHeaderFootAdapter] 时创建，控制「没有更多」提示。 */
    private var pagingFooter: PagingFooterAdapter? = null
    /** 「没有更多」提示视口监听是否已挂接（[installNoMoreHintWatch] / [removeNoMoreHintWatch]）。 */
    private var noMoreHintWatchInstalled = false
    /** 提示同步 Runnable 是否已提交，避免 [scheduleNoMoreHintSync] 重复 post。 */
    private var noMoreHintSyncPosted = false
    /** 提示高度测量未就绪时的重试计数；最多重试 2 次后回退判定。 */
    private var noMoreHintMeasureRetries = 0

    override fun getLayoutId(): Int = R.layout.base_smart_paging

    override fun inflateContent(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val root = inflater.inflate(getLayoutId(), container, false)
        contentRoot = root
        return root
    }

    override fun getContentRoot(): View =
        checkNotNull(contentRoot) { "contentRoot is null; inflateContent not called" }

    /** 供 VB 子类在自定义 inflate 后登记 root。 */
    protected open fun setContentRoot(root: View) {
        this.contentRoot = root
    }

    override fun initData(bundle: Bundle?) {
        // default no-op
    }

    override fun initView(savedInstanceState: Bundle?) {
        mRecyclerView = contentRoot?.findViewById(R.id.mRecyclerview)
        emptyLayout = contentRoot?.findViewById(R.id.mEmptyLayout)
        refreshLayout = contentRoot?.findViewById(R.id.smartFreshLayout)
        applyEmptyLayoutLoadingConfig()
        val ad = getRecyclerAdapter()
        adapter = ad
        mRecyclerView?.layoutManager = createLayoutManager()
        if (!hideRecycleViewDivider()) {
            mRecyclerView?.addItemDecoration(createDivider())
        }
        ad.setOnAdapterListener(this)
        mRecyclerView?.adapter = createdHeaderFootAdapter()
        installNoMoreHintWatch()

        emptyLayout?.setOnEmptyLayoutClickListener(this)
        refreshLayout?.setOnRefreshListener(this)
        ad.addLoadStateListener(loadStateListener)
        setViewState(EmptyLayout.State.NETWORK_LOADING)
    }

    protected open fun createdHeaderFootAdapter(): ConcatAdapter {
        val ad = checkNotNull(adapter) { "adapter is null" }
        val empty = checkNotNull(emptyLayout) { "emptyLayout is null" }
        val footer = PagingFooterAdapter(
            { ad.retry() },
            ad,
            empty.config
        )
        footer.isLoadMoreEnabled = mViewModel.isLoadMoreEnabled
        footer.isHideEndHintUntilOverflow = hideNoMoreHintWhenNotFullScreen()
        pagingFooter = footer
        val header = ad.pagingHeaderAdapter
        val mainWithFooter = ad.withLoadStateFooter(footer)
        return if (header != null) {
            val config = ConcatAdapter.Config.Builder()
                .setIsolateViewTypes(true)
                .build()
            ConcatAdapter(config, header, mainWithFooter)
        } else {
            mainWithFooter
        }
    }

    protected open val loadStateListener: (CombinedLoadStates) -> Unit = { loadStates ->
        when (val refresh = loadStates.refresh) {
            is LoadState.Loading -> {
                pagingFooter?.setContentOverflows(false)
            }
            is LoadState.NotLoading -> {
                refreshLayout?.finishRefresh()
                val ad = adapter
                if (ad != null && ad.contentItemCount == 0) {
                    setViewState(EmptyLayout.State.NO_DATA)
                } else {
                    setViewState(EmptyLayout.State.HIDE_LAYOUT)
                }
            }
            is LoadState.Error -> {
                refreshLayout?.finishRefresh(false)
                if (shouldShowEmptyLayoutOnRefreshError()) {
                    setViewState(EmptyLayout.State.LOADING_ERROR)
                }
            }
        }
        scheduleNoMoreHintSync()
    }

    protected open fun shouldShowEmptyLayoutOnRefreshError(): Boolean =
        adapter?.contentItemCount == 0 && isInitialLoadingVisible()

    protected open fun isInitialLoadingVisible(): Boolean = emptyLayout?.isLoading == true

    protected open fun enableSkeletonLoading(): Boolean = false

    protected open fun applyEmptyLayoutLoadingConfig() {
        val layout = emptyLayout ?: return
        if (enableSkeletonLoading()) {
            layout.isSkeletonLoadingEnabled = true
            configureEmptyLayoutSkeleton(layout)
        }
    }

    protected open fun configureEmptyLayoutSkeleton(layout: EmptyLayout) {
        layout.setSkeletonRowCount(6)
    }

    protected val observer: Observer<PagingData<T>?> = Observer { pagingData ->
        val ad = adapter
        if (pagingData == null || ad == null || view == null) {
            return@Observer
        }
        ad.submitData(viewLifecycleOwner.lifecycle, pagingData)
    }

    /** 列表 RecyclerView；[initView] 之后可用。 */
    protected open val recyclerView: RecyclerView?
        get() = mRecyclerView

    protected open fun createLayoutManager(): RecyclerView.LayoutManager =
        LinearLayoutManager(activity)

    protected open fun createDivider(): RecyclerView.ItemDecoration =
        RecycleViewDivider(
            requireContext(),
            LinearLayoutManager.VERTICAL,
            DensityUtil.dp2px(requireActivity(), 1f),
            ThemeAttrs.outlineVariant(requireActivity())
        )

    protected open fun hideRecycleViewDivider(): Boolean = false

    protected open fun hideNoMoreHintWhenNotFullScreen(): Boolean = true

    private val noMoreHintLayoutListener =
        View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> scheduleNoMoreHintSync() }

    private val noMoreHintDataObserver = object : RecyclerView.AdapterDataObserver() {
        override fun onChanged() {
            scheduleNoMoreHintSync()
        }

        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            scheduleNoMoreHintSync()
        }

        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
            scheduleNoMoreHintSync()
        }
    }

    private val noMoreHintSync = Runnable {
        noMoreHintSyncPosted = false
        syncNoMoreHintWithViewport()
    }

    private fun installNoMoreHintWatch() {
        val footer = pagingFooter
        val rv = mRecyclerView
        val ad = adapter
        if (noMoreHintWatchInstalled || footer == null || rv == null || ad == null) {
            return
        }
        if (!footer.isHideEndHintUntilOverflow) {
            return
        }
        rv.addOnLayoutChangeListener(noMoreHintLayoutListener)
        ad.registerAdapterDataObserver(noMoreHintDataObserver)
        noMoreHintWatchInstalled = true
    }

    private fun removeNoMoreHintWatch() {
        mRecyclerView?.removeOnLayoutChangeListener(noMoreHintLayoutListener)
        mRecyclerView?.removeCallbacks(noMoreHintSync)
        val ad = adapter
        if (noMoreHintWatchInstalled && ad != null) {
            ad.unregisterAdapterDataObserver(noMoreHintDataObserver)
        }
        noMoreHintWatchInstalled = false
        noMoreHintSyncPosted = false
        noMoreHintMeasureRetries = 0
    }

    private fun scheduleNoMoreHintSync() {
        val footer = pagingFooter
        val rv = mRecyclerView
        if (footer == null || !footer.isHideEndHintUntilOverflow || rv == null) {
            return
        }
        if (noMoreHintSyncPosted) {
            return
        }
        noMoreHintSyncPosted = true
        rv.post(noMoreHintSync)
    }

    private fun syncNoMoreHintWithViewport() {
        val rv = mRecyclerView ?: return
        val footer = pagingFooter
        if (footer == null || !footer.isHideEndHintUntilOverflow) {
            return
        }
        if (rv.visibility != View.VISIBLE || !rv.isLaidOut || rv.height == 0) {
            return
        }
        val state = footer.loadState
        if (state !is LoadState.NotLoading || !state.endOfPaginationReached) {
            return
        }
        if (footer.itemCount > 0 &&
            visibleEndHintSize(rv, scrollsVertically(rv)) < 0 &&
            noMoreHintMeasureRetries < 2
        ) {
            noMoreHintMeasureRetries++
            scheduleNoMoreHintSync()
            return
        }
        noMoreHintMeasureRetries = 0
        footer.setContentOverflows(contentOverflowsWithoutEndHint(rv))
    }

    private fun scrollsVertically(rv: RecyclerView): Boolean {
        val layoutManager = rv.layoutManager
        return layoutManager == null || layoutManager.canScrollVertically()
    }

    private fun canScrollContent(rv: RecyclerView, vertical: Boolean): Boolean {
        return if (vertical) {
            rv.canScrollVertically(1) || rv.canScrollVertically(-1)
        } else {
            rv.canScrollHorizontally(1) || rv.canScrollHorizontally(-1)
        }
    }

    private fun contentOverflowsWithoutEndHint(rv: RecyclerView): Boolean {
        val vertical = scrollsVertically(rv)
        val footer = pagingFooter
        if (footer == null || footer.itemCount == 0) {
            return canScrollContent(rv, vertical)
        }
        val hintSize = visibleEndHintSize(rv, vertical)
        if (hintSize < 0) {
            return canScrollContent(rv, vertical)
        }
        return if (vertical) {
            rv.computeVerticalScrollRange() - hintSize > rv.computeVerticalScrollExtent()
        } else {
            rv.computeHorizontalScrollRange() - hintSize > rv.computeHorizontalScrollExtent()
        }
    }

    private fun visibleEndHintSize(rv: RecyclerView, vertical: Boolean): Int {
        val root = rv.adapter
        val footer = pagingFooter
        if (root !is ConcatAdapter || footer == null) {
            return 0
        }
        val position = adapterPositionOf(footer, root, 0)
        if (position == RecyclerView.NO_POSITION) {
            return 0
        }
        val holder = rv.findViewHolderForAdapterPosition(position) ?: return -1
        return if (vertical) holder.itemView.height else holder.itemView.width
    }

    private fun adapterPositionOf(
        target: RecyclerView.Adapter<*>,
        concat: ConcatAdapter,
        startOffset: Int
    ): Int {
        var offset = startOffset
        for (child in concat.adapters) {
            if (child === target) {
                return offset
            }
            if (child is ConcatAdapter) {
                val nested = adapterPositionOf(target, child, offset)
                if (nested != RecyclerView.NO_POSITION) {
                    return nested
                }
            }
            offset += child.itemCount
        }
        return RecyclerView.NO_POSITION
    }

    protected abstract fun getRecyclerAdapter(): BaseHostPagingAdapter<T, *>

    override fun onAuthSuccess(data: Bundle?) {
        super.onAuthSuccess(data)
        setViewState(EmptyLayout.State.NETWORK_LOADING)
        adapter?.refresh()
    }

    override fun onItemClick(view: View?, item: T?, position: Int) {
        // default no-op
    }

    override fun onItemLongClick(view: View?, item: T?, position: Int) {
        // default no-op
    }

    override fun showError(error: AppError) {
        if (error is AppError.Business) {
            try {
                val refresh = refreshLayout
                val refreshError = refresh != null && (
                        refresh.state == RefreshState.Refreshing ||
                                isInitialLoadingVisible() ||
                                refresh.state == RefreshState.Loading
                        )
                if (refreshError && shouldShowEmptyLayoutOnRefreshError()) {
                    setViewState(EmptyLayout.State.LOADING_ERROR)
                }
                onRefreshFinish(false)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        super.showError(error)
    }

    /** 当前空态。 */
    open val emptyType: EmptyLayout.State
        get() = emptyLayout?.currentState ?: EmptyLayout.State.NETWORK_LOADING

    protected open fun setViewState(emptyType: EmptyLayout.State) {
        val layout = emptyLayout ?: return
        val rv = mRecyclerView ?: return
        layout.setState(emptyType)
        when (emptyType) {
            EmptyLayout.State.LOADING_ERROR, EmptyLayout.State.NO_DATA -> {
                rv.visibility = View.GONE
            }
            EmptyLayout.State.NETWORK_LOADING -> {
                layout.visibility = View.VISIBLE
                rv.visibility = View.GONE
            }
            EmptyLayout.State.NETWORK_LOADING_REFRESH -> {
                layout.visibility = View.VISIBLE
            }
            EmptyLayout.State.HIDE_LAYOUT -> {
                layout.visibility = View.GONE
                rv.visibility = View.VISIBLE
            }
            else -> Unit
        }
    }

    protected open fun onRefreshFinish(isSuccess: Boolean) {
        refreshLayout?.finishRefresh(isSuccess)
    }

    override fun onEmptyLayoutClick(v: View) {
        setViewState(EmptyLayout.State.NETWORK_LOADING_REFRESH)
        mViewModel.refreshData()
        adapter?.refresh()
    }

    override fun onRefresh(refreshLayout: RefreshLayout) {
        mViewModel.refreshData()
        adapter?.refresh()
    }

    override fun onDestroyView() {
        removeNoMoreHintWatch()
        adapter?.removeLoadStateListener(loadStateListener)
        pagingFooter = null
        contentRoot = null
        mRecyclerView = null
        emptyLayout = null
        this.refreshLayout = null
        adapter = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        super.onDestroy()
        adapter?.removeLoadStateListener(loadStateListener)
    }
}
