package io.coderf.arklab.mqtt

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [MqttClient] 连接 / 重连 / 消息契约单测（Fake 传输，无真实 Broker）。
 */
class MqttClientContractTest {

    private fun config(
        customReconnect: Boolean = false,
        maxAttempts: Int = 3,
        intervalSeconds: Int = 1,
    ): MqttConfig {
        val builder = MqttConfig.builder()
            .brokerAddress("tcp://127.0.0.1:1883")
            .clientId("test-client")
            .username("u")
            .password("p")
        if (customReconnect) {
            builder.maxReconnectAttempts(maxAttempts)
                .reconnectIntervalSeconds(intervalSeconds)
        }
        return builder.build()
    }

    private fun client(transport: FakeMqttTransport, dispatcher: kotlinx.coroutines.CoroutineDispatcher): MqttClient {
        return MqttClient.createForTest(
            transport = transport,
            mqttDispatcher = dispatcher,
            eventContext = dispatcher,
        )
    }

    @Test
    fun connect_success_emitsConnectedFalse() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport()
        val mqtt = client(transport, dispatcher)
        val result = mqtt.connect(config())
        assertTrue(result is MqttConnectResult.Success)
        assertEquals(false, (result as MqttConnectResult.Success).reconnect)
        val state = mqtt.connectionState.value
        assertTrue(state is MqttConnectionState.Connected)
        assertEquals(false, (state as MqttConnectionState.Connected).reconnect)
        mqtt.shutdown()
    }

    @Test
    fun connect_whenAlreadyConnected_shortCircuits() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport()
        val mqtt = client(transport, dispatcher)
        mqtt.connect(config())
        val second = mqtt.connect(config())
        assertTrue(second is MqttConnectResult.Success)
        assertEquals(1, transport.connectCalls)
        mqtt.shutdown()
    }

    @Test
    fun connect_concurrent_sharesSingleAttempt() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport()
        val mqtt = client(transport, dispatcher)
        val first = async { mqtt.connect(config()) }
        val second = async { mqtt.connect(config()) }
        val r1 = first.await()
        val r2 = second.await()
        assertTrue(r1 is MqttConnectResult.Success)
        assertTrue(r2 is MqttConnectResult.Success)
        assertEquals(1, transport.connectCalls)
        mqtt.shutdown()
    }

    @Test
    fun connect_invalidConfig_failsImmediately() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val mqtt = client(FakeMqttTransport(), dispatcher)
        val invalid = MqttConfig.builder()
            .brokerAddress("tcp://127.0.0.1:1883")
            .clientId("id")
            .requireAuth(false)
            .build()
        // clientId 合法；改用空白 clientId 会在 builder 阶段 require。这里用 requireAuth 缺密码路径：
        val missingAuth = runCatching {
            MqttConfig.builder()
                .brokerAddress("tcp://h")
                .clientId("id")
                .build()
        }
        assertTrue(missingAuth.isFailure)
        mqtt.shutdown()
    }

    @Test
    fun connect_firstFailure_doesNotEnterCustomReconnect() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport().apply { failNextConnect = true }
        val mqtt = client(transport, dispatcher)
        val result = mqtt.connect(config(customReconnect = true))
        assertTrue(result is MqttConnectResult.Failure)
        assertTrue(mqtt.connectionState.value is MqttConnectionState.Error)
        transport.simulateUnexpectedDisconnect()
        runCurrent()
        assertEquals(0, transport.reconnectCalls)
        mqtt.shutdown()
    }

    @Test
    fun customReconnect_success_emitsConnectedTrue() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport()
        val mqtt = client(transport, dispatcher)
        mqtt.connect(config(customReconnect = true, intervalSeconds = 1))
        transport.simulateUnexpectedDisconnect()
        runCurrent()
        assertTrue(
            mqtt.connectionState.value is MqttConnectionState.Reconnecting ||
                mqtt.connectionState.value is MqttConnectionState.Disconnected,
        )
        advanceTimeBy(1_000)
        runCurrent()
        val state = mqtt.connectionState.value
        assertTrue(state is MqttConnectionState.Connected)
        assertEquals(true, (state as MqttConnectionState.Connected).reconnect)
        mqtt.shutdown()
    }

    @Test
    fun customReconnect_exhausted() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport().apply { reconnectSucceeds = false }
        val mqtt = client(transport, dispatcher)
        mqtt.connect(config(customReconnect = true, maxAttempts = 2, intervalSeconds = 1))
        transport.simulateUnexpectedDisconnect()
        runCurrent()
        advanceTimeBy(1_000)
        runCurrent()
        advanceTimeBy(1_000)
        runCurrent()
        advanceTimeBy(1_000)
        runCurrent()
        assertTrue(mqtt.connectionState.value is MqttConnectionState.ReconnectExhausted)
        mqtt.shutdown()
    }

    @Test
    fun pahoAutoReconnect_doesNotEmitReconnecting() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport()
        val mqtt = client(transport, dispatcher)
        mqtt.connect(config(customReconnect = false))
        transport.simulateUnexpectedDisconnect()
        runCurrent()
        assertFalse(mqtt.connectionState.value is MqttConnectionState.Reconnecting)
        transport.simulatePahoReconnected()
        runCurrent()
        val state = mqtt.connectionState.value
        assertTrue(state is MqttConnectionState.Connected)
        assertEquals(true, (state as MqttConnectionState.Connected).reconnect)
        mqtt.shutdown()
    }

    @Test
    fun manualDisconnect_goesDisconnected_withoutReconnect() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport()
        val mqtt = client(transport, dispatcher)
        mqtt.connect(config(customReconnect = true))
        mqtt.disconnect()
        assertEquals(MqttConnectionState.Disconnected, mqtt.connectionState.value)
        transport.simulateUnexpectedDisconnect()
        runCurrent()
        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(0, transport.reconnectCalls)
        mqtt.shutdown()
    }

    @Test
    fun messages_multiCollector_bothReceive() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport()
        val mqtt = client(transport, dispatcher)
        mqtt.connect(config())
        val first = async { mqtt.messages.first() }
        val second = async { mqtt.messages.first() }
        runCurrent()
        transport.emitMessage("t/1", "hello")
        assertEquals("hello", String(first.await().payload))
        assertEquals("hello", String(second.await().payload))
        mqtt.shutdown()
    }

    @Test
    fun messages_surviveDisconnect_andReceiveAfterReconnect() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport()
        val mqtt = client(transport, dispatcher)
        mqtt.connect(config())
        mqtt.disconnect()
        val received = async { mqtt.messages.first() }
        runCurrent()
        mqtt.connect(config())
        transport.emitMessage("t/2", "again")
        assertEquals("again", String(received.await().payload))
        mqtt.shutdown()
    }

    @Test
    fun syncTopics_updatesSubscribedSet() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeMqttTransport()
        val mqtt = client(transport, dispatcher)
        mqtt.connect(config())
        mqtt.syncTopics(listOf("a", "b"))
        assertEquals(setOf("a", "b"), mqtt.getSubscribedTopics())
        mqtt.syncTopics(listOf("b", "c"))
        assertEquals(setOf("b", "c"), mqtt.getSubscribedTopics())
        mqtt.shutdown()
    }
}
