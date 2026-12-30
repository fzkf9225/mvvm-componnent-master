package io.coderf.arklab.mqtt

import io.coderf.arklab.mqtt.internal.MqttConnectionEvents
import io.coderf.arklab.mqtt.internal.MqttTransport
import io.coderf.arklab.mqtt.internal.TopicDiff
import org.eclipse.paho.mqttv5.common.MqttMessage

/**
 * 内存 Fake 传输，供 [MqttClient] 契约单测使用。
 */
internal class FakeMqttTransport : MqttTransport {

    private var events: MqttConnectionEvents? = null

    @Volatile
    private var connected: Boolean = false

    @Volatile
    private var manualDisconnect: Boolean = false

    @Volatile
    private var connectedOnce: Boolean = false

    private var config: MqttConfig? = null

    private val topics = linkedMapOf<String, Int>()

    /** 下一次 [connect] 是否失败 */
    var failNextConnect: Boolean = false

    /** [reconnect] 是否成功 */
    var reconnectSucceeds: Boolean = true

    /** 记录 connect 调用次数 */
    var connectCalls: Int = 0
        private set

    /** 记录 reconnect 调用次数 */
    var reconnectCalls: Int = 0
        private set

    override fun setEvents(events: MqttConnectionEvents?) {
        this.events = events
    }

    override fun isConnected(): Boolean = connected

    override fun getSubscribedTopics(): Set<String> = topics.keys.toSet()

    override fun hasConnectedOnce(): Boolean = connectedOnce

    override fun isManualDisconnect(): Boolean = manualDisconnect

    override fun currentConfig(): MqttConfig? = config

    override fun connect(config: MqttConfig): Boolean {
        connectCalls++
        this.config = config
        manualDisconnect = false
        if (failNextConnect) {
            failNextConnect = false
            connected = false
            return false
        }
        connected = true
        connectedOnce = true
        events?.onConnected(reconnect = false)
        return true
    }

    override fun reconnect(): Boolean {
        reconnectCalls++
        if (manualDisconnect) {
            return false
        }
        if (!reconnectSucceeds) {
            connected = false
            return false
        }
        connected = true
        connectedOnce = true
        events?.onConnected(reconnect = true)
        return true
    }

    override fun disconnect() {
        manualDisconnect = true
        connected = false
        connectedOnce = false
        config = null
        topics.clear()
    }

    override fun subscribe(topics: Array<String>, qos: IntArray?): Boolean {
        topics.filter { it.isNotBlank() }.forEachIndexed { index, topic ->
            this.topics[topic] = qos?.getOrNull(index) ?: MqttConfig.DEFAULT_SUBSCRIBE_QOS
        }
        return connected
    }

    override fun unsubscribe(topics: Array<String>): Boolean {
        topics.forEach { this.topics.remove(it) }
        return true
    }

    override fun syncTopics(desiredTopics: Collection<String>, qos: Int): TopicDiff.Result {
        val desired = desiredTopics.filter { it.isNotBlank() }.toSet()
        val current = topics.keys.toSet()
        val diff = TopicDiff.diff(current, desired)
        unsubscribe(diff.toUnsubscribe.toTypedArray())
        subscribe(diff.toSubscribe.toTypedArray(), IntArray(diff.toSubscribe.size) { qos })
        return diff
    }

    override fun publish(topic: String, payload: String, qos: Int, retained: Boolean): Boolean {
        return connected && topic.isNotBlank()
    }

    override fun publish(topic: String, message: MqttMessage): Boolean = connected

    override fun resubscribeIfNeeded() {
        // Fake 已在本地维护主题表
    }

    /** 模拟意外断连 */
    fun simulateUnexpectedDisconnect() {
        connected = false
        events?.onDisconnected()
    }

    /** 模拟 Paho 自动重连成功 */
    fun simulatePahoReconnected() {
        connected = true
        connectedOnce = true
        events?.onConnected(reconnect = true)
    }

    /** 模拟下行消息 */
    fun emitMessage(topic: String, payload: String) {
        events?.onMessage(
            MqttRawMessage(
                topic = topic,
                payload = payload.toByteArray(),
                qos = 0,
                retained = false,
            ),
        )
    }
}
