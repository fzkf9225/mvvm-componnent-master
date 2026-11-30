package io.coderf.arklab.common.base.host;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.MenuRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;

import javax.inject.Inject;

import io.coderf.arklab.common.R;
import io.coderf.arklab.common.api.AppManager;
import io.coderf.arklab.common.api.Config;
import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.common.base.NetworkRequestUiBinder;
import io.coderf.arklab.common.base.RequestErrorPresenter;
import io.coderf.arklab.common.bean.base.ToolbarConfig;
import io.coderf.arklab.common.helper.AuthManager;
import io.coderf.arklab.common.helper.LoadingDelegate;
import io.coderf.arklab.common.helper.ViewModelHelper;
import io.coderf.arklab.common.inter.ErrorService;
import io.coderf.arklab.common.toolbar.ActivityToolbarShell;
import io.coderf.arklab.common.utils.download.DownloadPermissionHelper;
import io.coderf.arklab.common.utils.theme.EdgeToEdgeHelper;
import io.coderf.arklab.common.utils.theme.ThemeUtils;
import io.coderf.arklab.core.request.AppError;
import io.coderf.arklab.core.request.LoadingCancelPolicy;
import io.coderf.arklab.core.request.LoadingTicket;
import io.coderf.arklab.core.request.RequestUi;
import io.coderf.arklab.core.ui.delegate.AlwaysInitData;
import io.coderf.arklab.core.ui.delegate.EdgeToEdgeDisabled;
import io.coderf.arklab.core.ui.delegate.EdgeToEdgeEnabled;
import io.coderf.arklab.core.ui.delegate.EdgeToEdgePolicy;
import io.coderf.arklab.core.ui.delegate.HideKeyboardOnTouchOutsideDelegate;
import io.coderf.arklab.core.ui.delegate.HideKeyboardOnTouchOutsidePolicy;
import io.coderf.arklab.core.ui.delegate.ImeAdjustDisabled;
import io.coderf.arklab.core.ui.delegate.ImeInsetPolicy;
import io.coderf.arklab.core.ui.delegate.ImmersiveBarPolicy;
import io.coderf.arklab.core.ui.delegate.ImmersiveBarsVisible;
import io.coderf.arklab.core.ui.delegate.InitDataPolicy;
import io.coderf.arklab.core.ui.delegate.PageArguments;
import io.coderf.arklab.core.ui.delegate.PageArgumentsResolver;
import io.coderf.arklab.core.ui.delegate.ToolbarDelegate;
import io.coderf.arklab.core.ui.delegate.UiSafety;
import io.coderf.arklab.core.ui.delegate.UiSafetyChecker;

/**
 * Activity 宿主基类：Auth / Loading / RequestUi / Policy / Toolbar 外壳。
 * <p>
 * 不依赖 DataBinding / ViewBinding 类型；正文由子类 {@link #attachContentTo(ViewGroup)} /
 * {@link #attachContentAsRoot()} 安装。
 * </p>
 *
 * @param <VM> ViewModel 类型
 * @author fz
 * @since 1.8
 */
public abstract class BaseHostActivity<VM extends BaseViewModel> extends AppCompatActivity
        implements RequestUi, AuthManager.AuthCallback {

    protected String TAG = this.getClass().getSimpleName();

    protected VM mViewModel;

    /**
     * Toolbar 外壳。历史字段名 {@code toolbarBind} 保留；类型由 DataBinding 生成类
     * 调整为 {@link ActivityToolbarShell}（仍提供 {@code getToolbarConfig()} / {@code mainBar} 等）。
     */
    @Nullable
    protected ActivityToolbarShell toolbarBind;

    @Inject
    public ErrorService errorService;

    protected AuthManager authManager;

    @Nullable
    protected LoadingDelegate loadingDelegate;

    @Nullable
    protected ToolbarDelegate toolbarDelegate;

    @NonNull
    protected InitDataPolicy initDataPolicy = AlwaysInitData.INSTANCE;

    @Nullable
    protected PageArgumentsResolver pageArgumentsResolver;

    @Nullable
    protected UiSafetyChecker uiSafetyChecker;

    @Nullable
    protected HideKeyboardOnTouchOutsidePolicy hideKeyboardOnTouchOutsidePolicy;

    @Nullable
    protected EdgeToEdgePolicy edgeToEdgePolicy;

    @NonNull
    protected ImeInsetPolicy imeInsetPolicy = ImeAdjustDisabled.INSTANCE;

    @NonNull
    protected ImmersiveBarPolicy immersiveBarPolicy = ImmersiveBarsVisible.INSTANCE;

    /** 正文布局资源；ViewBinding 子类可忽略并用 inflate 回调。 */
    protected abstract int getLayoutId();

    /**
     * 有 Toolbar 外壳时：将正文挂到 {@code container}（通常 {@code attach=true} inflate）。
     */
    protected abstract void attachContentTo(@NonNull ViewGroup container);

    /**
     * 无 Toolbar 外壳时：正文作为 Activity content。
     */
    protected abstract void attachContentAsRoot();

    /** 正文根 View（Edge-to-Edge inset 等）。 */
    @NonNull
    protected abstract View getContentRoot();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (shouldApplyEdgeToEdge()) {
            EdgeToEdgeHelper.enable(this);
        }
        super.onCreate(savedInstanceState);

        AppManager.getAppManager().addActivity(this);

        ensureDelegates();
        createAuthManager();
        createUIController();

        initToolbar();
        createViewModel();
        initView(savedInstanceState);
        if (shouldRunInitData(savedInstanceState)) {
            initData(resolvePageArguments());
        }
        applyHideStatusBarIfNeeded();
    }

    protected void ensureDelegates() {
        if (pageArgumentsResolver == null) {
            pageArgumentsResolver = PageArguments.fromActivity(this);
        }
        if (uiSafetyChecker == null) {
            uiSafetyChecker = UiSafety.forActivity(this);
        }
        if (hideKeyboardOnTouchOutsidePolicy == null) {
            hideKeyboardOnTouchOutsidePolicy = () -> Config.getInstance().isHideKeyboardOnTouchOutside();
        }
        ensureEdgeToEdgePolicy();
    }

    private void ensureEdgeToEdgePolicy() {
        if (edgeToEdgePolicy == null) {
            edgeToEdgePolicy = Config.getInstance().isEdgeToEdgeEnabled()
                    ? EdgeToEdgeEnabled.INSTANCE
                    : EdgeToEdgeDisabled.INSTANCE;
        }
    }

    protected boolean shouldRunInitData(@Nullable Bundle savedInstanceState) {
        return initDataPolicy.shouldRunInitData(savedInstanceState);
    }

    @NonNull
    protected Bundle resolvePageArguments() {
        ensureDelegates();
        return pageArgumentsResolver.resolve();
    }

    protected final boolean isFirstCreation(@Nullable Bundle savedInstanceState) {
        return savedInstanceState == null;
    }

    protected boolean isUiSafe() {
        ensureDelegates();
        return uiSafetyChecker.isUiSafe();
    }

    protected void createAuthManager() {
        if (authManager == null) {
            boolean unify = errorService == null || errorService.unifyHandling();
            authManager = new AuthManager(this, unify);
        }
        authManager.setLoginCallback(this);
    }

    protected void createUIController() {
        if (loadingDelegate == null) {
            ensureDelegates();
            loadingDelegate = new LoadingDelegate(this, getLifecycle(), uiSafetyChecker);
        }
        loadingDelegate.setOnLoadingCancelListener(this::onLoadingCancelled);
    }

    protected void onLoadingCancelled(@NonNull LoadingCancelPolicy policy) {
        if (mViewModel != null) {
            mViewModel.cancelUiRequests();
        } else if (loadingDelegate != null) {
            loadingDelegate.hideLoading();
        }
        if (policy != null && policy.shouldExitOnCancel() && isUiSafe()) {
            finishAfterLoadingCancel();
        }
    }

    protected void finishAfterLoadingCancel() {
        finish();
    }

    @NonNull
    protected ToolbarDelegate getToolbarDelegate() {
        if (toolbarDelegate == null) {
            toolbarDelegate = new ToolbarDelegate(this);
        }
        return toolbarDelegate;
    }

    protected boolean hideKeyboardOnTouchOutside() {
        ensureDelegates();
        return hideKeyboardOnTouchOutsidePolicy.isEnabled();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        ensureDelegates();
        if (hideKeyboardOnTouchOutside()) {
            HideKeyboardOnTouchOutsideDelegate.handleTouch(this, ev);
        }
        return super.dispatchTouchEvent(ev);
    }

    protected void initToolbar() {
        if (hasToolBar()) {
            toolbarBind = ActivityToolbarShell.install(this);
            toolbarBind.setOnConfigChangedListener(() -> {
                applyToolbarHeight();
                applyContentUnderToolbarIfNeeded();
            });
            ToolbarConfig config = createdToolbarConfig();
            toolbarBind.setToolbarConfig(config);
            attachContentTo(toolbarBind.mainContainer);
            applyToolbarHeight();
            applyContentUnderToolbarIfNeeded();
            if (shouldApplyEdgeToEdge()) {
                EdgeToEdgeHelper.applyNavigationBarInsets(
                        toolbarBind.mainContainer, shouldAdjustBottomForIme());
            }
            toolbarBind.mainBar.setNavigationOnClickListener(
                    v -> getOnBackPressedDispatcher().onBackPressed());
        } else {
            createdToolbarConfig();
            attachContentAsRoot();
            if (shouldApplyEdgeToEdge()) {
                boolean adjustForIme = shouldAdjustBottomForIme();
                if (enableImmersionBar()) {
                    EdgeToEdgeHelper.applyNavigationBarInsets(getContentRoot(), adjustForIme);
                } else {
                    EdgeToEdgeHelper.applySystemBarInsets(getContentRoot(), adjustForIme);
                }
            }
        }
    }

    protected boolean shouldApplyEdgeToEdge() {
        ensureEdgeToEdgePolicy();
        EdgeToEdgePolicy policy = edgeToEdgePolicy;
        return policy != null && policy.shouldApply();
    }

    protected boolean shouldAdjustBottomForIme() {
        return imeInsetPolicy.shouldAdjustBottomForIme();
    }

    protected void applyToolbarHeight() {
        if (!hasToolBar() || toolbarBind == null || toolbarBind.getToolbarConfig() == null) {
            return;
        }
        ToolbarConfig toolbarConfig = toolbarBind.getToolbarConfig();
        int height = toolbarConfig.getHeight();
        boolean customHeight = toolbarConfig.hasCustomHeight();
        if (shouldApplyEdgeToEdge()) {
            EdgeToEdgeHelper.applyToolbarInsets(toolbarBind.mainBar, height, customHeight,
                    toolbarConfig.isKeepStatusBarHeight());
        } else {
            EdgeToEdgeHelper.applyToolbarHeight(toolbarBind.mainBar, height, customHeight);
        }
    }

    protected void applyContentUnderToolbarIfNeeded() {
        if (!hasToolBar() || toolbarBind == null) {
            return;
        }
        ToolbarConfig toolbarConfig = toolbarBind.getToolbarConfig();
        if (toolbarConfig == null || !toolbarConfig.isContentUnderToolbar()) {
            return;
        }
        ViewGroup.LayoutParams lp = toolbarBind.mainContainer.getLayoutParams();
        if (lp instanceof CoordinatorLayout.LayoutParams) {
            ((CoordinatorLayout.LayoutParams) lp).setBehavior(null);
            toolbarBind.mainContainer.setLayoutParams(lp);
        }
        toolbarBind.appBar.bringToFront();
    }

    @Nullable
    public MaterialToolbar getToolbar() {
        return toolbarBind != null ? toolbarBind.mainBar : null;
    }

    /**
     * 便捷访问当前 ToolbarConfig（无外壳时为 null）。
     */
    @Nullable
    public ToolbarConfig getToolbarConfig() {
        return toolbarBind != null ? toolbarBind.getToolbarConfig() : null;
    }

    protected void inflateToolbarMenu(@MenuRes int menuRes,
                                      @Nullable MaterialToolbar.OnMenuItemClickListener listener) {
        MaterialToolbar toolbar = getToolbar();
        if (toolbar == null) {
            return;
        }
        toolbar.getMenu().clear();
        toolbar.inflateMenu(menuRes);
        toolbar.setOnMenuItemClickListener(listener);
    }

    public ToolbarConfig createdToolbarConfig() {
        return new ToolbarConfig(this)
                .setEnableImmersionBar(enableImmersionBar())
                .setLightMode(false)
                .setTitle(setTitleBar())
                .setBgColor(R.color.cardSurface)
                .applyStatusBar();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void createViewModel() {
        if (mViewModel == null) {
            Class modelClass = ViewModelHelper.resolveViewModelClass(getClass());
            mViewModel = (VM) new ViewModelProvider(this).get(modelClass);
        }
        bindNetworkRequestUi();
    }

    protected void bindNetworkRequestUi() {
        if (mViewModel == null) {
            return;
        }
        NetworkRequestUiBinder.bind(this, mViewModel.getNetworkRequestUiHost(), this);
    }

    @Override
    public void onAuthSuccess(@Nullable Bundle data) {
    }

    @Override
    public void onAuthFail(int resultCode, @Nullable Bundle data) {
    }

    protected boolean hasToolBar() {
        return true;
    }

    protected boolean enableImmersionBar() {
        return false;
    }

    protected boolean shouldHideStatusBar() {
        return immersiveBarPolicy.shouldHideSystemBars();
    }

    protected void applyHideStatusBarIfNeeded() {
        if (shouldHideStatusBar()) {
            ThemeUtils.applyHideSystemBarsImmersive(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyHideStatusBarIfNeeded();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyHideStatusBarIfNeeded();
        }
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyHideStatusBarIfNeeded();
    }

    public abstract String setTitleBar();

    public abstract void initView(Bundle savedInstanceState);

    public abstract void initData(Bundle bundle);

    @Override
    protected void onDestroy() {
        if (loadingDelegate != null) {
            loadingDelegate.hideLoading();
        }
        if (toolbarBind != null) {
            toolbarBind.release();
        }
        super.onDestroy();
        AppManager.getAppManager().removeActivity(this);
        if (authManager != null) {
            authManager.unregister();
        }
    }

    @Override
    public void showLoading(String dialogMessage, boolean enableDynamicEllipsis) {
        showLoading(dialogMessage, enableDynamicEllipsis, LoadingCancelPolicy.None);
    }

    @Override
    public void showLoading(String dialogMessage, boolean enableDynamicEllipsis,
                            @NonNull LoadingCancelPolicy cancelPolicy) {
        LoadingCancelPolicy policy = cancelPolicy != null ? cancelPolicy : LoadingCancelPolicy.None;
        if (loadingDelegate == null) {
            return;
        }
        loadingDelegate.showLoading(dialogMessage, enableDynamicEllipsis, policy);
    }

    @Override
    public void refreshLoading(String dialogMessage) {
        if (loadingDelegate == null) {
            return;
        }
        loadingDelegate.refreshLoading(dialogMessage);
    }

    @Override
    public void hideLoading() {
        if (loadingDelegate == null) {
            return;
        }
        loadingDelegate.hideLoading();
    }

    @NonNull
    @Override
    public LoadingTicket openLoading(@Nullable String message, boolean enableDynamicEllipsis,
                                     @NonNull LoadingCancelPolicy cancelPolicy) {
        showLoading(message, enableDynamicEllipsis, cancelPolicy);
        return LoadingTicket.NONE;
    }

    @Override
    public void closeLoading(@NonNull LoadingTicket ticket) {
        hideLoading();
    }

    @Override
    public void refreshLoading(@NonNull LoadingTicket ticket, @NonNull String message) {
        refreshLoading(message);
    }

    public void showToast(String msg) {
        if (loadingDelegate == null) {
            return;
        }
        loadingDelegate.showToast(msg);
    }

    public void showToast(@StringRes int strRes) {
        if (loadingDelegate == null) {
            return;
        }
        loadingDelegate.showToast(strRes);
    }

    @Override
    public void showError(AppError error) {
        if (error == null || !isUiSafe()) {
            return;
        }
        RequestErrorPresenter.show(error, this, errorService, authManager, this::showToast);
    }

    @Override
    public void onBusinessCode(String code, String message) {
        showError(new AppError.Business(code != null ? code : "", message != null ? message : "", null));
    }

    public void startActivity(Class<?> toClx) {
        startActivity(toClx, null);
    }

    public void startActivity(Class<?> toClx, Bundle bundle) {
        Intent intent = new Intent(this, toClx);
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        startActivity(intent);
    }

    public void startForResult(ActivityResultLauncher<Intent> activityResultLauncher, Class<?> toClx) {
        startForResult(activityResultLauncher, toClx, null);
    }

    public void startForResult(ActivityResultLauncher<Intent> activityResultLauncher, Class<?> toClx, Bundle bundle) {
        Intent intent = new Intent(this, toClx);
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        activityResultLauncher.launch(intent);
    }

    public void startForResult(ActivityResultLauncher<Intent> activityResultLauncher, Intent intent) {
        activityResultLauncher.launch(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (DownloadPermissionHelper.dispatchPermissionResult(this, requestCode, grantResults)) {
            return;
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }
}
