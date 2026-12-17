package io.coderf.arklab.user.viewmodel

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import androidx.core.app.NotificationManagerCompat
import io.coderf.arklab.common.api.ConstantsHelper
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.enums.WebViewUrlTypeEnum
import io.coderf.arklab.common.utils.common.CacheUtil
import io.coderf.arklab.common.utils.download.UpdateManager
import io.coderf.arklab.common.utils.download.core.UpdateConfig
import io.coderf.arklab.common.webview.WebViewConfig
import io.coderf.arklab.common.webview.WebViewHelper
import io.coderf.arklab.common.widget.customview.IconLabelValueView
import io.coderf.arklab.common.widget.dialog.ConfirmDialog
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.user.R
import io.coderf.arklab.user.activity.FeedBackActivity
import io.coderf.arklab.user.activity.LoginActivity
import io.coderf.arklab.user.activity.TechnicalSupportActivity
import io.coderf.arklab.user.api.UserAccountHelper

/**
 * 设置页 ViewModel。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/3
 */
class SettingViewModel(
    application: Application
) : BaseViewModel(application) {

    @SuppressLint("BatteryLife")
    fun onClick(view: View) {
        val id = view.id
        val context = view.context
        when (id) {
            R.id.setting_exit -> {
                UserAccountHelper.exit()
                startActivity(context, LoginActivity::class.java, null)
            }
            R.id.tv_feedback -> startActivity(context, FeedBackActivity::class.java)
            R.id.versionName -> {
                val ticket = networkRequestUiHost.openLoading(
                    "正在检测新版本...",
                    true,
                    LoadingCancelPolicy.None
                )
                Handler(Looper.getMainLooper()).postDelayed({
                    ConstantsHelper.isSuccessRequestUpdate = true
                    if (context !is Activity) {
                        networkRequestUiHost.closeLoading(ticket)
                        return@postDelayed
                    }
                    UpdateManager.getInstance().checkUpdateInfo(
                        UpdateConfig.Builder(
                            context,
                            "http://softfile.3g.qq.com:8080/msoft/179/24659/43549/qq_hd_mini_1.4.apk"
                        )
                            .setSaveFileName("leakcanary-android-release.apk")
                            .setUpdateMessage("1、修复已知bug")
                            .setCurrentVersionName("1.0.1")
                            .build()
                    )
                    networkRequestUiHost.closeLoading(ticket)
                }, 2000)
            }
            R.id.cleanUp -> {
                val tvCleanUp = view as IconLabelValueView
                ConfirmDialog(context)
                    .setMessage("是否确定清理缓存？")
                    .setOnPositiveClickListener {
                        clearCacheAndRefresh(context, tvCleanUp)
                    }
                    .builder()
                    .show()
            }
            R.id.tv_support -> startActivity(context, TechnicalSupportActivity::class.java)
            R.id.tv_setting_notice -> {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    putExtra(Settings.EXTRA_CHANNEL_ID, context.applicationInfo.uid)
                }
                context.startActivity(intent)
            }
            R.id.tv_setting_battery -> openBatteryOptimizationSettings(context)
            R.id.tv_setting_overlay -> {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + context.packageName)
                )
                context.startActivity(intent)
            }
            R.id.tv_background_run_settings -> {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            }
            R.id.tv_privacy_protection_policy -> WebViewHelper.show(
                context,
                WebViewConfig.create("隐私保护政策.html")
                    .setTitle("隐私保护政策")
                    .setHasMenu(false)
                    .setDomain(AGREEMENT_HOST)
                    .setUrlType(WebViewUrlTypeEnum.ASSETS),
            )
            R.id.tv_user_agreement -> WebViewHelper.show(
                context,
                WebViewConfig.create("用户协议.html")
                    .setTitle("用户协议")
                    .setHasMenu(false)
                    .setDomain(AGREEMENT_HOST)
                    .setUrlType(WebViewUrlTypeEnum.ASSETS),
            )
        }
    }

    private fun clearCacheAndRefresh(context: Context, tvCleanUp: IconLabelValueView) {
        launchRequest(
            RequestOptions.builder()
                .loadingMessage("缓存清理中，请稍后...")
                .build()
        ) {
            CacheUtil.getInstance().clearCache(context)
            val size = CacheUtil.getInstance().calculateCacheSize(context)
            tvCleanUp.setValue(size)
        }
    }

    @SuppressLint("BatteryLife")
    private fun openBatteryOptimizationSettings(context: Context) {
        if (isIgnoringBatteryOptimizations(context)) {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            return
        }
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:" + context.packageName)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    fun isNotificationEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager?
        return powerManager != null &&
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun permissionStatusText(context: Context, enabled: Boolean): String =
        context.getString(
            if (enabled) R.string.user_permission_enabled
            else R.string.user_permission_disabled
        )

    /**
     * DataBinding 初始展示用；扫盘请优先走协程 [CacheUtil.calculateCacheSize]。
     */
    fun getCacheSize(): String =
        CacheUtil.getInstance().calculateCacheSizeSync(getApplication())

    companion object {
        private const val AGREEMENT_HOST = "io.coderf.arklab.demo"
    }
}
