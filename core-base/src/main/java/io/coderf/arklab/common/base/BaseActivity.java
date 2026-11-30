package io.coderf.arklab.common.base;

import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.databinding.DataBindingUtil;
import androidx.databinding.ViewDataBinding;

import io.coderf.arklab.common.base.host.BaseHostActivity;
import io.coderf.arklab.common.toolbar.ActivityToolbarShell;

/**
 * Activity MVVM 基类（DataBinding 轨）：统一 MaterialToolbar、DataBinding、ViewModel、登录/权限与 Loading。
 * <p>
 * 宿主能力在 {@link BaseHostActivity}；本类仅负责正文 {@link ViewDataBinding} 安装。
 * 对外方法 / 生命周期约定与历史版本兼容。ViewBinding 页请用
 * {@link io.coderf.arklab.common.base.viewbinding.BaseVbActivity}。
 * </p>
 * <p>
 * <b>轻微契约说明</b>：{@link #toolbarBind} 类型由历史 {@code BaseActivityConstraintBinding}
 * 调整为 {@link ActivityToolbarShell}（仍含 {@code mainBar}/{@code mainContainer}/
 * {@link ActivityToolbarShell#getToolbarConfig()}，业务 {@code toolbarBind.getToolbarConfig().setTitle} 可继续用）。
 * </p>
 *
 * @param <VM>  ViewModel 类型
 * @param <VDB> 页面 DataBinding 类型
 * @see BaseStatefulActivity
 * @see io.coderf.arklab.common.base.viewbinding.BaseVbActivity
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @updated 2026/11/30 Host + ToolbarShell
 */
public abstract class BaseActivity<VM extends BaseViewModel, VDB extends ViewDataBinding>
        extends BaseHostActivity<VM> {

    /** 正文 DataBinding。 */
    protected VDB binding;

    @Override
    protected void attachContentTo(@NonNull ViewGroup container) {
        binding = DataBindingUtil.inflate(getLayoutInflater(), getLayoutId(), container, true);
        binding.setLifecycleOwner(this);
    }

    @Override
    protected void attachContentAsRoot() {
        binding = DataBindingUtil.setContentView(this, getLayoutId());
        binding.setLifecycleOwner(this);
    }

    @NonNull
    @Override
    protected View getContentRoot() {
        return binding.getRoot();
    }
}
