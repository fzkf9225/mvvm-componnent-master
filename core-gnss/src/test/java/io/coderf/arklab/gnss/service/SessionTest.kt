package io.coderf.arklab.gnss.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTest {

    @Test
    fun setStarted_true_refreshesStartTime() {
        val s = Session()
        val before = s.startTimeStamp
        Thread.sleep(5)
        s.isStarted = true
        assertTrue(s.startTimeStamp >= before)
        assertTrue(s.isStarted)
    }

    @Test
    fun reset_clearsTravelAndFlags() {
        val s = Session()
        s.isStarted = true
        s.totalTravelled = 100.0
        s.isPaused = true
        s.isSinglePointMode = true
        s.reset()
        assertFalse(s.isStarted)
        assertFalse(s.isPaused)
        assertFalse(s.isSinglePointMode)
        assertEquals(0.0, s.totalTravelled, 0.0)
    }

    @Test
    fun instances_are_isolated() {
        val a = Session()
        val b = Session()
        a.totalTravelled = 3.0
        b.totalTravelled = 7.0
        a.reset()
        assertEquals(0.0, a.totalTravelled, 0.0)
        assertEquals(7.0, b.totalTravelled, 0.0)
    }
}
