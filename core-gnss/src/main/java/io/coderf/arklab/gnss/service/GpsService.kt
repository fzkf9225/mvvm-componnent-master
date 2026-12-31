package io.coderf.arklab.gnss.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import io.coderf.arklab.gnss.api.GnssSessionDelegate
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.api.GpsStarter
import io.coderf.arklab.gnss.location.LocationHost
import io.coderf.arklab.gnss.utils.LogUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * 前台定位服务壳：FGS、通知、Alarm、进程生命周期。
 * 采点 / 过滤 / 热流由 [GnssEngine] 承担。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:11
 * @updated 2026/12/31 15:47
 */
class GpsService : Service(), LocationHost {

    companion object {
        /** 日志 TAG。 */
        @JvmField
        val TAG: String = GpsService::class.java.simpleName

        /** onCreate 阶段尚未拿到业务通知 id 时使用的临时通知 id。 */
        private const val FALLBACK_NOTIFICATION_ID = 8291

        /** 启动瞬间使用的临时通知渠道。 */
        private const val FALLBACK_CHANNEL_ID = "gps_service_fallback"

        /**
         * startForegroundService 之前由 Starter 写入的 Callback。
         * [onCreate] / 非闹钟的 [onStartCommand] 消费后清空。
         */
        @Volatile
        private var pendingGnssSessionDelegate: GnssSessionDelegate? = null

        /**
         * 在拉起服务前注入 Callback，保证首帧通知能用业务渠道。
         *
         * @param callback 业务回调；null 表示清空 pending
         */
        @JvmStatic
        fun setPendingSessionDelegate(sessionDelegate: GnssSessionDelegate?) {
            pendingGnssSessionDelegate = sessionDelegate
        }
    }

    /** 对外 Binder，供 GpsStarter 调用引擎能力。 */
    private val binder = GpsBinder()

    /** 低功耗模式下用于唤醒下一点的 AlarmManager。 */
    private var nextPointAlarmManager: AlarmManager? = null

    /** 服务协程 Job；onDestroy 时 cancel。 */
    private val serviceJob = SupervisorJob()

    /** 引擎使用的主线程协程域。 */
    private val serviceScope = CoroutineScope(serviceJob + Dispatchers.Main.immediate)

    /** 采点引擎；[onCreate] 后可用。 */
    private lateinit var engine: GnssEngine

    /** 引擎回调到本 Service 的通知 / 停服 / Alarm。 */
    private val engineHooks = object : GnssEngine.Hooks {
        override fun showNotification() {
            showBusinessNotification()
        }

        override fun onSessionShouldStop() {
            stopLogging()
        }

        override fun scheduleNextPointAlarm() {
            setAlarmForNextPoint()
        }

        override fun cancelNextPointAlarm() {
            stopAlarm()
        }
    }

    /** 引擎热流与会话摘要，供 Starter 桥接。 */
    fun getLocationHub(): GnssLocationHub = engine.locationHub

    /** 暂停或恢复点分发。 */
    fun setPaused(paused: Boolean) = engine.setPaused(paused)

    /** 当前是否暂停；引擎未初始化时为 false。 */
    fun isPaused(): Boolean = ::engine.isInitialized && engine.isPaused()

    /** 会话是否已启动（含单次）。 */
    fun isLogging(): Boolean = ::engine.isInitialized && engine.isLogging()

    /** 持续会话正在跑；单次定位中返回 false。 */
    fun isContinuousLogging(): Boolean = ::engine.isInitialized && engine.isContinuousLogging()

    /** 注入业务 Callback；会话未初始化时忽略。 */
    fun setSessionDelegate(sessionDelegate: GnssSessionDelegate) {
        if (::engine.isInitialized) {
            engine.setSessionDelegate(sessionDelegate)
        }
    }

    /** 会话运行中切换高功耗模式后，让引擎按新配置重启采集。 */
    fun applyHighPowerMode() {
        if (::engine.isInitialized) {
            engine.applyHighPowerMode()
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        engine = GnssEngine(applicationContext, serviceScope, engineHooks)
        pendingGnssSessionDelegate?.let {
            engine.setSessionDelegate(it)
            pendingGnssSessionDelegate = null
        }
        promoteToForegroundImmediately()
        nextPointAlarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
    }

    /** Android 要求 startForegroundService 后尽快 startForeground，先用 fallback 通知顶住。 */
    private fun promoteToForegroundImmediately() {
        try {
            val notification = buildFallbackNotification()
            val id = resolveForegroundNotificationId()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(id, notification)
            }
        } catch (t: Throwable) {
            LogUtil.loggerE(TAG, "fallback startForeground failed: ${t.message}")
        }
    }

    /** 优先业务通知 id，Callback 未就绪时回退临时 id。 */
    private fun resolveForegroundNotificationId(): Int {
        return try {
            engine.getSessionDelegate().config.notificationId
        } catch (_: Throwable) {
            FALLBACK_NOTIFICATION_ID
        }
    }

    /** 构建启动瞬间的前台通知；能读到业务渠道则直接走业务渠道。 */
    private fun buildFallbackNotification(): Notification {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        var channelId = FALLBACK_CHANNEL_ID
        var channelName = "定位服务启动"
        var importance = NotificationManager.IMPORTANCE_LOW
        var useBusinessChannel = false // 读到业务 channelId 后改为 true
        try {
            val config = engine.getSessionDelegate().config
            if (config.notificationChannelId.isNotEmpty()) {
                channelId = config.notificationChannelId
                channelName = config.notificationChannelName ?: "位置服务"
                importance = config.notificationImportance
                useBusinessChannel = true
            }
        } catch (_: Throwable) {
        }
        val channel = NotificationChannel(channelId, channelName, importance).apply {
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            setShowBadge(useBusinessChannel)
        }
        manager.createNotificationChannel(channel)
        if (useBusinessChannel && FALLBACK_CHANNEL_ID != channelId) {
            try {
                manager.deleteNotificationChannel(FALLBACK_CHANNEL_ID)
                manager.deleteNotificationChannel("gps_service_bootstrap")
            } catch (_: Throwable) {
            }
        }
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("正在启动定位服务")
            .setContentText("请稍候")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent != null && GpsStarter.STOP_ACTION == intent.action) {
            LogUtil.loggerI(TAG, "收到 STOP_ACTION，停止定位服务")
            stopLogging()
            return START_NOT_STICKY
        }
        val isNextPoint = intent?.getBooleanExtra(GpsSettingConfig.GET_NEXT_POINT, false) == true
        val once = intent?.getBooleanExtra(GpsSettingConfig.EXTRA_ONCE, false) == true
        if (!isNextPoint) {
            pendingGnssSessionDelegate?.let { pending ->
                pendingGnssSessionDelegate = null
                // 持续巡护中的 once 请求不得覆盖已有 Callback
                val keepExistingCallback = engine.isContinuousLogging() && once
                if (!keepExistingCallback) {
                    engine.setSessionDelegate(pending)
                }
            }
        }
        val cb = engine.getSessionDelegate()
        val notification = buildCallbackNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                cb.config.notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(cb.config.notificationId, notification)
        }
        if (isNextPoint) {
            LogUtil.loggerI(TAG, "闹钟触发 - 获取下一个定位点")
            engine.requestNextPoint()
        } else {
            engine.startSession(once)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (::engine.isInitialized) {
            engine.stopSession()
        }
        serviceJob.cancel()
        super.onDestroy()
    }

    override fun onLowMemory() {
        val i = Intent(this, GpsService::class.java).apply {
            putExtra(GpsSettingConfig.GET_NEXT_POINT, true)
        }
        val pi = PendingIntent.getService(this, 0, i, PendingIntent.FLAG_IMMUTABLE)
        nextPointAlarmManager?.cancel(pi)
        nextPointAlarmManager?.set(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + 300_000,
            pi,
        )
        super.onLowMemory()
    }

    /** 完整停服：停引擎、撤前台通知、stopSelf。 */
    fun stopLogging() {
        if (::engine.isInitialized) {
            engine.stopSession()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        removeNotification()
        stopSelf()
    }

    /** 取消业务通知；Callback 未就绪时忽略。 */
    private fun removeNotification() {
        try {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(engine.getSessionDelegate().config.notificationId)
        } catch (_: Throwable) {
        }
    }

    /** 用当前会话摘要构建业务通知，供 FGS 与点位刷新共用。 */
    private fun buildCallbackNotification(): Notification {
        val cb = engine.getSessionDelegate()
        return cb.getNotification(applicationContext, engine.locationHub.sessionState.value)
    }

    /**
     * 用当前 sessionState 刷新前台通知。
     * FGS 通知用同一 id 再次 [startForeground]，保证常驻栏跟随 sessionState 刷新。
     */
    private fun showBusinessNotification() {
        try {
            val cb = engine.getSessionDelegate()
            val notification = buildCallbackNotification()
            val id = cb.config.notificationId
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(id, notification)
            }
        } catch (t: Throwable) {
            LogUtil.loggerE(TAG, "showNotification: ${t.message}")
        }
    }

    /** 低功耗：按 minTimeInterval 安排下一点唤醒。高功耗则取消 Alarm。 */
    private fun setAlarmForNextPoint() {
        val cb = engine.getSessionDelegate()
        if (cb.config.isHighPowerModeEnabled) {
            stopAlarm()
            return
        }
        val i = Intent(this, GpsService::class.java).apply {
            putExtra(GpsSettingConfig.GET_NEXT_POINT, true)
        }
        val pi = PendingIntent.getService(
            this,
            0,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        nextPointAlarmManager?.cancel(pi)
        val trigger = SystemClock.elapsedRealtime() + cb.config.minTimeInterval
        nextPointAlarmManager?.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, trigger, pi)
        LogUtil.loggerI(TAG, "下次定位闹钟间隔 ${cb.config.minTimeInterval} ms")
    }

    /** 取消下一点闹钟。 */
    private fun stopAlarm() {
        val i = Intent(this, GpsService::class.java).apply {
            putExtra(GpsSettingConfig.GET_NEXT_POINT, true)
        }
        val pi = PendingIntent.getService(
            this,
            0,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        nextPointAlarmManager?.cancel(pi)
    }

    // LocationHost：转发给引擎（Listener 若误绑到 Service 仍可用）
    override fun onLocationChanged(loc: Location) = engine.onLocationChanged(loc)

    override fun onProviderStatusChanged(provider: String, status: Int) =
        engine.onProviderStatusChanged(provider, status)

    override fun restartGpsManagers() = engine.restartGpsManagers()

    override fun setSatelliteInfo(count: Int) = engine.setSatelliteInfo(count)

    override fun onNmeaSentence(timestamp: Long, nmeaSentence: String) =
        engine.onNmeaSentence(timestamp, nmeaSentence)

    /** 单次定位；持续会话运行中引擎会忽略，避免打断轨迹。 */
    fun logOnce() = engine.logOnce()

    /**
     * 绑定到 GpsStarter 的 Binder。
     *
     * @author fz
     * @version 1.0
     * @since 1.0
     * @created 2026/12/29 11:38
     */
    inner class GpsBinder : Binder() {
        /** 返回宿主 Service。 */
        fun getService(): GpsService = this@GpsService

        /**
         * 注入业务 Callback。
         *
         * @return 传入的 [options]，便于链式调用
         */
        fun setGpsOptions(options: GnssSessionDelegate): GnssSessionDelegate {
            engine.setSessionDelegate(options)
            return options
        }

        /** 单次定位入口。 */
        fun logOnce() = this@GpsService.logOnce()

        /** 会话是否已启动。 */
        fun isLogging(): Boolean = this@GpsService.isLogging()

        /** 持续会话是否在跑。 */
        fun isContinuousLogging(): Boolean = this@GpsService.isContinuousLogging()

        /** 当前引擎会话实例。 */
        fun session(): Session = engine.session

        /** Session 内当前 WGS84 点；无点为 null。 */
        fun getLastLocation(): Location? = engine.session.currentLocationInfo

        /** 暂停或恢复点分发。 */
        fun setPaused(paused: Boolean) = this@GpsService.setPaused(paused)

        /** 当前是否暂停。 */
        fun isPaused(): Boolean = this@GpsService.isPaused()
    }
}
