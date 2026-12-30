package io.coderf.arklab.ws.core

import io.coderf.arklab.ws.WsChannelBinder
import io.coderf.arklab.ws.WsConfig
import io.coderf.arklab.ws.WsException
import io.coderf.arklab.ws.WsRawMessage
import io.coderf.arklab.ws.internal.ChannelDiff
import io.coderf.arklab.ws.internal.WsConnectionEvents
import io.coderf.arklab.ws.utils.WsLog
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 可独立实例化的 WebSocket 连接封装（OkHttp）。
 *
 * ## 设计要点
 * - 每个实例独立 OkHttp WebSocket，多实例互不影响
 * - 支持 Header / Query 鉴权、匿名直连、协议 ping
 * - 支持运行时 [syncChannels]；真正的订退帧由可选 [WsChannelBinder] 编码
 * - 连接参数全部来自 [WsConfig]，库内无硬编码业务配置
 *
 * 本类只负责单次 open / close 与「是否 manualDisconnect」；重连策略由
 * [io.coderf.arklab.ws.WsClient] 协程驱动。握手结果通过 [WsConnectionEvents] 回流，
 * 不面向业务公开回调。一般业务请使用根包入口 [io.coderf.arklab.ws.WsClient]。
 *
 * @param tag 日志 Tag，便于多实例区分
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/10/30
 * @updated 2026/12/30 11:00
 */
class WsConnection @JvmOverloads constructor(
    private val tag: String = TAG,
) {

    private val lock = Any()

    private var okHttpClient: OkHttpClient? = null
    private var webSocket: WebSocket? = null
    private var currentConfig: WsConfig? = null
    private var events: WsConnectionEvents? = null
    private var channelBinder: WsChannelBinder? = null

    private var manualDisconnect = false
    private var hasConnectedOnce = false

    /** 握手进行中或 socket 仍存活；不表示已 onOpen */
    private val openingOrOpen = AtomicBoolean(false)

    /**
     * 握手是否已完成。
     *
     * 仅在 [WebSocketListener.onOpen] 之后为 true；完成前 [isConnected] 必须为 false。
     */
    private val socketOpened = AtomicBoolean(false)

    /** 运行时逻辑频道登记（保持顺序） */
    private val dynamicChannels = linkedSetOf<String>()

    /** 注册内部事件接收器；传 null 表示清空（internal：仅 [io.coderf.arklab.ws.internal.ConnectionWsTransport] 使用） */
    internal fun setEvents(events: WsConnectionEvents?) {
        synchronized(lock) {
            this.events = events
        }
    }

    /**
     * 当前是否已完成握手。
     *
     * OkHttp `newWebSocket` 返回后到 `onOpen` 之前仍处于握手中，此时返回 false，
     * 避免 Client / Session 把 in-flight 当成已连接。
     */
    fun isConnected(): Boolean = socketOpened.get() && webSocket != null

    /** 当前已登记逻辑频道快照 */
    fun getSubscribedChannels(): Set<String> {
        synchronized(lock) {
            return dynamicChannels.toSet()
        }
    }

    /** 是否处于主动断开状态 */
    fun isManualDisconnect(): Boolean = synchronized(lock) { manualDisconnect }

    /** 最近一次连接配置；未连接过为 null */
    fun currentConfig(): WsConfig? = synchronized(lock) { currentConfig }

    /**
     * 设置逻辑频道同步扩展点。
     * 未设置时 [syncChannels] 仅更新本地登记，不向对端发帧。
     */
    fun setChannelBinder(binder: WsChannelBinder?) {
        synchronized(lock) {
            channelBinder = binder
        }
    }

    /**
     * 发起 WebSocket 握手（异步）。
     *
     * 必填校验：
     * - 始终要求 url 非空且为 ws/wss
     * - 当 [WsConfig.requireAuth] 为 true 时，要求 Token / headers / query 至少一项有效
     *
     * 若已连接则短路：直接派发 [WsConnectionEvents.onConnected](isReconnect)。
     *
     * @param isReconnect 是否属于断线重连
     * @return true 表示已启动建连流程；false 表示配置非法已拒绝（调用方应结束 in-flight）
     */
    fun connect(config: WsConfig, isReconnect: Boolean): Boolean {
        @Suppress("SENSELESS_COMPARISON")
        if (config == null) {
            WsLog.logger(tag, "WsConfig 为 null，跳过连接")
            return false
        }
        val resolved = resolveConfig(config)
        if (!validateConfig(resolved)) {
            return false
        }
        synchronized(lock) {
            currentConfig = resolved
            manualDisconnect = false
            seedChannelsFromConfigLocked(resolved)
            if (isConnected()) {
                dispatchConnected(isReconnect)
                return true
            }
            openSocketLocked(resolved, isReconnect)
        }
        return true
    }

    /** 主动断开并释放资源；不会触发 [WsConnectionEvents.onDisconnected] / 重连 */
    fun disconnect() {
        synchronized(lock) {
            manualDisconnect = true
            currentConfig = null
            hasConnectedOnce = false
            dynamicChannels.clear()
            closeSocketLocked(code = 1000, reason = "manual disconnect")
        }
    }

    /**
     * 发送文本帧。
     *
     * @return 是否成功入队
     */
    fun send(text: String?): Boolean {
        if (text.isNullOrEmpty()) {
            return false
        }
        synchronized(lock) {
            val socket = webSocket ?: return false
            if (!isConnected()) {
                return false
            }
            return try {
                socket.send(text)
            } catch (e: Exception) {
                WsLog.logger(tag, "发送文本失败: ${e.message}")
                false
            }
        }
    }

    /**
     * 发送二进制帧。
     *
     * @return 是否成功入队
     */
    fun send(payload: ByteArray?): Boolean {
        if (payload == null || payload.isEmpty()) {
            return false
        }
        synchronized(lock) {
            val socket = webSocket ?: return false
            if (!isConnected()) {
                return false
            }
            return try {
                socket.send(payload.toByteString())
            } catch (e: Exception) {
                WsLog.logger(tag, "发送二进制失败: ${e.message}")
                false
            }
        }
    }

    /**
     * 追加逻辑频道登记；连上后通过 [WsChannelBinder] 通知宿主发订帧。
     */
    fun subscribe(channels: Collection<String>?) {
        val valid = channels.orEmpty().mapNotNull { it?.trim()?.takeIf { c -> c.isNotEmpty() } }.distinct()
        if (valid.isEmpty()) {
            return
        }
        val desired: Set<String>
        val binder: WsChannelBinder?
        val connected: Boolean
        synchronized(lock) {
            dynamicChannels.addAll(valid)
            desired = dynamicChannels.toSet()
            binder = channelBinder
            connected = isConnected()
        }
        if (connected && binder != null) {
            binder.onChannelsChanged(desired, valid.toSet(), emptySet())
        }
    }

    /** 从登记中移除频道 */
    fun unsubscribe(channels: Collection<String>?) {
        val valid = channels.orEmpty().mapNotNull { it?.trim()?.takeIf { c -> c.isNotEmpty() } }.distinct()
        if (valid.isEmpty()) {
            return
        }
        val desired: Set<String>
        val binder: WsChannelBinder?
        val connected: Boolean
        synchronized(lock) {
            valid.forEach { dynamicChannels.remove(it) }
            desired = dynamicChannels.toSet()
            binder = channelBinder
            connected = isConnected()
        }
        if (connected && binder != null) {
            binder.onChannelsChanged(desired, emptySet(), valid.toSet())
        }
    }

    /**
     * 将逻辑频道同步为 [desiredChannels]（diff 后回调 binder）。
     */
    fun syncChannels(desiredChannels: Collection<String>?): ChannelDiff.Result {
        val desired = desiredChannels.orEmpty()
            .mapNotNull { it?.trim()?.takeIf { c -> c.isNotEmpty() } }
            .toSet()
        val current: Set<String>
        val binder: WsChannelBinder?
        val connected: Boolean
        synchronized(lock) {
            current = dynamicChannels.toSet()
            dynamicChannels.clear()
            dynamicChannels.addAll(desired)
            binder = channelBinder
            connected = isConnected()
        }
        val diff = ChannelDiff.diff(current, desired)
        if (connected && binder != null && diff.hasChanges()) {
            binder.onChannelsChanged(desired, diff.toSubscribe, diff.toUnsubscribe)
        } else if (!connected) {
            WsLog.logger(tag, "尚未连接，频道已缓存 count=${desired.size}")
        }
        return diff
    }

    /**
     * 连接成功后恢复频道通知（由 [io.coderf.arklab.ws.WsClient] 在 onConnected 时调用）。
     *
     * reconnect 且配置 [WsConfig.resubscribeOnReconnect] 为 false 时跳过。
     */
    fun restoreChannelsIfNeeded(reconnect: Boolean) {
        val config = synchronized(lock) { currentConfig } ?: return
        if (reconnect && !config.resubscribeOnReconnect) {
            return
        }
        notifyChannelsOnConnected()
    }

    /** 解析 TokenProvider 覆盖 authToken */
    private fun resolveConfig(config: WsConfig): WsConfig {
        val fresh = config.authTokenProvider?.token()?.takeIf { it.isNotBlank() }
        if (fresh.isNullOrBlank() || fresh == config.authToken) {
            return config
        }
        return WsConfig.builder()
            .url(config.url)
            .authToken(fresh)
            .authHeaderName(config.authHeaderName)
            .authInQuery(config.authInQuery)
            .headers(config.headers)
            .queryParams(config.queryParams)
            .connectionTimeoutSeconds(config.connectionTimeoutSeconds)
            .readTimeoutSeconds(config.readTimeoutSeconds)
            .writeTimeoutSeconds(config.writeTimeoutSeconds)
            .pingIntervalSeconds(config.pingIntervalSeconds)
            .automaticReconnect(config.automaticReconnect)
            .subscribeChannels(*(config.subscribeChannels ?: emptyArray()))
            .resubscribeOnReconnect(config.resubscribeOnReconnect)
            .requireAuth(config.requireAuth)
            .maxReconnectAttempts(config.maxReconnectAttempts)
            .reconnectIntervalSeconds(config.reconnectIntervalSeconds)
            .reconnectMinDelaySeconds(config.reconnectMinDelaySeconds)
            .reconnectMaxDelaySeconds(config.reconnectMaxDelaySeconds)
            .authTokenProvider(config.authTokenProvider)
            .build()
    }

    private fun validateConfig(config: WsConfig): Boolean {
        // isNullOrBlank：兼容 Java 写入的平台 null 字符串
        val url = config.url?.trim().orEmpty()
        if (url.isBlank() || (!url.startsWith("ws://") && !url.startsWith("wss://"))) {
            WsLog.logger(tag, "WS 连接参数不完整（url 须为 ws:// 或 wss://），跳过连接")
            return false
        }
        if (config.requireAuth && !hasAuthMaterial(config)) {
            WsLog.logger(tag, "WS 鉴权参数不完整（token/headers/query），跳过连接")
            return false
        }
        return true
    }

    private fun hasAuthMaterial(config: WsConfig): Boolean {
        if (!config.authToken.isNullOrBlank()) {
            return true
        }
        if (config.headers.any { !it.key.isNullOrBlank() && !it.value.isNullOrBlank() }) {
            return true
        }
        if (config.queryParams.any { !it.key.isNullOrBlank() && !it.value.isNullOrBlank() }) {
            return true
        }
        return false
    }

    private fun seedChannelsFromConfigLocked(config: WsConfig) {
        val channels = config.subscribeChannels
            ?.mapNotNull { it?.trim()?.takeIf { c -> c.isNotEmpty() } }
            ?: return
        channels.forEach { dynamicChannels.add(it) }
    }

    private fun openSocketLocked(config: WsConfig, isReconnect: Boolean) {
        closeSocketLocked(code = 1001, reason = "reopen")
        val request = buildRequest(config) ?: run {
            dispatchError(WsException("无法构建 WebSocket Request（URL 非法）"))
            return
        }
        val client = buildOkHttpClient(config)
        okHttpClient = client
        openingOrOpen.set(true)
        socketOpened.set(false)
        // 日志用配置原始 ws/wss，避免 OkHttp Request.url 把 wss 显示成 https 造成误解
        WsLog.logger(tag, "WS 发起连接 reconnect=$isReconnect url=${sanitizeUrlForLog(config.url)}")
        webSocket = client.newWebSocket(request, createListener(config))
    }

    private fun buildOkHttpClient(config: WsConfig): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(config.connectionTimeoutSeconds.toLong().coerceAtLeast(1), TimeUnit.SECONDS)
            .writeTimeout(config.writeTimeoutSeconds.toLong().coerceAtLeast(0), TimeUnit.SECONDS)
        if (config.readTimeoutSeconds > 0) {
            builder.readTimeout(config.readTimeoutSeconds.toLong(), TimeUnit.SECONDS)
        } else {
            builder.readTimeout(0, TimeUnit.SECONDS)
        }
        if (config.pingIntervalSeconds > 0) {
            builder.pingInterval(config.pingIntervalSeconds.toLong(), TimeUnit.SECONDS)
        }
        return builder.build()
    }

    private fun buildRequest(config: WsConfig): Request? {
        val httpSchemeUrl = config.url.trim()
            .replaceFirst("ws://", "http://")
            .replaceFirst("wss://", "https://")
        val parsed = httpSchemeUrl.toHttpUrlOrNull() ?: return null
        val urlBuilder = parsed.newBuilder()
        config.queryParams.forEach { (k, v) ->
            if (k.isNotBlank()) {
                urlBuilder.setQueryParameter(k, v)
            }
        }
        if (config.authToken.isNotBlank() && config.authInQuery && config.authHeaderName.isNotBlank()) {
            urlBuilder.setQueryParameter(config.authHeaderName, config.authToken)
        }
        val httpUrl = urlBuilder.build()
        val wsUrl = httpUrl.toString()
            .replaceFirst("http://", "ws://")
            .replaceFirst("https://", "wss://")
        val requestBuilder = Request.Builder().url(wsUrl)
        config.headers.forEach { (k, v) ->
            if (k.isNotBlank()) {
                requestBuilder.header(k, v)
            }
        }
        if (config.authToken.isNotBlank() && !config.authInQuery && config.authHeaderName.isNotBlank()) {
            requestBuilder.header(config.authHeaderName, config.authToken)
        }
        return requestBuilder.build()
    }

    private fun createListener(config: WsConfig): WebSocketListener {
        return object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                WsLog.logger(tag, "WS 连接成功 code=${response.code}")
                val reconnect: Boolean
                synchronized(lock) {
                    if (manualDisconnect || currentConfig !== config && currentConfig?.url != config.url) {
                        // 配置已替换或已手动断开：丢弃过期回调，避免乱序 dispatchConnected
                        try {
                            webSocket.close(1000, "stale open")
                        } catch (_: Exception) {
                        }
                        return
                    }
                    reconnect = hasConnectedOnce
                    hasConnectedOnce = true
                    openingOrOpen.set(true)
                    socketOpened.set(true)
                }
                dispatchConnected(reconnect)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val bytes = text.toByteArray(StandardCharsets.UTF_8)
                eventsSnapshot()?.onMessage(
                    WsRawMessage(payload = bytes, isBinary = false),
                )
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                eventsSnapshot()?.onMessage(
                    WsRawMessage(payload = bytes.toByteArray(), isBinary = true),
                )
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                WsLog.logger(tag, "WS onClosing code=$code reason=$reason")
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                WsLog.logger(tag, "WS onClosed code=$code reason=$reason")
                val shouldDispatch: Boolean
                synchronized(lock) {
                    if (this@WsConnection.webSocket !== webSocket) {
                        // onFailure 已清理，或已是新 socket：忽略过期关闭回调
                        return
                    }
                    openingOrOpen.set(false)
                    socketOpened.set(false)
                    this@WsConnection.webSocket = null
                    shouldDispatch = !manualDisconnect
                }
                if (shouldDispatch) {
                    dispatchDisconnected()
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                WsLog.logger(tag, "WS onFailure: ${t.message} code=${response?.code}")
                val shouldDispatch: Boolean
                synchronized(lock) {
                    if (this@WsConnection.webSocket !== webSocket) {
                        return
                    }
                    openingOrOpen.set(false)
                    socketOpened.set(false)
                    this@WsConnection.webSocket = null
                    shouldDispatch = !manualDisconnect
                }
                dispatchError(WsException(t.message, t))
                if (shouldDispatch) {
                    dispatchDisconnected()
                }
            }
        }
    }

    private fun notifyChannelsOnConnected() {
        val desired: Set<String>
        val binder: WsChannelBinder?
        synchronized(lock) {
            desired = dynamicChannels.toSet()
            binder = channelBinder
        }
        if (desired.isEmpty() || binder == null) {
            return
        }
        binder.onChannelsChanged(desired, desired, emptySet())
    }

    private fun eventsSnapshot(): WsConnectionEvents? = synchronized(lock) { events }

    private fun dispatchConnected(reconnect: Boolean) {
        eventsSnapshot()?.onConnected(reconnect)
    }

    private fun dispatchDisconnected() {
        eventsSnapshot()?.onDisconnected()
    }

    private fun dispatchError(exception: WsException) {
        eventsSnapshot()?.onError(exception)
    }

    private fun closeSocketLocked(code: Int, reason: String) {
        openingOrOpen.set(false)
        socketOpened.set(false)
        try {
            webSocket?.close(code, reason)
        } catch (_: Exception) {
        }
        try {
            webSocket?.cancel()
        } catch (_: Exception) {
        }
        webSocket = null
        // 不 shutdown dispatcher：每次建连新建 Client，交由 GC；避免误伤进程内其它 OkHttp
        okHttpClient = null
    }

    /**
     * 日志脱敏：去掉 query 中可能含 Token 的部分；
     * 若传入 OkHttp 规范化后的 http(s) 地址，还原为 ws(s) 便于阅读。
     */
    private fun sanitizeUrlForLog(url: String): String {
        val display = url.trim()
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        val idx = display.indexOf('?')
        return if (idx >= 0) display.substring(0, idx) + "?***" else display
    }

    companion object {
        private const val TAG = "WsConnection"
    }
}
