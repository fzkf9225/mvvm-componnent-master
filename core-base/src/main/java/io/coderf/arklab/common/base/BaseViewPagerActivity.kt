package io.coderf.arklab.common.base

import android.os.Bundle
import android.widget.LinearLayout
import androidx.viewbinding.ViewBinding
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.common.bean.PagerInfo

/**
 * TabLayout + ViewPager2 Activity 封装（ViewBinding）。
 *
 * 默认壳：[R.layout.base_tablayout_viewpager]。子类钉死 Binding 泛型并实现 [getPagers]。
 *
 * @param VM ViewModel 类型
 * @param VB 页面 ViewBinding 类型
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
abstract class BaseViewPagerActivity<VM : BaseViewModel, VB : ViewBinding> :
    BaseVbActivity<VM, VB>() {

    /** ViewPager2；[initView] 之后可用。 */
    protected var mBaseViewPager: ViewPager2? = null

    /** TabLayout；[initView] 之后可用。 */
    protected var tabLayout: TabLayout? = null

    /** Tab 容器；[initView] 之后可用。 */
    protected var llTab: LinearLayout? = null

    /** 页面 Adapter；[initView] 之后可用。 */
    protected var adapter: BaseViewPagerAdapter? = null

    override fun initView(savedInstanceState: Bundle?) {
        val root = binding.root
        val pager = root.findViewById<ViewPager2>(R.id.viewpager)
        val tabs = root.findViewById<TabLayout>(R.id.tabLayout)
        val tabContainer = root.findViewById<LinearLayout>(R.id.ll_tab)
        mBaseViewPager = pager
        tabLayout = tabs
        llTab = tabContainer
        val pageAdapter = createAdapter()
        adapter = pageAdapter
        pager.adapter = pageAdapter
        TabLayoutMediator(tabs, pager, tabConfigurationStrategy).attach()
        pager.setCurrentItem(0, true)
    }

    /** 创建 ViewPager Adapter；子类可替换。 */
    protected open fun createAdapter(): BaseViewPagerAdapter {
        return BaseViewPagerAdapter(supportFragmentManager, lifecycle, getPagers())
    }

    /** 当前 ViewPager2；[initView] 之后可用。 */
    fun getViewPager(): ViewPager2? = mBaseViewPager

    /** Tab 容器；[initView] 之后可用。 */
    fun getLayoutTab(): LinearLayout? = llTab

    /** 设置 TabLayout overScrollMode。 */
    fun setOverScrollMode(scrollMode: Int) {
        tabLayout?.overScrollMode = scrollMode
    }

    /** 当前页下标；ViewPager 未就绪时为 0。 */
    protected open fun getCurrentItem(): Int {
        return mBaseViewPager?.currentItem ?: 0
    }

    /** tabLayout 与 ViewPager 联动回调。 */
    protected var tabConfigurationStrategy =
        TabLayoutMediator.TabConfigurationStrategy { tab, position ->
            tab.setText(adapter?.pagerInfo?.get(position)?.title)
        }

    /** 子类返回 Tab 标题与 Fragment 映射。 */
    protected abstract fun getPagers(): Array<PagerInfo>
}
