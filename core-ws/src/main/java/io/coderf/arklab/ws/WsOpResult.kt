package io.coderf.arklab.ws

/**
 * WebSocket 通用操作结果（断开、订退、syncChannels）。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
sealed class WsOpResult {

    /** 操作成功 */
    data object Success : WsOpResult()

    /**
     * 操作失败。
     *
     * @property cause 原因；未连接等场景可为 null
     */
    data class Failure(val cause: Throwable?) : WsOpResult()
}

/**
 * WebSocket 连接结果。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
sealed class WsConnectResult {

    /**
     * 连接成功或已处于连接态。
     *
     * @property reconnect `true` 表示本次结果来自断线重连成功
     */
    data class Success(val reconnect: Boolean) : WsConnectResult()

    /**
     * 连接失败（含参数非法）。
     *
     * @property cause 原因；可能为 null
     */
    data class Failure(val cause: Throwable?) : WsConnectResult()
}

/**
 * WebSocket 发送结果。
 *
 * Success 以 OkHttp `send()` 入队返回为准，不等待对端确认。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
sealed class WsSendResult {

    /** 发送调用成功入队 */
    data object Success : WsSendResult()

    /**
     * 未连接、内容为空或 OkHttp 抛错。
     *
     * @property cause 原因；可能为 null
     */
    data class Failure(val cause: Throwable?) : WsSendResult()
}
