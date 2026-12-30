package io.coderf.arklab.demo.api

import io.coderf.arklab.common.api.MMKVHelper
import io.coderf.arklab.gnss.api.GpsSettingConfig

/**
 * Demo 定位页可持久化配置（参考业务侧 PatrolSettingHelper 写法）。
 */
object GpsDemoSettingHelper {

    private const val HIGH_POWER_MODE_ENABLED = "gps_demo_high_power_mode"
    private const val HIGH_POWER_INTERVAL_MS = "gps_demo_high_power_interval_ms"
    private const val ENABLE_PASSIVE = "gps_demo_enable_passive"
    private const val FILE_LOG_ENABLED = "gps_demo_file_log_enabled"
    private const val FILE_NAME_PREFIX = "gps_demo_file_name_prefix"
    private const val MAX_TRACK_DURATION_MINUTES = "gps_demo_max_track_duration_minutes"
    private const val MIN_TIME_INTERVAL = "gps_demo_min_time_interval"
    private const val MIN_DISTANCE_INTERVAL = "gps_demo_min_distance_interval"
    private const val FILTER_LARGE_JUMP = "gps_demo_filter_large_jump"
    private const val MIN_ACCURACY = "gps_demo_min_accuracy"
    private const val FILTER_STALE_LOCATION = "gps_demo_filter_stale_location"
    private const val ENABLE_STATIONARY_JITTER = "gps_demo_enable_stationary_jitter"
    private const val STATIONARY_MIN_DURATION_SECONDS = "gps_demo_stationary_min_duration_seconds"
    private const val STATIONARY_MIN_MOVE_METERS = "gps_demo_stationary_min_move_meters"
    private const val STATIONARY_RADIUS_METERS = "gps_demo_stationary_radius_meters"
    private const val PREFER_GPS_OVER_NETWORK = "gps_demo_prefer_gps_over_network"
    private const val GPS_PREFERENCE_HOLD_SECONDS = "gps_demo_gps_preference_hold_seconds"
    private const val FILTER_LOCATION_REPLAY = "gps_demo_filter_location_replay"
    private const val GPS_ACQUIRE_TIMEOUT_SECONDS = "gps_demo_gps_acquire_timeout_seconds"

    const val DEFAULT_HIGH_POWER_MODE = true
    const val DEFAULT_HIGH_POWER_INTERVAL_MS = 1000L
    const val DEFAULT_ENABLE_PASSIVE = true
    const val DEFAULT_FILE_LOG_ENABLED = true
    const val DEFAULT_FILE_NAME_PREFIX = "gps_track"
    const val DEFAULT_MAX_TRACK_DURATION_MINUTES = 90L
    const val DEFAULT_MIN_TIME_INTERVAL = 2000L
    const val DEFAULT_MIN_DISTANCE_INTERVAL = 1f
    const val DEFAULT_FILTER_LARGE_JUMP = true
    const val DEFAULT_MIN_ACCURACY = 50f
    const val DEFAULT_FILTER_STALE_LOCATION = true
    const val DEFAULT_ENABLE_STATIONARY_JITTER = true
    const val DEFAULT_STATIONARY_MIN_DURATION_SECONDS = 60
    const val DEFAULT_STATIONARY_MIN_MOVE_METERS = 20f
    const val DEFAULT_STATIONARY_RADIUS_METERS = 10f
    const val DEFAULT_PREFER_GPS_OVER_NETWORK = true
    const val DEFAULT_GPS_PREFERENCE_HOLD_SECONDS = 8
    const val DEFAULT_FILTER_LOCATION_REPLAY = true
    /** 与 core-gnss 库默认一致：0=不等待；轨迹演示可在 UI 改为 15 */
    const val DEFAULT_GPS_ACQUIRE_TIMEOUT_SECONDS = 0

    private val mmkv get() = MMKVHelper.getInstance()

    fun getHighPowerModeEnabled(): Boolean =
        mmkv.getBoolean(HIGH_POWER_MODE_ENABLED, DEFAULT_HIGH_POWER_MODE) ?: DEFAULT_HIGH_POWER_MODE

    fun setHighPowerModeEnabled(enabled: Boolean) {
        mmkv.put(HIGH_POWER_MODE_ENABLED, enabled)
    }

    fun getHighPowerIntervalMs(): Long =
        mmkv.getLong(HIGH_POWER_INTERVAL_MS, DEFAULT_HIGH_POWER_INTERVAL_MS)
            ?: DEFAULT_HIGH_POWER_INTERVAL_MS

    fun setHighPowerIntervalMs(intervalMs: Long) {
        mmkv.put(HIGH_POWER_INTERVAL_MS, intervalMs.coerceAtLeast(200L))
    }

    fun getEnablePassive(): Boolean =
        mmkv.getBoolean(ENABLE_PASSIVE, DEFAULT_ENABLE_PASSIVE) ?: DEFAULT_ENABLE_PASSIVE

    fun setEnablePassive(enabled: Boolean) {
        mmkv.put(ENABLE_PASSIVE, enabled)
    }

    fun getFileLogEnabled(): Boolean =
        mmkv.getBoolean(FILE_LOG_ENABLED, DEFAULT_FILE_LOG_ENABLED) ?: DEFAULT_FILE_LOG_ENABLED

    fun setFileLogEnabled(enabled: Boolean) {
        mmkv.put(FILE_LOG_ENABLED, enabled)
    }

    fun getFileNamePrefix(): String =
        mmkv.getString(FILE_NAME_PREFIX, DEFAULT_FILE_NAME_PREFIX) ?: DEFAULT_FILE_NAME_PREFIX

    fun setFileNamePrefix(prefix: String) {
        mmkv.put(FILE_NAME_PREFIX, prefix.ifBlank { DEFAULT_FILE_NAME_PREFIX })
    }

    fun getMaxTrackDurationMinutes(): Long =
        mmkv.getLong(MAX_TRACK_DURATION_MINUTES, DEFAULT_MAX_TRACK_DURATION_MINUTES)
            ?: DEFAULT_MAX_TRACK_DURATION_MINUTES

    fun setMaxTrackDurationMinutes(minutes: Long) {
        mmkv.put(MAX_TRACK_DURATION_MINUTES, minutes.coerceAtLeast(0L))
    }

    fun getMinTimeInterval(): Long =
        mmkv.getLong(MIN_TIME_INTERVAL, DEFAULT_MIN_TIME_INTERVAL) ?: DEFAULT_MIN_TIME_INTERVAL

    fun setMinTimeInterval(intervalMs: Long) {
        mmkv.put(MIN_TIME_INTERVAL, intervalMs.coerceAtLeast(0L))
    }

    fun getMinDistanceInterval(): Float =
        mmkv.getFloat(MIN_DISTANCE_INTERVAL, DEFAULT_MIN_DISTANCE_INTERVAL)
            ?: DEFAULT_MIN_DISTANCE_INTERVAL

    fun setMinDistanceInterval(meters: Float) {
        mmkv.put(MIN_DISTANCE_INTERVAL, meters.coerceAtLeast(0f))
    }

    fun getFilterLargeJump(): Boolean =
        mmkv.getBoolean(FILTER_LARGE_JUMP, DEFAULT_FILTER_LARGE_JUMP) ?: DEFAULT_FILTER_LARGE_JUMP

    fun setFilterLargeJump(enabled: Boolean) {
        mmkv.put(FILTER_LARGE_JUMP, enabled)
    }

    fun getMinAccuracy(): Float =
        mmkv.getFloat(MIN_ACCURACY, DEFAULT_MIN_ACCURACY) ?: DEFAULT_MIN_ACCURACY

    fun setMinAccuracy(meters: Float) {
        mmkv.put(MIN_ACCURACY, meters.coerceAtLeast(0f))
    }

    fun getFilterStaleLocation(): Boolean =
        mmkv.getBoolean(FILTER_STALE_LOCATION, DEFAULT_FILTER_STALE_LOCATION)
            ?: DEFAULT_FILTER_STALE_LOCATION

    fun setFilterStaleLocation(enabled: Boolean) {
        mmkv.put(FILTER_STALE_LOCATION, enabled)
    }

    fun getEnableStationaryJitterFilter(): Boolean =
        mmkv.getBoolean(ENABLE_STATIONARY_JITTER, DEFAULT_ENABLE_STATIONARY_JITTER)
            ?: DEFAULT_ENABLE_STATIONARY_JITTER

    fun setEnableStationaryJitterFilter(enabled: Boolean) {
        mmkv.put(ENABLE_STATIONARY_JITTER, enabled)
    }

    fun getStationaryMinDurationSeconds(): Int =
        mmkv.getInt(STATIONARY_MIN_DURATION_SECONDS, DEFAULT_STATIONARY_MIN_DURATION_SECONDS)
            ?: DEFAULT_STATIONARY_MIN_DURATION_SECONDS

    fun setStationaryMinDurationSeconds(seconds: Int) {
        mmkv.put(STATIONARY_MIN_DURATION_SECONDS, seconds.coerceAtLeast(0))
    }

    fun getStationaryMinMoveMeters(): Float =
        mmkv.getFloat(STATIONARY_MIN_MOVE_METERS, DEFAULT_STATIONARY_MIN_MOVE_METERS)
            ?: DEFAULT_STATIONARY_MIN_MOVE_METERS

    fun setStationaryMinMoveMeters(meters: Float) {
        mmkv.put(STATIONARY_MIN_MOVE_METERS, meters.coerceAtLeast(0f))
    }

    fun getStationaryRadiusMeters(): Float =
        mmkv.getFloat(STATIONARY_RADIUS_METERS, DEFAULT_STATIONARY_RADIUS_METERS)
            ?: DEFAULT_STATIONARY_RADIUS_METERS

    fun setStationaryRadiusMeters(meters: Float) {
        mmkv.put(STATIONARY_RADIUS_METERS, meters.coerceAtLeast(0f))
    }


    fun getPreferGpsOverNetwork(): Boolean =
        mmkv.getBoolean(PREFER_GPS_OVER_NETWORK, DEFAULT_PREFER_GPS_OVER_NETWORK)
            ?: DEFAULT_PREFER_GPS_OVER_NETWORK

    fun setPreferGpsOverNetwork(enabled: Boolean) {
        mmkv.put(PREFER_GPS_OVER_NETWORK, enabled)
    }

    fun getGpsPreferenceHoldSeconds(): Int =
        mmkv.getInt(GPS_PREFERENCE_HOLD_SECONDS, DEFAULT_GPS_PREFERENCE_HOLD_SECONDS)
            ?: DEFAULT_GPS_PREFERENCE_HOLD_SECONDS

    fun setGpsPreferenceHoldSeconds(seconds: Int) {
        mmkv.put(GPS_PREFERENCE_HOLD_SECONDS, seconds.coerceAtLeast(1))
    }

    fun getFilterLocationReplay(): Boolean =
        mmkv.getBoolean(FILTER_LOCATION_REPLAY, DEFAULT_FILTER_LOCATION_REPLAY)
            ?: DEFAULT_FILTER_LOCATION_REPLAY

    fun setFilterLocationReplay(enabled: Boolean) {
        mmkv.put(FILTER_LOCATION_REPLAY, enabled)
    }

    fun getGpsAcquireTimeoutSeconds(): Int =
        mmkv.getInt(GPS_ACQUIRE_TIMEOUT_SECONDS, DEFAULT_GPS_ACQUIRE_TIMEOUT_SECONDS)
            ?: DEFAULT_GPS_ACQUIRE_TIMEOUT_SECONDS

    fun setGpsAcquireTimeoutSeconds(seconds: Int) {
        mmkv.put(GPS_ACQUIRE_TIMEOUT_SECONDS, seconds.coerceAtLeast(0))
    }

    fun resetToDefaults() {
        setHighPowerModeEnabled(DEFAULT_HIGH_POWER_MODE)
        setHighPowerIntervalMs(DEFAULT_HIGH_POWER_INTERVAL_MS)
        setEnablePassive(DEFAULT_ENABLE_PASSIVE)
        setFileLogEnabled(DEFAULT_FILE_LOG_ENABLED)
        setFileNamePrefix(DEFAULT_FILE_NAME_PREFIX)
        setMaxTrackDurationMinutes(DEFAULT_MAX_TRACK_DURATION_MINUTES)
        setMinTimeInterval(DEFAULT_MIN_TIME_INTERVAL)
        setMinDistanceInterval(DEFAULT_MIN_DISTANCE_INTERVAL)
        setFilterLargeJump(DEFAULT_FILTER_LARGE_JUMP)
        setMinAccuracy(DEFAULT_MIN_ACCURACY)
        setFilterStaleLocation(DEFAULT_FILTER_STALE_LOCATION)
        setEnableStationaryJitterFilter(DEFAULT_ENABLE_STATIONARY_JITTER)
        setStationaryMinDurationSeconds(DEFAULT_STATIONARY_MIN_DURATION_SECONDS)
        setStationaryMinMoveMeters(DEFAULT_STATIONARY_MIN_MOVE_METERS)
        setStationaryRadiusMeters(DEFAULT_STATIONARY_RADIUS_METERS)
        setPreferGpsOverNetwork(DEFAULT_PREFER_GPS_OVER_NETWORK)
        setGpsPreferenceHoldSeconds(DEFAULT_GPS_PREFERENCE_HOLD_SECONDS)
        setFilterLocationReplay(DEFAULT_FILTER_LOCATION_REPLAY)
        setGpsAcquireTimeoutSeconds(DEFAULT_GPS_ACQUIRE_TIMEOUT_SECONDS)
    }

    /** 将当前持久化配置应用到 [GpsSettingConfig]。 */
    fun applyTo(config: GpsSettingConfig): GpsSettingConfig {
        return config
            .setEnablePassive(getEnablePassive())
            .setMaxTrackDurationMinutes(getMaxTrackDurationMinutes())
            .setFileLogEnabled(getFileLogEnabled())
            .setCustomFileNamePrefix(getFileNamePrefix())
            .setMinTimeInterval(getMinTimeInterval())
            .setMinDistanceInterval(getMinDistanceInterval())
            .setFilterLargeJump(getFilterLargeJump())
            .setMinAccuracy(getMinAccuracy())
            .setFilterStaleLocation(getFilterStaleLocation())
            .setHighPowerMode(getHighPowerModeEnabled(), getHighPowerIntervalMs())
            .setEnableStationaryJitterFilter(getEnableStationaryJitterFilter())
            .setStationaryMinDurationSeconds(getStationaryMinDurationSeconds())
            .setStationaryMinMoveMeters(getStationaryMinMoveMeters())
            .setStationaryRadiusMeters(getStationaryRadiusMeters())
            .setPreferGpsOverNetwork(getPreferGpsOverNetwork())
            .setGpsPreferenceHoldSeconds(getGpsPreferenceHoldSeconds())
            .setFilterLocationReplay(getFilterLocationReplay())
            .setGpsAcquireTimeoutSeconds(getGpsAcquireTimeoutSeconds())
    }

    fun summary(): String = buildString {
        append("高功耗=${getHighPowerModeEnabled()}(${getHighPowerIntervalMs()}ms)")
        append(" · 被动=${getEnablePassive()}")
        append(" · 写文件=${getFileLogEnabled()}")
        append(" · 间隔=${getMinTimeInterval()}ms/${getMinDistanceInterval()}m")
        append(" · 精度≤${getMinAccuracy()}m")
        append(" · 跳点=${getFilterLargeJump()}")
        append(" · 过时=${getFilterStaleLocation()}")
        append(" · 静止过滤=${getEnableStationaryJitterFilter()}")
        append(" · GPS优先=${getPreferGpsOverNetwork()}(${getGpsPreferenceHoldSeconds()}s)")
        append(" · 回放过滤=${getFilterLocationReplay()}")
        append(" · 等GPS=${getGpsAcquireTimeoutSeconds()}s")
    }
}
