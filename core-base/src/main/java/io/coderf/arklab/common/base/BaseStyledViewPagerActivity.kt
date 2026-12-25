package io.coderf.arklab.common.base

import android.os.Bundle
import android.widget.LinearLayout
import androidx.viewbinding.ViewBinding
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.common.bean.PagerInfo
import io.coderf.arklab.common.widget.customview.StyledTabLayout

/**
 * StyledTabLayout + ViewPager2 Activity 基类（ViewBinding）。
 *
 * 用法与 [BaseStyledViewPagerFragment] 相同。
 *
 * @param VM ViewModel 类型
 * @param VB 页面 ViewBinding 类型
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
abstract class BaseStyledViewPagerActivity<VM : BaseViewModel<*>, VB : ViewBinding> :
    BaseVbActivity<VM, VB>() {

    /** ViewPager2；[initView] 之后可用。 */
    protected lateinit var mBaseViewPager: ViewPager2

    /** StyledTabLayout；[initView] 之后可用。 */
    protected lateinit var tabLayout: StyledTabLayout

    /** Tab 容器；[initView] 之后可用。 */
    protected lateinit var llTab: LinearLayout

    /** 页面 Adapter；[initView] 之后可用。 */
    protected lateinit var adapter: BaseViewPagerAdapter

    private var tabLayoutMediator: TabLayoutMediator? = null

    override fun initView(savedInstanceState: Bundle?) {
        val root = binding.root
        mBaseViewPager = checkNotNull(root.findViewById(R.id.viewpager))
        tabLayout = checkNotNull(root.findViewById(R.id.tabLayout))
        llTab = checkNotNull(root.findViewById(R.id.ll_tab))
        adapter = createAdapter()
        mBaseViewPager.adapter = adapter
        val mediator = TabLayoutMediator(tabLayout, mBaseViewPager, tabConfigurationStrategy)
        tabLayoutMediator = mediator
        mediator.attach()
        tabLayout.applyStylesToAllTabs()
        mBaseViewPager.setCurrentItem(0, false)
    }

    override fun onDestroy() {
        tabLayoutMediator?.detach()
        tabLayoutMediator = null
        super.onDestroy()
    }

    /** 创建 ViewPager Adapter；子类可替换。 */
    protected open fun createAdapter(): BaseViewPagerAdapter =
        BaseViewPagerAdapter(supportFragmentManager, lifecycle, getPagers())

    /** 当前 ViewPager2；[initView] 之后可用。 */
    val viewPager: ViewPager2
        get() = mBaseViewPager

    /** Tab 容器；[initView] 之后可用。 */
    val layoutTab: LinearLayout
        get() = llTab

    /** 当前页下标。 */
    protected open fun getCurrentItem(): Int = mBaseViewPager.currentItem

    /** tabLayout 与 ViewPager 联动回调。 */
    protected var tabConfigurationStrategy =
        TabLayoutMediator.TabConfigurationStrategy { tab, position ->
            tab.setText(adapter.pagerInfo[position].title)
        }

    /** 子类返回 Tab 标题与 Fragment 映射。 */
    protected abstract fun getPagers(): Array<PagerInfo>
}
