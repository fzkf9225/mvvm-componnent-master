package io.coderf.arklab.gnss.location

import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import io.coderf.arklab.gnss.service.GpsService
import io.coderf.arklab.gnss.utils.LogUtil
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * 将 [LocationManager.requestLocationUpdates] 桥接为冷 [Flow]。
 * 取消收集时在 [awaitClose] 中对称 [LocationManager.removeUpdates]。
 *
 * 业务持续会话由引擎 Scope 持有收集 Job；取消页面 collect 不会取消本 Flow。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/29 10:11
 * @updated 2026/12/29 10:38
 */
@SuppressLint("MissingPermission")
fun LocationManager.locationUpdates(
    /** 系统 Provider 名 */
    provider: String,
    /** 最小回调间隔（毫秒） */
    minTimeMs: Long,
    /** 最小位移（米） */
    minDistanceM: Float,
    /** 回调 Looper，默认主线程 */
    looper: Looper = Looper.getMainLooper(),
): Flow<Location> = callbackFlow {
    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            trySend(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }
    try {
        requestLocationUpdates(provider, minTimeMs, minDistanceM, listener, looper)
    } catch (t: Throwable) {
        close(t)
        return@callbackFlow
    }
    awaitClose {
        try {
            removeUpdates(listener)
        } catch (_: Throwable) {
        }
    }
}

/**
 * API 31+ 使用 [LocationRequest] 订阅位置。
 */
@SuppressLint("MissingPermission")
@RequiresApi(Build.VERSION_CODES.S)
fun LocationManager.locationUpdatesApi31(
    provider: String,
    request: LocationRequest,
    looper: Looper = Looper.getMainLooper(),
): Flow<Location> = callbackFlow {
    val listener = LocationListener { location -> trySend(location) }
    val executor = java.util.concurrent.Executor { command ->
        Handler(looper).post(command)
    }
    try {
        requestLocationUpdates(provider, request, executor, listener)
    } catch (t: Throwable) {
        close(t)
        return@callbackFlow
    }
    awaitClose {
        try {
            removeUpdates(listener)
        } catch (_: Throwable) {
        }
    }
}

/**
 * 使用 [GnssLocationListener] 订阅指定 Provider，保留 NMEA extras / 卫星状态 / Provider 启停回调。
 * 点位进入本 Flow，由引擎 collect 后交给 Pipeline。取消收集时注销 Location / GNSS / NMEA。
 *
 * @param provider 系统 Provider 名
 * @param intervalMillis 请求间隔
 * @param host 状态/NMEA/重启回调宿主
 * @param listenerName extras 中的 LISTENER 标记
 * @param enableGnssExtras 是否注册 GNSS Status 与 NMEA（通常仅 GPS/FUSED）
 * @param handler GNSS/NMEA 及 API 31 回调 Handler
 */
@SuppressLint("MissingPermission")
fun LocationManager.gnssProviderUpdates(
    provider: String,
    intervalMillis: Long,
    host: LocationHost,
    listenerName: String,
    enableGnssExtras: Boolean,
    handler: Handler,
): Flow<Location> = callbackFlow {
    val listener = GnssLocationListener(host, listenerName) { location ->
        trySend(location)
    }
    try {
        requestUpdatesCompat(provider, intervalMillis, listener, handler)
        if (enableGnssExtras) {
            try {
                registerGnssStatusCallback(listener, handler)
                addNmeaListener(listener, handler)
            } catch (t: Throwable) {
                LogUtil.loggerE(GpsService.TAG, "注册 GNSS/NMEA 失败: ${t.message}")
            }
        }
    } catch (t: Throwable) {
        close(t)
        return@callbackFlow
    }
    awaitClose {
        try {
            removeUpdates(listener)
        } catch (_: Throwable) {
        }
        if (enableGnssExtras) {
            try {
                unregisterGnssStatusCallback(listener)
                removeNmeaListener(listener)
            } catch (_: Throwable) {
            }
        }
    }
}

/**
 * API 31+ 走 [LocationRequest]，更低版本走 minTime 重载。
 */
@SuppressLint("MissingPermission")
private fun LocationManager.requestUpdatesCompat(
    provider: String,
    intervalMillis: Long,
    listener: LocationListener,
    handler: Handler,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val minUpdate = maxOf(200L, intervalMillis / 2)
        val request = LocationRequest.Builder(intervalMillis)
            .setMinUpdateIntervalMillis(minUpdate)
            .setMinUpdateDistanceMeters(0f)
            .setMaxUpdateDelayMillis(0L)
            .setQuality(qualityFor(provider))
            .build()
        val executor = java.util.concurrent.Executor { command -> handler.post(command) }
        requestLocationUpdates(provider, request, executor, listener)
    } else {
        requestLocationUpdates(provider, intervalMillis, 0f, listener)
    }
}

/** GPS/FUSED 用高精度，NETWORK 用均衡功耗。 */
private fun qualityFor(provider: String): Int {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0
    return when (provider) {
        LocationManager.NETWORK_PROVIDER -> LocationRequest.QUALITY_BALANCED_POWER_ACCURACY
        LocationManager.GPS_PROVIDER, LocationManager.FUSED_PROVIDER ->
            LocationRequest.QUALITY_HIGH_ACCURACY
        else -> LocationRequest.QUALITY_BALANCED_POWER_ACCURACY
    }
}
