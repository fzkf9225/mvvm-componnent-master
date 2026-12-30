package io.coderf.arklab.ws.internal

import io.coderf.arklab.ws.WsChannelBinder
import io.coderf.arklab.ws.WsConfig

/**
 * WebSocket 传输抽象，供 [io.coderf.arklab.ws.WsClient] 在单线程 Dispatcher 上调用。
 *
 * 与 MQTT 不同，WebSocket 握手是异步的（OkHttp onOpen/onFailure 回调），
 * 因此 [connect] 只负责发起握手，结果统一通过 [WsConnectionEvents] 回流。
 *
 * 生产实现为 [io.coderf.arklab.ws.core.WsConnection]；单测可替换为内存 Fake。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
internal interface WsTransport {

    /** 注册内部事件接收器；传 null 表示清空 */
    fun setEvents(events: WsConnectionEvents?)

    /** 当前是否已连接 */
    fun isConnected(): Boolean

    /** 已登记逻辑频道快照 */
    fun getSubscribedChannels(): Set<String>

    /** 是否处于主动断开状态 */
    fun isManualDisconnect(): Boolean

    /** 最近一次连接配置；未连接过为 null */
    fun currentConfig(): WsConfig?

    /** 设置逻辑频道同步扩展点 */
    fun setChannelBinder(binder: WsChannelBinder?)

    /**
     * 发起 WebSocket 握手（异步），握手结果通过 [WsConnectionEvents] 回调。
     *
     * 已连接时短路：同步派发 [WsConnectionEvents.onConnected](false) 后返回 true。
     *
     * @param isReconnect 是否属于断线重连
     * @return 是否已发起握手流程；false 表示配置非法已拒绝（调用方应结束 in-flight）
     */
    fun connect(config: WsConfig, isReconnect: Boolean): Boolean

    /** 主动断开并释放资源；不会触发 onDisconnected / 重连 */
    fun disconnect()

    /** 发送文本帧；成功入队返回 true */
    fun send(text: String): Boolean

    /** 发送二进制帧；成功入队返回 true */
    fun send(payload: ByteArray): Boolean

    /** 追加逻辑频道登记；未连接时仅登记，连上后由 binder 派发订帧 */
    fun subscribe(channels: Collection<String>)

    /** 移除逻辑频道登记；未连接时仅登记，连上后由 binder 派发退帧 */
    fun unsubscribe(channels: Collection<String>)

    /** 将逻辑频道同步为 desiredChannels（diff 后回调 binder） */
    fun syncChannels(desiredChannels: Collection<String>)

    /** 连接成功后恢复频道通知（reconnect 且 resubscribeOnReconnect=false 时跳过）；Fake 可空实现 */
    fun restoreChannelsIfNeeded(reconnect: Boolean)
}
