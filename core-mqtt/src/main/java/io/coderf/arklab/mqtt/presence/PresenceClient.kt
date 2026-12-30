package io.coderf.arklab.mqtt.presence

import io.coderf.arklab.mqtt.MqttClient
import io.coderf.arklab.mqtt.MqttConfig
import io.coderf.arklab.mqtt.MqttConnectResult
import io.coderf.arklab.mqtt.MqttConnectionState
import io.coderf.arklab.mqtt.MqttLwt
import io.coderf.arklab.mqtt.MqttOpResult
import io.coderf.arklab.mqtt.MqttPublishResult
import io.coderf.arklab.mqtt.utils.MqttLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * 设备在线专用 MQTT 客户端。
 *
 * 内部组合独立的协程 [MqttClient]，可与其它业务 MQTT 通道同时存在。
 * 支持 LWT、心跳 / 离线发布；连接结果通过 [connect] 返回，状态见 [connectionState]。
 *
 * 应用层定时心跳请配合 [HeartbeatScheduler]；完整生命周期编排见 [PresenceManager]。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/7/27 10:10
 * @updated 2026/12/30 11:00
 */
class PresenceClient(
    parentScope: CoroutineScope? = null,
) {

    /** 独立协程客户端，与业务通道隔离 */
    private val client = MqttClient(TAG, parentScope)

    /** 最近一次用于建连的配置，供心跳发布时读取 topic 等 */
    private var currentInfo: PresenceConfig? = null

    /** 连接状态 */
    val connectionState: StateFlow<MqttConnectionState> = client.connectionState

    /** 是否已连接 Broker */
    fun isConnected(): Boolean = client.isConnected()

    /**
     * 使用 [PresenceConfig] 建立（或重建）MQTT 连接。
     *
     * 必填字段缺失时返回 [MqttConnectResult.Failure]。
     */
    suspend fun connect(info: PresenceConfig): MqttConnectResult {
        if (info.brokerAddress.isBlank() || info.clientId.isBlank()
            || info.username.isBlank() || info.password.isBlank()
        ) {
            MqttLog.logger(TAG, "MQTT 连接参数不完整，跳过连接")
            return MqttConnectResult.Failure(
                IllegalArgumentException("PresenceConfig 连接参数不完整"),
            )
        }
        currentInfo = info
        val keepAlive = info.keepAliveSeconds.takeIf { it > 0 }
            ?: PresenceConfig.DEFAULT_KEEP_ALIVE_SECONDS
        val lwtTopic = info.lwtTopic
        val lwtMessage = info.lwtMessage
        val lwt = if (!lwtTopic.isNullOrBlank() && !lwtMessage.isNullOrBlank()) {
            MqttLwt(topic = lwtTopic, message = lwtMessage)
        } else {
            null
        }
        val config = MqttConfig.builder()
            .brokerAddress(info.brokerAddress)
            .clientId(info.clientId)
            .username(info.username)
            .password(info.password)
            .keepAliveSeconds(keepAlive)
            .lwt(lwt)
            .maxReconnectAttempts(info.maxReconnectAttempts)
            .reconnectIntervalSeconds(info.reconnectIntervalSeconds)
            .build()
        return client.connect(config)
    }

    /** 主动断开 MQTT */
    suspend fun disconnect(): MqttOpResult {
        currentInfo = null
        return client.disconnect()
    }

    /** 释放内部 Client */
    fun shutdown() {
        currentInfo = null
        client.shutdown()
    }

    /** 获取当前缓存的连接信息（心跳 topic 等） */
    fun getCurrentInfo(): PresenceConfig? = currentInfo

    /**
     * 主动发布离线消息。
     *
     * @return 发布结果
     */
    suspend fun publishOffline(
        topic: String?,
        payload: String,
        qos: Int = DEFAULT_MESSAGE_QOS,
    ): MqttPublishResult = publishMessage(topic, payload, qos)

    /**
     * 向心跳主题发布一条应用层心跳消息。
     *
     * @return 发布结果
     */
    suspend fun publishHeartbeat(
        topic: String?,
        payload: String,
        qos: Int = DEFAULT_MESSAGE_QOS,
    ): MqttPublishResult = publishMessage(topic, payload, qos)

    /**
     * 构造默认应用层心跳消息体（JSON）：`userId` + `heartbeatAt`。
     */
    fun buildHeartbeatPayload(userId: Long?): String {
        return """{"userId":${userId ?: "null"},"heartbeatAt":${System.currentTimeMillis()}}"""
    }

    private suspend fun publishMessage(
        topic: String?,
        payload: String,
        qos: Int,
    ): MqttPublishResult {
        if (topic.isNullOrBlank()) {
            return MqttPublishResult.Failure(null)
        }
        return client.publish(topic, payload, qos, retained = false)
    }

    companion object {
        private const val TAG = "PresenceClient"

        /** 心跳/离线消息默认 QoS */
        private const val DEFAULT_MESSAGE_QOS = 1
    }
}
