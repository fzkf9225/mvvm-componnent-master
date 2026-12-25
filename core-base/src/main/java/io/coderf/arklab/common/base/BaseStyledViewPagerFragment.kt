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
abstract class BaseStyledViewPagerFragment<VM : BaseViewModel<*>, VB : ViewBinding> :
    BaseVbFragment<VM, VB>() {

    /** ViewPager2；[initView] 之后、[onDestroyView] 之前可用。 */
    protected var mBaseViewPager: ViewPager2? = null

    /** StyledTabLayout；[initView] 之后、[onDestroyView] 之前可用。 */
    protected var tabLayout: StyledTabLayout? = null

    /** Tab 容器；[initView] 之后、[onDestroyView] 之前可用。 */
    protected var llTab: LinearLayout? = null

    /** 页面 Adapter；[initView] 之后、[onDestroyView] 之前可用。 */
    protected var adapter: BaseViewPagerAdapter? = null

    private var tabLayoutMediator: TabLayoutMediator? = null

    override fun initView(savedInstanceState: Bundle?) {
        val root = binding?.root ?: return
        mBaseViewPager = root.findViewById(R.id.viewpager)
        tabLayout = root.findViewById(R.id.tabLayout)
        llTab = root.findViewById(R.id.ll_tab)
        val pageAdapter = createAdapter()
        adapter = pageAdapter
        mBaseViewPager?.adapter = pageAdapter
        val tabs = tabLayout ?: return
        val pager = mBaseViewPager ?: return
        val mediator = TabLayoutMediator(tabs, pager, tabConfigurationStrategy)
        tabLayoutMediator = mediator
        mediator.attach()
        tabs.applyStylesToAllTabs()
        pager.setCurrentItem(0, false)
    }

    override fun onDestroyView() {
        tabLayoutMediator?.detach()
        tabLayoutMediator = null
        mBaseViewPager?.adapter = null
        mBaseViewPager = null
        tabLayout = null
        llTab = null
        adapter = null
        super.onDestroyView()
    }

    /** 创建 ViewPager Adapter；子类可替换。 */
    protected open fun createAdapter(): BaseViewPagerAdapter =
        BaseViewPagerAdapter(childFragmentManager, lifecycle, getPagers())

    /** 当前 ViewPager2；View 销毁后为 null。 */
    val viewPager: ViewPager2?
        get() = mBaseViewPager

    /** Tab 容器；View 销毁后为 null。 */
    val layoutTab: LinearLayout?
        get() = llTab

    /** 当前页下标；ViewPager 未就绪时为 0。 */
    protected open fun getCurrentItem(): Int = mBaseViewPager?.currentItem ?: 0

    override fun initData(bundle: Bundle?) = Unit

    /** tabLayout 与 ViewPager 联动回调。 */
    protected var tabConfigurationStrategy =
        TabLayoutMediator.TabConfigurationStrategy { tab, position ->
            tab.setText(adapter?.pagerInfo?.get(position)?.title)
        }

    /** 子类返回 Tab 标题与 Fragment 映射。 */
    protected abstract fun getPagers(): Array<PagerInfo>
}
