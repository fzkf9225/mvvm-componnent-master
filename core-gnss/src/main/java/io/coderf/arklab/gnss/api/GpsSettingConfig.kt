package io.coderf.arklab.gnss.api

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.location.Location
import androidx.core.app.NotificationCompat
import io.coderf.arklab.gnss.track.Files
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

/**
 * GPS 配置。提供默认值，支持链式修改。
 *
 * 进程级 [getInstance] 仅用于 Application 初始化、缺省弹窗文案和文件目录；
 * 会话过滤 / 间隔必须使用本次 [GnssSessionDelegate.getConfig]。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2026/4/16 14:21
 * @updated 2026/12/30 18:50
 */
class GpsSettingConfig @JvmOverloads constructor(
    /** 用于解析轨迹存储目录的 Application，可在 [init] 中补齐。 */
    var application: Application? = null,
) {

    /** 是否使用 GPS 卫星定位 */
    var isEnableGps: Boolean = true
        private set

    /** 是否使用网络定位（基站/WiFi） */
    var isEnableNetwork: Boolean = true
        private set

    /** 是否使用被动定位 */
    var isEnablePassive: Boolean = false
        private set

    /**
     * 是否使用系统 Fused Provider（Android 12+，非 GMS）。
     * 开启且可用时优先走 Fused，不再同时订阅 GPS/NETWORK。
     */
    var isEnableFused: Boolean = false
        private set

    /**
     * 单次定位是否优先 getCurrentLocation（API 30+）。
     * 无结果或失败时回退持续请求路径。
     */
    var isPreferGetCurrentLocation: Boolean = false
        private set

    /** 最小定位时间间隔（毫秒），默认 1 秒 */
    var minTimeInterval: Long = 1000L
        private set

    /** 高功耗连续定位模式开关，默认 false */
    var isHighPowerModeEnabled: Boolean = false
        private set

    /** 高功耗连续定位间隔（毫秒），默认 1000ms */
    var highPowerIntervalMillis: Long = 1000L
        private set

    /** 最小距离间隔（米），0 表示不限制 */
    var minDistanceInterval: Float = 0f
        private set

    /** 最小精度要求（米），0 表示不限制 */
    var minAccuracy: Float = 0f
        private set

    /** 是否过滤速度过大的异常跳点，默认 true */
    var isFilterLargeJump: Boolean = true
        private set

    /**
     * 跳点过滤允许的最大速度（米/秒）。
     *
     * 默认 40（约 144 km/h），覆盖巡护步行/两轮/城区机动车。
     * 正常折返、静止抖动位移远小于该阈值，不会因此被丢。
     * 高速场景请用 [setMaxSpeedMps] 上调（建议不超过 100）。
     */
    var maxSpeedMps: Float = 40f
        private set

    /**
     * 跳点判定时 dt 的下限（秒），默认 0.5。
     * 避免两次回调时间几乎相同导致 maxDist 过小或除零。
     */
    var jumpMinTimeSeconds: Float = 0.5f
        private set

    /**
     * GPS 仍新鲜时丢弃 network 点，默认 true。
     *
     * 只作用于 network，不拦截 gps/fused，因此不影响静止抖动、最小位移等原过滤。
     * GPS 超过 [gpsPreferenceHoldSeconds] 未再接受新点时，network 仍可作为兜底。
     */
    var isPreferGpsOverNetwork: Boolean = true
        private set

    /**
     * 判定 GPS 仍新鲜的保持窗口（秒），默认 8。
     * 最近一次已接受 GPS/FUSED 点距今不超过该值时，network 点让路。
     */
    var gpsPreferenceHoldSeconds: Int = 8
        private set

    /**
     * 冷启动等待可用 GPS 的超时（秒），默认 0（不等待）。
     *
     * GPS 已打开且本会话尚未接受过 GPS 时，超时前忽略 network，避免把粗定位当成里程起点。
     * 超时后仍无可用 GPS，则启用 network 兜底并开始计里程。
     * `0` 表示不等待，network 可立即作为起点。仅 network、或 GPS 关闭时本项无效。
     * 轨迹质量场景请用 [GpsScene.ContinuousTrack] 或 [setGpsAcquireTimeoutSeconds] 显式开启。
     */
    var gpsAcquireTimeoutSeconds: Int = 0
        private set

    /**
     * 是否过滤 network 的「时间新、坐标为历史 GPS 回放」点，默认 true。
     * 仅检查 network，避免把 GPS 折返、原地徘徊误判为回放。
     */
    var isFilterLocationReplay: Boolean = true
        private set

    /**
     * network 点与历史 GPS 坐标匹配半径（米），默认 10m。
     * 仅当新 network 点落在该半径内且中间已走过足够路程时判为回放。
     */
    var replayMatchRadiusMeters: Float = 10f
        private set

    /**
     * 判定 network 回放所需的最小已走路程（米），默认 15m。
     * 从匹配到的历史 GPS 点到当前累计里程的增量须大于此值。
     */
    var replayMinPathMeters: Float = 15f
        private set

    /**
     * 回放检测回看窗口（秒），默认 90s。
     * 只与该窗口内已接受 GPS 点比对；窗口外旧点不参与。
     */
    var replayLookbackSeconds: Int = 90
        private set

    /**
     * 回放检测时豁免最近若干个已接受 GPS 点，默认 1。
     * 避免把仍贴着当前 GPS 的 network 点仅因靠近最近点而误判；
     * GPS 新鲜时通常已由 [isPreferGpsOverNetwork] 先行丢弃。
     */
    var replayExemptRecentCount: Int = 1
        private set

    /** 是否过滤时间倒退的点位，默认 true */
    var isFilterStaleLocation: Boolean = true
        private set

    /** 是否启用静止抖动过滤，默认 false */
    var isEnableStationaryJitterFilter: Boolean = false
        private set

    /** 判定“仍在原地”的半径阈值（米），默认 10m */
    var stationaryRadiusMeters: Float = 10f
        private set

    /** 连续静止多久后进入抖动抑制（秒），默认 60s */
    var stationaryMinDurationSeconds: Int = 60
        private set

    /** 退出静止状态的最小移动距离（米），默认 20m */
    var stationaryMinMoveMeters: Float = 20f
        private set

    private val locationFilters: MutableList<LocationFilter> = CopyOnWriteArrayList()

    /** 轨迹内存上限；默认 1000，传 0 表示不限制 */
    var maxLocationHistorySize: Int = 0
        private set

    /**
     * 启动后是否先补发 lastKnownLocation。
     * 仅用于地图首帧等 UI，不写入轨迹文件、不计入里程。
     */
    var isPreferLastKnownLocation: Boolean = false
        private set

    /** lastKnown 最大允许年龄（毫秒），默认 5 分钟 */
    var lastKnownMaxAgeMillis: Long = 5 * 60 * 1000L
        private set

    /**
     * 是否注册 GNSS 状态与 NMEA 监听。默认 false。
     */
    var isEnableGnssStatusAndNmea: Boolean = false
        private set

    /** 重试周期（秒），默认 60 秒 */
    var retryPeriodSeconds: Int = 60
        private set

    /** 是否在重试期内获取最佳精度点位，默认 false */
    var isGetBestPossibleAccuracy: Boolean = false
        private set

    /** 绝对超时时间（秒），默认 120 秒 */
    var absoluteTimeoutSeconds: Int = 120
        private set

    /** 是否仅在检测到重要运动时记录点位，默认 false */
    var isLogOnlyOnSignificantMotion: Boolean = false
        private set

    /** 通知栏标题 */
    var notificationTitle: String = "位置服务"
        private set

    /** 通知栏内容 */
    var notificationContent: String = "正在获取位置信息"
        private set

    /** 通知栏小图标资源 ID */
    var notificationSmallIconResId: Int = 0
        private set

    /** 通知栏大图标资源 ID */
    var notificationLargeIconResId: Int = 0
        private set

    /** 通知栏是否常驻，默认 true */
    var isNotificationOngoing: Boolean = true
        private set

    /** 最大记录时间，单位分钟；0 表示不限制 */
    var maxTrackDurationMinutes: Long = 0
        private set

    /**
     * 达到 [maxTrackDurationMinutes] 时是否由库内自动 stop。
     * 默认 false：仅回调 [GnssSessionDelegate.toLimitTracking]。
     */
    var isAutoStopOnMaxTrackDuration: Boolean = false
        private set

    /** 文件记录格式：csv 或 gpx */
    var fileLogType: String = "csv"
        private set

    /** 自定义文件名前缀，为空时使用默认 gps_track */
    var customFileNamePrefix: String = ""
        private set

    /** 是否启用文件记录，默认 true */
    var isFileLogEnabled: Boolean = true
        private set

    /**
     * 对外输出坐标系，默认 WGS84。
     * 过滤始终在 WGS84 上完成，通过后再转换。
     */
    var coordinateSystem: CoordinateSystem = CoordinateSystem.WGS84
        private set

    var gpsEnableDialogMessage: String = ""
        private set
    var gpsEnablePositiveText: String = ""
        private set
    var gpsEnableNegativeText: String = ""
        private set
    var foregroundPermissionDialogMessage: String = ""
        private set
    var foregroundPermissionPositiveText: String = ""
        private set
    var foregroundPermissionNegativeText: String = ""
        private set
    var backgroundPermissionDialogMessage: String = ""
        private set
    var backgroundPermissionPositiveText: String = ""
        private set
    var backgroundPermissionNegativeText: String = ""
        private set
    var backgroundPermissionNeutralText: String = ""
        private set
    var confirmDialogTextColor: Int? = null
        private set
    var confirmDialogPositiveTextColor: Int? = null
        private set
    var confirmDialogNegativeTextColor: Int? = null
        private set
    var confirmDialogNeutralTextColor: Int? = null
        private set
    var confirmDialogContentTextSizeSp: Float = 0f
        private set
    var confirmDialogPositiveTextSizeSp: Float = 0f
        private set
    var confirmDialogNegativeTextSizeSp: Float = 0f
        private set
    var confirmDialogNeutralTextSizeSp: Float = 0f
        private set

    var notificationChannelId: String = "GPSService"
        private set
    var notificationChannelName: String = "位置服务"
        private set
    var notificationImportance: Int = NotificationManager.IMPORTANCE_HIGH
        private set
    var isNotificationEnableLights: Boolean = false
        private set
    var isNotificationEnableVibration: Boolean = false
        private set
    var notificationLockscreenVisibility: Int = NotificationCompat.VISIBILITY_PUBLIC
        private set
    var isNotificationShowBadge: Boolean = true
        private set
    var notificationChannelDescription: String = "位置服务通知，用于显示定位状态和轨迹记录信息"
        private set

    /** 通知 ID */
    var notificationId: Int = 300000
        private set

    /** 是否在前台服务中持续运行，默认 true */
    var isRunInForeground: Boolean = true
        private set

    /** 绑定 Application，供文件目录解析。 */
    fun init(application: Application): GpsSettingConfig {
        this.application = application
        return this
    }

    /** 快速设置定位频率（秒）。 */
    fun setIntervalSeconds(seconds: Int): GpsSettingConfig {
        minTimeInterval = seconds * 1000L
        return this
    }

    /** 快速设置精度要求（米）。 */
    fun setAccuracyMeters(meters: Float): GpsSettingConfig {
        minAccuracy = meters
        return this
    }

    /** 设置通知栏 ID。 */
    fun setNotificationId(notificationId: Int): GpsSettingConfig {
        this.notificationId = notificationId
        return this
    }

    /** 快速设置距离间隔（米）。 */
    fun setDistanceMeters(meters: Float): GpsSettingConfig {
        minDistanceInterval = meters
        return this
    }

    /** 设置文件记录格式，仅接受 csv / gpx。 */
    fun setFileLogType(type: String): GpsSettingConfig {
        if (TYPE_CSV.equals(type) || TYPE_GPX.equals(type)) {
            fileLogType = type
        }
        return this
    }

    /** 设置自定义文件名前缀。 */
    fun setCustomFileNamePrefix(prefix: String?): GpsSettingConfig {
        customFileNamePrefix = prefix ?: ""
        return this
    }

    /** 启用/禁用文件记录。 */
    fun setFileLogEnabled(enabled: Boolean): GpsSettingConfig {
        isFileLogEnabled = enabled
        return this
    }

    /**
     * 设置输出坐标系。传 null 视为 WGS84。
     */
    fun setCoordinateSystem(coordinateSystem: CoordinateSystem?): GpsSettingConfig {
        this.coordinateSystem = coordinateSystem ?: CoordinateSystem.WGS84
        return this
    }

    /** 高精度模式（适合运动轨迹记录）。 */
    fun setHighAccuracyMode(): GpsSettingConfig {
        isEnableGps = true
        isEnableNetwork = true
        isEnablePassive = false
        isEnableFused = true
        isPreferGetCurrentLocation = true
        minTimeInterval = 1000L
        minDistanceInterval = 5f
        minAccuracy = 10f
        retryPeriodSeconds = 60
        isGetBestPossibleAccuracy = true
        absoluteTimeoutSeconds = 120
        isFilterLargeJump = true
        isEnableStationaryJitterFilter = true
        isPreferGpsOverNetwork = true
        isFilterLocationReplay = true
        gpsAcquireTimeoutSeconds = 0
        return this
    }

    /** 省电模式（适合长时间后台记录）。 */
    fun setPowerSaveMode(): GpsSettingConfig {
        isEnableGps = true
        isEnableNetwork = true
        isEnablePassive = true
        isEnableFused = true
        isPreferGetCurrentLocation = false
        minTimeInterval = 30000L
        minDistanceInterval = 50f
        minAccuracy = 50f
        retryPeriodSeconds = 30
        isGetBestPossibleAccuracy = false
        absoluteTimeoutSeconds = 60
        isFilterLargeJump = true
        isEnableStationaryJitterFilter = true
        isPreferGpsOverNetwork = true
        isFilterLocationReplay = true
        gpsAcquireTimeoutSeconds = 0
        return this
    }

    /** 仅 GPS 模式（适合野外无网络环境）。 */
    fun setGpsOnlyMode(): GpsSettingConfig {
        isEnableGps = true
        isEnableNetwork = false
        isEnablePassive = false
        isEnableFused = false
        isPreferGetCurrentLocation = false
        minTimeInterval = 2000L
        minDistanceInterval = 0f
        minAccuracy = 15f
        isEnableStationaryJitterFilter = false
        isPreferGpsOverNetwork = true
        isFilterLocationReplay = false
        gpsAcquireTimeoutSeconds = 0
        return this
    }

    /**
     * 轨迹质量增强预设。以 GNSS 为主、可 network 兜底，收紧精度/位移与静止抖动过滤。
     * 含冷启动等 GPS（15s）与 network 回放过滤，适合巡护类持续轨迹。
     * 持续采点关闭「窗口内择优」，避免把 1 秒轨迹拖成整段重试周期才吐一点。
     */
    fun setTrackingQualityMode(): GpsSettingConfig {
        isEnableGps = true
        isEnableNetwork = true
        isEnablePassive = false
        isEnableFused = false
        isPreferGetCurrentLocation = false
        minTimeInterval = 1000L
        minDistanceInterval = 5f
        minAccuracy = 15f
        retryPeriodSeconds = 60
        isGetBestPossibleAccuracy = false
        absoluteTimeoutSeconds = 120
        isFilterLargeJump = true
        isEnableStationaryJitterFilter = true
        isPreferGpsOverNetwork = true
        gpsPreferenceHoldSeconds = 8
        isFilterLocationReplay = true
        gpsAcquireTimeoutSeconds = 15
        return this
    }

    fun setEnableGps(enableGps: Boolean): GpsSettingConfig {
        isEnableGps = enableGps
        return this
    }

    fun setEnableNetwork(enableNetwork: Boolean): GpsSettingConfig {
        isEnableNetwork = enableNetwork
        return this
    }

    fun setEnablePassive(enablePassive: Boolean): GpsSettingConfig {
        isEnablePassive = enablePassive
        return this
    }

    /** 启用系统 Fused 定位源（Android 12+）。低版本忽略该开关。 */
    fun setEnableFused(enableFused: Boolean): GpsSettingConfig {
        isEnableFused = enableFused
        return this
    }

    /** 单次定位优先 getCurrentLocation（API 30+），失败回退持续请求。 */
    fun setPreferGetCurrentLocation(preferGetCurrentLocation: Boolean): GpsSettingConfig {
        isPreferGetCurrentLocation = preferGetCurrentLocation
        return this
    }

    fun setMinTimeInterval(minTimeIntervalMillis: Long): GpsSettingConfig {
        minTimeInterval = minTimeIntervalMillis
        return this
    }

    fun setHighPowerModeEnabled(highPowerModeEnabled: Boolean): GpsSettingConfig {
        isHighPowerModeEnabled = highPowerModeEnabled
        return this
    }

    fun setHighPowerIntervalMillis(highPowerIntervalMillis: Long): GpsSettingConfig {
        this.highPowerIntervalMillis = if (highPowerIntervalMillis < 200L) 200L else highPowerIntervalMillis
        return this
    }

    /**
     * 设置高功耗连续定位模式。
     *
     * @param enabled 是否启用
     * @param intervalMillis 连续定位间隔（毫秒）
     */
    @JvmOverloads
    fun setHighPowerMode(enabled: Boolean, intervalMillis: Long = 1000L): GpsSettingConfig {
        isHighPowerModeEnabled = enabled
        setHighPowerIntervalMillis(intervalMillis)
        return this
    }

    fun setMinDistanceInterval(minDistanceIntervalMeters: Float): GpsSettingConfig {
        minDistanceInterval = minDistanceIntervalMeters
        return this
    }

    fun setMinAccuracy(minAccuracyMeters: Float): GpsSettingConfig {
        minAccuracy = minAccuracyMeters
        return this
    }

    fun setFilterLargeJump(filterLargeJump: Boolean): GpsSettingConfig {
        isFilterLargeJump = filterLargeJump
        return this
    }

    /**
     * 设置跳点过滤最大速度（m/s）。
     * 下限 1；上限不强制截断，但巡护场景建议 ≤100（360 km/h）。
     */
    fun setMaxSpeedMps(maxSpeedMps: Float): GpsSettingConfig {
        this.maxSpeedMps = maxOf(1f, maxSpeedMps)
        return this
    }

    /** 跳点判定 dt 下限（秒），至少 0.1。 */
    fun setJumpMinTimeSeconds(jumpMinTimeSeconds: Float): GpsSettingConfig {
        this.jumpMinTimeSeconds = maxOf(0.1f, jumpMinTimeSeconds)
        return this
    }

    /** GPS 新鲜时是否丢弃 network 点。 */
    fun setPreferGpsOverNetwork(preferGpsOverNetwork: Boolean): GpsSettingConfig {
        isPreferGpsOverNetwork = preferGpsOverNetwork
        return this
    }

    /**
     * 设置 GPS 优先保持窗口。
     *
     * @param gpsPreferenceHoldSeconds 秒，至少 1
     */
    fun setGpsPreferenceHoldSeconds(gpsPreferenceHoldSeconds: Int): GpsSettingConfig {
        this.gpsPreferenceHoldSeconds = maxOf(1, gpsPreferenceHoldSeconds)
        return this
    }

    /**
     * 设置冷启动等待 GPS 的超时。
     *
     * @param gpsAcquireTimeoutSeconds 秒；`0` 表示不等待，立即允许 network 兜底
     */
    fun setGpsAcquireTimeoutSeconds(gpsAcquireTimeoutSeconds: Int): GpsSettingConfig {
        this.gpsAcquireTimeoutSeconds = maxOf(0, gpsAcquireTimeoutSeconds)
        return this
    }

    /** 是否过滤 network 历史坐标回放；不影响 GPS 点。 */
    fun setFilterLocationReplay(filterLocationReplay: Boolean): GpsSettingConfig {
        isFilterLocationReplay = filterLocationReplay
        return this
    }

    /** network 回放匹配半径（米），至少 0.5。 */
    fun setReplayMatchRadiusMeters(replayMatchRadiusMeters: Float): GpsSettingConfig {
        this.replayMatchRadiusMeters = maxOf(0.5f, replayMatchRadiusMeters)
        return this
    }

    /** 判定 network 回放的最小已走路程（米）。 */
    fun setReplayMinPathMeters(replayMinPathMeters: Float): GpsSettingConfig {
        this.replayMinPathMeters = maxOf(0f, replayMinPathMeters)
        return this
    }

    /** network 回放回看窗口（秒），至少 10。 */
    fun setReplayLookbackSeconds(replayLookbackSeconds: Int): GpsSettingConfig {
        this.replayLookbackSeconds = maxOf(10, replayLookbackSeconds)
        return this
    }

    /** 回放检测豁免的最近 GPS 点数。 */
    fun setReplayExemptRecentCount(replayExemptRecentCount: Int): GpsSettingConfig {
        this.replayExemptRecentCount = maxOf(0, replayExemptRecentCount)
        return this
    }

    fun setFilterStaleLocation(filterStaleLocation: Boolean): GpsSettingConfig {
        isFilterStaleLocation = filterStaleLocation
        return this
    }

    fun setEnableStationaryJitterFilter(enableStationaryJitterFilter: Boolean): GpsSettingConfig {
        isEnableStationaryJitterFilter = enableStationaryJitterFilter
        return this
    }

    fun setStationaryRadiusMeters(stationaryRadiusMeters: Float): GpsSettingConfig {
        this.stationaryRadiusMeters = maxOf(0f, stationaryRadiusMeters)
        return this
    }

    fun setStationaryMinDurationSeconds(stationaryMinDurationSeconds: Int): GpsSettingConfig {
        this.stationaryMinDurationSeconds = maxOf(0, stationaryMinDurationSeconds)
        return this
    }

    fun setStationaryMinMoveMeters(stationaryMinMoveMeters: Float): GpsSettingConfig {
        this.stationaryMinMoveMeters = maxOf(0f, stationaryMinMoveMeters)
        return this
    }

    /** 当前已配置的自定义过滤器，按执行顺序返回只读视图。 */
    fun getLocationFilters(): List<LocationFilter> = locationFilters.toList()

    /** 追加一个自定义过滤器；重复添加同一实例会被忽略。 */
    fun addLocationFilter(filter: LocationFilter?): GpsSettingConfig {
        if (filter != null && !locationFilters.contains(filter)) {
            locationFilters.add(filter)
        }
        return this
    }

    /** 整体替换自定义过滤器列表，传 null 或空列表等于清空。 */
    fun setLocationFilters(filters: List<LocationFilter>?): GpsSettingConfig {
        locationFilters.clear()
        filters?.forEach { addLocationFilter(it) }
        return this
    }

    fun removeLocationFilter(filter: LocationFilter?): GpsSettingConfig {
        locationFilters.remove(filter)
        return this
    }

    fun clearLocationFilters(): GpsSettingConfig {
        locationFilters.clear()
        return this
    }

    /** 限制 Session 内存轨迹点数。0 表示不限制。 */
    fun setMaxLocationHistorySize(maxLocationHistorySize: Int): GpsSettingConfig {
        this.maxLocationHistorySize = maxOf(0, maxLocationHistorySize)
        return this
    }

    /**
     * 启动定位后补发新鲜 lastKnownLocation。
     * 不会写入文件或触发 onLocationAccepted。
     */
    fun setPreferLastKnownLocation(preferLastKnownLocation: Boolean): GpsSettingConfig {
        isPreferLastKnownLocation = preferLastKnownLocation
        return this
    }

    fun setLastKnownMaxAgeMillis(lastKnownMaxAgeMillis: Long): GpsSettingConfig {
        this.lastKnownMaxAgeMillis = maxOf(0L, lastKnownMaxAgeMillis)
        return this
    }

    /** 注册 GNSS 状态 / NMEA，使 extras 中的卫星数、HDOP 等真正有值。 */
    fun setEnableGnssStatusAndNmea(enableGnssStatusAndNmea: Boolean): GpsSettingConfig {
        isEnableGnssStatusAndNmea = enableGnssStatusAndNmea
        return this
    }

    fun setRetryPeriodSeconds(retryPeriodSeconds: Int): GpsSettingConfig {
        this.retryPeriodSeconds = retryPeriodSeconds
        return this
    }

    fun setGetBestPossibleAccuracy(getBestPossibleAccuracy: Boolean): GpsSettingConfig {
        isGetBestPossibleAccuracy = getBestPossibleAccuracy
        return this
    }

    fun setAbsoluteTimeoutSeconds(absoluteTimeoutSeconds: Int): GpsSettingConfig {
        this.absoluteTimeoutSeconds = absoluteTimeoutSeconds
        return this
    }

    fun setLogOnlyOnSignificantMotion(logOnlyOnSignificantMotion: Boolean): GpsSettingConfig {
        isLogOnlyOnSignificantMotion = logOnlyOnSignificantMotion
        return this
    }

    fun setNotificationTitle(notificationTitle: String): GpsSettingConfig {
        this.notificationTitle = notificationTitle
        return this
    }

    fun setNotificationContent(notificationContent: String): GpsSettingConfig {
        this.notificationContent = notificationContent
        return this
    }

    fun setNotificationSmallIconResId(notificationSmallIconResId: Int): GpsSettingConfig {
        this.notificationSmallIconResId = notificationSmallIconResId
        return this
    }

    fun setNotificationLargeIconResId(notificationLargeIconResId: Int): GpsSettingConfig {
        this.notificationLargeIconResId = notificationLargeIconResId
        return this
    }

    fun setNotificationOngoing(notificationOngoing: Boolean): GpsSettingConfig {
        isNotificationOngoing = notificationOngoing
        return this
    }

    fun setMaxTrackDurationMinutes(maxTrackDurationMinutes: Long): GpsSettingConfig {
        this.maxTrackDurationMinutes = maxTrackDurationMinutes
        return this
    }

    /**
     * @param autoStopOnMaxTrackDuration true 时达到最大记录时长后库内自动停服
     */
    fun setAutoStopOnMaxTrackDuration(autoStopOnMaxTrackDuration: Boolean): GpsSettingConfig {
        isAutoStopOnMaxTrackDuration = autoStopOnMaxTrackDuration
        return this
    }

    fun setRunInForeground(runInForeground: Boolean): GpsSettingConfig {
        isRunInForeground = runInForeground
        return this
    }

    fun setGpsEnableDialogMessage(gpsEnableDialogMessage: String?): GpsSettingConfig {
        this.gpsEnableDialogMessage = gpsEnableDialogMessage ?: ""
        return this
    }

    fun setGpsEnablePositiveText(gpsEnablePositiveText: String?): GpsSettingConfig {
        this.gpsEnablePositiveText = gpsEnablePositiveText ?: ""
        return this
    }

    fun setGpsEnableNegativeText(gpsEnableNegativeText: String?): GpsSettingConfig {
        this.gpsEnableNegativeText = gpsEnableNegativeText ?: ""
        return this
    }

    fun setForegroundPermissionDialogMessage(foregroundPermissionDialogMessage: String?): GpsSettingConfig {
        this.foregroundPermissionDialogMessage = foregroundPermissionDialogMessage ?: ""
        return this
    }

    fun setForegroundPermissionPositiveText(foregroundPermissionPositiveText: String?): GpsSettingConfig {
        this.foregroundPermissionPositiveText = foregroundPermissionPositiveText ?: ""
        return this
    }

    fun setForegroundPermissionNegativeText(foregroundPermissionNegativeText: String?): GpsSettingConfig {
        this.foregroundPermissionNegativeText = foregroundPermissionNegativeText ?: ""
        return this
    }

    fun setBackgroundPermissionDialogMessage(backgroundPermissionDialogMessage: String?): GpsSettingConfig {
        this.backgroundPermissionDialogMessage = backgroundPermissionDialogMessage ?: ""
        return this
    }

    fun setBackgroundPermissionPositiveText(backgroundPermissionPositiveText: String?): GpsSettingConfig {
        this.backgroundPermissionPositiveText = backgroundPermissionPositiveText ?: ""
        return this
    }

    fun setBackgroundPermissionNegativeText(backgroundPermissionNegativeText: String?): GpsSettingConfig {
        this.backgroundPermissionNegativeText = backgroundPermissionNegativeText ?: ""
        return this
    }

    fun setBackgroundPermissionNeutralText(backgroundPermissionNeutralText: String?): GpsSettingConfig {
        this.backgroundPermissionNeutralText = backgroundPermissionNeutralText ?: ""
        return this
    }

    fun setConfirmDialogTextColor(confirmDialogTextColor: Int?): GpsSettingConfig {
        this.confirmDialogTextColor = confirmDialogTextColor
        return this
    }

    fun setConfirmDialogPositiveTextColor(confirmDialogPositiveTextColor: Int?): GpsSettingConfig {
        this.confirmDialogPositiveTextColor = confirmDialogPositiveTextColor
        return this
    }

    fun setConfirmDialogNegativeTextColor(confirmDialogNegativeTextColor: Int?): GpsSettingConfig {
        this.confirmDialogNegativeTextColor = confirmDialogNegativeTextColor
        return this
    }

    fun setConfirmDialogNeutralTextColor(confirmDialogNeutralTextColor: Int?): GpsSettingConfig {
        this.confirmDialogNeutralTextColor = confirmDialogNeutralTextColor
        return this
    }

    fun setConfirmDialogContentTextSizeSp(confirmDialogContentTextSizeSp: Float): GpsSettingConfig {
        this.confirmDialogContentTextSizeSp = confirmDialogContentTextSizeSp
        return this
    }

    fun setConfirmDialogPositiveTextSizeSp(confirmDialogPositiveTextSizeSp: Float): GpsSettingConfig {
        this.confirmDialogPositiveTextSizeSp = confirmDialogPositiveTextSizeSp
        return this
    }

    fun setConfirmDialogNegativeTextSizeSp(confirmDialogNegativeTextSizeSp: Float): GpsSettingConfig {
        this.confirmDialogNegativeTextSizeSp = confirmDialogNegativeTextSizeSp
        return this
    }

    fun setConfirmDialogNeutralTextSizeSp(confirmDialogNeutralTextSizeSp: Float): GpsSettingConfig {
        this.confirmDialogNeutralTextSizeSp = confirmDialogNeutralTextSizeSp
        return this
    }

    /** 有效文件名前缀；未设置时返回 gps_track。 */
    val effectiveFileNamePrefix: String
        get() = if (customFileNamePrefix.isNotEmpty()) customFileNamePrefix else "gps_track"

    /** 获取所有日志文件列表。 */
    fun getAllLogFiles(): List<File> {
        val app = application ?: return emptyList()
        val folder = Files.storageFolder(app)
        val files = folder.listFiles { _, name -> name.endsWith(".csv") || name.endsWith(".gpx") }
        return files?.toList() ?: emptyList()
    }

    /** 读取 CSV 文件并返回位置列表。 */
    fun parseCsvFile(csvFile: File): List<Location> {
        val locations = ArrayList<Location>()
        try {
            BufferedReader(FileReader(csvFile)).use { reader ->
                var isFirstLine = true
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val current = line ?: continue
                    if (current.startsWith("#") || isFirstLine) {
                        isFirstLine = false
                        continue
                    }
                    val parts = current.split(",")
                    if (parts.size >= 3) {
                        val loc = Location("FILE")
                        try {
                            loc.time = parseTimeString(parts[0])
                            loc.latitude = parts[1].toDouble()
                            loc.longitude = parts[2].toDouble()
                            if (parts.size > 3) loc.altitude = parts[3].toDouble()
                            if (parts.size > 4) loc.accuracy = parts[4].toFloat()
                            if (parts.size > 5) loc.speed = parts[5].toFloat()
                            if (parts.size > 6) loc.bearing = parts[6].toFloat()
                            locations.add(loc)
                        } catch (_: NumberFormatException) {
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return locations
    }

    private fun parseTimeString(timeStr: String): Long {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
            sdf.parse(timeStr)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    fun setNotificationChannelId(notificationChannelId: String): GpsSettingConfig {
        this.notificationChannelId = notificationChannelId
        return this
    }

    fun setNotificationChannelName(notificationChannelName: String): GpsSettingConfig {
        this.notificationChannelName = notificationChannelName
        return this
    }

    fun setNotificationImportance(notificationImportance: Int): GpsSettingConfig {
        this.notificationImportance = notificationImportance
        return this
    }

    fun setNotificationEnableLights(notificationEnableLights: Boolean): GpsSettingConfig {
        isNotificationEnableLights = notificationEnableLights
        return this
    }

    fun setNotificationEnableVibration(notificationEnableVibration: Boolean): GpsSettingConfig {
        isNotificationEnableVibration = notificationEnableVibration
        return this
    }

    fun setNotificationLockscreenVisibility(notificationLockscreenVisibility: Int): GpsSettingConfig {
        this.notificationLockscreenVisibility = notificationLockscreenVisibility
        return this
    }

    fun setNotificationShowBadge(notificationShowBadge: Boolean): GpsSettingConfig {
        isNotificationShowBadge = notificationShowBadge
        return this
    }

    fun setNotificationChannelDescription(notificationChannelDescription: String): GpsSettingConfig {
        this.notificationChannelDescription = notificationChannelDescription
        return this
    }

    /** 创建通知通道（应在 Application 或 Service 中调用）。 */
    fun createNotificationChannel(manager: NotificationManager) {
        val channel = NotificationChannel(
            notificationChannelId,
            notificationChannelName,
            notificationImportance,
        )
        channel.enableLights(isNotificationEnableLights)
        channel.enableVibration(isNotificationEnableVibration)
        channel.setSound(null, null)
        channel.setShowBadge(isNotificationShowBadge)
        channel.lockscreenVisibility = notificationLockscreenVisibility
        channel.description = notificationChannelDescription
        manager.createNotificationChannel(channel)
    }


    /**
     * 按场景生成一份独立配置（不改写 [getInstance]）。
     * 业务可再链式覆盖个别项；全量自定义仍可直接 [GpsSettingConfig] 构造。
     */
    fun applyScene(scene: GpsScene): GpsSettingConfig {
        when (scene) {
            GpsScene.OnceCoarse -> {
                isEnableGps = true
                isEnableNetwork = true
                isEnablePassive = false
                isEnableFused = true
                isPreferGetCurrentLocation = true
                minTimeInterval = 1000L
                minDistanceInterval = 0f
                minAccuracy = 100f
                isFilterLargeJump = false
                isFilterStaleLocation = true
                isEnableStationaryJitterFilter = false
                isPreferGpsOverNetwork = false
                isFilterLocationReplay = false
                gpsAcquireTimeoutSeconds = 0
                isFileLogEnabled = false
            }
            GpsScene.OncePrecise -> {
                setHighAccuracyMode()
                minAccuracy = 20f
                isPreferGetCurrentLocation = true
                isFileLogEnabled = false
                gpsAcquireTimeoutSeconds = 0
            }
            GpsScene.ContinuousTrack -> {
                setTrackingQualityMode()
                isFileLogEnabled = true
            }
            GpsScene.PowerSave -> {
                setPowerSaveMode()
            }
            GpsScene.GpsOnly -> {
                setGpsOnlyMode()
            }
        }
        return this
    }

    companion object {
        const val GET_NEXT_POINT: String = "GET_NEXT_POINT"
        const val HDOP: String = "HDOP"
        const val PDOP: String = "PDOP"
        const val VDOP: String = "VDOP"
        const val GEOIDHEIGHT: String = "GEOIDHEIGHT"
        const val AGEOFDGPSDATA: String = "AGEOFDGPSDATA"
        const val DGPSID: String = "DGPSID"
        const val PASSIVE: String = "PASSIVE"
        const val FUSED: String = "FUSED"
        const val LISTENER: String = "LISTENER"
        const val SATELLITES_FIX: String = "SATELLITES_FIX"
        const val EXTRA_ONCE: String = "once"
        const val TYPE_CSV: String = "csv"
        const val TYPE_GPX: String = "gpx"

        /** 运行时需动态申请的前台定位权限。 */
        @JvmField
        val PERMISSIONS_LOCATION: Array<String> = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )

        private val instance = GpsSettingConfig()

        /** 进程级默认配置，仅用于 Application 初始化与缺省回退。 */
        @JvmStatic
        fun getInstance(): GpsSettingConfig = instance

        /**
         * 按场景新建配置实例（不修改进程 [getInstance]）。
         *
         * @param scene 场景
         * @param application 可选，用于轨迹目录等
         */
        @JvmStatic
        @JvmOverloads
        fun forScene(scene: GpsScene, application: Application? = null): GpsSettingConfig {
            return GpsSettingConfig(application).applyScene(scene)
        }
    }
}
