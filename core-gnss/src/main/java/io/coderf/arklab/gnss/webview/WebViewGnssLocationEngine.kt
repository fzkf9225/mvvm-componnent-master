package io.coderf.arklab.gnss.webview

import androidx.activity.ComponentActivity
import io.coderf.arklab.common.helper.WebViewLocationEngine
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.api.GpsStarter

/**
 * WebView Bridge 定位引擎：委托 [GpsStarter]（权限 / GPS 开关 / 前台服务）。
 *
 * <p>须在 Activity `onCreate`/`initView` 中创建，以便 [GpsStarter]
 * 在 STARTED 前注册 LifecycleObserver。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/14 11:50
 */
class WebViewGnssLocationEngine(
    activity: ComponentActivity,
) : WebViewLocationEngine {

    private val gpsStarter = GpsStarter(activity, activity)

    private var stopContinuous: (() -> Unit)? = null
    private var watchActive: Boolean = false

    override fun requestSingleLocation(callback: WebViewLocationEngine.LocationCallback) {
        stopWatchInternal()
        gpsStarter.startSingleLocation(checkBackPermission = false) { location ->
            callback.onResult(location)
        }
    }

    override fun startWatch(
        minTimeMs: Long,
        minDistanceM: Float,
        callback: WebViewLocationEngine.WatchCallback,
    ) {
        stopWatchInternal()
        if (minTimeMs > 0L) {
            GpsSettingConfig.getInstance().setMinTimeInterval(minTimeMs)
        }
        GpsSettingConfig.getInstance().setMinDistanceInterval(minDistanceM.coerceAtLeast(0f))

        gpsStarter.checkPermissionsOnly(checkBackPermission = false) { granted, _ ->
            if (!granted) {
                watchActive = false
                callback.onFailed()
                return@checkPermissionsOnly
            }
            if (gpsStarter.isRunning()) {
                watchActive = false
                callback.onFailed()
                return@checkPermissionsOnly
            }
            watchActive = true
            stopContinuous = gpsStarter.startContinuousLocation(
                checkBackPermission = false,
            ) { location ->
                callback.onLocation(location)
            }
        }
    }

    override fun stopWatch() {
        stopWatchInternal()
    }

    override fun isWatchActive(): Boolean = watchActive && gpsStarter.isRunning()

    override fun cancel() {
        stopWatchInternal()
        gpsStarter.onDestroy()
    }

    private fun stopWatchInternal() {
        watchActive = false
        val stop = stopContinuous
        stopContinuous = null
        if (stop != null) {
            stop()
        } else if (gpsStarter.isRunning()) {
            gpsStarter.stop()
        }
    }
}
