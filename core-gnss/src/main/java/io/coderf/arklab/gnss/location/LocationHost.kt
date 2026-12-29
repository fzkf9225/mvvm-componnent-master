package io.coderf.arklab.gnss.location

import android.location.Location

/**
 * 定位监听器对宿主的回调契约，避免 Listener 硬依赖 [io.coderf.arklab.gnss.service.GpsService]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 10:11
 */
interface LocationHost {
    /**
     * 系统定位回调，宿主应交给 Pipeline 过滤。
     *
     * @param loc WGS84 原始点
     */
    fun onLocationChanged(loc: Location)

    /**
     * Provider 启停或状态变化。
     *
     * @param provider 系统 Provider 名
     * @param status 状态码
     */
    fun onProviderStatusChanged(provider: String, status: Int)

    /** Provider 被禁用/恢复后重启采集。 */
    fun restartGpsManagers()

    /**
     * 刷新可见卫星数。
     *
     * @param count 当前可见卫星数量
     */
    fun setSatelliteInfo(count: Int)

    /**
     * NMEA 原文回调。
     *
     * @param timestamp 语句时间戳
     * @param nmeaSentence NMEA 原文
     */
    fun onNmeaSentence(timestamp: Long, nmeaSentence: String)
}
