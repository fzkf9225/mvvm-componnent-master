package io.coderf.arklab.demo.impl

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Context.NOTIFICATION_SERVICE
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.text.Html
import androidx.core.app.NotificationCompat
import io.coderf.arklab.common.api.AppManager
import io.coderf.arklab.core.utils.DateUtil
import io.coderf.arklab.core.utils.MathUtil
import io.coderf.arklab.demo.activity.GNSSActivity
import io.coderf.arklab.demo.activity.GNSSActivity.Companion.STOP_ACTION_REQUEST_CODE
import io.coderf.arklab.demo.api.GpsDemoSettingHelper
import io.coderf.arklab.gnss.api.GnssSessionState
import io.coderf.arklab.gnss.api.GnssSessionDelegate
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.api.GpsStarter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Demo GPS 回调：通知与配置均从 [GpsDemoSettingHelper] 读取。
 * 通知栏动态文案来自 [GnssSessionState]，不再读 Session 单例。
 */
class GnssSessionDelegateImpl(
    private val activity: GNSSActivity
) : GnssSessionDelegate() {

    private var gpsSettingConfig: GpsSettingConfig? = null

    override val config: GpsSettingConfig
        get() {
            if (gpsSettingConfig == null) {
                gpsSettingConfig = buildConfig()
            }
            return gpsSettingConfig!!
        }

    /** 从 MMKV 重新构建配置（保存设置后调用）。 */
    fun reloadFromSettings() {
        gpsSettingConfig = buildConfig()
        nfc = null
    }

    private fun buildConfig(): GpsSettingConfig {
        return GpsDemoSettingHelper.applyTo(
            GpsSettingConfig(activity.application)
                .setNotificationChannelId(activity.applicationContext.packageName + ".GPSService")
                .setNotificationChannelName("位置服务")
                .setNotificationImportance(NotificationManager.IMPORTANCE_HIGH)
                .setNotificationEnableLights(true)
                .setNotificationShowBadge(true)
        )
    }

    override fun getNotification(context: Context): Notification {
        return getNotification(context, GnssSessionState())
    }

    override fun getNotification(context: Context, sessionState: GnssSessionState): Notification {
        ensureNotificationBuilder()
        val builder = nfc!!
        val location = sessionState.lastAcceptedLocation
        if (location != null) {
            val startedAt = if (sessionState.startedAtMillis > 0L) {
                sessionState.startedAtMillis
            } else {
                System.currentTimeMillis()
            }
            val totalPatrolTime = System.currentTimeMillis() - startedAt
            val contentText = Html.fromHtml(
                "经度：<b>${MathUtil.round(location.longitude, 6)}</b>   " +
                    "纬度︰<b>${MathUtil.round(location.latitude, 6)}</b> <br/>" +
                    "已巡护里程︰<b>${MathUtil.round(sessionState.totalTravelledMeters, 2)}</b>米   " +
                    "时间︰<b>${DateUtil.formatDurationSmart(totalPatrolTime)}</b>",
                Html.FROM_HTML_MODE_LEGACY,
            )
            builder.setContentTitle("正在巡护")
            builder.setContentText(contentText)
            builder.setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(contentText)
                    .setBigContentTitle("正在巡护"),
            )
        } else {
            builder.setContentTitle(AppManager.getAppManager().getAppName(activity.applicationContext))
            builder.setContentText("开始巡护任务")
            builder.setStyle(null)
        }
        return builder.build()
    }

    override fun getLogFileName(): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
        return config.effectiveFileNamePrefix + "_" + sdf.format(Date()) + "." + config.fileLogType
    }

    /** 首次构建通知骨架（渠道、图标、点击与停止 Action）。 */
    private fun ensureNotificationBuilder() {
        if (nfc != null) return
        val manager = activity.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            config.notificationChannelId,
            config.notificationChannelName,
            NotificationManager.IMPORTANCE_HIGH,
        )
        channel.enableLights(false)
        channel.enableVibration(false)
        channel.setSound(null, null)
        channel.setShowBadge(true)
        manager.createNotificationChannel(channel)

        val clickIntent = Intent(activity, GNSSActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("from_notification", true)
        }
        val pendingClickIntent = PendingIntent.getActivity(
            activity,
            100,
            clickIntent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            },
        )
        val pendingStopIntent = PendingIntent.getService(
            activity,
            STOP_ACTION_REQUEST_CODE,
            GpsStarter.buildStopServiceIntent(activity),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            },
        )
        val appIcon = AppManager.getAppManager().getAppIcon(activity.applicationContext)
        nfc = NotificationCompat.Builder(activity.applicationContext, config.notificationChannelId)
            .setSmallIcon(appIcon)
            .setLargeIcon(BitmapFactory.decodeResource(activity.resources, appIcon))
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentTitle(AppManager.getAppManager().getAppName(activity.applicationContext))
            .setContentText("开始巡护任务")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingClickIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "结束巡护",
                pendingStopIntent,
            )
    }
}
