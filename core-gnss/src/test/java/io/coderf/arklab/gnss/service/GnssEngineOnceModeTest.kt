package io.coderf.arklab.gnss.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 持续会话不得被后来的 once 请求改成单次。
 */
class GnssEngineOnceModeTest {

    @Test
    fun continuousSession_rejectsIncomingOnce() {
        assertFalse(
            GnssEngine.shouldAdoptOnceMode(
                sessionStarted = true,
                currentlyOnce = false,
                requestedOnce = true,
            ),
        )
    }

    @Test
    fun idleSession_acceptsOnce() {
        assertTrue(
            GnssEngine.shouldAdoptOnceMode(
                sessionStarted = false,
                currentlyOnce = false,
                requestedOnce = true,
            ),
        )
    }

    @Test
    fun onceSession_keepsOnce() {
        assertTrue(
            GnssEngine.shouldAdoptOnceMode(
                sessionStarted = true,
                currentlyOnce = true,
                requestedOnce = true,
            ),
        )
    }

    @Test
    fun continuousRequest_neverAdoptsOnce() {
        assertFalse(
            GnssEngine.shouldAdoptOnceMode(
                sessionStarted = true,
                currentlyOnce = false,
                requestedOnce = false,
            ),
        )
    }

    @Test
    fun onceStillRunning_fallsBackToContinuousUpdates() {
        assertTrue(
            GnssEngine.shouldFallbackToContinuousUpdates(
                sessionStarted = true,
                singlePointMode = true,
            ),
        )
    }

    @Test
    fun onceAcceptedAndStopped_doesNotFallback() {
        assertFalse(
            GnssEngine.shouldFallbackToContinuousUpdates(
                sessionStarted = false,
                singlePointMode = true,
            ),
        )
    }

    @Test
    fun continuousSession_doesNotFallbackFromCurrentLocation() {
        assertFalse(
            GnssEngine.shouldFallbackToContinuousUpdates(
                sessionStarted = true,
                singlePointMode = false,
            ),
        )
    }
}
