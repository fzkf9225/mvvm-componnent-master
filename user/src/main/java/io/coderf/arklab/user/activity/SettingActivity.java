package io.coderf.arklab.user.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.api.AppManager;
import io.coderf.arklab.common.base.BaseActivity;
import io.coderf.arklab.common.widget.dialog.ConfirmDialog;
import io.coderf.arklab.core.ui.state.ScreenUiState;
import io.coderf.arklab.core.ui.state.UiRoute;
import io.coderf.arklab.user.R;
import io.coderf.arklab.user.databinding.SettingBinding;
import io.coderf.arklab.user.state.SettingUiState;
import io.coderf.arklab.user.viewmodel.SettingViewModel;
import io.coderf.arklab.webview.WebViewConfig;
import io.coderf.arklab.webview.WebViewHelper;
import io.coderf.arklab.webview.WebViewUrlTypeEnum;

/**
 * 设置页：权限文案与缓存大小由 {@link SettingUiState} 驱动 {@link #render(ScreenUiState)}。
 *
 * @author fz
 * @version 2.1
 * @since 1.0
 * @updated 2026/12/25
 */
@AndroidEntryPoint
public class SettingActivity extends BaseActivity<SettingViewModel, SettingBinding> {
    private Bundle bundle;
    private static final String AGREEMENT_HOST = "io.coderf.arklab.demo";

    @Override
    protected int getLayoutId() {
        return R.layout.setting;
    }

    @Override
    public String setTitleBar() {
        return "设置";
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        binding.versionName.setValue("v" + AppManager.getAppManager().getVersion(this));
        binding.setSetViewModel(getMViewModel());
        getMViewModel().refreshDisplay(this);
    }

    @Override
    public void initData(Bundle bundle) {
        this.bundle = bundle;
    }

    @Override
    protected void onResume() {
        super.onResume();
        getMViewModel().refreshDisplay(this);
    }

    @Override
    protected void render(ScreenUiState state) {
        if (!(state instanceof SettingUiState settingState)) {
            return;
        }
        binding.tvSettingNotice.setValue(settingState.getNoticeText());
        binding.tvSettingBattery.setValue(settingState.getBatteryText());
        binding.tvSettingOverlay.setValue(settingState.getOverlayText());
        binding.cleanUp.setValue(settingState.getCacheSize());
    }

    @Override
    public void handleCustomRoute(UiRoute.Custom route) {
        String key = route.getKey();
        if (SettingViewModel.ROUTE_CHECK_UPDATE.equals(key)) {
            getMViewModel().checkUpdate(this);
        } else if (SettingViewModel.ROUTE_CLEAR_CACHE.equals(key)) {
            confirmClearCache();
        } else if (SettingViewModel.ROUTE_NOTICE_SETTINGS.equals(key)) {
            openNoticeSettings();
        } else if (SettingViewModel.ROUTE_BATTERY_SETTINGS.equals(key)) {
            openBatteryOptimizationSettings();
        } else if (SettingViewModel.ROUTE_OVERLAY_SETTINGS.equals(key)) {
            openOverlaySettings();
        } else if (SettingViewModel.ROUTE_APP_DETAILS.equals(key)) {
            openAppDetailsSettings();
        } else if (SettingViewModel.ROUTE_PRIVACY.equals(key)) {
            showAgreement("隐私保护政策.html", "隐私保护政策");
        } else if (SettingViewModel.ROUTE_AGREEMENT.equals(key)) {
            showAgreement("用户协议.html", "用户协议");
        }
    }

    private void confirmClearCache() {
        new ConfirmDialog(this)
                .setMessage("是否确定清理缓存？")
                .setOnPositiveClickListener(dialog -> getMViewModel().clearCache(this))
                .builder()
                .show();
    }

    private void openNoticeSettings() {
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        intent.putExtra(Settings.EXTRA_CHANNEL_ID, getApplicationInfo().uid);
        startActivity(intent);
    }

    @SuppressLint("BatteryLife")
    private void openBatteryOptimizationSettings() {
        if (getMViewModel().isIgnoringBatteryOptimizations(this)) {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            return;
        }
        try {
            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }

    private void openOverlaySettings() {
        Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
        );
        startActivity(intent);
    }

    private void openAppDetailsSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }

    private void showAgreement(String asset, String title) {
        WebViewHelper.INSTANCE.show(
                this,
                WebViewConfig.Companion.create(asset)
                        .setTitle(title)
                        .setHasMenu(false)
                        .setDomain(AGREEMENT_HOST)
                        .setUrlType(WebViewUrlTypeEnum.ASSETS)
        );
    }
}
