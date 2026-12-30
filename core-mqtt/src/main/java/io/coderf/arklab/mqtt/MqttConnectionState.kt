package io.coderf.arklab.mqtt

/**
 * MQTT 连接状态，供 [MqttClient.connectionState] 重放当前值。
 *
 * 与旧回调语义对应：连接成功、意外断连、自定义重连进度、重连耗尽与协议错误。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
sealed class MqttConnectionState {

    /** 未连接（含主动断开之后） */
    data object Disconnected : MqttConnectionState()

    /** 首次连接或自定义重连正在发起 connect */
    data object Connecting : MqttConnectionState()

    /**
     * 已连接 Broker。
     *
     * @property reconnect `true` 表示断线后的重连成功
     */
    data class Connected(val reconnect: Boolean) : MqttConnectionState()

    /**
     * 自定义有限次重连：已安排下一次尝试。
     *
     * Paho 无限自动重连模式不会进入本状态。
     *
     * @property attempt 当前为第几次重连（从 1 开始）
     * @property maxAttempts 最大重连次数
     * @property nextRetryDelaySeconds 距离下次发起连接还有多少秒
     */
    data class Reconnecting(
        val attempt: Int,
        val maxAttempts: Int,
        val nextRetryDelaySeconds: Int,
    ) : MqttConnectionState()

    /** 已达最大自定义重连次数，不再重连 */
    data object ReconnectExhausted : MqttConnectionState()

    /**
     * 连接失败或协议级错误。
     *
     * @property exception 原因；可能为 null
     */
    data class Error(val exception: Throwable?) : MqttConnectionState()
}
