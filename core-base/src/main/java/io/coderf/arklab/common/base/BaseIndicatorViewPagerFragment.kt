package io.coderf.arklab.common.base;

import android.os.Bundle;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.viewbinding.ViewBinding;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayoutMediator;

import io.coderf.arklab.common.R;
import io.coderf.arklab.common.base.viewbinding.BaseVbFragment;
import io.coderf.arklab.common.bean.PagerInfo;
import io.coderf.arklab.common.widget.customview.IndicatorTabLayout;

/**
 * IndicatorTabLayout + ViewPager2 Fragment 封装（ViewBinding）。
 * <p>
 * 默认壳：{@link R.layout#base_indicator_tablayout_viewpager}。自定义壳时换 Binding，
 * 控件 id 须含 {@code viewpager} / {@code tabLayout} / {@code cl_tab}。
 * </p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2.2.1 直接迁为 ViewBinding
 */
public abstract class BaseIndicatorViewPagerFragment<VM extends BaseViewModel, VB extends ViewBinding>
        extends BaseVbFragment<VM, VB> {

    protected ViewPager2 mBaseViewPager;
    protected IndicatorTabLayout tabLayout;
    protected ConstraintLayout clTab;
    protected BaseViewPagerAdapter adapter;

    @Override
    protected void initView(Bundle savedInstanceState) {
        mBaseViewPager = binding.getRoot().findViewById(R.id.viewpager);
        tabLayout = binding.getRoot().findViewById(R.id.tabLayout);
        clTab = binding.getRoot().findViewById(R.id.cl_tab);
        adapter = createAdapter();
        mBaseViewPager.setAdapter(adapter);
        new TabLayoutMediator(tabLayout, mBaseViewPager, tabConfigurationStrategy).attach();
        mBaseViewPager.setCurrentItem(0, true);
    }

    protected BaseViewPagerAdapter createAdapter() {
        return new BaseViewPagerAdapter(getChildFragmentManager(), getLifecycle(), getPagers());
    }

    public BaseViewPagerAdapter getAdapter() {
        return adapter;
    }

    public ViewPager2 getViewPager() {
        return mBaseViewPager;
    }

    public IndicatorTabLayout getTabLayout() {
        return tabLayout;
    }

    public ConstraintLayout getLayoutTab() {
        return clTab;
    }

    public void setOverScrollMode(int scrollMode) {
        tabLayout.setOverScrollMode(scrollMode);
    }

    protected int getCurrentItem() {
        return mBaseViewPager.getCurrentItem();
    }

    @Override
    protected void initData(Bundle bundle) {
    }

    protected TabLayoutMediator.TabConfigurationStrategy tabConfigurationStrategy =
            (tab, position) -> tab.setText(adapter.getPagerInfo()[position].getTitle());

    protected abstract PagerInfo[] getPagers();
}
