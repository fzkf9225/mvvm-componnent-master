package io.coderf.arklab.common.base

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter
import io.coderf.arklab.common.bean.PagerInfo

/**
 * ViewPager2 Fragment 适配器，按 [PagerInfo] 创建页面。
 *
 * @param fragmentManager Fragment 管理器
 * @param lifecycle 宿主生命周期
 * @param mInfoList Tab 与 Fragment 映射
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
class BaseViewPagerAdapter(
    fragmentManager: FragmentManager,
    lifecycle: Lifecycle,
    /** Tab 与 Fragment 映射。 */
    private val mInfoList: Array<PagerInfo>
) : FragmentStateAdapter(fragmentManager, lifecycle) {

    private val fragmentManager: FragmentManager = fragmentManager

    /** 当前 Tab / Fragment 映射。 */
    val pagerInfo: Array<PagerInfo>
        get() = mInfoList

    override fun createFragment(position: Int): Fragment {
        return mInfoList[position].fragment
    }

    override fun getItemCount(): Int {
        return mInfoList.size
    }

    /** 按 ViewPager2 默认 tag 查找已创建的 Fragment。 */
    fun getItem(position: Int): Fragment? {
        return fragmentManager.findFragmentByTag("f$position")
    }

    /** 映射表中的 Fragment 实例。 */
    fun getFragment(position: Int): Fragment {
        return mInfoList[position].fragment
    }

    /** 指定位置的 Tab 标题。 */
    fun getTitle(position: Int): String? {
        return mInfoList[position].title
    }
}
