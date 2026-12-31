package io.coderf.arklab.gnss.api

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 场景预设：持续轨迹应逐点输出，不走窗口择优。
 *
 * @author fz
 * @version 1.0
 * @since 5.0.3
 * @created 2026/12/31 15:20
 */
class GpsSettingConfigSceneTest {

    @Test
    fun continuousTrack_disablesBestPossibleAccuracy() {
        val config = GpsSettingConfig.forScene(GpsScene.ContinuousTrack)
        assertFalse(config.isGetBestPossibleAccuracy)
        assertTrue(config.gpsAcquireTimeoutSeconds > 0)
        assertTrue(config.isFilterLocationReplay)
    }

    @Test
    fun trackingQualityMode_disablesBestPossibleAccuracy() {
        val config = GpsSettingConfig().setTrackingQualityMode()
        assertFalse(config.isGetBestPossibleAccuracy)
    }
}
