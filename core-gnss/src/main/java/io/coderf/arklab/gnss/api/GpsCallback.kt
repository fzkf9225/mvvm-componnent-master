package io.coderf.arklab.gnss.api

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.BitmapFactory
import android.location.Location
import android.text.TextUtils
import androidx.core.app.NotificationCompat
import io.coderf.arklab.gnss.utils.AppUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 外部配置与回调扩展点。业务可继承本类覆盖通知、上传、时长上限等。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:12
 */
open class GpsCallback {

    /** 缓存的通知 Builder，避免每次刷新都重建渠道样式。 */
    @JvmField
    protected var nfc: NotificationCompat.Builder? = null

    /** 业务自定义配置；null 时回退进程默认。 */
    private var configHolder: GpsSettingConfig? = null

    /** 本会话轨迹文件名缓存；首次 [getLogFileName] 生成。 */
    private var logFileName: String? = null

    /**
     * 当前生效配置；未自定义时回退进程默认实例。
     * Java 侧对应 [getConfig]。
     */
    open val config: GpsSettingConfig
        get() {
            if (configHolder == null) {
                configHolder = GpsSettingConfig.getInstance()
            }
            return configHolder!!
        }

    /**
     * 构建前台通知。动态经纬度、里程、时长请覆盖
     * [getNotification] `(Context, GnssSessionState)`。
     */
    open fun getNotification(context: Context): Notification {
        val cfg = config
        if (nfc == null) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            cfg.createNotificationChannel(manager)
            nfc = NotificationCompat.Builder(context, cfg.notificationChannelId)
                .setSmallIcon(
                    if (cfg.notificationSmallIconResId != 0) {
                        cfg.notificationSmallIconResId
                    } else {
                        AppUtil.getAppIcon(context)
                    },
                )
                .setLargeIcon(
                    if (cfg.notificationLargeIconResId != 0) {
                        BitmapFactory.decodeResource(
                            context.resources,
                            cfg.notificationLargeIconResId,
                        )
                    } else {
                        BitmapFactory.decodeResource(context.resources, AppUtil.getAppIcon(context))
                    },
                )
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setVisibility(cfg.notificationLockscreenVisibility)
                .setContentTitle(cfg.notificationTitle)
                .setContentText(cfg.notificationContent)
                .setOngoing(cfg.isNotificationOngoing)
                .setOnlyAlertOnce(true)
        }
        nfc!!.setContentTitle(cfg.notificationTitle)
        nfc!!.setContentText(cfg.notificationContent)
        return nfc!!.build()
    }

    /**
     * Service 刷新通知时调用，带当前会话摘要。
     * 默认转发到 [getNotification]；需要读点位/里程/时长时覆盖本方法。
     *
     * @param context 服务上下文
     * @param sessionState 当前会话只读摘要，替代旧版 `Session.getInstance()`
     */
    open fun getNotification(context: Context, sessionState: GnssSessionState): Notification {
        return getNotification(context)
    }

    /**
     * 点通过过滤后回调。可靠上传应走这里，而不是 [GpsStarter.locations]（可能丢中间点）。
     *
     * @param location 已按配置转换坐标系的点
     */
    open fun onLocationAccepted(location: Location) {}

    /**
     * 点被过滤时回调。
     *
     * @param location 原始或工作中的点，可能为 null
     * @param reason 过滤原因
     */
    open fun onLocationFiltered(location: Location?, reason: String?) {}

    /** 会话真正 start 后回调。 */
    open fun onLoggingStarted() {}

    /** 会话 teardown 且此前已 start 时回调。 */
    open fun onLoggingStopped() {}

    /**
     * Provider 状态变化。
     *
     * @param provider 系统 Provider 名
     * @param status [PROVIDER_OUT_OF_SERVICE] 等常量
     */
    open fun onStatusChanged(provider: String?, status: Int) {}

    /**
     * 本会话轨迹文件名。同一 Callback 实例内缓存，避免每次重新按时间生成。
     *
     * @return 含扩展名的文件名
     */
    open fun getLogFileName(): String {
        val cfg = config
        if (logFileName.isNullOrBlank()) {
            val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
            logFileName =
                cfg.effectiveFileNamePrefix + "_" + sdf.format(Date()) + "." + cfg.fileLogType
        }
        return logFileName!!
    }

    /**
     * 达到最大记录时长时回调。默认不停服，除非配置了 autoStopOnMaxTrackDuration。
     *
     * @param maxTrackDurationMinutes 配置上限（分钟）
     */
    open fun toLimitTracking(maxTrackDurationMinutes: Long) {}

    companion object {
        /** Provider 不可用。 */
        const val PROVIDER_OUT_OF_SERVICE: Int = 0

        /** Provider 暂时不可用。 */
        const val PROVIDER_TEMPORARILY_UNAVAILABLE: Int = 1

        /** Provider 可用。 */
        const val PROVIDER_AVAILABLE: Int = 2
    }
}
