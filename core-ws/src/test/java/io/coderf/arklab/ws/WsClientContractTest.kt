package io.coderf.arklab.ws

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [WsClient] 连接 / 重连 / 消息契约单测（Fake 传输，无真实 WebSocket 服务端）。
 *
 * 覆盖迁移方案行为契约：已连接短路、并发合并、非法配置不卡 in-flight、
 * 有限 / 无限重连语义、主动断开取消重连、消息热流与频道 diff。
 */
class WsClientContractTest {

    private fun config(
        customReconnect: Boolean = false,
        maxAttempts: Int = 3,
        intervalSeconds: Int = 1,
    ): WsConfig {
        val builder = WsConfig.builder()
            .url("ws://127.0.0.1:8080/ws")
            .authToken("token")
        if (customReconnect) {
            builder.maxReconnectAttempts(maxAttempts)
                .reconnectIntervalSeconds(intervalSeconds)
        }
        return builder.build()
    }

    private fun client(
        transport: FakeWsTransport,
        dispatcher: CoroutineDispatcher,
    ): WsClient {
        return WsClient.createForTest(
            transport = transport,
            wsDispatcher = dispatcher,
            eventContext = dispatcher,
        )
    }

    @Test
    fun connect_success_emitsConnectedFalse() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        val result = ws.connect(config())
        assertTrue(result is WsConnectResult.Success)
        assertEquals(false, (result as WsConnectResult.Success).reconnect)
        val state = ws.connectionState.value
        assertTrue(state is WsConnectionState.Connected)
        assertEquals(false, (state as WsConnectionState.Connected).reconnect)
        assertEquals(1, transport.restoreCalls)
        ws.shutdown()
    }

    @Test
    fun connect_whenAlreadyConnected_shortCircuits() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        ws.connect(config())
        val second = ws.connect(config())
        assertTrue(second is WsConnectResult.Success)
        assertEquals(1, transport.connectCalls)
        ws.shutdown()
    }

    @Test
    fun connect_concurrent_sharesSingleAttempt() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        val first = async { ws.connect(config()) }
        val second = async { ws.connect(config()) }
        val r1 = first.await()
        val r2 = second.await()
        assertTrue(r1 is WsConnectResult.Success)
        assertTrue(r2 is WsConnectResult.Success)
        assertEquals(1, transport.connectCalls)
        ws.shutdown()
    }

    @Test
    fun connect_invalidConfig_failsImmediately() = runTest {
        // url 缺 ws/wss 协议头：builder 阶段 fail-fast
        val badUrl = runCatching {
            WsConfig.builder().url("127.0.0.1:8080").build()
        }
        assertTrue(badUrl.isFailure)
        // requireAuth 但无鉴权材料：client 侧拒绝，状态不停留在 Connecting
        val dispatcher = StandardTestDispatcher(testScheduler)
        val ws = client(FakeWsTransport(), dispatcher)
        val result = ws.connect(
            WsConfig.builder()
                .url("ws://127.0.0.1:8080/ws")
                .requireAuth(true)
                .build(),
        )
        assertTrue(result is WsConnectResult.Failure)
        assertEquals(WsConnectionState.Disconnected, ws.connectionState.value)
        ws.shutdown()
    }

    @Test
    fun connect_firstFailure_entersCustomReconnect() = runTest {
        // WS 语义与 MQTT 不同：首次握手失败同样进入自定义重连（1.0.x 行为一致）
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport().apply { failNextConnect = true }
        val ws = client(transport, dispatcher)
        val result = ws.connect(config(customReconnect = true, intervalSeconds = 1))
        assertTrue(result is WsConnectResult.Failure)
        runCurrent()
        assertTrue(ws.connectionState.value is WsConnectionState.Reconnecting)
        advanceTimeBy(1_000)
        runCurrent()
        val state = ws.connectionState.value
        assertTrue(state is WsConnectionState.Connected)
        assertEquals(true, (state as WsConnectionState.Connected).reconnect)
        ws.shutdown()
    }

    @Test
    fun customReconnect_success_emitsConnectedTrue() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        ws.connect(config(customReconnect = true, intervalSeconds = 1))
        transport.simulateUnexpectedDisconnect()
        runCurrent()
        assertTrue(
            ws.connectionState.value is WsConnectionState.Reconnecting ||
                ws.connectionState.value is WsConnectionState.Disconnected,
        )
        advanceTimeBy(1_000)
        runCurrent()
        val state = ws.connectionState.value
        assertTrue(state is WsConnectionState.Connected)
        assertEquals(true, (state as WsConnectionState.Connected).reconnect)
        ws.shutdown()
    }

    @Test
    fun customReconnect_exhausted() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport().apply { reconnectSucceeds = false }
        val ws = client(transport, dispatcher)
        ws.connect(config(customReconnect = true, maxAttempts = 2, intervalSeconds = 1))
        transport.simulateUnexpectedDisconnect()
        runCurrent()
        advanceTimeBy(1_000)
        runCurrent()
        advanceTimeBy(1_000)
        runCurrent()
        assertTrue(ws.connectionState.value is WsConnectionState.ReconnectExhausted)
        ws.shutdown()
    }

    @Test
    fun infiniteReconnect_doesNotEmitReconnecting() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        ws.connect(config(customReconnect = false))
        transport.simulateUnexpectedDisconnect()
        runCurrent()
        assertFalse(ws.connectionState.value is WsConnectionState.Reconnecting)
        advanceTimeBy(1_000)
        runCurrent()
        val state = ws.connectionState.value
        assertTrue(state is WsConnectionState.Connected)
        assertEquals(true, (state as WsConnectionState.Connected).reconnect)
        ws.shutdown()
    }

    @Test
    fun manualDisconnect_goesDisconnected_withoutReconnect() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        ws.connect(config(customReconnect = true))
        ws.disconnect()
        assertEquals(WsConnectionState.Disconnected, ws.connectionState.value)
        transport.simulateUnexpectedDisconnect()
        runCurrent()
        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(0, transport.reconnectCalls)
        ws.shutdown()
    }

    @Test
    fun messages_multiCollector_bothReceive() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        ws.connect(config())
        val first = async { ws.messages.first() }
        val second = async { ws.messages.first() }
        runCurrent()
        transport.emitMessage("hello")
        assertEquals("hello", first.await().payloadAsUtf8())
        assertEquals("hello", second.await().payloadAsUtf8())
        ws.shutdown()
    }

    @Test
    fun messages_surviveDisconnect_andReceiveAfterReconnect() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        ws.connect(config())
        ws.disconnect()
        val received = async { ws.messages.first() }
        runCurrent()
        ws.connect(config())
        transport.emitMessage("again")
        assertEquals("again", received.await().payloadAsUtf8())
        ws.shutdown()
    }

    @Test
    fun textMessages_emitsUtf8Text() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        ws.connect(config())
        val received = async { ws.textMessages.first() }
        runCurrent()
        transport.emitMessage("你好")
        assertEquals("你好", received.await())
        ws.shutdown()
    }

    @Test
    fun syncChannels_updatesSubscribedSet_andFiresBinder() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        val calls = mutableListOf<Triple<Set<String>, Set<String>, Set<String>>>()
        ws.setChannelBinder { desired, added, removed ->
            calls.add(Triple(desired, added, removed))
        }
        ws.connect(config())
        ws.syncChannels(listOf("a", "b"))
        assertEquals(setOf("a", "b"), ws.getSubscribedChannels())
        assertEquals(setOf("a", "b"), calls.last().second)
        ws.syncChannels(listOf("b", "c"))
        assertEquals(setOf("b", "c"), ws.getSubscribedChannels())
        assertEquals(setOf("c"), calls.last().second)
        assertEquals(setOf("a"), calls.last().third)
        ws.shutdown()
    }

    @Test
    fun send_emptyFails_connectedSucceeds() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val transport = FakeWsTransport()
        val ws = client(transport, dispatcher)
        assertTrue(ws.send("") is WsSendResult.Failure)
        ws.connect(config())
        assertTrue(ws.send("ping") is WsSendResult.Success)
        assertEquals(listOf("ping"), transport.sentTexts)
        ws.shutdown()
    }
}
