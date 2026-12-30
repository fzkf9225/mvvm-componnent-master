package io.coderf.arklab.ws

import io.coderf.arklab.ws.core.WsConnection
import io.coderf.arklab.ws.internal.ConnectionWsTransport
import io.coderf.arklab.ws.internal.WsConnectionEvents
import io.coderf.arklab.ws.internal.WsTransport
import io.coderf.arklab.ws.utils.WsLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.CoroutineContext

/**
 * **模块推荐入口**：真协程 WebSocket 客户端。
 *
 * OkHttp 握手是异步的，本类用握手 gate（[CompletableDeferred]）把
 * `connect` 变为可 await：握手结果由 [WsConnection] 事件回流后完成 gate。
 * 所有连接操作在专用单线程 Dispatcher 上串行执行，状态/消息默认在 Main 派发。
 *
 * 连接状态见 [connectionState]，下行消息见 [messages] / [textMessages]。
 *
 * [messages] 为热流、不 replay；collector 生命周期独立于单次 connect / disconnect。
 * 缓冲默认 [MESSAGE_BUFFER_CAPACITY]，溢出丢弃最旧消息，避免反压拖死 OkHttp 回调线程。
 *
 * @param tag 日志 Tag
 * @param parentScope 可选宿主 Scope（如 applicationScope）；[shutdown] 只取消本客户端子 Job
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/10/30
 * @updated 2026/12/30 11:00
 */
class WsClient private constructor(
    private val tag: String,
    parentScope: CoroutineScope?,
    private val transport: WsTransport,
    private val wsDispatcher: CoroutineDispatcher,
    private val eventContext: CoroutineContext,
    private val executor: ExecutorService?,
) {

    /** 公开构造：内部创建同步 [WsConnection] 与单线程 Dispatcher */
    @JvmOverloads
    constructor(
        tag: String = TAG,
        parentScope: CoroutineScope? = null,
    ) : this(PublicDeps(tag, parentScope))

    private constructor(deps: PublicDeps) : this(
        tag = deps.tag,
        parentScope = deps.parentScope,
        transport = ConnectionWsTransport(WsConnection(deps.tag)),
        wsDispatcher = deps.dispatcher,
        eventContext = Dispatchers.Main.immediate,
        executor = deps.executor,
    )

    private val ownsScope: Boolean = parentScope == null
    private val scope: CoroutineScope
    private val clientJob = SupervisorJob(parentScope?.coroutineContext?.get(Job))

    private val connectMutex = Mutex()

    /** 进行中的首次连接，供并发 connect 合并 */
    private var connectJob: Job? = null

    /** 自定义有限重连任务 */
    private var reconnectJob: Job? = null

    /** 无限退避重连任务 */
    private var infiniteReconnectJob: Job? = null

    /** 在飞握手的 gate；onConnected/onError/onDisconnected 时广播完成，避免 await 挂死 */
    private val handshakeGates = CopyOnWriteArrayList<CompletableDeferred<Boolean>>()

    /** 自定义重连是否已耗尽；防迟到 onDisconnected 事件在循环结束后重启重连 */
    private val reconnectExhausted = AtomicBoolean(false)

    @Volatile
    private var shutdown = false

    private val _connectionState =
        MutableStateFlow<WsConnectionState>(WsConnectionState.Disconnected)

    /** 当前连接状态；后订阅者可立即读到最新值 */
    val connectionState: StateFlow<WsConnectionState> = _connectionState.asStateFlow()

    private val _messages = MutableSharedFlow<WsRawMessage>(
        extraBufferCapacity = MESSAGE_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /**
     * 原始下行消息热流（text + binary，多订阅者；不重放历史）。
     *
     * 请在 Main 收集。OkHttp 回调线程只 [MutableSharedFlow.tryEmit]。
     */
    val messages: SharedFlow<WsRawMessage> = _messages.asSharedFlow()

    private val _textMessages = MutableSharedFlow<String>(
        extraBufferCapacity = MESSAGE_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** UTF-8 文本便捷流（仅文本帧），语义与 [messages] 相同 */
    val textMessages: SharedFlow<String> = _textMessages.asSharedFlow()

    init {
        scope = if (parentScope != null) {
            CoroutineScope(parentScope.coroutineContext + clientJob)
        } else {
            CoroutineScope(SupervisorJob() + wsDispatcher)
        }
        bindTransport()
        scope.launch {
            messages.collect { raw ->
                if (!raw.isBinary) {
                    _textMessages.tryEmit(raw.payloadAsUtf8())
                }
            }
        }
    }

    /** 是否已连接 */
    fun isConnected(): Boolean = transport.isConnected()

    /** 当前已登记逻辑频道快照 */
    fun getSubscribedChannels(): Set<String> = transport.getSubscribedChannels()

    /**
     * 设置逻辑频道同步扩展点（宿主编码订退帧）。
     * 可在 [connect] 前或后调用；未设置时 [syncChannels] 只更新本地登记。
     */
    fun setChannelBinder(binder: WsChannelBinder?) {
        transport.setChannelBinder(binder)
    }

    /**
     * 挂起直到握手成功或失败。
     *
     * 已连接则立即 [WsConnectResult.Success]；连接进行中的多次调用合并为同一次结果。
     * 参数非法立即失败，不会停在 Connecting。
     */
    suspend fun connect(config: WsConfig): WsConnectResult {
        validateConfig(config)?.let { return WsConnectResult.Failure(it) }
        if (shutdown) {
            return WsConnectResult.Failure(IllegalStateException("WsClient 已 shutdown"))
        }
        if (transport.isConnected()) {
            setState(WsConnectionState.Connected(reconnect = false))
            return WsConnectResult.Success(reconnect = false)
        }
        val job = connectMutex.withLock {
            val existing = connectJob
            if (existing != null && existing.isActive) {
                existing
            } else {
                scope.launch {
                    runConnect(config)
                }.also { connectJob = it }
            }
        }
        job.join()
        return when (val state = _connectionState.value) {
            is WsConnectionState.Connected -> WsConnectResult.Success(state.reconnect)
            is WsConnectionState.Error -> WsConnectResult.Failure(state.exception)
            else -> if (transport.isConnected()) {
                WsConnectResult.Success(false)
            } else {
                WsConnectResult.Failure(null)
            }
        }
    }

    /** 挂起直到断开完成；取消重连，状态落到 Disconnected */
    suspend fun disconnect(): WsOpResult {
        reconnectJob?.cancel()
        reconnectJob = null
        infiniteReconnectJob?.cancel()
        infiniteReconnectJob = null
        connectJob?.cancel()
        connectJob = null
        completeGates(false)
        return try {
            withContext(wsDispatcher) {
                transport.disconnect()
            }
            setState(WsConnectionState.Disconnected)
            WsOpResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            WsOpResult.Failure(e)
        }
    }

    /**
     * 挂起直到文本帧入队返回。
     * Success 以 OkHttp `send()` 入队为准，不等待对端确认。
     */
    suspend fun send(text: String): WsSendResult {
        if (text.isEmpty()) {
            return WsSendResult.Failure(null)
        }
        return try {
            val ok = withContext(wsDispatcher) {
                transport.send(text)
            }
            if (ok) WsSendResult.Success else WsSendResult.Failure(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            WsSendResult.Failure(e)
        }
    }

    /** 挂起直到二进制帧入队返回 */
    suspend fun send(payload: ByteArray): WsSendResult {
        if (payload.isEmpty()) {
            return WsSendResult.Failure(null)
        }
        return try {
            val ok = withContext(wsDispatcher) {
                transport.send(payload)
            }
            if (ok) WsSendResult.Success else WsSendResult.Failure(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            WsSendResult.Failure(e)
        }
    }

    /** 挂起直到频道登记完成；未连接时仅登记，连上后按配置恢复 */
    suspend fun subscribe(channels: Collection<String>): WsOpResult {
        val valid = channels.orEmpty().mapNotNull { it?.trim()?.takeIf { c -> c.isNotEmpty() } }
        if (valid.isEmpty()) {
            return WsOpResult.Success
        }
        return try {
            withContext(wsDispatcher) {
                transport.subscribe(valid)
            }
            WsOpResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            WsOpResult.Failure(e)
        }
    }

    /** 挂起直到频道移除登记完成 */
    suspend fun unsubscribe(channels: Collection<String>): WsOpResult {
        val valid = channels.orEmpty().mapNotNull { it?.trim()?.takeIf { c -> c.isNotEmpty() } }
        if (valid.isEmpty()) {
            return WsOpResult.Success
        }
        return try {
            withContext(wsDispatcher) {
                transport.unsubscribe(valid)
            }
            WsOpResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            WsOpResult.Failure(e)
        }
    }

    /**
     * 按目标集合 diff 逻辑频道并触发 [WsChannelBinder]，挂起直到完成。
     * 未连接时更新本地登记，连上后按配置恢复。
     */
    suspend fun syncChannels(desiredChannels: Collection<String>): WsOpResult {
        return try {
            withContext(wsDispatcher) {
                transport.syncChannels(desiredChannels)
            }
            WsOpResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            WsOpResult.Failure(e)
        }
    }

    /**
     * 断开连接、取消本客户端子任务并关闭 Dispatcher。
     *
     * 不会 cancel 构造时传入的 parentScope。
     */
    fun shutdown() {
        if (shutdown) {
            return
        }
        shutdown = true
        reconnectJob?.cancel()
        infiniteReconnectJob?.cancel()
        connectJob?.cancel()
        completeGates(false)
        scope.launch {
            runCatching {
                withContext(wsDispatcher) { transport.disconnect() }
            }
            transport.setEvents(null)
            setState(WsConnectionState.Disconnected)
            clientJob.cancel()
            if (ownsScope) {
                scope.cancel()
            }
            (wsDispatcher as? ExecutorCoroutineDispatcher)?.close()
            executor?.shutdownNow()
        }
    }

    private fun bindTransport() {
        transport.setEvents(object : WsConnectionEvents {
            override fun onConnected(reconnect: Boolean) {
                completeGates(true)
                scope.launch(wsDispatcher) {
                    transport.restoreChannelsIfNeeded(reconnect)
                }
                scope.launch {
                    setState(WsConnectionState.Connected(reconnect))
                }
            }

            override fun onDisconnected() {
                completeGates(false)
                scope.launch {
                    handleUnexpectedDisconnect()
                }
            }

            override fun onError(exception: WsException?) {
                completeGates(false)
                scope.launch {
                    if (_connectionState.value is WsConnectionState.Connecting) {
                        setState(WsConnectionState.Error(exception))
                    }
                }
            }

            override fun onMessage(message: WsRawMessage) {
                _messages.tryEmit(message)
            }
        })
    }

    private suspend fun runConnect(config: WsConfig) {
        reconnectExhausted.set(false)
        setState(WsConnectionState.Connecting)
        val gate = CompletableDeferred<Boolean>()
        handshakeGates.add(gate)
        val started = try {
            withContext(wsDispatcher) {
                transport.connect(config, isReconnect = false)
            }
        } catch (e: CancellationException) {
            handshakeGates.remove(gate)
            throw e
        } catch (e: Exception) {
            handshakeGates.remove(gate)
            WsLog.logger(tag, "异步连接异常: ${e.message}")
            setState(WsConnectionState.Error(e))
            return
        }
        if (!started) {
            // 配置非法：transport.connect 返回 false，未派发任何事件
            handshakeGates.remove(gate)
            if (_connectionState.value !is WsConnectionState.Error) {
                setState(WsConnectionState.Error(null))
            }
            return
        }
        val ok = try {
            gate.await()
        } finally {
            handshakeGates.remove(gate)
        }
        if (ok || transport.isConnected()) {
            setState(WsConnectionState.Connected(reconnect = false))
        } else if (_connectionState.value !is WsConnectionState.Error && !transport.isManualDisconnect()) {
            setState(WsConnectionState.Error(null))
        }
    }

    private suspend fun handleUnexpectedDisconnect() {
        if (transport.isManualDisconnect() || shutdown) {
            return
        }
        // 重连循环在跑（握手失败必触发 onDisconnected）：防重入
        if (reconnectJob?.isActive == true || infiniteReconnectJob?.isActive == true) {
            return
        }
        // 自定义重连已耗尽：迟到的 onDisconnected 事件不应重启重连
        if (reconnectExhausted.get()) {
            return
        }
        setState(WsConnectionState.Disconnected)
        val config = transport.currentConfig() ?: return
        if (!config.automaticReconnect) {
            return
        }
        if (config.usesCustomReconnect()) {
            startCustomReconnect(config)
        } else {
            startInfiniteReconnect(config)
        }
    }

    private fun startCustomReconnect(config: WsConfig) {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val maxAttempts = config.maxReconnectAttempts ?: return@launch
            var attempt = 0
            while (isActive && !transport.isManualDisconnect() && !shutdown) {
                attempt++
                if (attempt > maxAttempts) {
                    reconnectExhausted.set(true)
                    WsLog.logger(tag, "WS 已达最大重连次数: $maxAttempts")
                    setState(WsConnectionState.ReconnectExhausted)
                    return@launch
                }
                val delaySeconds = config.effectiveReconnectIntervalSeconds()
                WsLog.logger(
                    tag,
                    "WS 安排重连: attempt=$attempt/$maxAttempts delay=${delaySeconds}s",
                )
                setState(
                    WsConnectionState.Reconnecting(
                        attempt = attempt,
                        maxAttempts = maxAttempts,
                        nextRetryDelaySeconds = delaySeconds,
                    ),
                )
                delay(delaySeconds * 1000L)
                if (transport.isManualDisconnect() || shutdown) {
                    return@launch
                }
                setState(WsConnectionState.Connecting)
                if (attemptReconnect(config)) {
                    return@launch
                }
            }
        }
    }

    /** 无限指数退避重连；按现网语义不发 [WsConnectionState.Reconnecting] */
    private fun startInfiniteReconnect(config: WsConfig) {
        infiniteReconnectJob?.cancel()
        infiniteReconnectJob = scope.launch {
            val minDelay = config.reconnectMinDelaySeconds
                ?: WsConfig.DEFAULT_RECONNECT_MIN_DELAY_SECONDS
            val maxDelay = config.reconnectMaxDelaySeconds
                ?: WsConfig.DEFAULT_RECONNECT_MAX_DELAY_SECONDS
            var backoffSeconds = 0
            while (isActive && !transport.isManualDisconnect() && !shutdown) {
                backoffSeconds = if (backoffSeconds <= 0) {
                    minDelay.coerceAtLeast(1)
                } else {
                    (backoffSeconds * 2).coerceAtMost(maxDelay.coerceAtLeast(minDelay))
                }
                WsLog.logger(tag, "WS 无限重连安排 delay=${backoffSeconds}s")
                delay(backoffSeconds * 1000L)
                if (transport.isManualDisconnect() || shutdown) {
                    return@launch
                }
                setState(WsConnectionState.Connecting)
                if (attemptReconnect(config)) {
                    return@launch
                }
            }
        }
    }

    /** 单次重连尝试：发起握手并等待事件回流；成功返回 true */
    private suspend fun attemptReconnect(config: WsConfig): Boolean {
        val gate = CompletableDeferred<Boolean>()
        handshakeGates.add(gate)
        val started = try {
            withContext(wsDispatcher) {
                transport.connect(config, isReconnect = true)
            }
        } catch (e: CancellationException) {
            handshakeGates.remove(gate)
            throw e
        } catch (e: Exception) {
            handshakeGates.remove(gate)
            WsLog.logger(tag, "WS 重连异常: ${e.message}")
            setState(WsConnectionState.Error(e))
            return false
        }
        if (!started) {
            handshakeGates.remove(gate)
            return false
        }
        val ok = try {
            gate.await()
        } finally {
            handshakeGates.remove(gate)
        }
        if (ok || transport.isConnected()) {
            setState(WsConnectionState.Connected(reconnect = true))
            return true
        }
        return false
    }

    /** 广播完成在飞握手 gate（幂等，可重复调用） */
    private fun completeGates(success: Boolean) {
        if (handshakeGates.isEmpty()) {
            return
        }
        handshakeGates.forEach { it.complete(success) }
        handshakeGates.clear()
    }

    private suspend fun setState(state: WsConnectionState) {
        withContext(eventContext) {
            _connectionState.value = state
        }
    }

    private fun validateConfig(config: WsConfig): Throwable? {
        val url = config.url.trim()
        if (url.isBlank() || (!url.startsWith("ws://") && !url.startsWith("wss://"))) {
            return IllegalArgumentException("WS 连接参数不完整（url 须为 ws:// 或 wss://）")
        }
        if (config.requireAuth && !hasAuthMaterial(config)) {
            return IllegalArgumentException("WS 鉴权参数不完整（token/headers/query）")
        }
        return null
    }

    private fun hasAuthMaterial(config: WsConfig): Boolean {
        if (config.authToken.isNotBlank()) {
            return true
        }
        if (config.headers.any { it.key.isNotBlank() && it.value.isNotBlank() }) {
            return true
        }
        if (config.queryParams.any { it.key.isNotBlank() && it.value.isNotBlank() }) {
            return true
        }
        return false
    }

    companion object {
        private const val TAG = "WsClient"

        /** 消息热流额外缓冲条数 */
        const val MESSAGE_BUFFER_CAPACITY = 64

        private class PublicDeps(
            val tag: String,
            val parentScope: CoroutineScope?,
        ) {
            val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, "$tag-Ws").apply { isDaemon = true }
            }
            val dispatcher: CoroutineDispatcher = executor.asCoroutineDispatcher()
        }

        /**
         * 单测入口：注入 Fake 传输与测试 Dispatcher，避免依赖 Android Main。
         */
        internal fun createForTest(
            transport: WsTransport,
            wsDispatcher: CoroutineDispatcher,
            eventContext: CoroutineContext,
            tag: String = "WsTest",
        ): WsClient {
            return WsClient(
                tag = tag,
                parentScope = null,
                transport = transport,
                wsDispatcher = wsDispatcher,
                eventContext = eventContext,
                executor = null,
            )
        }
    }
}
