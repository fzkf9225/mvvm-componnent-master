package io.coderf.arklab.common.base.viewbinding;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewbinding.ViewBinding;

import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.common.base.host.BaseHostActivity;

/**
 * Activity MVVM 基类（ViewBinding 轨）。
 * <p>
 * 与 {@link io.coderf.arklab.common.base.BaseActivity} 共享 {@link BaseHostActivity}（含 ToolbarShell）。
 * 子类写成 {@code extends BaseVbActivity<XxxVM, ActivityXxxBinding>} 即可，一般无需再写
 * {@link #getBindingClass()} / {@link #inflateBinding}。布局无需 {@code <layout>}。
 * </p>
 * <p>
 * 不能用 {@code binding.getClass()}：{@link #inflateBinding} 执行时 {@link #binding} 尚未赋值。
 * </p>
 *
 * @param <VM> ViewModel
 * @param <VB> ViewBinding
 * @author fz
 * @since 1.8
 * @updated 2.2.0 泛型解析 Binding 类
 */
public abstract class BaseVbActivity<VM extends BaseViewModel, VB extends ViewBinding>
        extends BaseHostActivity<VM> {

    protected VB binding;

    /**
     * 默认从泛型实参解析；中间层未钉死 Binding 类型时可 override。
     */
    @NonNull
    protected Class<VB> getBindingClass() {
        return ViewBindingUtil.resolveBindingClass(this);
    }

    /**
     * 默认走 {@link ViewBindingUtil#inflate}；特殊场景可 override。
     */
    @NonNull
    protected VB inflateBinding(@NonNull LayoutInflater inflater,
                                @Nullable ViewGroup parent,
                                boolean attachToParent) {
        return ViewBindingUtil.inflate(getBindingClass(), inflater, parent, attachToParent);
    }

    /** ViewBinding 不依赖 layout id；默认 0。仍保留抽象链上的 getLayoutId 兼容 Host。 */
    @Override
    protected int getLayoutId() {
        return 0;
    }

    @Override
    protected void attachContentTo(@NonNull ViewGroup container) {
        binding = inflateBinding(getLayoutInflater(), container, true);
    }

    @Override
    protected void attachContentAsRoot() {
        binding = inflateBinding(getLayoutInflater(), null, false);
        setContentView(binding.getRoot());
    }

    @NonNull
    @Override
    protected View getContentRoot() {
        return binding.getRoot();
    }
}
