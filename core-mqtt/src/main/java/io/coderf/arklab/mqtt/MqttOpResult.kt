package io.coderf.arklab.mqtt

/**
 * MQTT 通用操作结果（断开、订退、syncTopics）。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
sealed class MqttOpResult {

    /** 操作成功 */
    data object Success : MqttOpResult()

    /**
     * 操作失败。
     *
     * @property cause 原因；未连接等场景可为 null
     */
    data class Failure(val cause: Throwable?) : MqttOpResult()
}

/**
 * MQTT 连接结果。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
sealed class MqttConnectResult {

    /**
     * 连接成功或已处于连接态。
     *
     * @property reconnect `true` 表示本次结果来自断线重连成功
     */
    data class Success(val reconnect: Boolean) : MqttConnectResult()

    /**
     * 连接失败（含参数非法）。
     *
     * @property cause 原因；可能为 null
     */
    data class Failure(val cause: Throwable?) : MqttConnectResult()
}

/**
 * MQTT 发布结果。
 *
 * Success 以 Paho `publish()` 调用返回为准，不默认等待 PUBACK。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
sealed class MqttPublishResult {

    /** 发布调用成功返回 */
    data object Success : MqttPublishResult()

    /**
     * 未连接、主题为空或 Paho 抛错。
     *
     * @property cause 原因；可能为 null
     */
    data class Failure(val cause: Throwable?) : MqttPublishResult()
}
