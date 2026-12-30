package io.coderf.arklab.mqtt.presence

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * 心跳调度走协程 delay，启动后立即执行一次。
 */
class HeartbeatSchedulerTest {

    @Test
    fun start_publishesImmediatelyThenOnInterval() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = kotlinx.coroutines.CoroutineScope(dispatcher)
        val count = AtomicInteger(0)
        val scheduler = HeartbeatScheduler(intervalMs = 1_000)
        scheduler.start(scope) { count.incrementAndGet() }
        runCurrent()
        assertEquals(1, count.get())
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(2, count.get())
        scheduler.stop()
        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(2, count.get())
    }
}
