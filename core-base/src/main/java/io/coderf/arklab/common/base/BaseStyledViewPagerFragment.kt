package io.coderf.arklab.common.base

import android.os.Bundle
import android.widget.LinearLayout
import androidx.viewbinding.ViewBinding
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.viewbinding.BaseVbFragment
import io.coderf.arklab.common.bean.PagerInfo
import io.coderf.arklab.common.widget.customview.StyledTabLayout

/**
 * StyledTabLayout + ViewPager2 Fragment 基类（ViewBinding）。
 *
 * 布局：[R.layout.base_styled_tablayout_viewpager]
 * 子类只需实现 [getPagers] 返回 Tab 标题与 Fragment 映射。
 *
 * @param VM ViewModel 类型
 * @param VB 页面 ViewBinding 类型
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
abstract class BaseStyledViewPagerFragment<VM : BaseViewModel, VB : ViewBinding> :
    BaseVbFragment<VM, VB>() {

    /** ViewPager2；[initView] 之后可用。 */
    protected var mBaseViewPager: ViewPager2? = null

    /** StyledTabLayout；[initView] 之后可用。 */
    protected var tabLayout: StyledTabLayout? = null

    /** Tab 容器；[initView] 之后可用。 */
    protected var llTab: LinearLayout? = null

    /** 页面 Adapter；[initView] 之后可用。 */
    protected var adapter: BaseViewPagerAdapter? = null

    private var tabLayoutMediator: TabLayoutMediator? = null

    override fun initView(savedInstanceState: Bundle?) {
        val root = binding?.root ?: return
        val pager = root.findViewById<ViewPager2>(R.id.viewpager)
        val tabs = root.findViewById<StyledTabLayout>(R.id.tabLayout)
        val tabContainer = root.findViewById<LinearLayout>(R.id.ll_tab)
        mBaseViewPager = pager
        tabLayout = tabs
        llTab = tabContainer
        val pageAdapter = createAdapter()
        adapter = pageAdapter
        pager.adapter = pageAdapter
        val mediator = TabLayoutMediator(tabs, pager, tabConfigurationStrategy)
        tabLayoutMediator = mediator
        mediator.attach()
        tabs.applyStylesToAllTabs()
        pager.setCurrentItem(0, false)
    }

    override fun onDestroyView() {
        tabLayoutMediator?.detach()
        tabLayoutMediator = null
        super.onDestroyView()
    }

    /** 创建 ViewPager Adapter；子类可替换。 */
    protected open fun createAdapter(): BaseViewPagerAdapter {
        return BaseViewPagerAdapter(childFragmentManager, lifecycle, getPagers())
    }

    /** 当前 ViewPager2；[initView] 之后可用。 */
    fun getViewPager(): ViewPager2? = mBaseViewPager

    /** Tab 容器；[initView] 之后可用。 */
    fun getLayoutTab(): LinearLayout? = llTab

    /** 当前页下标；ViewPager 未就绪时为 0。 */
    protected open fun getCurrentItem(): Int {
        return mBaseViewPager?.currentItem ?: 0
    }

    override fun initData(bundle: Bundle?) {
    }

    /** tabLayout 与 ViewPager 联动回调。 */
    protected var tabConfigurationStrategy =
        TabLayoutMediator.TabConfigurationStrategy { tab, position ->
            tab.setText(adapter?.pagerInfo?.get(position)?.title)
        }

    /** 子类返回 Tab 标题与 Fragment 映射。 */
    protected abstract fun getPagers(): Array<PagerInfo>
}
