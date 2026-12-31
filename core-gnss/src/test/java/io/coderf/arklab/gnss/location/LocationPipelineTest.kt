package io.coderf.arklab.gnss.location

import android.location.Location
import io.coderf.arklab.gnss.api.CoordinateSystem
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.api.LocationFilter
import io.coderf.arklab.gnss.service.Session
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

/**
 * LocationPipeline JVM 单测（Mockito mock Location，避免依赖 Robolectric）。
 */
class LocationPipelineTest {

    private lateinit var session: Session
    private lateinit var config: GpsSettingConfig

    @Before
    fun setUp() {
        session = Session()
        session.reset()
        session.isStarted = true
        session.isPaused = false
        config = GpsSettingConfig.getInstance()
            .setMinTimeInterval(0)
            .setMinDistanceInterval(0f)
            .setMinAccuracy(0f)
            .setFilterLargeJump(false)
            .setFilterStaleLocation(false)
            .setEnableStationaryJitterFilter(false)
            .setPreferGpsOverNetwork(false)
            .setFilterLocationReplay(false)
            .setGpsAcquireTimeoutSeconds(0)
            .setEnableGps(true)
            .setEnableNetwork(true)
            .setCoordinateSystem(CoordinateSystem.WGS84)
        config.clearLocationFilters()
    }

    @Test
    fun paused_returnsPaused() {
        session.isPaused = true
        val result = LocationPipeline.process(loc(31.0, 121.0, 10f, 1000L), session, config)
        assertTrue(result is LocationPipeline.Result.Paused)
    }

    @Test
    fun notStarted_returnsSessionNotStarted() {
        session.isStarted = false
        val result = LocationPipeline.process(loc(31.0, 121.0, 10f, 1000L), session, config)
        assertTrue(result is LocationPipeline.Result.SessionNotStarted)
    }

    @Test
    fun staleLocation_filtered() {
        config.setFilterStaleLocation(true)
        val first = loc(31.0, 121.0, 10f, 2000L)
        session.previousLocationInfo = first
        val stale = loc(31.01, 121.01, 10f, 1000L)
        val result = LocationPipeline.process(stale, session, config)
        assertTrue(result is LocationPipeline.Result.Filtered)
    }

    @Test
    fun poorAccuracy_filteredUntilTimeoutThenReschedule() {
        config.setMinAccuracy(20f).setRetryPeriodSeconds(1)
        session.firstRetryTimeStamp = System.currentTimeMillis() - 5000L
        val poor = loc(31.0, 121.0, 50f, System.currentTimeMillis())
        val result = LocationPipeline.process(poor, session, config)
        assertTrue(result is LocationPipeline.Result.Filtered)
        assertTrue((result as LocationPipeline.Result.Filtered).stopAndReschedule)
    }

    @Test
    fun customFilter_rejects() {
        config.addLocationFilter(object : LocationFilter {
            override fun getName(): String = "RejectAll"
            override fun accept(
                location: Location,
                session: Session,
                config: GpsSettingConfig
            ): Boolean = false
        })
        val result = LocationPipeline.process(loc(31.0, 121.0, 5f, 1000L), session, config)
        assertTrue(result is LocationPipeline.Result.Filtered)
        assertTrue((result as LocationPipeline.Result.Filtered).reason.contains("RejectAll"))
    }

    @Test
    fun accept_keepsWgs84AndReturnsOutput() {
        val input = loc(31.2, 121.5, 5f, 1000L)
        val result = LocationPipeline.process(input, session, config)
        assertTrue(result is LocationPipeline.Result.Accepted)
        val accepted = result as LocationPipeline.Result.Accepted
        assertEquals(31.2, accepted.output.latitude, 1e-6)
        assertEquals(121.5, accepted.output.longitude, 1e-6)
        assertEquals(input, session.currentLocationInfo)
    }

    @Test
    fun largeJump_filteredByMaxSpeed() {
        config.setFilterLargeJump(true).setMaxSpeedMps(40f).setJumpMinTimeSeconds(0.5f)
        // ~31.0,121.0 -> 约向东 0.002° ≈ 190m，1 秒内远超 40m/s
        val first = loc(31.0, 121.0, 5f, 1000L)
        assertTrue(LocationPipeline.process(first, session, config) is LocationPipeline.Result.Accepted)
        val jump = loc(31.0, 121.002, 5f, 2000L)
        val result = LocationPipeline.process(jump, session, config)
        assertTrue(result is LocationPipeline.Result.Filtered)
        assertTrue((result as LocationPipeline.Result.Filtered).reason.contains("异常跳点"))
    }

    @Test
    fun legitimateReverse_notFilteredAsJump() {
        config.setFilterLargeJump(true).setMaxSpeedMps(40f)
        config.setFilterLocationReplay(true).setPreferGpsOverNetwork(true)
        val a = loc(31.0, 121.0, 5f, 1000L)
        assertTrue(LocationPipeline.process(a, session, config) is LocationPipeline.Result.Accepted)
        // 2 秒内往回约 10m 量级（0.0001° ≈ 11m）
        val back = loc(31.0, 120.9999, 5f, 3000L)
        val result = LocationPipeline.process(back, session, config)
        assertTrue(result is LocationPipeline.Result.Accepted)
    }

    @Test
    fun gpsReturnNearOldPoint_notFilteredAsReplay() {
        config.setFilterLargeJump(false)
        config.setFilterLocationReplay(true).setPreferGpsOverNetwork(true)
        val t0 = 1_000_000L
        val a = loc(31.0, 121.0, 5f, t0)
        assertTrue(LocationPipeline.process(a, session, config) is LocationPipeline.Result.Accepted)
        val b = loc(31.0, 121.0005, 5f, t0 + 5_000)
        assertTrue(LocationPipeline.process(b, session, config) is LocationPipeline.Result.Accepted)
        val c = loc(31.0, 121.0010, 5f, t0 + 10_000)
        assertTrue(LocationPipeline.process(c, session, config) is LocationPipeline.Result.Accepted)
        // GPS 折返回到 A 附近，应保留给原过滤链路，不能当回放丢掉
        val backToA = loc(31.0, 121.0, 5f, t0 + 30_000)
        val result = LocationPipeline.process(backToA, session, config)
        assertTrue(result is LocationPipeline.Result.Accepted)
    }

    @Test
    fun networkReplay_filteredWhenGpsHoldExpired() {
        config.setFilterLargeJump(false)
        config.setPreferGpsOverNetwork(true).setGpsPreferenceHoldSeconds(8)
        config.setFilterLocationReplay(true)
            .setReplayMatchRadiusMeters(10f)
            .setReplayMinPathMeters(15f)
            .setReplayLookbackSeconds(90)
            .setReplayExemptRecentCount(1)
        val t0 = 1_000_000L
        val a = loc(31.0, 121.0, 5f, t0)
        assertTrue(LocationPipeline.process(a, session, config) is LocationPipeline.Result.Accepted)
        val b = loc(31.0, 121.0005, 5f, t0 + 5_000)
        assertTrue(LocationPipeline.process(b, session, config) is LocationPipeline.Result.Accepted)
        val c = loc(31.0, 121.0010, 5f, t0 + 10_000)
        assertTrue(LocationPipeline.process(c, session, config) is LocationPipeline.Result.Accepted)
        // 距上次 GPS 已超过 8s，GPS 优先不拦；但坐标回到 A，应按 network 回放丢弃
        val replay = loc(31.0, 121.0, 5f, t0 + 30_000, provider = "network")
        val result = LocationPipeline.process(replay, session, config)
        assertTrue(result is LocationPipeline.Result.Filtered)
        assertTrue((result as LocationPipeline.Result.Filtered).reason.contains("历史坐标回放"))
    }

    @Test
    fun network_deferredWhenGpsFresh() {
        config.setPreferGpsOverNetwork(true).setGpsPreferenceHoldSeconds(8)
        val t0 = 1_000_000L
        val gps = loc(31.0, 121.0, 5f, t0)
        assertTrue(LocationPipeline.process(gps, session, config) is LocationPipeline.Result.Accepted)
        val network = loc(31.0002, 121.0002, 12f, t0 + 2_000, provider = "network")
        val result = LocationPipeline.process(network, session, config)
        assertTrue(result is LocationPipeline.Result.Filtered)
        assertTrue((result as LocationPipeline.Result.Filtered).reason.contains("GPS 仍新鲜"))
    }

    @Test
    fun network_deferredDuringGpsAcquireWindow() {
        config.setEnableGps(true).setGpsAcquireTimeoutSeconds(15)
        session.isGpsEnabled = true
        session.startTimeStamp = System.currentTimeMillis()
        val network = loc(31.0, 121.0, 30f, 1_000_000L, provider = "network")
        val result = LocationPipeline.process(network, session, config)
        assertTrue(result is LocationPipeline.Result.Filtered)
        assertTrue((result as LocationPipeline.Result.Filtered).reason.contains("等待 GPS"))
        assertEquals(0.0, session.totalTravelled, 0.0)
        assertEquals(null, session.currentLocationInfo)
    }

    @Test
    fun network_acceptedAfterGpsAcquireTimeout() {
        config.setEnableGps(true).setGpsAcquireTimeoutSeconds(15)
        session.isGpsEnabled = true
        session.startTimeStamp = System.currentTimeMillis() - 16_000L
        val network = loc(31.0, 121.0, 30f, 1_000_000L, provider = "network")
        val result = LocationPipeline.process(network, session, config)
        assertTrue(result is LocationPipeline.Result.Accepted)
        assertEquals(0.0, session.totalTravelled, 0.0)
    }

    @Test
    fun network_acceptedImmediatelyWhenGpsDisabled() {
        config.setEnableGps(false).setGpsAcquireTimeoutSeconds(15)
        session.startTimeStamp = System.currentTimeMillis()
        val network = loc(31.0, 121.0, 30f, 1_000_000L, provider = "network")
        val result = LocationPipeline.process(network, session, config)
        assertTrue(result is LocationPipeline.Result.Accepted)
    }

    @Test
    fun network_acceptedImmediatelyWhenGpsProviderOff() {
        config.setEnableGps(true).setGpsAcquireTimeoutSeconds(15)
        session.isGpsEnabled = false
        session.startTimeStamp = System.currentTimeMillis()
        val network = loc(31.0, 121.0, 30f, 1_000_000L, provider = "network")
        val result = LocationPipeline.process(network, session, config)
        assertTrue(result is LocationPipeline.Result.Accepted)
    }

    @Test
    fun gpsHandoverFromNetwork_reanchorsWithoutJumpMileage() {
        config.setFilterLargeJump(true).setMaxSpeedMps(40f).setJumpMinTimeSeconds(0.5f)
        config.setEnableGps(true).setGpsAcquireTimeoutSeconds(0)
        val t0 = 1_000_000L
        val network = loc(31.832022, 117.24948, 30f, t0, provider = "network", speed = 0.05f)
        assertTrue(LocationPipeline.process(network, session, config) is LocationPipeline.Result.Accepted)
        // 约 1.45km 外的静止 GPS，冷启动实测点；不应记成一跳里程
        val gps = loc(31.830518, 117.264758, 11.1f, t0 + 36_000L, speed = 0f)
        val result = LocationPipeline.process(gps, session, config)
        assertTrue(result is LocationPipeline.Result.Accepted)
        assertEquals(0.0, session.totalTravelled, 0.5)
        val next = loc(31.830518, 117.264858, 11.1f, t0 + 37_000L, speed = 5f)
        assertTrue(LocationPipeline.process(next, session, config) is LocationPipeline.Result.Accepted)
        assertTrue(session.totalTravelled > 5.0)
        assertTrue(session.totalTravelled < 20.0)
    }

    @Test
    fun gpsHandoverFromNetwork_addsMileageWhenNearby() {
        config.setFilterLargeJump(true).setMaxSpeedMps(40f)
        config.setEnableGps(true).setGpsAcquireTimeoutSeconds(0)
        val t0 = 1_000_000L
        val network = loc(31.0, 121.0, 20f, t0, provider = "network", speed = 0f)
        assertTrue(LocationPipeline.process(network, session, config) is LocationPipeline.Result.Accepted)
        // 约 11m，落在精度余量内，按正常交接累加
        val gps = loc(31.0, 121.0001, 8f, t0 + 2_000L, speed = 4f)
        val result = LocationPipeline.process(gps, session, config)
        assertTrue(result is LocationPipeline.Result.Accepted)
        assertTrue(session.totalTravelled > 5.0)
        assertTrue(session.totalTravelled < 20.0)
    }

    @Test
    fun stationaryJitter_stillAppliedToGps() {
        config.setEnableStationaryJitterFilter(true)
            .setStationaryRadiusMeters(10f)
            .setStationaryMinDurationSeconds(60)
            .setStationaryMinMoveMeters(20f)
        config.setFilterLocationReplay(true).setPreferGpsOverNetwork(true)
        val t0 = 1_000_000L
        val first = loc(31.0, 121.0, 5f, t0)
        assertTrue(LocationPipeline.process(first, session, config) is LocationPipeline.Result.Accepted)
        val enter = loc(31.00001, 121.00001, 5f, t0 + 61_000)
        assertTrue(LocationPipeline.process(enter, session, config) is LocationPipeline.Result.Accepted)
        val jitter = loc(31.00002, 121.00001, 5f, t0 + 62_000)
        val result = LocationPipeline.process(jitter, session, config)
        assertTrue(result is LocationPipeline.Result.Filtered)
        assertTrue((result as LocationPipeline.Result.Filtered).reason.contains("静止抖动"))
    }

    private fun loc(
        lat: Double,
        lon: Double,
        accuracy: Float,
        time: Long,
        provider: String = "gps",
        speed: Float = 0f,
    ): Location {
        val location = mock(Location::class.java)
        `when`(location.provider).thenReturn(provider)
        `when`(location.latitude).thenReturn(lat)
        `when`(location.longitude).thenReturn(lon)
        `when`(location.accuracy).thenReturn(accuracy)
        `when`(location.hasAccuracy()).thenReturn(true)
        `when`(location.time).thenReturn(time)
        `when`(location.hasSpeed()).thenReturn(true)
        `when`(location.speed).thenReturn(speed)
        `when`(location.extras).thenReturn(null)
        return location
    }
}
