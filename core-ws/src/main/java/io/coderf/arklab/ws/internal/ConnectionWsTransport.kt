package io.coderf.arklab.ws.internal

import io.coderf.arklab.ws.WsChannelBinder
import io.coderf.arklab.ws.WsConfig
import io.coderf.arklab.ws.core.WsConnection

/**
 * 生产环境 [WsTransport] 适配器：把 [WsConnection]（OkHttp）适配到传输抽象。
 *
 * 所有方法直通连接实例；串行化由 [io.coderf.arklab.ws.WsClient] 的单线程 Dispatcher 保证。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
internal class ConnectionWsTransport(
    private val connection: WsConnection,
) : WsTransport {

    override fun setEvents(events: WsConnectionEvents?) {
        connection.setEvents(events)
    }

    override fun isConnected(): Boolean = connection.isConnected()

    override fun getSubscribedChannels(): Set<String> = connection.getSubscribedChannels()

    override fun isManualDisconnect(): Boolean = connection.isManualDisconnect()

    override fun currentConfig(): WsConfig? = connection.currentConfig()

    override fun setChannelBinder(binder: WsChannelBinder?) {
        connection.setChannelBinder(binder)
    }

    override fun connect(config: WsConfig, isReconnect: Boolean): Boolean =
        connection.connect(config, isReconnect)

    override fun disconnect() {
        connection.disconnect()
    }

    override fun send(text: String): Boolean = connection.send(text)

    override fun send(payload: ByteArray): Boolean = connection.send(payload)

    override fun subscribe(channels: Collection<String>) {
        connection.subscribe(channels)
    }

    override fun unsubscribe(channels: Collection<String>) {
        connection.unsubscribe(channels)
    }

    override fun syncChannels(desiredChannels: Collection<String>) {
        connection.syncChannels(desiredChannels)
    }

    override fun restoreChannelsIfNeeded(reconnect: Boolean) {
        connection.restoreChannelsIfNeeded(reconnect)
    }
}
