package io.coderf.arklab.common.base

import android.os.Bundle
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.viewbinding.ViewBinding
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.viewbinding.BaseVbFragment
import io.coderf.arklab.common.bean.PagerInfo
import io.coderf.arklab.common.widget.customview.IndicatorTabLayout

/**
 * IndicatorTabLayout + ViewPager2 Fragment 封装（ViewBinding）。
 *
 * 默认壳：[R.layout.base_indicator_tablayout_viewpager]。自定义壳时换 Binding，
 * 控件 id 须含 `viewpager` / `tabLayout` / `cl_tab`。
 *
 * @param VM ViewModel 类型
 * @param VB 页面 ViewBinding 类型
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
abstract class BaseIndicatorViewPagerFragment<VM : BaseViewModel<*>, VB : ViewBinding> :
    BaseVbFragment<VM, VB>() {

    /** ViewPager2；[initView] 之后、[onDestroyView] 之前可用。 */
    protected var mBaseViewPager: ViewPager2? = null

    /** IndicatorTabLayout；[initView] 之后、[onDestroyView] 之前可用。 */
    protected var tabLayout: IndicatorTabLayout? = null

    /** Tab 容器；[initView] 之后、[onDestroyView] 之前可用。 */
    protected var clTab: ConstraintLayout? = null

    /** 页面 Adapter；[initView] 之后、[onDestroyView] 之前可用。 */
    protected var adapter: BaseViewPagerAdapter? = null

    override fun initView(savedInstanceState: Bundle?) {
        val root = binding?.root ?: return
        mBaseViewPager = root.findViewById(R.id.viewpager)
        tabLayout = root.findViewById(R.id.tabLayout)
        clTab = root.findViewById(R.id.cl_tab)
        val pageAdapter = createAdapter()
        adapter = pageAdapter
        mBaseViewPager?.adapter = pageAdapter
        val tabs = tabLayout ?: return
        val pager = mBaseViewPager ?: return
        TabLayoutMediator(tabs, pager, tabConfigurationStrategy).attach()
        pager.setCurrentItem(0, true)
    }

    override fun onDestroyView() {
        mBaseViewPager?.adapter = null
        mBaseViewPager = null
        tabLayout = null
        clTab = null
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
    val layoutTab: ConstraintLayout?
        get() = clTab

    /** 设置 TabLayout overScrollMode。 */
    fun setOverScrollMode(scrollMode: Int) {
        tabLayout?.overScrollMode = scrollMode
    }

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
