package io.coderf.arklab.ws.internal

import io.coderf.arklab.ws.WsException
import io.coderf.arklab.ws.WsRawMessage

/**
 * [io.coderf.arklab.ws.core.WsConnection] 向 [io.coderf.arklab.ws.WsClient] 投递的内部事件。
 *
 * 实现方必须立即返回：OkHttp 回调线程上只允许封装与非阻塞投递。
 *
 * @author fz
 * @version 1.0
 * @since 2.0
 * @created 2026/12/30 11:00
 */
internal interface WsConnectionEvents {

    /** 连接完成（含断线重连成功） */
    fun onConnected(reconnect: Boolean)

    /** 意外断连；主动 disconnect 不会触发 */
    fun onDisconnected()

    /** 协议级错误 */
    fun onError(exception: WsException?)

    /** 下行原始消息 */
    fun onMessage(message: WsRawMessage)
}
