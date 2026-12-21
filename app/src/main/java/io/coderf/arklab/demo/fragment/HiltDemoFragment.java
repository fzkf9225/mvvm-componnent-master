package io.coderf.arklab.demo.fragment;
import androidx.annotation.NonNull;
import android.os.Bundle;

import javax.inject.Inject;
import javax.inject.Named;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbFragment;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.bean.HiltSingletonCounter;
import io.coderf.arklab.demo.databinding.FragmentHiltDemoBinding;

/**
 * 演示 Fragment 字段注入（@AndroidEntryPoint + @Inject）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@AndroidEntryPoint
public class HiltDemoFragment extends BaseVbFragment<EmptyViewModel, FragmentHiltDemoBinding> {
@Inject
    @Named("env_prod")
    String prodEnv;

    @Inject
    HiltSingletonCounter singletonCounter;

    @Override
    protected void initView(Bundle savedInstanceState) {
        getBinding().tvFragmentInject.setText(
                "Fragment @Inject\n"
                        + "env_prod=" + prodEnv + "\n"
                        + "singletonCounter=" + singletonCounter
        );
    }

    @Override
    protected void initData(Bundle bundle) {
    }

    public String getInjectSummary() {
        return "Fragment注入成功: env=" + prodEnv + ", counter=" + singletonCounter.getCount();
    }
}
