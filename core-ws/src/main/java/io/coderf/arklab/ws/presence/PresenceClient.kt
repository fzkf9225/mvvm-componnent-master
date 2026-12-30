package io.coderf.arklab.ws.presence

import io.coderf.arklab.ws.WsClient
import io.coderf.arklab.ws.WsConfig
import io.coderf.arklab.ws.WsConnectResult
import io.coderf.arklab.ws.WsConnectionState
import io.coderf.arklab.ws.WsOpResult
import io.coderf.arklab.ws.WsSendResult
import io.coderf.arklab.ws.utils.WsLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * 用户在线专用 WebSocket 客户端（OkHttp）。
 *
 * 内部组合独立的协程 [WsClient]，可与其它业务 WebSocket 通道同时存在。
 * 支持通过文本帧发送应用层心跳 / 离线消息（无 MQTT 主题）；
 * 连接结果通过 [connect] 返回，状态见 [connectionState]。
 *
 * 应用层定时心跳请配合 [HeartbeatScheduler] 使用；
 * 完整生命周期编排见 [PresenceManager] 接口（由宿主 App 实现）。
 *
 * @param parentScope 可选宿主 Scope（如 applicationScope）
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/10/30
 * @updated 2026/12/30 11:00
 */
class PresenceClient(
    parentScope: CoroutineScope? = null,
) {

    /** 独立协程客户端，与业务通道隔离 */
    private val client = WsClient(TAG, parentScope)

    /** 最近一次用于建连的配置 */
    private var currentInfo: PresenceConfig? = null

    /** 连接状态 */
    val connectionState: StateFlow<WsConnectionState> = client.connectionState

    /** 是否已连接 */
    fun isConnected(): Boolean = client.isConnected()

    /**
     * 使用 [PresenceConfig] 建立（或重建）WebSocket 连接。
     *
     * 必填字段缺失时返回 [WsConnectResult.Failure]。
     */
    suspend fun connect(info: PresenceConfig): WsConnectResult {
        @Suppress("SENSELESS_COMPARISON")
        if (info == null) {
            WsLog.logger(TAG, "PresenceConfig 为 null，跳过连接")
            return WsConnectResult.Failure(
                IllegalArgumentException("PresenceConfig 连接参数不完整"),
            )
        }
        if (!validateConfig(info)) {
            WsLog.logger(TAG, "WebSocket 连接参数不完整，跳过连接")
            return WsConnectResult.Failure(
                IllegalArgumentException("PresenceConfig 连接参数不完整"),
            )
        }
        currentInfo = info
        val config = buildWsConfig(info)
        return client.connect(config)
    }

    /** 主动断开 WebSocket */
    suspend fun disconnect(): WsOpResult {
        currentInfo = null
        return client.disconnect()
    }

    /** 释放内部 Client */
    fun shutdown() {
        currentInfo = null
        client.shutdown()
    }

    /** 获取当前缓存的连接信息 */
    fun getCurrentInfo(): PresenceConfig? = currentInfo

    /**
     * 发送一条文本帧（通用）。
     */
    suspend fun send(text: String): WsSendResult = client.send(text)

    /**
     * 主动发送离线消息（由宿主组装完整 JSON / 协议帧后传入）。
     */
    suspend fun sendOffline(payload: String): WsSendResult = send(payload)

    /**
     * 发送一条应用层心跳消息（文本帧）。
     */
    suspend fun sendHeartbeat(payload: String): WsSendResult = send(payload)

    /**
     * 构造默认应用层心跳消息体（JSON）：`userId` + `heartbeatAt`。
     *
     * 若服务端约定不同格式，宿主 App 可自行组装 payload 后调用 [sendHeartbeat]。
     *
     * @param userId 用户 ID，可为 null
     * @return JSON 格式心跳消息体
     */
    fun buildHeartbeatPayload(userId: Long?): String {
        return """{"userId":${userId ?: "null"},"heartbeatAt":${System.currentTimeMillis()}}"""
    }

    private fun validateConfig(info: PresenceConfig): Boolean {
        if (info.url.isNullOrBlank()) {
            return false
        }
        if (!info.requireAuth) {
            return true
        }
        val hasToken = !info.authToken.isNullOrBlank()
        val hasHeaders = info.headers.any { it.key.isNotBlank() && it.value.isNotBlank() }
        val hasQuery = info.queryParams.any { it.key.isNotBlank() && it.value.isNotBlank() }
        val hasProvider = info.authTokenProvider != null
        return hasToken || hasHeaders || hasQuery || hasProvider
    }

    private fun buildWsConfig(info: PresenceConfig): WsConfig {
        val pingInterval = info.pingIntervalSeconds.takeIf { it > 0 }
            ?: PresenceConfig.DEFAULT_PING_INTERVAL_SECONDS
        val connectionTimeout = info.connectionTimeoutSeconds.takeIf { it > 0 }
            ?: PresenceConfig.DEFAULT_CONNECTION_TIMEOUT_SECONDS
        return WsConfig.builder()
            .url(info.url)
            .authToken(info.authToken)
            .authHeaderName(info.authHeaderName)
            .authInQuery(info.authInQuery)
            .headers(info.headers)
            .queryParams(info.queryParams)
            .pingIntervalSeconds(pingInterval)
            .connectionTimeoutSeconds(connectionTimeout)
            .requireAuth(info.requireAuth)
            .maxReconnectAttempts(info.maxReconnectAttempts)
            .reconnectIntervalSeconds(info.reconnectIntervalSeconds)
            .authTokenProvider(info.authTokenProvider)
            .automaticReconnect(true)
            .build()
    }

    companion object {
        private const val TAG = "PresenceClient"
    }
}
