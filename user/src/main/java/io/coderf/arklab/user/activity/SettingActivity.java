package io.coderf.arklab.user.activity;

import android.os.Bundle;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.api.AppManager;
import io.coderf.arklab.common.base.BaseActivity;
import io.coderf.arklab.user.R;
import io.coderf.arklab.user.databinding.SettingBinding;
import io.coderf.arklab.user.viewmodel.SettingViewModel;

/**
 * Create by fz on 2019/10/11
 * 设置
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/11/5
 */
@AndroidEntryPoint
public class SettingActivity extends BaseActivity<SettingViewModel, SettingBinding> {
    private Bundle bundle;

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
        getBinding().versionName.setValue("v" + AppManager.getAppManager().getVersion(this));
        getBinding().setSetViewModel(getMViewModel());
    }

    @Override
    public void initData(Bundle bundle) {
        this.bundle = bundle;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionStatus();
    }

    private void refreshPermissionStatus() {
        getBinding().tvSettingNotice.setValue(
                getMViewModel().permissionStatusText(this, getMViewModel().isNotificationEnabled(this)));
        getBinding().tvSettingBattery.setValue(
                getMViewModel().permissionStatusText(this, getMViewModel().isIgnoringBatteryOptimizations(this)));
        getBinding().tvSettingOverlay.setValue(
                getMViewModel().permissionStatusText(this, getMViewModel().canDrawOverlays(this)));
    }

}
