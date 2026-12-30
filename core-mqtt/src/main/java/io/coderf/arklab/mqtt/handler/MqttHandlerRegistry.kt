package io.coderf.arklab.mqtt.handler

import io.coderf.arklab.mqtt.MqttRawMessage
import io.coderf.arklab.mqtt.utils.MqttLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList

/**
 * 按路由键分发 MQTT 业务消息的注册表。
 *
 * 与传输层解耦：不持有 [MqttConnection]，仅负责 handler 生命周期与安全分发。
 * 典型接入：
 * ```
 * registry.register(deviceListHandler);
 * connection 收到消息后：
 *   String bizCode = parser.extractBizCode(payload);
 *   registry.dispatch(bizCode, topic, payload);
 * ```
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/7/27 10:10
 */
class MqttHandlerRegistry {

    /** 已注册的业务处理器集合 */
    private val handlers = CopyOnWriteArrayList<MqttMessageHandler>()

    /** [start] 启动的收集任务 */
    private var collectJob: Job? = null

    /** 注册处理器；重复注册同一实例会被忽略 */
    fun register(handler: MqttMessageHandler) {
        if (!handlers.contains(handler)) {
            handlers.add(handler)
        }
    }

    /** 取消注册 */
    fun unregister(handler: MqttMessageHandler) {
        handlers.remove(handler)
    }

    /** 清空全部处理器 */
    fun clear() {
        handlers.clear()
    }

    /** 当前已注册数量 */
    fun size(): Int = handlers.size

    /**
     * 将消息分发给所有 [MqttMessageHandler.supportedKeys] 包含 [key] 的处理器。
     *
     * 单个 handler 抛异常不会中断其它 handler。
     *
     * @param key 路由键（如 bizCode）；空白时直接返回
     * @param topic MQTT 主题
     * @param payload 文本载荷
     * @return 实际命中并调用的 handler 数量
     */
    fun dispatch(key: String, topic: String, payload: String): Int {
        if (key.isBlank()) {
            return 0
        }
        var hit = 0
        for (handler in handlers) {
            val keys = runCatching { handler.supportedKeys() }.getOrElse {
                MqttLog.logger(TAG, "读取 supportedKeys 失败: ${it.message}")
                emptySet()
            }
            if (!keys.contains(key)) {
                continue
            }
            hit++
            runCatching {
                handler.onMessage(key, topic, payload)
            }.onFailure {
                MqttLog.logger(TAG, "handler 处理失败 key=$key: ${it.message}")
            }
        }
        return hit
    }

    /**
     * 从消息流收集并分发。
     *
     * @param keyExtractor 由宿主从原始消息解析路由键；返回空白则跳过
     */
    fun start(
        scope: CoroutineScope,
        messages: SharedFlow<MqttRawMessage>,
        keyExtractor: (MqttRawMessage) -> String,
    ) {
        collectJob?.cancel()
        collectJob = scope.launch {
            messages.collect { raw ->
                val key = runCatching { keyExtractor(raw) }.getOrDefault("")
                dispatch(key, raw.topic, raw.payloadAsUtf8())
            }
        }
    }

    /** 停止 [start] 启动的收集 */
    fun stop() {
        collectJob?.cancel()
        collectJob = null
    }

    companion object {
        private const val TAG = "MqttHandlerRegistry"
    }
}
