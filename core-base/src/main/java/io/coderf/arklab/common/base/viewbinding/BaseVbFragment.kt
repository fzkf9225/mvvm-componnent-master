package io.coderf.arklab.common.base.viewbinding;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewbinding.ViewBinding;

import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.common.base.host.BaseHostFragment;

/**
 * Fragment MVVM 基类（ViewBinding 轨）。
 * <p>
 * 子类写成 {@code extends BaseVbFragment<XxxVM, XxxBinding>} 即可；布局无需 {@code <layout>}。
 * </p>
 *
 * @param <VM> ViewModel
 * @param <VB> ViewBinding
 * @author fz
 * @since 1.8
 * @updated 2.2.0 泛型解析 Binding 类
 */
public abstract class BaseVbFragment<VM extends BaseViewModel, VB extends ViewBinding>
        extends BaseHostFragment<VM> {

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

    @Override
    protected int getLayoutId() {
        return 0;
    }

    @NonNull
    @Override
    protected View inflateContent(@NonNull LayoutInflater inflater,
                                  @Nullable ViewGroup container,
                                  @Nullable Bundle savedInstanceState) {
        binding = inflateBinding(inflater, container, false);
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
        binding = null;
    }
}
