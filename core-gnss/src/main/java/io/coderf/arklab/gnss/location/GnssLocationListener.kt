package io.coderf.arklab.gnss.location

import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.OnNmeaMessageListener
import android.os.Bundle
import android.os.SystemClock
import io.coderf.arklab.gnss.api.GnssSessionDelegate
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.service.GpsService
import io.coderf.arklab.gnss.utils.LogUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * GNSS 定位监听器（Kotlin）。通过 [LocationHost] 回调宿主。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 10:17
 */
open class GnssLocationListener(
    /** 状态 / NMEA / 重启回调宿主，通常为 [io.coderf.arklab.gnss.service.GnssEngine]。 */
    private val host: LocationHost,
    /** extras 中的 LISTENER 标记，如 GPS / CELL / FUSED / PASSIVE。 */
    private val listenerName: String,
    /** 非空时点位交给 Flow，不再直接调 [LocationHost.onLocationChanged]。 */
    private val onFix: ((Location) -> Unit)? = null,
) : GnssStatus.Callback(), LocationListener, OnNmeaMessageListener {

    /** 最近一次 NMEA 解析的 HDOP。 */
    @JvmField
    var latestHdop: String? = null

    /** 最近一次 NMEA 解析的 PDOP。 */
    @JvmField
    var latestPdop: String? = null

    /** 最近一次 NMEA 解析的 VDOP。 */
    @JvmField
    var latestVdop: String? = null

    /** 大地水准面高度。 */
    @JvmField
    var geoIdHeight: String? = null

    /** 差分数据龄期。 */
    @JvmField
    var ageOfDgpsData: String? = null

    /** 差分站 ID。 */
    @JvmField
    var dgpsId: String? = null

    /** 参与定位的卫星数。 */
    @JvmField
    var satellitesUsedInFix: Int = 0

    override fun onLocationChanged(loc: Location) {
        LogUtil.loggerI(GpsService.TAG, "位置变化回调: " + formatLocationForLog(loc, listenerName))
        try {
            val b = buildExtrasBundle()
            b.putInt(GpsSettingConfig.SATELLITES_FIX, satellitesUsedInFix)
            loc.extras = b
            val sink = onFix
            if (sink != null) {
                sink(loc)
            } else {
                host.onLocationChanged(loc)
            }
            latestHdop = ""
            latestPdop = ""
            latestVdop = ""
        } catch (ex: Exception) {
            LogUtil.loggerI(GpsService.TAG, "位置变化回调异常: $ex")
        }
    }

    /** 把 DOP / 卫星 / LISTENER 标记写入 Location.extras。 */
    private fun buildExtrasBundle(): Bundle {
        return Bundle().apply {
            putString(GpsSettingConfig.HDOP, latestHdop)
            putString(GpsSettingConfig.PDOP, latestPdop)
            putString(GpsSettingConfig.VDOP, latestVdop)
            putString(GpsSettingConfig.GEOIDHEIGHT, geoIdHeight)
            putString(GpsSettingConfig.AGEOFDGPSDATA, ageOfDgpsData)
            putString(GpsSettingConfig.DGPSID, dgpsId)
            putBoolean(
                GpsSettingConfig.PASSIVE,
                listenerName.equals(GpsSettingConfig.PASSIVE, ignoreCase = true),
            )
            putString(GpsSettingConfig.LISTENER, listenerName)
        }
    }

    override fun onStopped() {
        super.onStopped()
        LogUtil.loggerI(GpsService.TAG, "GNSS 定位已停止")
        host.restartGpsManagers()
    }

    override fun onProviderDisabled(provider: String) {
        LogUtil.loggerI(GpsService.TAG, "定位提供者已禁用: $provider")
        host.onProviderStatusChanged(provider, GnssSessionDelegate.PROVIDER_OUT_OF_SERVICE)
        host.restartGpsManagers()
    }

    override fun onProviderEnabled(provider: String) {
        LogUtil.loggerI(GpsService.TAG, "定位提供者已启用: $provider")
        host.onProviderStatusChanged(provider, GnssSessionDelegate.PROVIDER_AVAILABLE)
        host.restartGpsManagers()
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
        if (provider == null) return
        LogUtil.loggerI(GpsService.TAG, "定位提供者状态变化: $provider")
        host.onProviderStatusChanged(provider, status)
    }

    override fun onSatelliteStatusChanged(status: GnssStatus) {
        super.onSatelliteStatusChanged(status)
        var usedInFix = 0 // 参与本次定位的卫星数
        val maxSatellites = status.satelliteCount
        for (i in 0 until maxSatellites) {
            if (status.usedInFix(i)) usedInFix++
        }
        satellitesUsedInFix = usedInFix
        host.setSatelliteInfo(maxSatellites)
    }

    override fun onNmeaMessage(message: String, timestamp: Long) {
        LogUtil.loggerI(GpsService.TAG, "NMEA 消息:$message, 时间戳：$timestamp")
        host.onNmeaSentence(timestamp, message)
        if (message.isEmpty()) return
        val nmea = NmeaSentence(message)
        if (!nmea.isLocationSentence()) return
        // NmeaSentence 为 Kotlin 类，暴露的是 getXxx() 方法，不是 Java Bean 属性语法
        nmea.getLatestPop()?.let { latestPdop = it }
        nmea.getLatestHdop()?.let { latestHdop = it }
        nmea.getLatestVdop()?.let { latestVdop = it }
        nmea.getGeoIdHeight()?.let { geoIdHeight = it }
        nmea.getAgeOfDgpsData()?.let { ageOfDgpsData = it }
        nmea.getDgpsId()?.let { dgpsId = it }
    }

    companion object {
        /**
         * 把定位点格式化为日志字符串。
         *
         * @param loc 原始点
         * @param listenerName LISTENER 标记
         */
        @JvmStatic
        fun formatLocationForLog(loc: Location, listenerName: String): String {
            val timeText = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
                .format(Date(loc.time))
            var ageMs = -1L // 点龄；无法计算时保持 -1 不输出
            if (loc.elapsedRealtimeNanos > 0L) {
                ageMs = (SystemClock.elapsedRealtimeNanos() - loc.elapsedRealtimeNanos) / 1_000_000L
            }
            val sb = StringBuilder(192)
            sb.append("listener=").append(listenerName)
                .append(", provider=").append(loc.provider)
                .append(String.format(Locale.US, ", lat=%.6f, lon=%.6f", loc.latitude, loc.longitude))
                .append(String.format(Locale.US, ", acc=%.1fm", if (loc.hasAccuracy()) loc.accuracy else -1f))
                .append(String.format(Locale.US, ", alt=%.1fm", loc.altitude))
                .append(", time=").append(timeText)
            if (ageMs >= 0L) sb.append(", age=").append(ageMs).append("ms")
            if (loc.hasSpeed()) sb.append(String.format(Locale.US, ", speed=%.2fm/s", loc.speed))
            if (loc.hasBearing()) sb.append(String.format(Locale.US, ", bearing=%.1f°", loc.bearing))
            if (loc.hasVerticalAccuracy()) {
                sb.append(String.format(Locale.US, ", vAcc=%.1fm", loc.verticalAccuracyMeters))
            }
            return sb.toString()
        }
    }
}
