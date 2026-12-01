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
        session = Session.getInstance()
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

    private fun loc(lat: Double, lon: Double, accuracy: Float, time: Long): Location {
        val location = mock(Location::class.java)
        `when`(location.provider).thenReturn("gps")
        `when`(location.latitude).thenReturn(lat)
        `when`(location.longitude).thenReturn(lon)
        `when`(location.accuracy).thenReturn(accuracy)
        `when`(location.hasAccuracy()).thenReturn(true)
        `when`(location.time).thenReturn(time)
        `when`(location.extras).thenReturn(null)
        return location
    }
}
