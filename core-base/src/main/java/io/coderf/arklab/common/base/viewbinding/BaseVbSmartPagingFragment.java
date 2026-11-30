package io.coderf.arklab.common.base.viewbinding;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewbinding.ViewBinding;

import io.coderf.arklab.common.base.host.BaseHostSmartPagingFragment;
import io.coderf.arklab.common.viewmodel.BasePagingViewModel;

/**
 * SmartPaging ViewBinding 轨。子类钉死 {@code VB} 泛型即可。
 *
 * @author fz
 * @since 1.8
 * @updated 2.2.0 泛型解析 Binding 类
 */
public abstract class BaseVbSmartPagingFragment<
        VM extends BasePagingViewModel,
        VB extends ViewBinding,
        T> extends BaseHostSmartPagingFragment<VM, T> {

    protected VB binding;

    @NonNull
    protected Class<VB> getBindingClass() {
        return ViewBindingUtil.resolveBindingClass(this);
    }

    @NonNull
    protected VB inflateBinding(@NonNull LayoutInflater inflater,
                                @Nullable ViewGroup parent,
                                boolean attachToParent) {
        return ViewBindingUtil.inflate(getBindingClass(), inflater, parent, attachToParent);
    }

    @NonNull
    @Override
    protected View inflateContent(@NonNull LayoutInflater inflater,
                                  @Nullable ViewGroup container,
                                  @Nullable Bundle savedInstanceState) {
        binding = inflateBinding(inflater, container, false);
        setContentRoot(binding.getRoot());
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
