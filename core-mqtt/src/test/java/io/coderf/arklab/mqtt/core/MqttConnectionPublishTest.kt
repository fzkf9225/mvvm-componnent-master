package io.coderf.arklab.mqtt.core

import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * 同步底层 publish 契约：未连接返回 false。
 */
class MqttConnectionPublishTest {

    @Test
    fun publish_whenDisconnected_returnsFalse() {
        val connection = MqttConnection("test")
        assertFalse(connection.publish("topic", "payload"))
        assertFalse(connection.isConnected())
    }
}
