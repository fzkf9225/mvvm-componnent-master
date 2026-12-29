package io.coderf.arklab.gnss.service

import android.location.Location
import io.coderf.arklab.gnss.api.GnssPhase
import io.coderf.arklab.gnss.api.GnssSessionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

/**
 * Hub 热流与会话状态单测（不依赖 Robolectric）。
 */
class GnssLocationHubTest {

    private lateinit var hub: GnssLocationHub
    private lateinit var session: Session

    @Before
    fun setUp() {
        hub = GnssLocationHub()
        session = Session()
        session.isStarted = true
        session.startTimeStamp = 1_000L
        session.totalTravelled = 12.5
        session.visibleSatelliteCount = 8
    }

    @Test
    fun markIdle_clearsReplayAndPhase() {
        val loc = mockLoc(31.0, 121.0)
        hub.emitAccepted(loc, session)
        assertEquals(loc, hub.locations.replayCache.firstOrNull())

        hub.markIdle()
        assertTrue(hub.locations.replayCache.isEmpty())
        assertEquals(GnssPhase.Idle, hub.sessionState.value.phase)
        assertEquals(loc, hub.sessionState.value.lastAcceptedLocation)
    }

    @Test
    fun emitAccepted_updatesSessionState() {
        val loc = mockLoc(31.2, 121.5, accuracy = 5f)
        hub.markRunning(session, once = false)
        hub.emitAccepted(loc, session)

        val state = hub.sessionState.value
        assertEquals(GnssPhase.Running, state.phase)
        assertEquals(loc, state.lastAcceptedLocation)
        assertEquals(5f, state.lastAccuracyMeters)
        assertEquals(8, state.satelliteCount)
        assertEquals(12.5, state.totalTravelledMeters, 0.001)
        assertEquals(1_000L, state.startedAtMillis)
    }

    @Test
    fun setPaused_togglesPhase() {
        hub.markRunning(session, once = false)
        hub.setPaused(true)
        assertEquals(GnssPhase.Paused, hub.sessionState.value.phase)
        assertTrue(hub.sessionState.value.paused)

        hub.setPaused(false)
        assertEquals(GnssPhase.Running, hub.sessionState.value.phase)
    }

    @Test
    fun publishOnceFailed_offersEvent() {
        hub.publishOnceFailed("超时未获得定位")
        val events = hub.sessionState.value.pendingEvents
        assertEquals(1, events.size)
        val event = events.first() as GnssSessionEvent.OnceFailed
        assertEquals("超时未获得定位", event.reason)
        assertEquals("超时未获得定位", hub.sessionState.value.statusMessage)
    }

    @Test
    fun pendingEvents_consumeRemoves() {
        hub.publishLimitTracking(30)
        val events = hub.sessionState.value.pendingEvents
        assertEquals(1, events.size)
        val id = (events.first() as GnssSessionEvent.LimitTracking).id
        hub.consumeEvent(id)
        assertTrue(hub.sessionState.value.pendingEvents.isEmpty())
    }

    @Test
    fun twoSessions_doNotShareState() {
        val a = Session()
        val b = Session()
        a.totalTravelled = 1.0
        b.totalTravelled = 99.0
        assertEquals(1.0, a.totalTravelled, 0.0)
        assertEquals(99.0, b.totalTravelled, 0.0)
        a.reset()
        assertEquals(0.0, a.totalTravelled, 0.0)
        assertEquals(99.0, b.totalTravelled, 0.0)
    }

    private fun mockLoc(lat: Double, lon: Double, accuracy: Float = 10f): Location {
        val loc = mock(Location::class.java)
        `when`(loc.latitude).thenReturn(lat)
        `when`(loc.longitude).thenReturn(lon)
        `when`(loc.hasAccuracy()).thenReturn(true)
        `when`(loc.accuracy).thenReturn(accuracy)
        return loc
    }
}
