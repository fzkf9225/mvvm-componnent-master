package io.coderf.arklab.common.base.host;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import org.jetbrains.annotations.NotNull;

import javax.inject.Inject;

import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.common.base.NetworkRequestUiBinder;
import io.coderf.arklab.common.base.RequestErrorPresenter;
import io.coderf.arklab.common.helper.AuthManager;
import io.coderf.arklab.common.helper.LoadingDelegate;
import io.coderf.arklab.common.helper.ViewModelHelper;
import io.coderf.arklab.common.inter.ErrorService;
import io.coderf.arklab.core.request.AppError;
import io.coderf.arklab.core.request.LoadingCancelPolicy;
import io.coderf.arklab.core.request.LoadingTicket;
import io.coderf.arklab.core.request.RequestUi;
import io.coderf.arklab.core.ui.delegate.AlwaysInitData;
import io.coderf.arklab.core.ui.delegate.InitDataPolicy;
import io.coderf.arklab.core.ui.delegate.PageArguments;
import io.coderf.arklab.core.ui.delegate.PageArgumentsResolver;
import io.coderf.arklab.core.ui.delegate.UiSafety;
import io.coderf.arklab.core.ui.delegate.UiSafetyChecker;

/**
 * Fragment 宿主基类：Auth / Loading / RequestUi / Policy，无 Binding 类型依赖。
 *
 * @param <VM> ViewModel 类型
 * @author fz
 * @since 1.8
 */
public abstract class BaseHostFragment<VM extends BaseViewModel> extends Fragment
        implements RequestUi, AuthManager.AuthCallback {

    protected String TAG = this.getClass().getSimpleName();

    protected VM mViewModel;

    @Inject
    public ErrorService errorService;

    protected AuthManager authManager;

    @Nullable
    protected LoadingDelegate loadingDelegate;

    @NonNull
    protected InitDataPolicy initDataPolicy = AlwaysInitData.INSTANCE;

    @Nullable
    protected PageArgumentsResolver pageArgumentsResolver;

    @Nullable
    protected UiSafetyChecker uiSafetyChecker;

    protected abstract int getLayoutId();

    /**
     * 创建正文；返回根 View。子类在此完成 DataBinding / ViewBinding inflate。
     */
    @NonNull
    protected abstract View inflateContent(@NonNull LayoutInflater inflater,
                                           @Nullable ViewGroup container,
                                           @Nullable Bundle savedInstanceState);

    /** 正文根 View（列表等 Host 逻辑使用）。 */
    @NonNull
    protected abstract View getContentRoot();

    @Override
    public View onCreateView(@NotNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        ensureDelegates();
        createAuthManager();
        createUIController();
        View root = inflateContent(inflater, container, savedInstanceState);
        createViewModel();
        initView(savedInstanceState);
        if (shouldRunInitData(savedInstanceState)) {
            initData(resolvePageArguments());
        }
        return root;
    }

    protected void ensureDelegates() {
        if (pageArgumentsResolver == null) {
            pageArgumentsResolver = PageArguments.fromFragment(this);
        }
        if (uiSafetyChecker == null) {
            uiSafetyChecker = UiSafety.forFragment(this);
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
            loadingDelegate = LoadingDelegate.forFragment(this, getViewLifecycleOwner());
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
        requireActivity().getOnBackPressedDispatcher().onBackPressed();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void createViewModel() {
        if (mViewModel == null) {
            Class modelClass = ViewModelHelper.resolveViewModelClass(getClass());
            mViewModel = (VM) new ViewModelProvider(useActivityViewModel() ? requireActivity() : this)
                    .get(modelClass);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindNetworkRequestUi();
    }

    protected void bindNetworkRequestUi() {
        if (mViewModel == null) {
            return;
        }
        // useActivityViewModel 时 VM 在 Activity 作用域，类型可能与 Activity 主 VM 不同，
        // 仍须 bind 本 Host；与 Activity 同实例时由 Host.tryClaimErrorBinder 保证单消费者。
        androidx.lifecycle.LifecycleOwner owner =
                useActivityViewModel() ? requireActivity() : getViewLifecycleOwner();
        NetworkRequestUiBinder.bind(owner, mViewModel.getNetworkRequestUiHost(), resolveRequestUi());
    }

    @NonNull
    protected RequestUi resolveRequestUi() {
        if (!useActivityViewModel()) {
            return this;
        }
        if (!(requireActivity() instanceof RequestUi)) {
            throw new IllegalStateException(
                    getClass().getSimpleName()
                            + ".useActivityViewModel()==true 时，宿主 Activity 必须实现 RequestUi"
                            + "（如 BaseHostActivity / BaseActivity / BaseVbActivity）");
        }
        return (RequestUi) requireActivity();
    }

    public boolean useActivityViewModel() {
        return false;
    }

    protected abstract void initView(Bundle savedInstanceState);

    protected abstract void initData(Bundle bundle);

    @Override
    public void onAuthSuccess(@Nullable Bundle data) {
    }

    @Override
    public void onAuthFail(int resultCode, @Nullable Bundle data) {
    }

    @Override
    public void onDestroyView() {
        if (loadingDelegate != null) {
            loadingDelegate.hideLoading();
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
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

    @Override
    public void refreshLoading(String dialogMessage) {
        if (loadingDelegate == null) {
            return;
        }
        loadingDelegate.refreshLoading(dialogMessage);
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
        RequestErrorPresenter.show(error, requireContext(), errorService, authManager, this::showToast);
    }

    @Override
    public void onBusinessCode(String code, String message) {
        showError(new AppError.Business(code != null ? code : "", message != null ? message : "", null));
    }

    public void startActivity(Class<?> toClx) {
        startActivity(toClx, null);
    }

    public void startActivity(Class<?> toClx, Bundle bundle) {
        Intent intent = new Intent(requireContext(), toClx);
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        startActivity(intent);
    }

    public void startForResult(ActivityResultLauncher<Intent> activityResultLauncher, Class<?> toClx) {
        startForResult(activityResultLauncher, toClx, null);
    }

    public void startForResult(ActivityResultLauncher<Intent> activityResultLauncher, Class<?> toClx, Bundle bundle) {
        Intent intent = new Intent(requireContext(), toClx);
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        activityResultLauncher.launch(intent);
    }

    public void startForResult(ActivityResultLauncher<Intent> activityResultLauncher, Intent intent) {
        activityResultLauncher.launch(intent);
    }
}
