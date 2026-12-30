package io.coderf.arklab.mqtt.internal

import io.coderf.arklab.mqtt.MqttConfig
import io.coderf.arklab.mqtt.internal.TopicDiff
import org.eclipse.paho.mqttv5.common.MqttMessage

/**
 * MQTT 同步传输抽象，供 [io.coderf.arklab.mqtt.MqttClient] 在单线程 Dispatcher 上调用。
 *
 * 生产实现为 [io.coderf.arklab.mqtt.core.MqttConnection]；单测可替换为内存 Fake。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
internal interface MqttTransport {

    /** 注册内部事件接收器；传 null 表示清空 */
    fun setEvents(events: MqttConnectionEvents?)

    /** 当前是否已连接 Broker */
    fun isConnected(): Boolean

    /** 已登记的动态订阅主题快照 */
    fun getSubscribedTopics(): Set<String>

    /** 是否成功连上过（用于决定意外断连后是否走自定义重连） */
    fun hasConnectedOnce(): Boolean

    /** 是否处于主动断开状态 */
    fun isManualDisconnect(): Boolean

    /** 最近一次连接配置；未连接过为 null */
    fun currentConfig(): MqttConfig?

    /**
     * 同步建立连接。
     *
     * @return 已连接或本次连接成功为 true
     */
    fun connect(config: MqttConfig): Boolean

    /**
     * 在已有 Paho 客户端上再次 connect（自定义重连）。
     *
     * @return 重连调用后是否已连接
     */
    fun reconnect(): Boolean

    /** 主动断开并释放资源 */
    fun disconnect()

    /** 追加订阅；未连接时仍登记主题 */
    fun subscribe(topics: Array<String>, qos: IntArray? = null): Boolean

    /** 退订主题 */
    fun unsubscribe(topics: Array<String>): Boolean

    /** 按目标集合 diff 订退 */
    fun syncTopics(desiredTopics: Collection<String>, qos: Int): TopicDiff.Result

    /** 同步发布，成功返回 true */
    fun publish(topic: String, payload: String, qos: Int, retained: Boolean): Boolean

    /** 同步发布已组装消息 */
    fun publish(topic: String, message: MqttMessage): Boolean

    /** 连接成功后恢复动态订阅；Fake 可空实现 */
    fun resubscribeIfNeeded()
}
