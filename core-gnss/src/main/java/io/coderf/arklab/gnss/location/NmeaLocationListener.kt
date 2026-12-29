package io.coderf.arklab.gnss.location

import android.location.OnNmeaMessageListener

/**
 * NMEA 监听器：转发给 [GnssLocationListener] 解析。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:13
 */
class NmeaLocationListener(
    /** 实际解析 NMEA 的 GNSS 监听器。 */
    private val listener: GnssLocationListener,
) : OnNmeaMessageListener {
    override fun onNmeaMessage(message: String, timestamp: Long) {
        listener.onNmeaMessage(message, timestamp)
    }
}
