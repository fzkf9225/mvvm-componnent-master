package io.coderf.arklab.demo.activity;
import androidx.annotation.NonNull;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import androidx.core.app.NotificationManagerCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.api.AppSettingHelper;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.navigator.StateNavigationUI;
import io.coderf.arklab.common.widget.dialog.ConfirmDialog;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.databinding.ActivityMainBinding;
import io.coderf.arklab.demo.viewmodel.MainViewModel;

/**
 * MainActivity 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/4/27 14:51
 */
@AndroidEntryPoint
public class MainActivity extends BaseVbActivity<MainViewModel, ActivityMainBinding>{
@Override
    public String setTitleBar() {
        return "首页";
    }

    @Override
    protected boolean hasToolBar() {
        return false;
    }

    @Override
    protected boolean enableImmersionBar() {
        return true;
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        // FragmentContainerView + StateNavHostFragment：hide/show 保活 tab Fragment
        NavHostFragment navHostFragment = getBinding().navHostFragmentActivityMain.getFragment();
        NavController navController = navHostFragment.getNavController();
        StateNavigationUI.setupWithNavController(getBinding().navView, navController);
    }

    @Override
    public void initData(Bundle bundle) {
        checkNotificationPermission();
    }

    /**
     * 通知权限检测
     */
    private void checkNotificationPermission() {
        if (NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            return;
        }
        // 是否暂不提醒
        if (AppSettingHelper.shouldSuppressNotifyTip(this)) {
            return;
        }
        new ConfirmDialog(this)
                .setMessage("通知权限已关闭，是否前往设置中心开启此功能？")
                .setCanOutSide(false)
                .setPositiveText("前往开启")
                .setNegativeText("不在提醒")
                .setOnNegativeClickListener(dialog -> AppSettingHelper.setNotifyTipSuppress(this, System.currentTimeMillis()))
                .setOnPositiveClickListener(dialog -> {
                    try {
                        Intent intent = new Intent();// 进入设置系统应用权限界面
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            intent.setAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                            intent.putExtra(Settings.EXTRA_APP_PACKAGE, this.getPackageName());
                            intent.putExtra(Settings.EXTRA_CHANNEL_ID, this.getApplicationInfo().uid);
                        } else {
                            intent.setAction("android.intent.action.MAIN");
                            intent.setClassName("com.android.settings", "com.android.settings.ManageApplications");
                            intent.setData(Uri.fromParts("package", this.getPackageName(), null));
                        }
                        startActivity(intent);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                })
                .builder()
                .show();

    }

}