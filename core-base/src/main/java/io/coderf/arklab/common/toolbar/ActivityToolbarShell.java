package io.coderf.arklab.common.toolbar;

import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.databinding.Observable;
import androidx.databinding.Observable.OnPropertyChangedCallback;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;

import androidx.coordinatorlayout.widget.CoordinatorLayout;

import io.coderf.arklab.common.bean.base.ToolbarConfig;
import io.coderf.arklab.common.databinding.BaseActivityConstraintBinding;

/**
 * Activity MaterialToolbar 外壳（ViewBinding + 动态 {@link ToolbarConfig}）。
 * <p>
 * 字段名对齐历史 DataBinding 生成类（{@code mainBar} / {@code mainContainer} / {@code appBar}），
 * 并保留 {@link #getToolbarConfig()} / {@link #setToolbarConfig(ToolbarConfig)}，
 * 以便业务侧 {@code toolbarBind.getToolbarConfig().setTitle(...)} 写法继续可用。
 * </p>
 *
 * @author fz
 * @since 1.8
 */
public final class ActivityToolbarShell {

    @NonNull
    private final BaseActivityConstraintBinding binding;

    @NonNull
    public final CoordinatorLayout coordinatorLayout;

    @NonNull
    public final AppBarLayout appBar;

    @NonNull
    public final MaterialToolbar mainBar;

    @NonNull
    public final FrameLayout mainContainer;

    @Nullable
    private ToolbarConfig toolbarConfig;

    @Nullable
    private OnPropertyChangedCallback configCallback;

    @Nullable
    private Runnable onConfigChanged;

    private ActivityToolbarShell(@NonNull BaseActivityConstraintBinding binding) {
        this.binding = binding;
        this.coordinatorLayout = binding.coordinatorLayout;
        this.appBar = binding.appBar;
        this.mainBar = binding.mainBar;
        this.mainContainer = binding.mainContainer;
    }

    /**
     * {@code setContentView} 安装外壳并返回 shell。
     */
    @NonNull
    public static ActivityToolbarShell install(@NonNull AppCompatActivity activity) {
        BaseActivityConstraintBinding binding =
                BaseActivityConstraintBinding.inflate(activity.getLayoutInflater());
        activity.setContentView(binding.getRoot());
        return new ActivityToolbarShell(binding);
    }

    @NonNull
    public ViewGroup getRoot() {
        return binding.getRoot();
    }

    /**
     * 配置变更时回调（高度 / contentUnder 等由 Host 处理）。
     */
    public void setOnConfigChangedListener(@Nullable Runnable listener) {
        this.onConfigChanged = listener;
    }

    @Nullable
    public ToolbarConfig getToolbarConfig() {
        return toolbarConfig;
    }

    /**
     * 设置并立即应用到 Toolbar；之后 {@link ToolbarConfig} 的 {@code notifyChange} 会自动重刷外观。
     */
    public void setToolbarConfig(@Nullable ToolbarConfig config) {
        detachConfigCallback();
        this.toolbarConfig = config;
        if (config == null) {
            return;
        }
        applyConfig();
        configCallback = new OnPropertyChangedCallback() {
            @Override
            public void onPropertyChanged(Observable sender, int propertyId) {
                applyConfig();
                if (onConfigChanged != null) {
                    onConfigChanged.run();
                }
            }
        };
        config.addOnPropertyChangedCallback(configCallback);
    }

    private void applyConfig() {
        if (toolbarConfig == null) {
            return;
        }
        ToolbarConfigApplier.apply(mainBar, mainBar.getContext(), toolbarConfig);
    }

    private void detachConfigCallback() {
        if (toolbarConfig != null && configCallback != null) {
            toolbarConfig.removeOnPropertyChangedCallback(configCallback);
        }
        configCallback = null;
    }

    /** Activity destroy 时解除 Observable 监听，避免泄漏。 */
    public void release() {
        detachConfigCallback();
        onConfigChanged = null;
    }
}
