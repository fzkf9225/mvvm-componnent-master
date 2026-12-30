package io.coderf.arklab.mqtt.core

import io.coderf.arklab.mqtt.MqttConfig
import io.coderf.arklab.mqtt.MqttRawMessage
import io.coderf.arklab.mqtt.internal.MqttConnectionEvents
import io.coderf.arklab.mqtt.internal.TopicDiff
import io.coderf.arklab.mqtt.utils.MqttLog
import org.eclipse.paho.mqttv5.client.IMqttToken
import org.eclipse.paho.mqttv5.client.MqttCallback
import org.eclipse.paho.mqttv5.client.MqttClient as PahoMqttClient
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence
import org.eclipse.paho.mqttv5.common.MqttException
import org.eclipse.paho.mqttv5.common.MqttMessage
import org.eclipse.paho.mqttv5.common.packet.MqttProperties
import java.nio.charset.StandardCharsets

/**
 * 可独立实例化的 MQTT 连接封装（Eclipse Paho MQTT v5）。
 *
 * 同步阻塞底层：connect / publish / subscribe 均在调用线程执行。
 * 事件通过 [MqttConnectionEvents] 投递，Paho 回调内只做封装与非阻塞通知。
 * 自定义重连由 [io.coderf.arklab.mqtt.MqttClient] 在协程中驱动，本类不再使用 Handler。
 *
 * 一般业务请使用根包入口 [io.coderf.arklab.mqtt.MqttClient]。
 *
 * @param tag 日志 Tag，便于多实例区分
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/7/27 10:10
 * @updated 2026/12/30 11:00
 */
class MqttConnection @JvmOverloads constructor(
    private val tag: String = TAG,
) : MqttCallback {

    /** 同步锁，保护客户端状态与动态订阅集合 */
    private val lock = Any()

    /** Paho 客户端实例 */
    private var mqttClient: PahoMqttClient? = null

    /** 最近一次连接使用的配置 */
    private var currentConfig: MqttConfig? = null

    /** 内部事件接收器 */
    @Volatile
    private var events: MqttConnectionEvents? = null

    /** 是否主动断开（主动断开后不再自动重连） */
    private var manualDisconnect = false

    /** 是否成功连上过（用于断连后决定是否走自定义重连） */
    private var hasConnectedOnce = false

    /**
     * 运行时动态订阅主题 → QoS 映射；重连成功后优先恢复此集合。
     * 使用 LinkedHashMap 保持订阅顺序稳定。
     */
    private val dynamicSubscribeTopics = linkedMapOf<String, Int>()

    /** 注册内部事件接收器；传 null 表示清空 */
    internal fun setEvents(events: MqttConnectionEvents?) {
        this.events = events
    }

    /** 当前是否已连接 Broker */
    fun isConnected(): Boolean = mqttClient?.isConnected == true

    /** 获取底层 Paho 客户端（高级场景使用，一般业务无需直接访问） */
    fun getClient(): PahoMqttClient? = mqttClient

    fun getSubscribedTopics(): Set<String> {
        synchronized(lock) {
            return dynamicSubscribeTopics.keys.toSet()
        }
    }

    internal fun hasConnectedOnce(): Boolean = synchronized(lock) { hasConnectedOnce }

    internal fun isManualDisconnect(): Boolean = synchronized(lock) { manualDisconnect }

    internal fun currentConfig(): MqttConfig? = synchronized(lock) { currentConfig }

    /**
     * 建立连接。
     *
     * 必填校验失败或 Paho 抛错时返回 false。
     * **注意**：本方法同步阻塞，请勿在主线程直接调用。
     *
     * @return 调用结束时是否已连接
     */
    fun connect(config: MqttConfig): Boolean {
        val address = normalizeAddress(config.brokerAddress)
        if (address.isNullOrBlank() || config.clientId.isNullOrBlank()) {
            MqttLog.logger(tag, "MQTT 连接参数不完整（address/clientId），跳过连接")
            return false
        }
        if (config.requireAuth && (config.username.isNullOrBlank() || config.password.isNullOrBlank())) {
            MqttLog.logger(tag, "MQTT 鉴权参数不完整（username/password），跳过连接")
            return false
        }
        synchronized(lock) {
            currentConfig = config
            manualDisconnect = false
            seedDynamicTopicsFromConfigLocked(config)
            if (mqttClient?.isConnected == true) {
                return true
            }
        }
        return try {
            synchronized(lock) {
                closeClientLocked()
                mqttClient = PahoMqttClient(address, config.clientId, MemoryPersistence()).also { client ->
                    client.setCallback(this)
                }
            }
            mqttClient?.connect(buildOptions(config))
            isConnected()
        } catch (e: MqttException) {
            MqttLog.logger(tag, "MQTT 连接失败: ${e.message}")
            synchronized(lock) {
                closeClientLocked()
            }
            events?.onError(e)
            false
        }
    }

    /**
     * 自定义重连：复用已有 Paho 客户端再次 connect。
     *
     * @return 调用后是否已连接
     */
    internal fun reconnect(): Boolean {
        val config = currentConfig() ?: return false
        if (isManualDisconnect()) {
            return false
        }
        val client = mqttClient
        if (client == null) {
            return connect(config)
        }
        return try {
            if (client.isConnected) {
                true
            } else {
                client.connect(buildOptions(config))
                client.isConnected
            }
        } catch (e: MqttException) {
            MqttLog.logger(tag, "MQTT 重连失败: ${e.message}")
            events?.onError(e)
            false
        }
    }

    /**
     * 主动断开并释放资源；会先退订当前登记主题。
     */
    fun disconnect() {
        synchronized(lock) {
            manualDisconnect = true
            val unsubscribeTopics = buildUnsubscribeTopicsLocked()
            currentConfig = null
            hasConnectedOnce = false
            dynamicSubscribeTopics.clear()
            try {
                val client = mqttClient
                if (client != null && client.isConnected && unsubscribeTopics.isNotEmpty()) {
                    client.unsubscribe(unsubscribeTopics)
                }
                client?.takeIf { it.isConnected }?.disconnect()
            } catch (e: MqttException) {
                MqttLog.logger(tag, "MQTT 断开异常: ${e.message}")
            } finally {
                closeClientLocked()
            }
        }
    }

    /**
     * 发布文本消息。
     *
     * @return 是否发送成功（未连接或异常返回 false）
     */
    @JvmOverloads
    fun publish(
        topic: String,
        payload: String,
        qos: Int = currentConfig?.defaultPublishQos ?: MqttConfig.DEFAULT_PUBLISH_QOS,
        retained: Boolean = currentConfig?.defaultPublishRetained ?: false,
    ): Boolean = publishInternal(topic, payload, qos, retained)

    /**
     * 发布二进制消息。
     *
     * @return 是否发送成功
     */
    @JvmOverloads
    fun publish(
        topic: String,
        payload: ByteArray,
        qos: Int = currentConfig?.defaultPublishQos ?: MqttConfig.DEFAULT_PUBLISH_QOS,
        retained: Boolean = currentConfig?.defaultPublishRetained ?: false,
    ): Boolean {
        if (topic.isBlank()) {
            return false
        }
        val message = MqttMessage(payload).apply {
            this.qos = qos
            isRetained = retained
        }
        return publish(topic, message)
    }

    /** 发布已组装的 [MqttMessage] */
    fun publish(topic: String, message: MqttMessage): Boolean {
        synchronized(lock) {
            val client = mqttClient ?: return false
            if (!client.isConnected) {
                return false
            }
            return try {
                client.publish(topic, message)
                true
            } catch (e: MqttException) {
                MqttLog.logger(tag, "发送消息失败: ${e.message}")
                false
            }
        }
    }

    /**
     * 运行时追加订阅。未连接时仍会登记主题，待连上后自动恢复。
     *
     * @return 是否全部订阅成功（未连接时返回 false，但主题已缓存）
     */
    @JvmOverloads
    fun subscribe(topics: Array<String>, qos: IntArray? = null): Boolean {
        val validTopics = topics.filter { it.isNotBlank() }.distinct()
        if (validTopics.isEmpty()) {
            return true
        }
        synchronized(lock) {
            val qosArray = qos?.takeIf { it.size == validTopics.size }
                ?: IntArray(validTopics.size) { MqttConfig.DEFAULT_SUBSCRIBE_QOS }
            validTopics.forEachIndexed { index, topic ->
                dynamicSubscribeTopics[topic] = qosArray[index]
            }
            val client = mqttClient
            if (client == null || !client.isConnected) {
                return false
            }
            return try {
                client.subscribe(validTopics.toTypedArray(), qosArray)
                true
            } catch (e: MqttException) {
                MqttLog.logger(tag, "MQTT 动态订阅失败: ${e.message}")
                false
            }
        }
    }

    /**
     * 运行时退订主题，并从动态集合中移除。
     *
     * @return 是否全部退订成功（未连接时视为成功，仅更新本地登记）
     */
    fun unsubscribe(topics: Array<String>): Boolean {
        val validTopics = topics.filter { it.isNotBlank() }.distinct()
        if (validTopics.isEmpty()) {
            return true
        }
        synchronized(lock) {
            validTopics.forEach { dynamicSubscribeTopics.remove(it) }
            val client = mqttClient
            if (client == null || !client.isConnected) {
                return true
            }
            return try {
                client.unsubscribe(validTopics.toTypedArray())
                true
            } catch (e: MqttException) {
                MqttLog.logger(tag, "MQTT 动态退订失败: ${e.message}")
                false
            }
        }
    }

    /**
     * 将当前动态订阅同步为 [desiredTopics]（diff 订退）。
     *
     * @return diff 结果；未连接时仍会更新本地登记
     */
    @JvmOverloads
    fun syncTopics(
        desiredTopics: Collection<String>,
        qos: Int = MqttConfig.DEFAULT_SUBSCRIBE_QOS,
    ): TopicDiff.Result {
        val desired = desiredTopics.filter { it.isNotBlank() }.toSet()
        val current: Set<String>
        synchronized(lock) {
            current = dynamicSubscribeTopics.keys.toSet()
        }
        val diff = TopicDiff.diff(current, desired)
        if (diff.toUnsubscribe.isNotEmpty()) {
            unsubscribe(diff.toUnsubscribe.toTypedArray())
        }
        if (diff.toSubscribe.isNotEmpty()) {
            val topicArray = diff.toSubscribe.toTypedArray()
            subscribe(topicArray, IntArray(topicArray.size) { qos })
        }
        return diff
    }

    /**
     * 连接/重连成功后恢复订阅。由 Client 在串行 Dispatcher 上调用。
     */
    internal fun resubscribeIfNeeded() {
        val config = currentConfig() ?: return
        if (!isConnected()) {
            return
        }
        subscribeIfNeeded(config)
    }

    private fun publishInternal(
        topic: String,
        payload: String,
        qos: Int,
        retained: Boolean,
    ): Boolean {
        if (topic.isBlank()) {
            return false
        }
        val message = MqttMessage(payload.toByteArray(StandardCharsets.UTF_8)).apply {
            this.qos = qos
            isRetained = retained
        }
        return publish(topic, message)
    }

    /** 由配置构建 Paho 连接参数（鉴权 / keepAlive / 自动重连 / LWT） */
    private fun buildOptions(config: MqttConfig): MqttConnectionOptions {
        val usePahoAutoReconnect = config.automaticReconnect && !config.usesCustomReconnect()
        return MqttConnectionOptions().apply {
            isCleanStart = config.cleanStart
            if (config.username.isNotBlank()) {
                userName = config.username
            }
            if (config.password.isNotBlank()) {
                setPassword(config.password.toByteArray(StandardCharsets.UTF_8))
            }
            isAutomaticReconnect = usePahoAutoReconnect
            connectionTimeout = config.connectionTimeoutSeconds
            keepAliveInterval = config.keepAliveSeconds
            if (usePahoAutoReconnect) {
                val minDelay = config.reconnectMinDelaySeconds
                    ?: MqttConfig.PAHO_DEFAULT_RECONNECT_MIN_DELAY_SECONDS
                val maxDelay = config.reconnectMaxDelaySeconds
                    ?: MqttConfig.PAHO_DEFAULT_RECONNECT_MAX_DELAY_SECONDS
                setAutomaticReconnectDelay(minDelay, maxDelay)
            }
            config.lwt?.let { lwt ->
                val willMsg = MqttMessage(lwt.message.toByteArray(StandardCharsets.UTF_8)).apply {
                    qos = lwt.qos
                    isRetained = lwt.retained
                }
                setWill(lwt.topic, willMsg)
            }
        }
    }

    /** 将配置中的初始订阅主题并入动态集合（不覆盖已有 QoS） */
    private fun seedDynamicTopicsFromConfigLocked(config: MqttConfig) {
        val topics = config.subscribeTopics?.filter { it.isNotBlank() } ?: return
        if (topics.isEmpty()) {
            return
        }
        val qos = config.subscribeQos?.takeIf { it.size == topics.size }
        topics.forEachIndexed { index, topic ->
            if (!dynamicSubscribeTopics.containsKey(topic)) {
                dynamicSubscribeTopics[topic] =
                    qos?.get(index) ?: MqttConfig.DEFAULT_SUBSCRIBE_QOS
            }
        }
    }

    /** 连接/重连成功后恢复订阅：优先动态集合，否则用配置初始主题 */
    private fun subscribeIfNeeded(config: MqttConfig) {
        val entries = synchronized(lock) {
            if (dynamicSubscribeTopics.isNotEmpty()) {
                dynamicSubscribeTopics.toList()
            } else {
                val topics = config.subscribeTopics?.filter { it.isNotBlank() }?.distinct().orEmpty()
                val qos = config.subscribeQos?.takeIf { it.size == topics.size }
                topics.mapIndexed { index, topic ->
                    topic to (qos?.get(index) ?: MqttConfig.DEFAULT_SUBSCRIBE_QOS)
                }
            }
        }
        if (entries.isEmpty()) {
            return
        }
        val topicArray = entries.map { it.first }.toTypedArray()
        val qosArray = entries.map { it.second }.toIntArray()
        try {
            mqttClient?.subscribe(topicArray, qosArray)
            synchronized(lock) {
                entries.forEach { (topic, qos) -> dynamicSubscribeTopics[topic] = qos }
            }
        } catch (e: MqttException) {
            MqttLog.logger(tag, "MQTT 订阅失败: ${e.message}")
        }
    }

    /** 计算主动断开前需要退订的主题 */
    private fun buildUnsubscribeTopicsLocked(): Array<String> {
        if (dynamicSubscribeTopics.isNotEmpty()) {
            return dynamicSubscribeTopics.keys.toTypedArray()
        }
        return currentConfig?.subscribeTopics
            ?.filter { it.isNotBlank() }
            ?.distinct()
            ?.toTypedArray()
            ?: emptyArray()
    }

    /** 补全 broker 地址协议前缀（缺省时默认 tcp://） */
    private fun normalizeAddress(address: String?): String? {
        if (address.isNullOrBlank()) {
            return null
        }
        val trimmed = address.trim()
        if (trimmed.startsWith("tcp://") || trimmed.startsWith("ssl://")
            || trimmed.startsWith("ws://") || trimmed.startsWith("wss://")
        ) {
            return trimmed
        }
        return "tcp://$trimmed"
    }

    /** 关闭并置空 Paho 客户端 */
    private fun closeClientLocked() {
        try {
            mqttClient?.close()
        } catch (_: MqttException) {
        }
        mqttClient = null
    }

    override fun disconnected(disconnectResponse: MqttDisconnectResponse?) {
        MqttLog.logger(tag, "MQTT 已断开: $disconnectResponse")
        if (isManualDisconnect()) {
            return
        }
        events?.onDisconnected()
    }

    override fun mqttErrorOccurred(exception: MqttException?) {
        MqttLog.logger(tag, "MQTT 错误: ${exception?.message}")
        events?.onError(exception)
    }

    override fun messageArrived(topic: String?, message: MqttMessage?) {
        if (topic.isNullOrBlank() || message == null) {
            return
        }
        val payloadBytes = message.payload ?: ByteArray(0)
        val raw = MqttRawMessage(
            topic = topic,
            payload = payloadBytes,
            qos = message.qos,
            retained = message.isRetained,
        )
        events?.onMessage(raw)
    }

    override fun deliveryComplete(token: IMqttToken?) {
        // 2.0 不再对外提供投递完成回调
    }

    override fun connectComplete(reconnect: Boolean, serverURI: String?) {
        MqttLog.logger(tag, "MQTT 连接完成 reconnect=$reconnect uri=$serverURI")
        synchronized(lock) {
            hasConnectedOnce = true
        }
        events?.onConnected(reconnect)
    }

    override fun authPacketArrived(reasonCode: Int, properties: MqttProperties?) {
        // MQTT v5 增强认证扩展点；当前业务使用用户名密码，无需处理
    }

    companion object {
        private const val TAG = "MqttConnection"
    }
}
