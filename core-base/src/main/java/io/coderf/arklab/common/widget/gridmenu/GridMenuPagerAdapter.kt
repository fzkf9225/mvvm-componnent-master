package io.coderf.arklab.common.widget.gridmenu

import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.coderf.arklab.common.bean.GridMenuBean

/**
 * ViewPager2 分页适配器。每一页是一个不可纵向滚动的网格 [RecyclerView]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/31 12:00
 */
internal class GridMenuPagerAdapter(
    /** 所属菜单控件，用于创建页内网格。 */
    private val gridMenuView: GridMenuView,
    /** 按页切分后的菜单数据。 */
    private val pages: List<List<GridMenuBean>>,
) : RecyclerView.Adapter<GridMenuPagerAdapter.PageViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
        val recyclerView = gridMenuView.createPageRecyclerView()
        recyclerView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        return PageViewHolder(recyclerView)
    }

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
        val pageItems = pages[position]
        val startIndex = position * gridMenuView.pageSize()
        holder.bind(gridMenuView, pageItems, startIndex)
    }

    override fun getItemCount(): Int = pages.size

    /**
     * 单页网格容器。
     *
     * @param recyclerView 页内网格
     */
    class PageViewHolder(
        private val recyclerView: RecyclerView,
    ) : RecyclerView.ViewHolder(recyclerView) {

        /**
         * 绑定当前页数据。
         *
         * @param gridMenuView 所属菜单
         * @param pageItems 当前页菜单
         * @param startIndex 当前页在完整列表中的起始下标
         */
        fun bind(
            gridMenuView: GridMenuView,
            pageItems: List<GridMenuBean>,
            startIndex: Int,
        ) {
            val adapter = GridMenuAdapter(gridMenuView, startIndex)
            recyclerView.adapter = adapter
            adapter.submit(pageItems)
        }
    }
}
