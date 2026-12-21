package io.coderf.arklab.demo.fragment;
import androidx.annotation.NonNull;
import android.os.Bundle;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbFragment;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.databinding.ViewPagerSampleFragmentBinding;

/**
 * ViewPagerSampleFragment 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/8/17 10:57
 */

@AndroidEntryPoint
public class ViewPagerSampleFragment extends BaseVbFragment<EmptyViewModel, ViewPagerSampleFragmentBinding> {
@Override
    protected void initView(Bundle savedInstanceState) {

    }

    @Override
    protected void initData(Bundle bundle) {
        getBinding().tvViewPagerSample.setText("这是第" + bundle.getInt("page", 0) + "个页面");
    }

    public static ViewPagerSampleFragment newInstance(int page) {
        Bundle args = new Bundle();
        args.putInt("page", page);
        ViewPagerSampleFragment fragment = new ViewPagerSampleFragment();
        fragment.setArguments(args);
        return fragment;
    }
}
