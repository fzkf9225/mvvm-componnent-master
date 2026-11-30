package io.coderf.arklab.common.base;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.DataBindingUtil;
import androidx.databinding.ViewDataBinding;

import io.coderf.arklab.common.base.host.BaseHostFragment;

/**
 * Fragment MVVM 基类（DataBinding 轨），生命周期约定与 {@link BaseActivity} 对齐。
 * <p>
 * 宿主能力在 {@link BaseHostFragment}；本类仅负责正文 {@link ViewDataBinding} 安装。
 * ViewBinding 页请用 {@link io.coderf.arklab.common.base.viewbinding.BaseVbFragment}。
 * </p>
 *
 * @see BaseStatefulFragment
 * @see io.coderf.arklab.common.base.viewbinding.BaseVbFragment
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @updated 2026/11/30 Host 拆分
 */
public abstract class BaseFragment<VM extends BaseViewModel, VDB extends ViewDataBinding>
        extends BaseHostFragment<VM> {

    /** 正文布局 DataBinding。 */
    protected VDB binding;

    @NonNull
    @Override
    protected View inflateContent(@NonNull LayoutInflater inflater,
                                  @Nullable ViewGroup container,
                                  @Nullable Bundle savedInstanceState) {
        binding = DataBindingUtil.inflate(inflater, getLayoutId(), container, false);
        binding.setLifecycleOwner(getViewLifecycleOwner());
        return binding.getRoot();
    }

    @NonNull
    @Override
    protected View getContentRoot() {
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (binding != null) {
            binding.unbind();
            binding = null;
        }
    }
}
