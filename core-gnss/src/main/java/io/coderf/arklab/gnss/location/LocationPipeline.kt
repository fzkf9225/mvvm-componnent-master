package io.coderf.arklab.gnss.location

import android.location.Location
import android.location.LocationManager
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.api.LocationFilter
import io.coderf.arklab.gnss.service.GpsService
import io.coderf.arklab.gnss.service.Session
import io.coderf.arklab.gnss.utils.CoordinateConverter
import io.coderf.arklab.gnss.utils.EsriUtil
import io.coderf.arklab.gnss.utils.LogUtil
import java.util.Locale
import kotlin.math.abs

/**
 * 定位点过滤 / 会话状态更新管道。
 *
 * 在定位回调线程同步执行，不切换 Dispatcher。副作用（通知、写盘、闹钟、分发）
 * 由 [io.coderf.arklab.gnss.service.GpsService] 根据 [Result] 执行。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:24
 * @updated 2026/12/29 15:11
 */
object LocationPipeline {

    sealed class Result {
        /** 会话未启动，Service 应 stopLogging */
        data object SessionNotStarted : Result()

        /** 已暂停，忽略本点 */
        data object Paused : Result()

        /**
         * 被过滤。
         * @param stopAndReschedule true 时 Service 应调用 stopManagerAndResetAlarm
         */
        data class Filtered(
            val reason: String,
            val stopAndReschedule: Boolean = false
        ) : Result()

        /**
         * 通过全部过滤；Session 内 WGS84 状态与 history 已更新。
         * @param output 按配置转换后的对外坐标
         */
        data class Accepted(val output: Location) : Result()
    }

    /**
     * 处理一个原始定位点（WGS84）。
     *
     * @param loc 系统回调位置
     * @param session 可变会话（回调线程写入）
     * @param config 当前配置
     */
    @JvmStatic
    fun process(loc: Location, session: Session, config: GpsSettingConfig): Result {
        if (session.isPaused) {
            LogUtil.loggerI(GpsService.TAG, "位置变化回调，但会话已暂停,将不进行推送！")
            return Result.Paused
        }
        if (!session.isStarted) {
            LogUtil.loggerI(GpsService.TAG, "调用了 onLocationChanged，但会话未启动")
            return Result.SessionNotStarted
        }

        // 被动点走单独的间隔规则，不参与最小位移/抖动过滤
        val isPassiveLocation = LocationManager.PASSIVE_PROVIDER == loc.provider ||
            (loc.extras != null && GpsSettingConfig.PASSIVE == loc.extras?.getString("provider_type"))
        val locationTimeStamp = loc.time

        // 1. 过时点
        val previous = session.previousLocationInfo
        if (config.isFilterStaleLocation &&
            previous != null &&
            loc.time <= previous.time
        ) {
            return filtered("接收到过时位置，其时间戳小于或等于前一个点，忽略")
        }

        // 2. 最小时间间隔（高功耗用 highPowerInterval，低功耗用 minTimeInterval；均按 loc.time）
        val effectiveMinInterval = if (config.isHighPowerModeEnabled) {
            config.highPowerIntervalMillis
        } else {
            config.minTimeInterval
        }
        if (!isPassiveLocation && (locationTimeStamp - session.latestTimeStamp) < effectiveMinInterval) {
            return filtered("接收到位置，但未达到最小记录时间间隔，忽略")
        }

        // 3. 被动定位间隔
        if (isPassiveLocation && config.isEnablePassive && session.previousLocationInfo != null) {
            if ((loc.time - session.latestPassiveTimeStamp) < 1000) {
                return filtered("被动定位因过滤间隔被丢弃")
            }
            session.latestPassiveTimeStamp = loc.time
        }

        // 4. 异常跳点
        val currentForJump = session.currentLocationInfo
        if (config.isFilterLargeJump && currentForJump != null) {
            val distanceTravelled = EsriUtil.calculateDistance(
                loc.latitude,
                loc.longitude,
                currentForJump.latitude,
                currentForJump.longitude
            )
            val timeDifferenceMillis = abs(loc.time - currentForJump.time)
            val timeDifferenceSeconds = timeDifferenceMillis / 1000.0
            if (timeDifferenceSeconds > 0 &&
                (distanceTravelled / timeDifferenceSeconds) > config.maxSpeedMps
            ) {
                return filtered(
                    String.format(
                        Locale.getDefault(),
                        "检测到异常跳点 - %.0f 米 / %.3f 秒 - 丢弃该点",
                        distanceTravelled,
                        timeDifferenceSeconds
                    )
                )
            }
        }

        // 5. 精度过滤；最佳精度模式下可能改用窗口内更好的点
        var workingLoc = loc
        if (config.minAccuracy > 0) {
            if (!workingLoc.hasAccuracy() || workingLoc.accuracy == 0f) {
                return filtered("接收到位置，但没有精度值，忽略")
            }
            if (config.minAccuracy < abs(workingLoc.accuracy)) {
                if (session.firstRetryTimeStamp == 0L) {
                    session.firstRetryTimeStamp = System.currentTimeMillis()
                }
                if (locationTimeStamp - session.firstRetryTimeStamp <=
                    config.retryPeriodSeconds * 1000L
                ) {
                    return filtered(
                        String.format(
                            Locale.getDefault(),
                            "精度仅为 %.1f 米，点被丢弃，继续尝试",
                            workingLoc.accuracy
                        )
                    )
                }
                if (locationTimeStamp - session.firstRetryTimeStamp >
                    config.retryPeriodSeconds * 1000L
                ) {
                    session.firstRetryTimeStamp = 0
                    return filtered(
                        String.format(
                            Locale.getDefault(),
                            "精度仅为 %.1f 米且超时，放弃",
                            workingLoc.accuracy
                        ),
                        stopAndReschedule = true
                    )
                }
                session.firstRetryTimeStamp = 0
            } else if (config.isGetBestPossibleAccuracy && !isPassiveLocation) {
                if (session.firstRetryTimeStamp == 0L) {
                    session.temporaryLocationForBestAccuracy = null
                    session.firstRetryTimeStamp = System.currentTimeMillis()
                }
                val temp = session.temporaryLocationForBestAccuracy
                if (temp == null || workingLoc.accuracy < temp.accuracy) {
                    LogUtil.loggerI(
                        GpsService.TAG,
                        String.format(
                            Locale.getDefault(),
                            "获取到新最佳点，精度为 %.1f 米",
                            workingLoc.accuracy
                        )
                    )
                    session.temporaryLocationForBestAccuracy = workingLoc
                }
                if (locationTimeStamp - session.firstRetryTimeStamp <=
                    config.retryPeriodSeconds * 1000L
                ) {
                    return filtered("等待更佳精度中，当前点暂不记录")
                }
                if (locationTimeStamp - session.firstRetryTimeStamp >
                    config.retryPeriodSeconds * 1000L
                ) {
                    val best = session.temporaryLocationForBestAccuracy
                    LogUtil.loggerI(
                        GpsService.TAG,
                        String.format(
                            Locale.getDefault(),
                            "重试超时，使用最佳点，精度为 %.1f 米",
                            best?.accuracy ?: -1f
                        )
                    )
                    if (best != null) {
                        workingLoc = best
                    }
                    session.temporaryLocationForBestAccuracy = null
                    session.firstRetryTimeStamp = 0
                }
            }
        }

        // 6. 最小距离
        if (!isPassiveLocation && config.minDistanceInterval > 0 && session.hasValidLocation()) {
            val distanceTraveled = EsriUtil.calculateDistance(
                workingLoc.latitude,
                workingLoc.longitude,
                session.getCurrentLatitude(),
                session.getCurrentLongitude()
            )
            if (config.minDistanceInterval > distanceTraveled) {
                return filtered(
                    String.format(
                        Locale.getDefault(),
                        "移动距离不足: %.1f 米，点被丢弃",
                        distanceTraveled
                    ),
                    stopAndReschedule = true
                )
            }
        }

        // 7. 静止抖动
        if (!isPassiveLocation && shouldSuppressStationaryJitter(workingLoc, locationTimeStamp, session, config)) {
            return filtered("静止抖动点已过滤", stopAndReschedule = true)
        }

        // 8. 自定义过滤器
        val rejectedBy = findRejectingFilter(workingLoc, session, config)
        if (rejectedBy != null) {
            return filtered(
                "自定义过滤器 [" + rejectedBy.getName() + "] 丢弃该点",
                stopAndReschedule = !isPassiveLocation
            )
        }

        // 通过：Session 保持 WGS84
        session.latestTimeStamp = locationTimeStamp
        session.firstRetryTimeStamp = 0
        session.currentLocationInfo = workingLoc
        session.incrementNumLegs()
        updateTotalDistance(workingLoc, session)

        // Session 内保持 WGS84；对外输出按配置转换
        val output = CoordinateConverter.convert(workingLoc, config.coordinateSystem) ?: workingLoc
        LogUtil.loggerI(
            GpsService.TAG,
            String.format(
                Locale.getDefault(),
                "位置已接受: %.6f, %.6f, 精度: %.1f米, 坐标系: %s",
                output.latitude,
                output.longitude,
                if (output.hasAccuracy()) output.accuracy else -1f,
                config.coordinateSystem.name
            )
        )
        session.addLocationToHistory(output, config.maxLocationHistorySize)
        return Result.Accepted(output)
    }

    /**
     * 过滤未通过：按 [GpsService.TAG] 打原因日志，并返回 [Result.Filtered]。
     *
     * @param reason 过滤原因，同时写入日志与 [GpsCallback.onLocationFiltered]
     * @param stopAndReschedule true 时 Service 应停 manager 并重排闹钟
     */
    private fun filtered(reason: String, stopAndReschedule: Boolean = false): Result.Filtered {
        LogUtil.loggerI(GpsService.TAG, reason)
        return Result.Filtered(reason, stopAndReschedule)
    }

    /**
     * 依次执行自定义过滤器；某个抛错时按放行，避免业务过滤器拖垮采点。
     *
     * @return 第一个拒绝该点的过滤器；全部通过则为 null
     */
    private fun findRejectingFilter(
        loc: Location,
        session: Session,
        config: GpsSettingConfig
    ): LocationFilter? {
        val filters = config.getLocationFilters()
        if (filters.isEmpty()) return null
        for (filter in filters) {
            try {
                if (!filter.accept(loc, session, config)) {
                    return filter
                }
            } catch (t: Throwable) {
                LogUtil.loggerE(
                    GpsService.TAG,
                    "自定义过滤器 [" + filter.getName() + "] 执行异常，按放行处理: " + t.message
                )
            }
        }
        return null
    }

    /** 用 WGS84 折线累加里程，并推进 previous 点。 */
    private fun updateTotalDistance(loc: Location, session: Session) {
        if (session.previousLocationInfo == null) {
            session.previousLocationInfo = loc
            return
        }
        val distance = EsriUtil.calculateDistance(
            session.getPreviousLatitude(),
            session.getPreviousLongitude(),
            loc.latitude,
            loc.longitude
        )
        session.previousLocationInfo = loc
        session.totalTravelled += distance
    }

    /**
     * 静止抖动抑制：在锚点半径内停留足够久后丢弃抖动点，离开退出阈值才恢复记录。
     *
     * @return true 表示本点应丢弃
     */
    private fun shouldSuppressStationaryJitter(
        loc: Location,
        locationTimeStamp: Long,
        session: Session,
        config: GpsSettingConfig
    ): Boolean {
        if (!config.isEnableStationaryJitterFilter) {
            session.stationaryAnchorLocation = null
            session.stationarySinceTimeStamp = 0
            session.inStationaryState = false
            return false
        }

        val anchor = session.stationaryAnchorLocation
        if (anchor == null) {
            session.stationaryAnchorLocation = loc
            session.stationarySinceTimeStamp = locationTimeStamp
            session.inStationaryState = false
            return false
        }

        val distanceFromAnchor = EsriUtil.calculateDistance(
            anchor.latitude,
            anchor.longitude,
            loc.latitude,
            loc.longitude
        )
        val stationaryRadius = config.stationaryRadiusMeters
        val minMoveToExit = config.stationaryMinMoveMeters
        val stationaryMinDurationMillis = config.stationaryMinDurationSeconds * 1000L

        if (distanceFromAnchor <= stationaryRadius) {
            if (session.stationarySinceTimeStamp == 0L) {
                session.stationarySinceTimeStamp = locationTimeStamp
                return false
            }
            val stillDuration = locationTimeStamp - session.stationarySinceTimeStamp
            if (stillDuration >= stationaryMinDurationMillis) {
                if (!session.inStationaryState) {
                    session.inStationaryState = true
                    LogUtil.loggerI(
                        GpsService.TAG,
                        String.format(
                            Locale.getDefault(),
                            "进入静止抖动抑制状态：半径 %.1f 米，静止时长 %d 秒",
                            stationaryRadius,
                            config.stationaryMinDurationSeconds
                        )
                    )
                    return false
                }
                LogUtil.loggerI(
                    GpsService.TAG,
                    String.format(
                        Locale.getDefault(),
                        "静止抖动点已过滤，距锚点 %.1f 米",
                        distanceFromAnchor
                    )
                )
                return true
            }
            return false
        }

        if (session.inStationaryState && distanceFromAnchor < minMoveToExit) {
            LogUtil.loggerI(
                GpsService.TAG,
                String.format(
                    Locale.getDefault(),
                    "仍处于静止区附近，继续抑制：距锚点 %.1f 米（退出阈值 %.1f 米）",
                    distanceFromAnchor,
                    minMoveToExit
                )
            )
            return true
        }

        session.stationaryAnchorLocation = loc
        session.stationarySinceTimeStamp = locationTimeStamp
        if (session.inStationaryState) {
            LogUtil.loggerI(
                GpsService.TAG,
                String.format(
                    Locale.getDefault(),
                    "检测到有效移动，退出静止抖动抑制：距旧锚点 %.1f 米",
                    distanceFromAnchor
                )
            )
        }
        session.inStationaryState = false
        return false
    }
}
