package io.coderf.arklab.gnss.service

import android.location.Location
import java.util.ArrayDeque

/**
 * 单次定位会话运行态（非进程单例）。由 [GnssEngine] 持有。
 *
 * 线程约定：定位回调线程写点/里程/history；主线程写 started/paused/单次模式。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:12
 */
class Session {

    /** 上一个用于累计里程的 Accepted 点（WGS84）。 */
    var previousLocationInfo: Location? = null

    /** 当前 Accepted 点（WGS84）；对外坐标见 Hub 中的 lastAccepted。 */
    var currentLocationInfo: Location? = null

    /** 精度重试窗口内暂时保留的最佳点。 */
    var temporaryLocationForBestAccuracy: Location? = null

    /** 静止抖动过滤的锚点。 */
    var stationaryAnchorLocation: Location? = null

    /** Accepted 点历史，上限由配置 maxLocationHistorySize 控制。 */
    private val locationHistory: MutableList<Location> = ArrayList()

    /**
     * 最近已接受 GPS/FUSED 点的 WGS84 快照，专供 network 回放检测。
     * 与 [locationHistory] 的对外坐标系无关。
     */
    private val recentAcceptedWgs84: ArrayDeque<AcceptedWgs84Snapshot> = ArrayDeque()

    /**
     * 已接受 GPS 点快照。
     *
     * @property latitude WGS84 纬度
     * @property longitude WGS84 经度
     * @property timeMillis 该点 loc.time
     * @property travelledMeters 接受该点后的累计里程（米）
     */
    data class AcceptedWgs84Snapshot(
        val latitude: Double,
        val longitude: Double,
        val timeMillis: Long,
        val travelledMeters: Double,
    )

    /** 最近一次已接受 GPS/FUSED 点的 loc.time；0 表示本会话尚未接受过 GPS。 */
    var lastGpsAcceptedTimeMillis: Long = 0

    /** 单次模式：首个 Accepted 点后引擎请求停服。 */
    var isSinglePointMode: Boolean = false

    /** 会话是否已 start；置 true 时刷新 [startTimeStamp]。 */
    var isStarted: Boolean = false
        set(value) {
            field = value
            if (value) {
                startTimeStamp = System.currentTimeMillis()
            }
        }

    /** 暂停点分发与写盘。 */
    var isPaused: Boolean = false

    /** 当前是否走 GPS/FUSED 源。 */
    var isUsingGps: Boolean = false

    /** 是否正在等待下一次定位回调。 */
    var isWaitingForLocation: Boolean = false

    /** 是否已写入轨迹标注。 */
    var isAnnotationMarked: Boolean = false

    /** 是否已绑定到服务（历史字段，5.0 由 Starter 绑定状态表达）。 */
    var isBoundToService: Boolean = false

    /** 下一写入点是否开启新轨迹段。 */
    var addNewTrackSegment: Boolean = false

    /** 定位服务当前不可用。 */
    var locationServiceUnavailable: Boolean = false

    /** 网络定位 Provider 当前是否开启。 */
    var isTowerEnabled: Boolean = false

    /** GPS Provider 当前是否开启。 */
    var isGpsEnabled: Boolean = false

    /** 会话启动时刻（epoch millis）。 */
    var startTimeStamp: Long = System.currentTimeMillis()

    /** 最近一次 Accepted 点的 loc.time。 */
    var latestTimeStamp: Long = 0

    /** 最近一次被接受的被动定位时间。 */
    var latestPassiveTimeStamp: Long = 0

    /** 判定用户静止的起始时刻。 */
    var userStillSinceTimeStamp: Long = 0

    /** 显著运动传感器创建时刻（历史字段）。 */
    var significantMotionSensorCreationTimeStamp: Long = 0

    /** 精度不达标开始重试的时刻；0 表示未在重试。 */
    var firstRetryTimeStamp: Long = 0

    /** 进入静止半径的时刻。 */
    var stationarySinceTimeStamp: Long = 0

    /** 本会话累计里程（米）。 */
    var totalTravelled: Double = 0.0

    /** Accepted 点个数。 */
    var numLegs: Int = 0

    /** 当前可见卫星数。 */
    var visibleSatelliteCount: Int = 0

    /** 自动上报延迟（历史字段）。 */
    var autoSendDelay: Float = 0f

    /** 是否已进入静止抖动抑制。 */
    var inStationaryState: Boolean = false

    /** 当前轨迹文件名。 */
    var currentFileName: String = ""

    /** 格式化后的轨迹文件名。 */
    var currentFormattedFileName: String = ""

    /** 轨迹描述。 */
    var description: String = ""

    /**
     * 追加历史点；超过 [maxSize] 时丢弃最旧点。
     *
     * @param location 已接受的对外坐标点
     * @param maxSize 历史上限，<=0 表示不截断
     */
    fun addLocationToHistory(location: Location?, maxSize: Int) {
        if (location == null) return
        locationHistory.add(location)
        if (maxSize > 0 && locationHistory.size > maxSize) {
            locationHistory.subList(0, locationHistory.size - maxSize).clear()
        }
    }

    /** 历史点只读副本。 */
    fun getLocationHistory(): List<Location> = ArrayList(locationHistory)

    /** 当前历史点数。 */
    fun getLocationHistorySize(): Int = locationHistory.size

    /** 清空历史点。 */
    fun clearLocationHistory() {
        locationHistory.clear()
    }

    /** 历史中最后一个点；空则为 null。 */
    fun getLastLocationFromHistory(): Location? =
        if (locationHistory.isEmpty()) null else locationHistory.last()

    /**
     * 记录一次已接受的 GPS/FUSED WGS84 快照，供 network 回放过滤回看。
     * 仅保留约 [maxKeep] 条（按条数裁剪，时间窗口在 Pipeline 侧再筛）。
     *
     * @param latitude WGS84 纬度
     * @param longitude WGS84 经度
     * @param timeMillis 该点 loc.time
     * @param travelledMeters 接受后的累计里程
     * @param maxKeep 快照条数上限
     */
    fun recordAcceptedWgs84(
        latitude: Double,
        longitude: Double,
        timeMillis: Long,
        travelledMeters: Double,
        maxKeep: Int = 256,
    ) {
        lastGpsAcceptedTimeMillis = timeMillis
        recentAcceptedWgs84.addLast(
            AcceptedWgs84Snapshot(latitude, longitude, timeMillis, travelledMeters)
        )
        while (recentAcceptedWgs84.size > maxKeep) {
            recentAcceptedWgs84.removeFirst()
        }
    }

    /** 回放检测用的只读 GPS 快照列表（从旧到新）。 */
    fun getRecentAcceptedWgs84(): List<AcceptedWgs84Snapshot> = recentAcceptedWgs84.toList()

    /** 清空 GPS 快照与最近 GPS 时间。 */
    fun clearRecentAcceptedWgs84() {
        recentAcceptedWgs84.clear()
        lastGpsAcceptedTimeMillis = 0
    }

    /** 重置会话运行态，供下次 [startSession] 复用同一实例。 */
    fun reset() {
        isSinglePointMode = false
        isStarted = false
        isUsingGps = false
        isWaitingForLocation = false
        isAnnotationMarked = false
        addNewTrackSegment = true
        locationServiceUnavailable = false
        isPaused = false
        isTowerEnabled = false
        isGpsEnabled = false
        isBoundToService = false
        totalTravelled = 0.0
        numLegs = 0
        visibleSatelliteCount = 0
        autoSendDelay = 0f
        latestTimeStamp = 0
        latestPassiveTimeStamp = 0
        userStillSinceTimeStamp = 0
        significantMotionSensorCreationTimeStamp = 0
        firstRetryTimeStamp = 0
        currentFileName = ""
        currentFormattedFileName = ""
        description = ""
        previousLocationInfo = null
        currentLocationInfo = null
        temporaryLocationForBestAccuracy = null
        stationaryAnchorLocation = null
        locationHistory.clear()
        recentAcceptedWgs84.clear()
        lastGpsAcceptedTimeMillis = 0
        stationarySinceTimeStamp = 0
        inStationaryState = false
    }

    /** 记录启动时刻并清零里程与历史，准备写入新轨迹段。 */
    fun startSession() {
        startTimeStamp = System.currentTimeMillis()
        totalTravelled = 0.0
        numLegs = 0
        addNewTrackSegment = true
        clearLocationHistory()
        clearRecentAcceptedWgs84()
    }

    /** 当前点纬度；无点为 0。 */
    fun getCurrentLatitude(): Double = currentLocationInfo?.latitude ?: 0.0

    /** 当前点经度；无点为 0。 */
    fun getCurrentLongitude(): Double = currentLocationInfo?.longitude ?: 0.0

    /** 上一点纬度；无点为 0。 */
    fun getPreviousLatitude(): Double = previousLocationInfo?.latitude ?: 0.0

    /** 上一点经度；无点为 0。 */
    fun getPreviousLongitude(): Double = previousLocationInfo?.longitude ?: 0.0

    /** 当前点存在且经纬度均非 0。 */
    fun hasValidLocation(): Boolean {
        currentLocationInfo ?: return false
        return getCurrentLatitude() != 0.0 && getCurrentLongitude() != 0.0
    }

    /** 下一写入点是否应开启新轨迹段。 */
    fun shouldAddNewTrackSegment(): Boolean = addNewTrackSegment

    /** Accepted 点数加一。 */
    fun incrementNumLegs() {
        numLegs++
    }
}
