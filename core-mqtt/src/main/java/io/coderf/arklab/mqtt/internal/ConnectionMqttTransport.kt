package io.coderf.arklab.mqtt.internal

import io.coderf.arklab.mqtt.MqttConfig
import io.coderf.arklab.mqtt.core.MqttConnection
import org.eclipse.paho.mqttv5.common.MqttMessage

/**
 * 将公开的 [MqttConnection] 适配为内部 [MqttTransport]。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
internal class ConnectionMqttTransport(
    private val connection: MqttConnection,
) : MqttTransport {

    override fun setEvents(events: MqttConnectionEvents?) {
        connection.setEvents(events)
    }

    override fun isConnected(): Boolean = connection.isConnected()

    override fun getSubscribedTopics(): Set<String> = connection.getSubscribedTopics()

    override fun hasConnectedOnce(): Boolean = connection.hasConnectedOnce()

    override fun isManualDisconnect(): Boolean = connection.isManualDisconnect()

    override fun currentConfig(): MqttConfig? = connection.currentConfig()

    override fun connect(config: MqttConfig): Boolean = connection.connect(config)

    override fun reconnect(): Boolean = connection.reconnect()

    override fun disconnect() {
        connection.disconnect()
    }

    override fun subscribe(topics: Array<String>, qos: IntArray?): Boolean {
        return connection.subscribe(topics, qos)
    }

    override fun unsubscribe(topics: Array<String>): Boolean = connection.unsubscribe(topics)

    override fun syncTopics(desiredTopics: Collection<String>, qos: Int): TopicDiff.Result {
        return connection.syncTopics(desiredTopics, qos)
    }

    override fun publish(topic: String, payload: String, qos: Int, retained: Boolean): Boolean {
        return connection.publish(topic, payload, qos, retained)
    }

    override fun publish(topic: String, message: MqttMessage): Boolean {
        return connection.publish(topic, message)
    }

    override fun resubscribeIfNeeded() {
        connection.resubscribeIfNeeded()
    }
}
