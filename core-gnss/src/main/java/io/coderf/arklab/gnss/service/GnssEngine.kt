package io.coderf.arklab.gnss.service

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import io.coderf.arklab.gnss.api.GnssSessionDelegate
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.location.LocationHost
import io.coderf.arklab.gnss.location.LocationPipeline
import io.coderf.arklab.gnss.location.gnssProviderUpdates
import io.coderf.arklab.gnss.track.FileLoggerFactory
import io.coderf.arklab.gnss.utils.CoordinateConverter
import io.coderf.arklab.gnss.utils.LogUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.Executor
import java.util.function.Consumer
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

/**
 * 定位会话引擎：采点、过滤、写盘、热流分发。
 * [GpsService] 只负责 FGS / 通知 / Alarm；本类不感知 Service 生命周期细节。
 *
 * Provider 订阅走 [gnssProviderUpdates]，Job 取消即对称注销系统监听。
 * [scope] 取消后停止超时任务；完整 teardown 仍由 [stopSession] 显式调用（与 Alarm 语义对齐）。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/29 10:11
 * @updated 2026/12/31 15:47
 */
@SuppressLint("MissingPermission")
class GnssEngine(
    /** Application Context，用于取 LocationManager。 */
    private val appContext: Context,
    /** 引擎协程域，由 GpsService 持有；取消后停止超时与 Provider 收集。 */
    private val scope: CoroutineScope,
    /** Service 壳副作用：通知、停服、Alarm。 */
    private val hooks: Hooks,
) : LocationHost {

    /**
     * Service 壳向引擎提供的副作用钩子。
     */
    interface Hooks {
        /** 刷新业务前台通知 */
        fun showNotification()

        /** 请求完整停服（单次完成、会话未启动、可选时长上限） */
        fun onSessionShouldStop()

        /** 低功耗：停 manager 后安排下一点闹钟 */
        fun scheduleNextPointAlarm()

        /** 取消下一点闹钟 */
        fun cancelNextPointAlarm()
    }

    /** 本引擎持有的会话实例 */
    val session: Session = Session()

    /** 热流与会话摘要 */
    val locationHub: GnssLocationHub = GnssLocationHub()

    /** 本会话轨迹记录器。 */
    private val fileLogger = FileLoggerFactory()

    /** 当前业务 Callback；未注入时使用默认实现。 */
    private var sessionDelegate: GnssSessionDelegate = GnssSessionDelegate()

    /** 主线程 Handler，供 GNSS/NMEA 与 getCurrentLocation 回调。 */
    private val handler = Handler(Looper.getMainLooper())

    /** 低功耗模式下，等待下一点的绝对超时任务。 */
    private var absoluteTimeoutJob: Job? = null

    /** GPS / NETWORK / FUSED 的 callbackFlow 收集 Job。 */
    private val providerJobs = mutableListOf<Job>()

    /** PASSIVE 收集 Job。 */
    private var passiveJob: Job? = null

    /** 系统 LocationManager 缓存。 */
    private var gpsLocationManager: LocationManager? = null

    /** 单次 getCurrentLocation 的取消信号。 */
    private var currentLocationCancellation: CancellationSignal? = null

    /** 注入业务 Callback。 */
    fun setSessionDelegate(sessionDelegate: GnssSessionDelegate) {
        this.sessionDelegate = sessionDelegate
    }

    /** 当前业务 Callback。 */
    fun getSessionDelegate(): GnssSessionDelegate = sessionDelegate

    /** 暂停或恢复点分发。 */
    fun setPaused(paused: Boolean) {
        session.isPaused = paused
        locationHub.setPaused(paused)
    }

    /** 当前是否暂停。 */
    fun isPaused(): Boolean = session.isPaused

    /** 会话是否已 start。 */
    fun isLogging(): Boolean = session.isStarted

    /** 持续会话正在跑（非单次模式）。 */
    fun isContinuousLogging(): Boolean = session.isStarted && !session.isSinglePointMode

    /**
     * 启动或复用当前会话。
     *
     * @param once 是否单次模式
     */
    fun startSession(once: Boolean) {
        LogUtil.loggerI(GpsService.TAG, "-------------------开始记录位置--------------------")
        logEffectiveConfig()
        if (session.isStarted) {
            LogUtil.loggerI(GpsService.TAG, "会话已在运行，跳过重新初始化，仅确保定位管理器处于工作状态")
            if (shouldAdoptOnceMode(session.isStarted, session.isSinglePointMode, once)) {
                session.isSinglePointMode = true
            } else if (once && !session.isSinglePointMode) {
                LogUtil.loggerI(GpsService.TAG, "持续会话运行中，忽略 once 请求，避免打断当前轨迹")
            }
            hooks.showNotification()
            startPassiveManager()
            restartGpsManagers()
            return
        }
        session.reset()
        if (once) session.isSinglePointMode = true
        locationHub.markStarting(once)
        if (sessionDelegate.config.isFileLogEnabled) {
            val fileType = sessionDelegate.config.fileLogType
            val logName = sessionDelegate.getLogFileName()
            fileLogger.init(fileType, logName)
            session.currentFileName = logName
            LogUtil.loggerI(GpsService.TAG, "文件记录已启用: $fileType / $logName")
        } else {
            LogUtil.loggerI(GpsService.TAG, "文件记录已禁用")
        }
        session.isStarted = true
        locationHub.markRunning(session, once)
        try {
            sessionDelegate.onLoggingStarted()
        } catch (t: Throwable) {
            LogUtil.loggerE(GpsService.TAG, "onLoggingStarted: ${t.message}")
        }
        hooks.showNotification()
        startPassiveManager()
        startGpsManager()
    }

    /**
     * 完整 teardown：关 logger、停 manager、清 hub。不负责 stopSelf/通知栏（由 Service hooks）。
     */
    fun stopSession() {
        LogUtil.loggerI(GpsService.TAG, "-------------------停止记录位置--------------------")
        // teardown 前记下是否真正启动过，避免未 start 也回调 onLoggingStopped
        val wasStarted = session.isStarted
        locationHub.markStopping()
        fileLogger.close()
        stopAbsoluteTimer()
        session.isStarted = false
        stopGpsManager()
        stopPassiveManager()
        hooks.cancelNextPointAlarm()
        locationHub.markIdle()
        if (wasStarted) {
            try {
                sessionDelegate.onLoggingStopped()
            } catch (t: Throwable) {
                LogUtil.loggerE(GpsService.TAG, "onLoggingStopped: ${t.message}")
            }
        }
    }

    /**
     * 单次定位入口。
     *
     * 已在跑的持续会话不会被改成单次，避免打断当前轨迹。
     */
    fun logOnce() {
        if (session.isStarted) {
            if (isContinuousLogging()) {
                LogUtil.loggerI(GpsService.TAG, "持续会话运行中，忽略 logOnce，避免打断当前轨迹")
                startGpsManager()
                return
            }
            session.isSinglePointMode = true
            startGpsManager()
        } else {
            startSession(true)
        }
    }

    /** 闹钟触发：只采下一点，不重置会话文件 */
    fun requestNextPoint() {
        startGpsManager()
    }

    /** 按当前配置启动 GPS / NETWORK / FUSED 采集。 */
    fun startGpsManager() {
        if (userHasBeenStillForTooLong()) {
            LogUtil.loggerI(GpsService.TAG, "用户静止过久，跳过本次定位请求")
            stopManagerAndResetAlarm()
            return
        }
        startGpsManagerInternal()
        startAbsoluteTimer()
        emitLastKnownLocationIfEnabled()
    }

    override fun restartGpsManagers() {
        LogUtil.loggerI(GpsService.TAG, "重启定位管理器")
        stopGpsManager()
        startGpsManager()
        if (sessionDelegate.config.isHighPowerModeEnabled) {
            hooks.cancelNextPointAlarm()
        }
    }

    /**
     * 运行时高功耗开关生效：重启 Provider，并按新模式取消或保留 Alarm。
     */
    fun applyHighPowerMode() {
        if (!session.isStarted) return
        restartGpsManagers()
    }

    override fun onLocationChanged(loc: Location) {
        when (val result = LocationPipeline.process(loc, session, sessionDelegate.config)) {
            is LocationPipeline.Result.Paused -> return
            is LocationPipeline.Result.SessionNotStarted -> {
                hooks.onSessionShouldStop()
                return
            }
            is LocationPipeline.Result.Filtered -> {
                notifyLocationFiltered(loc, result.reason)
                if (result.stopAndReschedule) stopManagerAndResetAlarm()
                return
            }
            is LocationPipeline.Result.Accepted -> {
                val output = result.output
                fileLogger.write(output)
                // 先写入 sessionState，再刷通知；通知文案读 lastAcceptedLocation
                dispatchAcceptedLocation(output)
                hooks.showNotification()
                stopManagerAndResetAlarm()
                // 达到上限：先回调宿主；配置了自动停服才请求 teardown
                val maxMin = sessionDelegate.config.maxTrackDurationMinutes
                if (maxMin > 0 &&
                    System.currentTimeMillis() - session.startTimeStamp >= maxMin * 60_000L
                ) {
                    try {
                        sessionDelegate.toLimitTracking(maxMin)
                    } catch (t: Throwable) {
                        LogUtil.loggerE(GpsService.TAG, "toLimitTracking: ${t.message}")
                    }
                    locationHub.publishLimitTracking(maxMin)
                    if (sessionDelegate.config.isAutoStopOnMaxTrackDuration) {
                        LogUtil.loggerI(GpsService.TAG, "autoStopOnMaxTrackDuration → 停会话")
                        hooks.onSessionShouldStop()
                        return
                    }
                }
                if (session.isSinglePointMode) {
                    LogUtil.loggerI(GpsService.TAG, "单点模式 - 立即停止")
                    hooks.onSessionShouldStop()
                }
            }
        }
    }

    override fun onProviderStatusChanged(provider: String, status: Int) {
        try {
            sessionDelegate.onStatusChanged(provider, status)
        } catch (t: Throwable) {
            LogUtil.loggerE(GpsService.TAG, "onStatusChanged: ${t.message}")
        }
    }

    override fun setSatelliteInfo(count: Int) {
        session.visibleSatelliteCount = count
        locationHub.updateSatelliteCount(count)
    }

    override fun onNmeaSentence(timestamp: Long, nmeaSentence: String) = Unit

    /** 把 Accepted 点写入热流，并回调业务 [GnssSessionDelegate.onLocationAccepted]。 */
    private fun dispatchAcceptedLocation(loc: Location) {
        locationHub.emitAccepted(loc, session)
        try {
            sessionDelegate.onLocationAccepted(loc)
        } catch (t: Throwable) {
            LogUtil.loggerE(GpsService.TAG, "onLocationAccepted: ${t.message}")
        }
    }

    /** 回调 [GnssSessionDelegate.onLocationFiltered]；过滤原因已由 [LocationPipeline] 按 [GpsService.TAG] 打出。 */
    private fun notifyLocationFiltered(loc: Location, reason: String) {
        try {
            sessionDelegate.onLocationFiltered(loc, reason)
        } catch (t: Throwable) {
            LogUtil.loggerE(GpsService.TAG, "onLocationFiltered: ${t.message}")
        }
    }

    /** 按配置订阅 PASSIVE；取消 Job 时对称注销。 */
    private fun startPassiveManager() {
        if (!sessionDelegate.config.isEnablePassive) return
        stopPassiveManager()
        val manager = gpsLocationManager
            ?: (appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager).also {
                gpsLocationManager = it
            }
        passiveJob = scope.launch {
            manager.gnssProviderUpdates(
                provider = LocationManager.PASSIVE_PROVIDER,
                intervalMillis = 1000L,
                host = this@GnssEngine,
                listenerName = GpsSettingConfig.PASSIVE,
                enableGnssExtras = false,
                handler = handler,
            )
                .catch { t -> LogUtil.loggerE(GpsService.TAG, "passive flow: ${t.message}") }
                .collect { loc -> onLocationChanged(loc) }
        }
        LogUtil.loggerI(GpsService.TAG, "callbackFlow 已订阅: PASSIVE")
    }

    /** 取消 PASSIVE 收集。 */
    private fun stopPassiveManager() {
        passiveJob?.cancel()
        passiveJob = null
    }

    /**
     * 按配置选择 FUSED 或 GPS/NETWORK 并订阅。
     * 单次且 preferGetCurrentLocation 时优先走 [tryGetCurrentLocationForSinglePoint]。
     *
     * @param allowCurrentLocation false 时跳过 getCurrentLocation，直接挂持续订阅
     */
    private fun startGpsManagerInternal(allowCurrentLocation: Boolean = true) {
        if (gpsLocationManager == null) {
            gpsLocationManager =
                appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        }
        val manager = gpsLocationManager ?: return
        val config = sessionDelegate.config
        val intervalMillis =
            if (config.isHighPowerModeEnabled) config.highPowerIntervalMillis else 1000L
        val gpsOn = manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val netOn = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        val fusedOn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            manager.isProviderEnabled(LocationManager.FUSED_PROVIDER)
        session.isGpsEnabled = gpsOn
        session.isTowerEnabled = netOn
        val useFused =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.isEnableFused && fusedOn
        if (allowCurrentLocation &&
            session.isSinglePointMode &&
            config.isPreferGetCurrentLocation
        ) {
            if (tryGetCurrentLocationForSinglePoint()) return
        }
        cancelProviderFlows()
        var any = false // 是否至少成功订阅了一个主动 Provider
        val extras = config.isEnableGnssStatusAndNmea
        if (useFused) {
            any = startProviderFlow(
                LocationManager.FUSED_PROVIDER,
                intervalMillis,
                GpsSettingConfig.FUSED,
                extras,
            )
            session.isUsingGps = any
        } else {
            if (config.isEnableFused && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                LogUtil.loggerI(GpsService.TAG, "enableFused=true 但系统低于 Android 12，回退 GPS/NETWORK")
            }
            if (config.isEnableGps && gpsOn) {
                any = startProviderFlow(
                    LocationManager.GPS_PROVIDER,
                    intervalMillis,
                    "GPS",
                    extras,
                ) || any
                session.isUsingGps = true
            }
            if (config.isEnableNetwork && netOn) {
                any = startProviderFlow(
                    LocationManager.NETWORK_PROVIDER,
                    intervalMillis,
                    "CELL",
                    false,
                ) || any
            }
        }
        session.isWaitingForLocation = any
        if (!any) LogUtil.loggerE(GpsService.TAG, "无可用定位源")
    }

    /**
     * 订阅 Provider 冷流；取消 Job 时对称 removeUpdates / 注销 GNSS。
     */
    private fun startProviderFlow(
        provider: String,
        intervalMillis: Long,
        listenerName: String,
        enableGnssExtras: Boolean,
    ): Boolean {
        val manager = gpsLocationManager
            ?: (appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager).also {
                gpsLocationManager = it
            }
        val job = scope.launch {
            manager.gnssProviderUpdates(
                provider = provider,
                intervalMillis = intervalMillis,
                host = this@GnssEngine,
                listenerName = listenerName,
                enableGnssExtras = enableGnssExtras,
                handler = handler,
            )
                .catch { t -> LogUtil.loggerE(GpsService.TAG, "provider flow $provider: ${t.message}") }
                .collect { loc -> onLocationChanged(loc) }
        }
        providerJobs.add(job)
        LogUtil.loggerI(GpsService.TAG, "callbackFlow 已订阅: $provider / $listenerName")
        return true
    }

    /** 取消全部主动 Provider 收集，触发对称 removeUpdates。 */
    private fun cancelProviderFlows() {
        providerJobs.forEach { it.cancel() }
        providerJobs.clear()
    }

    /**
     * API 30+ 单次定位优先 [LocationManager.getCurrentLocation]。
     *
     * @return true 表示已发出请求；false 则回退持续订阅
     */
    private fun tryGetCurrentLocationForSinglePoint(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val manager = gpsLocationManager ?: return false
        val provider = resolveCurrentLocationProvider(manager) ?: return false
        cancelCurrentLocationRequest()
        currentLocationCancellation = CancellationSignal()
        val executor = Executor { cmd -> handler.post(cmd) }
        session.isWaitingForLocation = true
        return try {
            manager.getCurrentLocation(
                provider,
                currentLocationCancellation,
                executor,
                Consumer { location ->
                    currentLocationCancellation = null
                    if (location != null) {
                        val extras = location.extras ?: Bundle()
                        extras.putString(
                            GpsSettingConfig.LISTENER,
                            listenerNameForProvider(provider),
                        )
                        location.extras = extras
                        onLocationChanged(location)
                        fallbackToContinuousIfOnceStillWaiting()
                    } else {
                        LogUtil.loggerI(GpsService.TAG, "getCurrentLocation 无结果，回退持续请求")
                        startGpsManagerInternal(allowCurrentLocation = false)
                    }
                },
            )
            true
        } catch (t: Throwable) {
            LogUtil.loggerE(GpsService.TAG, "getCurrentLocation: ${t.message}")
            false
        }
    }

    /**
     * 单次 getCurrentLocation 已回调，但点被过滤或尚未 Accepted 时，改挂持续订阅。
     * 点已被接受并触发停服时会话已结束，这里直接返回。
     */
    private fun fallbackToContinuousIfOnceStillWaiting() {
        if (!shouldFallbackToContinuousUpdates(session.isStarted, session.isSinglePointMode)) {
            return
        }
        LogUtil.loggerI(GpsService.TAG, "getCurrentLocation 结果未通过过滤，回退持续请求")
        startGpsManagerInternal(allowCurrentLocation = false)
    }

    /** 为 getCurrentLocation 选择当前可用的 Provider。 */
    private fun resolveCurrentLocationProvider(manager: LocationManager): String? {
        val config = sessionDelegate.config
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            config.isEnableFused &&
            manager.isProviderEnabled(LocationManager.FUSED_PROVIDER)
        ) {
            return LocationManager.FUSED_PROVIDER
        }
        if (config.isEnableGps && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return LocationManager.GPS_PROVIDER
        }
        if (config.isEnableNetwork && manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            return LocationManager.NETWORK_PROVIDER
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            manager.isProviderEnabled(LocationManager.FUSED_PROVIDER)
        ) {
            return LocationManager.FUSED_PROVIDER
        }
        return null
    }

    /** extras 中 LISTENER 标记，与旧过滤逻辑对齐。 */
    private fun listenerNameForProvider(provider: String): String = when (provider) {
        LocationManager.NETWORK_PROVIDER -> "CELL"
        LocationManager.FUSED_PROVIDER -> GpsSettingConfig.FUSED
        LocationManager.PASSIVE_PROVIDER -> GpsSettingConfig.PASSIVE
        else -> "GPS"
    }

    /** 取消进行中的 getCurrentLocation。 */
    private fun cancelCurrentLocationRequest() {
        try {
            currentLocationCancellation?.cancel()
        } catch (_: Throwable) {
        }
        currentLocationCancellation = null
    }

    /**
     * 配置允许时补发 lastKnown，仅进展示流，不改 lastAccepted。
     * 超过 lastKnownMaxAgeMillis 则跳过。
     */
    private fun emitLastKnownLocationIfEnabled() {
        if (!sessionDelegate.config.isPreferLastKnownLocation) return
        val manager = gpsLocationManager
            ?: (appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager).also {
                gpsLocationManager = it
            }
        var last: Location? = null // 按 GPS → NETWORK → FUSED 顺序取最近已知点
        try {
            if (sessionDelegate.config.isEnableGps) {
                last = manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            }
            if (last == null && sessionDelegate.config.isEnableNetwork) {
                last = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            }
            if (last == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                last = manager.getLastKnownLocation(LocationManager.FUSED_PROVIDER)
            }
        } catch (t: Throwable) {
            LogUtil.loggerE(GpsService.TAG, "lastKnown: ${t.message}")
            return
        }
        if (last == null) return
        val maxAge = sessionDelegate.config.lastKnownMaxAgeMillis
        if (maxAge > 0 && abs(System.currentTimeMillis() - last.time) > maxAge) {
            LogUtil.loggerI(GpsService.TAG, "lastKnownLocation 过期，跳过首帧补发")
            return
        }
        val converted =
            CoordinateConverter.convert(last, sessionDelegate.config.coordinateSystem) ?: return
        locationHub.emitDisplayOnly(converted)
    }

    /** 停止主动采集与 getCurrentLocation，不取消 PASSIVE。 */
    private fun stopGpsManager() {
        cancelProviderFlows()
        cancelCurrentLocationRequest()
        session.isWaitingForLocation = false
    }

    /** 开启显著运动记录且静止超过最小间隔时，跳过本次采点。 */
    private fun userHasBeenStillForTooLong(): Boolean {
        if (!sessionDelegate.config.isLogOnlyOnSignificantMotion) return false
        return session.userStillSinceTimeStamp > 0 &&
            System.currentTimeMillis() - session.userStillSinceTimeStamp >
            sessionDelegate.config.minTimeInterval
    }

    /** 低功耗下启动绝对超时；到期放弃本轮并走 Alarm 重调度。 */
    private fun startAbsoluteTimer() {
        stopAbsoluteTimer()
        if (sessionDelegate.config.isHighPowerModeEnabled) return
        val seconds = sessionDelegate.config.absoluteTimeoutSeconds
        if (seconds < 1) return
        absoluteTimeoutJob = scope.launch {
            delay((seconds * 1000L).milliseconds)
            if (!isActive) return@launch
            if (sessionDelegate.config.isHighPowerModeEnabled) return@launch
            LogUtil.loggerI(GpsService.TAG, "绝对超时，放弃本次位置获取")
            stopManagerAndResetAlarm()
        }
    }

    /** 取消绝对超时任务。 */
    private fun stopAbsoluteTimer() {
        absoluteTimeoutJob?.cancel()
        absoluteTimeoutJob = null
    }

    /**
     * 采到点或放弃本轮后：高功耗只停超时；低功耗停 manager 并安排下一点 Alarm。
     */
    private fun stopManagerAndResetAlarm() {
        if (sessionDelegate.config.isHighPowerModeEnabled) {
            stopAbsoluteTimer()
            return
        }
        stopGpsManager()
        stopAbsoluteTimer()
        hooks.scheduleNextPointAlarm()
    }

    /** 启动时打印当前采集相关配置，失败忽略。 */
    private fun logEffectiveConfig() {
        try {
            val c = sessionDelegate.config
            LogUtil.loggerI(
                GpsService.TAG,
                "配置: gps=${c.isEnableGps} net=${c.isEnableNetwork} passive=${c.isEnablePassive} " +
                    "fused=${c.isEnableFused} highPower=${c.isHighPowerModeEnabled}",
            )
        } catch (_: Throwable) {
        }
    }

    companion object {

        /**
         * 决定本次 start 是否把会话切到单次模式。
         * 持续会话已在跑时返回 false，避免打断轨迹。
         *
         * @param sessionStarted 当前会话是否已启动
         * @param currentlyOnce 当前是否已是单次模式
         * @param requestedOnce 本次是否请求单次
         */
        @JvmStatic
        fun shouldAdoptOnceMode(
            sessionStarted: Boolean,
            currentlyOnce: Boolean,
            requestedOnce: Boolean,
        ): Boolean {
            if (!requestedOnce) return false
            if (!sessionStarted) return true
            return currentlyOnce
        }

        /**
         * 单次 getCurrentLocation 回调后，会话仍在跑则应改挂持续订阅。
         *
         * @param sessionStarted 当前会话是否仍在采集
         * @param singlePointMode 是否单次模式
         */
        @JvmStatic
        fun shouldFallbackToContinuousUpdates(
            sessionStarted: Boolean,
            singlePointMode: Boolean,
        ): Boolean = sessionStarted && singlePointMode
    }
}
