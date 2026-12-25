package io.coderf.arklab.user.viewmodel

import android.app.Activity
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import androidx.core.app.NotificationManagerCompat
import io.coderf.arklab.common.api.ConstantsHelper
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.utils.common.CacheUtil
import io.coderf.arklab.common.utils.download.update.UpdateConfig
import io.coderf.arklab.common.utils.download.update.UpdateManager
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.ui.state.UiRoute
import io.coderf.arklab.user.R
import io.coderf.arklab.user.activity.FeedBackActivity
import io.coderf.arklab.user.activity.LoginActivity
import io.coderf.arklab.user.activity.TechnicalSupportActivity
import io.coderf.arklab.user.api.UserAccountHelper
import io.coderf.arklab.user.state.SettingUiState
import kotlinx.coroutines.delay

/**
 * 设置页 ViewModel：展示字段写入 [SettingUiState]，导航写入 chrome.route。
 *
 * Context 由页面传入，不保存在 ViewModel。
 *
 * @author fz
 * @version 2.1
 * @since 1.0
 * @updated 2026/12/25
 */
class SettingViewModel : BaseViewModel<SettingUiState>(SettingUiState()) {

    /**
     * DataBinding 点击入口。导航写入 [chrome.route]；检测更新 / 清缓存 / 系统设置 / 协议页
     * 用 [UiRoute.Custom]，由 Activity 执行。
     */
    fun onClick(view: View) {
        when (view.id) {
            R.id.setting_exit -> {
                UserAccountHelper.exit()
                navigateTo(LoginActivity::class.java)
            }
            R.id.tv_feedback -> navigateTo(FeedBackActivity::class.java)
            R.id.tv_support -> navigateTo(TechnicalSupportActivity::class.java)
            R.id.versionName -> postCustom(ROUTE_CHECK_UPDATE)
            R.id.cleanUp -> postCustom(ROUTE_CLEAR_CACHE)
            R.id.tv_setting_notice -> postCustom(ROUTE_NOTICE_SETTINGS)
            R.id.tv_setting_battery -> postCustom(ROUTE_BATTERY_SETTINGS)
            R.id.tv_setting_overlay -> postCustom(ROUTE_OVERLAY_SETTINGS)
            R.id.tv_background_run_settings -> postCustom(ROUTE_APP_DETAILS)
            R.id.tv_privacy_protection_policy -> postCustom(ROUTE_PRIVACY)
            R.id.tv_user_agreement -> postCustom(ROUTE_AGREEMENT)
        }
    }

    /**
     * 刷新权限文案与缓存大小到 [SettingUiState]。
     *
     * @param context 页面 Context，仅本次读取
     */
    fun refreshDisplay(context: Context) {
        updateState {
            it.copy(
                noticeText = permissionStatusText(context, isNotificationEnabled(context)),
                batteryText = permissionStatusText(context, isIgnoringBatteryOptimizations(context)),
                overlayText = permissionStatusText(context, canDrawOverlays(context)),
                cacheSize = CacheUtil.getInstance().calculateCacheSizeSync(context),
            )
        }
    }

    /** 通知权限是否已开启。 */
    fun isNotificationEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** 是否已忽略电池优化。 */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager?
        return powerManager != null &&
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** 是否已授权悬浮窗。 */
    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    /**
     * 检测新版本。Activity 仅作为本次 UpdateConfig 的一次性参数。
     *
     * @param activity 页面 Activity，不保存在 ViewModel
     */
    fun checkUpdate(activity: Activity) {
        launchRequest(
            RequestOptions.builder()
                .loadingMessage("正在检测新版本...")
                .build()
        ) {
            delay(2000)
            ConstantsHelper.isSuccessRequestUpdate = true
            if (activity.isFinishing) {
                return@launchRequest
            }
            UpdateManager.getInstance().checkUpdateInfo(
                UpdateConfig.Builder(
                    activity,
                    "http://softfile.3g.qq.com:8080/msoft/179/24659/43549/qq_hd_mini_1.4.apk"
                )
                    .setSaveFileName("leakcanary-android-release.apk")
                    .setUpdateMessage("1、修复已知bug")
                    .setCurrentVersionName("1.0.1")
                    .build()
            )
        }
    }

    /**
     * 清理缓存。Context 由页面传入，不保存在 ViewModel。
     *
     * @param context 页面 Context
     */
    fun clearCache(context: Context) {
        launchRequest(
            RequestOptions.builder()
                .loadingMessage("缓存清理中，请稍后...")
                .build()
        ) {
            CacheUtil.getInstance().clearCache(context)
            val cacheSize = CacheUtil.getInstance().calculateCacheSize(context)
            updateState { it.copy(cacheSize = cacheSize) }
        }
    }

    /**
     * 权限开关对应的展示文案。
     *
     * @param enabled true 为已开启
     */
    fun permissionStatusText(context: Context, enabled: Boolean): String =
        context.getString(
            if (enabled) R.string.user_permission_enabled
            else R.string.user_permission_disabled
        )

    private fun postCustom(key: String) {
        postRoute { id -> UiRoute.Custom(id, key) }
    }

    companion object {
        const val ROUTE_CHECK_UPDATE = "setting.check_update"
        const val ROUTE_CLEAR_CACHE = "setting.clear_cache"
        const val ROUTE_NOTICE_SETTINGS = "setting.notice"
        const val ROUTE_BATTERY_SETTINGS = "setting.battery"
        const val ROUTE_OVERLAY_SETTINGS = "setting.overlay"
        const val ROUTE_APP_DETAILS = "setting.app_details"
        const val ROUTE_PRIVACY = "setting.privacy"
        const val ROUTE_AGREEMENT = "setting.agreement"
    }
}
