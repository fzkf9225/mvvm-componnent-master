package io.coderf.arklab.mqtt

import io.coderf.arklab.mqtt.core.MqttConnection
import io.coderf.arklab.mqtt.internal.ConnectionMqttTransport
import io.coderf.arklab.mqtt.internal.MqttConnectionEvents
import io.coderf.arklab.mqtt.internal.MqttTransport
import io.coderf.arklab.mqtt.utils.MqttLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
import org.eclipse.paho.mqttv5.common.MqttException
import org.eclipse.paho.mqttv5.common.MqttMessage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext

/**
 * **模块推荐入口**：真协程 MQTT 客户端。
 *
 * 阻塞的 Paho 调用在专用单线程 Dispatcher 上串行执行。
 * 连接状态见 [connectionState]，下行消息见 [messages] / [textMessages]。
 *
 * [messages] 为热流、不 replay；collector 生命周期独立于单次 connect / disconnect。
 * 缓冲默认 [MESSAGE_BUFFER_CAPACITY]，溢出丢弃最旧消息，避免反压拖死 Paho 回调线程。
 *
 * @param tag 日志 Tag
 * @param parentScope 可选宿主 Scope（如 applicationScope）；[shutdown] 只取消本客户端子 Job
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/7/27 10:10
 * @updated 2026/12/30 11:00
 */
class MqttClient private constructor(
    private val tag: String,
    parentScope: CoroutineScope?,
    private val transport: MqttTransport,
    private val mqttDispatcher: CoroutineDispatcher,
    private val eventContext: CoroutineContext,
    private val executor: ExecutorService?,
) {

    /** 公开构造：内部创建同步 [MqttConnection] 与单线程 Dispatcher */
    @JvmOverloads
    constructor(
        tag: String = TAG,
        parentScope: CoroutineScope? = null,
    ) : this(PublicDeps(tag, parentScope))

    private constructor(deps: PublicDeps) : this(
        tag = deps.tag,
        parentScope = deps.parentScope,
        transport = ConnectionMqttTransport(MqttConnection(deps.tag)),
        mqttDispatcher = deps.dispatcher,
        eventContext = Dispatchers.Main.immediate,
        executor = deps.executor,
    )

    private val ownsScope: Boolean = parentScope == null
    private val scope: CoroutineScope
    private val clientJob = SupervisorJob(parentScope?.coroutineContext?.get(Job))

    private val connectMutex = Mutex()

    /** 进行中的首次连接，供并发 connect 合并 */
    private var connectJob: Job? = null

    /** 自定义重连任务 */
    private var reconnectJob: Job? = null

    @Volatile
    private var shutdown = false

    private val _connectionState =
        MutableStateFlow<MqttConnectionState>(MqttConnectionState.Disconnected)

    /** 当前连接状态；后订阅者可立即读到最新值 */
    val connectionState: StateFlow<MqttConnectionState> = _connectionState.asStateFlow()

    private val _messages = MutableSharedFlow<MqttRawMessage>(
        extraBufferCapacity = MESSAGE_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /**
     * 原始下行消息热流（多订阅者；不重放历史）。
     *
     * 请在 Main 收集。Paho 回调线程只 [MutableSharedFlow.tryEmit]。
     */
    val messages: SharedFlow<MqttRawMessage> = _messages.asSharedFlow()

    private val _textMessages = MutableSharedFlow<Pair<String, String>>(
        extraBufferCapacity = MESSAGE_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** UTF-8 文本便捷流，语义与 [messages] 相同 */
    val textMessages: SharedFlow<Pair<String, String>> = _textMessages.asSharedFlow()

    init {
        scope = if (parentScope != null) {
            CoroutineScope(parentScope.coroutineContext + clientJob)
        } else {
            CoroutineScope(SupervisorJob() + mqttDispatcher)
        }
        bindTransport()
        scope.launch {
            messages.collect { raw ->
                _textMessages.tryEmit(raw.topic to raw.payloadAsUtf8())
            }
        }
    }

    /** 是否已连接 */
    fun isConnected(): Boolean = transport.isConnected()

    /** 当前动态订阅主题快照 */
    fun getSubscribedTopics(): Set<String> = transport.getSubscribedTopics()

    /**
     * 挂起直到连接成功或失败。
     *
     * 已连接则立即 [MqttConnectResult.Success]；连接进行中的多次调用合并为同一次结果。
     * 参数非法立即失败，不会停在 Connecting。
     */
    suspend fun connect(config: MqttConfig): MqttConnectResult {
        validateConfig(config)?.let { return MqttConnectResult.Failure(it) }
        if (shutdown) {
            return MqttConnectResult.Failure(IllegalStateException("MqttClient 已 shutdown"))
        }
        if (transport.isConnected()) {
            setState(MqttConnectionState.Connected(reconnect = false))
            return MqttConnectResult.Success(reconnect = false)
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
            is MqttConnectionState.Connected -> MqttConnectResult.Success(state.reconnect)
            is MqttConnectionState.Error -> MqttConnectResult.Failure(state.exception)
            else -> if (transport.isConnected()) {
                MqttConnectResult.Success(false)
            } else {
                MqttConnectResult.Failure(null)
            }
        }
    }

    /** 挂起直到断开完成；取消自定义重连，状态落到 Disconnected */
    suspend fun disconnect(): MqttOpResult {
        reconnectJob?.cancel()
        reconnectJob = null
        connectJob?.cancel()
        connectJob = null
        return try {
            withContext(mqttDispatcher) {
                transport.disconnect()
            }
            setState(MqttConnectionState.Disconnected)
            MqttOpResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MqttOpResult.Failure(e)
        }
    }

    /** 挂起直到订阅操作完成；未连接时仍登记主题 */
    suspend fun subscribe(topics: Array<String>, qos: IntArray? = null): MqttOpResult {
        return runOp { transport.subscribe(topics, qos) }
    }

    /** 挂起直到退订完成 */
    suspend fun unsubscribe(topics: Array<String>): MqttOpResult {
        return runOp { transport.unsubscribe(topics) }
    }

    /**
     * 按目标集合 diff 订退，挂起直到完成。
     * 未连接时更新本地登记，连上后按配置恢复。
     */
    suspend fun syncTopics(
        desiredTopics: Collection<String>,
        qos: Int = MqttConfig.DEFAULT_SUBSCRIBE_QOS,
    ): MqttOpResult {
        return try {
            withContext(mqttDispatcher) {
                transport.syncTopics(desiredTopics, qos)
            }
            MqttOpResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MqttOpResult.Failure(e)
        }
    }

    /**
     * 挂起直到 publish 调用返回。
     * Success 以 Paho 返回为准，不默认等待 PUBACK。
     */
    suspend fun publish(
        topic: String,
        payload: String,
        qos: Int = MqttConfig.DEFAULT_PUBLISH_QOS,
        retained: Boolean = false,
    ): MqttPublishResult {
        if (topic.isBlank()) {
            return MqttPublishResult.Failure(null)
        }
        return try {
            val ok = withContext(mqttDispatcher) {
                transport.publish(topic, payload, qos, retained)
            }
            if (ok) MqttPublishResult.Success else MqttPublishResult.Failure(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MqttPublishResult.Failure(e)
        }
    }

    /** 挂起直到发布 [MqttMessage] 调用返回 */
    suspend fun publish(topic: String, message: MqttMessage): MqttPublishResult {
        if (topic.isBlank()) {
            return MqttPublishResult.Failure(null)
        }
        return try {
            val ok = withContext(mqttDispatcher) {
                transport.publish(topic, message)
            }
            if (ok) MqttPublishResult.Success else MqttPublishResult.Failure(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MqttPublishResult.Failure(e)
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
        connectJob?.cancel()
        scope.launch {
            runCatching {
                withContext(mqttDispatcher) { transport.disconnect() }
            }
            setState(MqttConnectionState.Disconnected)
            clientJob.cancel()
            if (ownsScope) {
                scope.cancel()
            }
            (mqttDispatcher as? kotlinx.coroutines.ExecutorCoroutineDispatcher)?.close()
            executor?.shutdownNow()
        }
    }

    private fun bindTransport() {
        transport.setEvents(object : MqttConnectionEvents {
            override fun onConnected(reconnect: Boolean) {
                scope.launch(mqttDispatcher) {
                    transport.resubscribeIfNeeded()
                }
                scope.launch {
                    setState(MqttConnectionState.Connected(reconnect))
                }
            }

            override fun onDisconnected() {
                scope.launch {
                    handleUnexpectedDisconnect()
                }
            }

            override fun onError(exception: MqttException?) {
                scope.launch {
                    if (_connectionState.value is MqttConnectionState.Connecting) {
                        setState(MqttConnectionState.Error(exception))
                    }
                }
            }

            override fun onMessage(message: MqttRawMessage) {
                _messages.tryEmit(message)
            }
        })
    }

    private suspend fun runConnect(config: MqttConfig) {
        setState(MqttConnectionState.Connecting)
        val ok = try {
            withContext(mqttDispatcher) {
                transport.connect(config)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MqttLog.logger(tag, "异步连接异常: ${e.message}")
            setState(MqttConnectionState.Error(e))
            return
        }
        if (ok || transport.isConnected()) {
            withContext(mqttDispatcher) {
                transport.resubscribeIfNeeded()
            }
            setState(MqttConnectionState.Connected(reconnect = false))
        } else if (_connectionState.value !is MqttConnectionState.Error) {
            setState(MqttConnectionState.Error(null))
        }
    }

    private suspend fun handleUnexpectedDisconnect() {
        if (transport.isManualDisconnect() || shutdown) {
            return
        }
        setState(MqttConnectionState.Disconnected)
        val config = transport.currentConfig() ?: return
        if (!transport.hasConnectedOnce() || !config.usesCustomReconnect()) {
            return
        }
        startCustomReconnect(config)
    }

    private fun startCustomReconnect(config: MqttConfig) {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val maxAttempts = config.maxReconnectAttempts ?: return@launch
            var attempt = 0
            while (isActive && !transport.isManualDisconnect() && !shutdown) {
                attempt++
                if (attempt > maxAttempts) {
                    MqttLog.logger(tag, "MQTT 已达最大重连次数: $maxAttempts")
                    setState(MqttConnectionState.ReconnectExhausted)
                    return@launch
                }
                val delaySeconds = config.effectiveReconnectIntervalSeconds()
                MqttLog.logger(
                    tag,
                    "MQTT 安排重连: attempt=$attempt/$maxAttempts delay=${delaySeconds}s",
                )
                setState(
                    MqttConnectionState.Reconnecting(
                        attempt = attempt,
                        maxAttempts = maxAttempts,
                        nextRetryDelaySeconds = delaySeconds,
                    ),
                )
                delay(delaySeconds * 1000L)
                if (transport.isManualDisconnect() || shutdown) {
                    return@launch
                }
                setState(MqttConnectionState.Connecting)
                val ok = withContext(mqttDispatcher) {
                    transport.reconnect()
                }
                if (ok || transport.isConnected()) {
                    withContext(mqttDispatcher) {
                        transport.resubscribeIfNeeded()
                    }
                    setState(MqttConnectionState.Connected(reconnect = true))
                    return@launch
                }
            }
        }
    }

    private suspend fun runOp(block: () -> Boolean): MqttOpResult {
        return try {
            val ok = withContext(mqttDispatcher) { block() }
            if (ok) MqttOpResult.Success else MqttOpResult.Failure(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MqttOpResult.Failure(e)
        }
    }

    private suspend fun setState(state: MqttConnectionState) {
        withContext(eventContext) {
            _connectionState.value = state
        }
    }

    private fun validateConfig(config: MqttConfig): Throwable? {
        if (config.brokerAddress.isBlank() || config.clientId.isBlank()) {
            return IllegalArgumentException("MQTT 连接参数不完整（address/clientId）")
        }
        if (config.requireAuth && (config.username.isBlank() || config.password.isBlank())) {
            return IllegalArgumentException("MQTT 鉴权参数不完整（username/password）")
        }
        return null
    }

    companion object {
        private const val TAG = "MqttClient"

        /** 消息热流额外缓冲条数 */
        const val MESSAGE_BUFFER_CAPACITY = 64

        private class PublicDeps(
            val tag: String,
            val parentScope: CoroutineScope?,
        ) {
            val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, "$tag-Mqtt").apply { isDaemon = true }
            }
            val dispatcher: CoroutineDispatcher = executor.asCoroutineDispatcher()
        }

        /**
         * 单测入口：注入 Fake 传输与测试 Dispatcher，避免依赖 Android Main。
         */
        internal fun createForTest(
            transport: MqttTransport,
            mqttDispatcher: CoroutineDispatcher,
            eventContext: CoroutineContext,
            tag: String = "MqttTest",
        ): MqttClient {
            return MqttClient(
                tag = tag,
                parentScope = null,
                transport = transport,
                mqttDispatcher = mqttDispatcher,
                eventContext = eventContext,
                executor = null,
            )
        }
    }
}
