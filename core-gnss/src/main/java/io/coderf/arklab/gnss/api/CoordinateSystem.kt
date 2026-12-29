package io.coderf.arklab.gnss.api

/**
 * 定位输出坐标系。
 *
 * 系统 [android.location.Location] 原始值为 WGS84。
 * 通过 [GpsSettingConfig.setCoordinateSystem] 配置后，在过滤通过后、回调/写文件之前统一转换。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:12
 */
enum class CoordinateSystem {
    /** 系统原始输出，默认 */
    WGS84,

    /** 国测局 GCJ-02（火星坐标） */
    GCJ02,

    /** 百度 BD-09 */
    BD09,
}
