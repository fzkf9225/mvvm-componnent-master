package io.coderf.arklab.gnss.utils

import android.location.Location
import android.os.Bundle
import io.coderf.arklab.core.utils.GeoMapUtil
import io.coderf.arklab.gnss.api.CoordinateSystem

/**
 * 轻量坐标系转换：基于 [GeoMapUtil]，将系统 WGS84 点转为配置的目标坐标系。
 *
 * 默认目标为 [CoordinateSystem.WGS84] 时直接返回原对象，不分配、不修改。
 * 转换成功会写入新的 [Location] 副本，并在 extras 中标记 [EXTRA_COORD_SYS]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:18
 */
object CoordinateConverter {

    /** Location.extras 中记录实际输出坐标系的 key */
    const val EXTRA_COORD_SYS: String = "coord_sys"

    /**
     * 将系统原始 WGS84 位置转换为目标坐标系。
     *
     * @param src    原始位置（WGS84），可为 null
     * @param target 目标坐标系，null 视为 [CoordinateSystem.WGS84]
     * @return 转换后的位置；src 为 null 时返回 null；目标为 WGS84 时返回原对象
     */
    @JvmStatic
    fun convert(src: Location?, target: CoordinateSystem?): Location? {
        if (src == null) {
            return null
        }
        val sys = target ?: CoordinateSystem.WGS84
        if (sys == CoordinateSystem.WGS84) {
            return src
        }

        val lon = src.longitude
        val lat = src.latitude
        val gps = when (sys) {
            CoordinateSystem.GCJ02 -> GeoMapUtil.gps84_To_Gcj02(lon, lat)
            CoordinateSystem.BD09 -> GeoMapUtil.gps84_To_Bd09(lon, lat)
            else -> return src
        }

        // 境外点 GeoMapUtil 可能返回 null，保持 WGS84 原样，避免静默丢点
        val lonOut = gps?.longitude
        val latOut = gps?.latitude
        if (lonOut == null || latOut == null) {
            return copyWithCoordExtra(src, CoordinateSystem.WGS84)
        }

        val out = Location(src)
        out.longitude = lonOut
        out.latitude = latOut
        var extras = out.extras
        extras = if (extras == null) {
            Bundle()
        } else {
            Bundle(extras)
        }
        extras.putString(EXTRA_COORD_SYS, sys.name)
        out.extras = extras
        return out
    }

    private fun copyWithCoordExtra(src: Location, sys: CoordinateSystem): Location {
        val out = Location(src)
        var extras = out.extras
        extras = if (extras == null) {
            Bundle()
        } else {
            Bundle(extras)
        }
        extras.putString(EXTRA_COORD_SYS, sys.name)
        out.extras = extras
        return out
    }
}