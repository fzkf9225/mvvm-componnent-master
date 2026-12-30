package io.coderf.arklab.demo.mqtt

import io.coderf.arklab.base.gateway.MessageGateway
import io.coderf.arklab.mqtt.MqttClient
import io.coderf.arklab.mqtt.MqttConfig
import io.coderf.arklab.mqtt.MqttConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Demo 组装层：将框架 [MqttClient] 适配为 case 侧 [MessageGateway]。
 *
 * Gateway 接口仍为回调风格；内部 collect [MqttClient.connectionState] / [MqttClient.messages]。
 * mqtt 模块不依赖 :base / userapi。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/30 11:00
 */
class MqttMessageGateway(
    private val client: MqttClient,
    private val configProvider: () -> MqttConfig?,
) : MessageGateway {

    private val topicListeners = ConcurrentHashMap<String, (String, String) -> Unit>()

    @Volatile
    private var connected: Boolean = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        scope.launch {
            client.connectionState.collect { state ->
                connected = state is MqttConnectionState.Connected
            }
        }
        scope.launch {
            client.messages.collect { raw ->
                val topic = raw.topic
                val payload = raw.payloadAsUtf8()
                topicListeners[topic]?.invoke(topic, payload)
                topicListeners.forEach { (sub, listener) ->
                    if (sub != topic && (sub.endsWith("#") || sub.contains("+"))) {
                        listener(topic, payload)
                    }
                }
            }
        }
    }

    override fun connect() {
        val config = configProvider() ?: return
        scope.launch { client.connect(config) }
    }

    override fun disconnect() {
        scope.launch { client.disconnect() }
        connected = false
    }

    override fun isConnected(): Boolean = connected || client.isConnected()

    override fun publish(topic: String, payload: String): Boolean {
        if (!client.isConnected()) {
            return false
        }
        scope.launch { client.publish(topic, payload) }
        return true
    }

    override fun subscribe(topic: String, listener: (topic: String, payload: String) -> Unit) {
        topicListeners[topic] = listener
        scope.launch { client.subscribe(arrayOf(topic)) }
    }

    override fun unsubscribe(topic: String) {
        topicListeners.remove(topic)
        scope.launch { client.unsubscribe(arrayOf(topic)) }
    }
}
