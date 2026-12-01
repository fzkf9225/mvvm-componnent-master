package io.coderf.arklab.gnss.location

/**
 * NMEA 句子解析器
 *
 * 用于解析 NMEA 0183 格式的 GPS 数据报文。NMEA 0183 是 GPS 设备输出位置信息的标准协议格式。
 * 此类主要从 GGA 和 GSA 句子中提取精度因子（DOP）和差分 GPS 信息。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:25
 */
class NmeaSentence(nmeaSentence: String?) {

    /** NMEA 句子按逗号分割后的字段数组 */
    @JvmField
    var nmeaParts: Array<String> = if (nmeaSentence.isNullOrEmpty()) {
        arrayOf("")
    } else {
        nmeaSentence.split(",").toTypedArray()
    }

    /** 是否为 GGA 句（定位质量 / 高度 / HDOP 等） */
    private fun isGGA(): Boolean = nmeaParts[0].uppercase().contains("GGA")

    /** 是否为 GSA 句（参与定位卫星与 DOP） */
    private fun isGSA(): Boolean = nmeaParts[0].uppercase().contains("GSA")

    /** 是否为可用于提取精度信息的定位相关句子（GGA 或 GSA） */
    fun isLocationSentence(): Boolean = isGSA() || isGGA()

    /** GSA 字段 15：PDOP（位置精度因子，值越小越好） */
    fun getLatestPop(): String? {
        if (isGSA()) {
            if (nmeaParts.size > 15 && nmeaParts[15].isNotEmpty()) {
                return nmeaParts[15]
            }
        }
        return null
    }

    /** GSA 字段 17：VDOP（垂直精度因子；去掉校验和 `*` 后缀） */
    fun getLatestVdop(): String? {
        if (isGSA()) {
            if (nmeaParts.size > 17 && nmeaParts[17].isNotEmpty() && !nmeaParts[17].startsWith("*")) {
                return nmeaParts[17].split("\\*".toRegex())[0]
            }
        }
        return null
    }

    /** HDOP（水平精度因子）：优先 GGA 字段 8，否则 GSA 字段 16 */
    fun getLatestHdop(): String? {
        if (isGGA()) {
            if (nmeaParts.size > 8 && nmeaParts[8].isNotEmpty()) {
                return nmeaParts[8]
            }
        } else if (isGSA()) {
            if (nmeaParts.size > 16 && nmeaParts[16].isNotEmpty()) {
                return nmeaParts[16]
            }
        }
        return null
    }

    /** GGA 字段 11：大地水准面高度（相对椭球面，单位米） */
    fun getGeoIdHeight(): String? {
        if (isGGA()) {
            if (nmeaParts.size > 11 && nmeaParts[11].isNotEmpty()) {
                return nmeaParts[11]
            }
        }
        return null
    }

    /** GGA 字段 13：差分 GPS 数据龄期（秒） */
    fun getAgeOfDgpsData(): String? {
        if (isGGA()) {
            if (nmeaParts.size > 13 && nmeaParts[13].isNotEmpty()) {
                return nmeaParts[13]
            }
        }
        return null
    }

    /** GGA 字段 14：差分参考站 ID（去掉校验和 `*` 后缀） */
    fun getDgpsId(): String? {
        if (isGGA()) {
            if (nmeaParts.size > 14 && nmeaParts[14].isNotEmpty() && !nmeaParts[14].startsWith("*")) {
                return nmeaParts[14].split("\\*".toRegex())[0]
            }
        }
        return null
    }
}