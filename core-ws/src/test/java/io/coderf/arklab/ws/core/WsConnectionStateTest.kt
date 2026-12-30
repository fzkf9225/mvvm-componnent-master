package io.coderf.arklab.ws.core

import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * [WsConnection] 连接态契约：未完成握手时不得报告已连接。
 */
class WsConnectionStateTest {

    @Test
    fun isConnected_falseBeforeHandshake() {
        val connection = WsConnection("unit-test")
        assertFalse(connection.isConnected())
        connection.disconnect()
        assertFalse(connection.isConnected())
    }
}
