package io.coderf.arklab.mqtt.internal

import io.coderf.arklab.mqtt.MqttRawMessage
import org.eclipse.paho.mqttv5.common.MqttException

/**
 * [io.coderf.arklab.mqtt.core.MqttConnection] 向 [io.coderf.arklab.mqtt.MqttClient] 投递的内部事件。
 *
 * 实现方必须立即返回：Paho 回调线程上只允许封装与非阻塞投递。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
internal interface MqttConnectionEvents {

    /** 连接完成（含 Paho 自动重连成功） */
    fun onConnected(reconnect: Boolean)

    /** 意外断连；主动 disconnect 不会触发 */
    fun onDisconnected()

    /** 协议级错误 */
    fun onError(exception: MqttException?)

    /** 下行原始消息 */
    fun onMessage(message: MqttRawMessage)
}
