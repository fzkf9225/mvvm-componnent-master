package io.coderf.arklab.common.base.viewbinding;

import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.viewbinding.ViewBinding;

import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.core.ui.delegate.FirstCreateOnlyInitData;

/**
 * ViewBinding 轨的状态感知 Activity：仅首次 {@code initData}、处理 {@code onNewIntent}。
 * 对齐 {@link io.coderf.arklab.common.base.BaseStatefulActivity}。
 *
 * @author fz
 * @since 1.8
 */
public abstract class BaseVbStatefulActivity<VM extends BaseViewModel, VB extends ViewBinding>
        extends BaseVbActivity<VM, VB> {

    {
        initDataPolicy = FirstCreateOnlyInitData.INSTANCE;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (applySecureWindow()) {
            getWindow().setFlags(
                    WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE
            );
        }
        super.onCreate(savedInstanceState);
    }

    protected boolean applySecureWindow() {
        return false;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (reloadDataOnNewIntent()) {
            onPageIntentUpdated(intent);
        }
    }

    protected boolean reloadDataOnNewIntent() {
        return true;
    }

    protected void onPageIntentUpdated(@NonNull Intent intent) {
        initData(resolvePageArguments());
    }
}
