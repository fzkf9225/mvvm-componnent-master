package io.coderf.arklab.ws

import io.coderf.arklab.ws.internal.ChannelDiff
import io.coderf.arklab.ws.internal.WsConnectionEvents
import io.coderf.arklab.ws.internal.WsTransport

/**
 * 内存 Fake 传输，供 [WsClient] 契约单测使用。
 *
 * OkHttp 握手是异步的：[connect] 只负责发起握手，成功 / 失败统一通过
 * [WsConnectionEvents] 回流，与生产实现 [io.coderf.arklab.ws.core.WsConnection] 语义对齐。
 */
internal class FakeWsTransport : WsTransport {

    private var events: WsConnectionEvents? = null

    @Volatile
    private var connected: Boolean = false

    @Volatile
    private var manualDisconnect: Boolean = false

    private var config: WsConfig? = null

    private var binder: WsChannelBinder? = null

    /** 已登记逻辑频道 */
    private val channels = linkedSetOf<String>()

    /** 下一次 [connect] 是否握手失败 */
    var failNextConnect: Boolean = false

    /** 重连握手是否成功 */
    var reconnectSucceeds: Boolean = true

    /** connect 发起次数（含重连） */
    var connectCalls: Int = 0
        private set

    /** 重连发起次数 */
    var reconnectCalls: Int = 0
        private set

    /** 已发送文本帧 */
    val sentTexts = mutableListOf<String>()

    /** 已发送二进制帧 */
    val sentPayloads = mutableListOf<ByteArray>()

    /** [restoreChannelsIfNeeded] 调用次数 */
    var restoreCalls: Int = 0
        private set

    override fun setEvents(events: WsConnectionEvents?) {
        this.events = events
    }

    override fun isConnected(): Boolean = connected

    override fun getSubscribedChannels(): Set<String> = channels.toSet()

    override fun isManualDisconnect(): Boolean = manualDisconnect

    override fun currentConfig(): WsConfig? = config

    override fun setChannelBinder(binder: WsChannelBinder?) {
        this.binder = binder
    }

    override fun connect(config: WsConfig, isReconnect: Boolean): Boolean {
        connectCalls++
        if (isReconnect) {
            reconnectCalls++
        }
        this.config = config
        manualDisconnect = false
        if (failNextConnect || (isReconnect && !reconnectSucceeds)) {
            failNextConnect = false
            connected = false
            events?.onError(null)
            events?.onDisconnected()
            return true
        }
        connected = true
        events?.onConnected(reconnect = isReconnect)
        return true
    }

    override fun disconnect() {
        manualDisconnect = true
        connected = false
        config = null
        channels.clear()
    }

    override fun send(text: String): Boolean {
        if (!connected || text.isEmpty()) {
            return false
        }
        sentTexts.add(text)
        return true
    }

    override fun send(payload: ByteArray): Boolean {
        if (!connected || payload.isEmpty()) {
            return false
        }
        sentPayloads.add(payload)
        return true
    }

    override fun subscribe(channels: Collection<String>) {
        this.channels.addAll(channels.filter { it.isNotBlank() })
    }

    override fun unsubscribe(channels: Collection<String>) {
        channels.forEach { this.channels.remove(it) }
    }

    override fun syncChannels(desiredChannels: Collection<String>) {
        val desired = desiredChannels.filter { it.isNotBlank() }.toSet()
        val diff = ChannelDiff.diff(channels, desired)
        channels.clear()
        channels.addAll(desired)
        if (diff.hasChanges()) {
            binder?.onChannelsChanged(desired, diff.toSubscribe, diff.toUnsubscribe)
        }
    }

    override fun restoreChannelsIfNeeded(reconnect: Boolean) {
        restoreCalls++
    }

    /** 模拟意外断连 */
    fun simulateUnexpectedDisconnect() {
        connected = false
        events?.onDisconnected()
    }

    /** 模拟下行文本消息 */
    fun emitMessage(text: String) {
        events?.onMessage(WsRawMessage(payload = text.toByteArray()))
    }
}
