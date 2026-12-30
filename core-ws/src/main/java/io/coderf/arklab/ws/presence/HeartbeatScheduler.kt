package io.coderf.arklab.ws.presence

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 应用层 WebSocket 心跳调度器。
 *
 * 与服务端约定的「业务心跳」配合使用：在前台每隔固定间隔向对端发送一条文本帧，
 * 用于刷新服务端在线状态（例如 30s 间隔 + 90s TTL）。
 *
 * ## 与协议层 ping 的区别
 * | 层级   | 机制                        | 本类是否负责 |
 * |--------|-----------------------------|--------------|
 * | 应用层 | 定时发送心跳文本帧           | **是**（仅 App 前台） |
 * | 协议层 | OkHttp WebSocket ping       | **否**（按 [io.coderf.arklab.ws.WsConfig.pingIntervalSeconds] 自动发送） |
 *
 * ## 前后台策略（由宿主 App 的 [PresenceManager] 实现驱动）
 * - **进入前台**：调用 [start]，并建议立即 [publishOnce] 补发一次
 * - **进入后台**：调用 [stop]，停止应用层心跳以省电；连接保持，依赖协议层 ping
 *
 * [start] 会立即执行一次 [publish]，之后按间隔循环。publish 应在内部切到 WS 串行线程（由 [PresenceClient] 保证）。
 *
 * @param intervalMs 心跳间隔（毫秒），默认 30 秒
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/10/30
 * @updated 2026/12/30 11:00
 */
class HeartbeatScheduler @JvmOverloads constructor(
    private val intervalMs: Long = DEFAULT_INTERVAL_MS,
) {

    /** 当前周期调度任务 */
    private var tickJob: Job? = null

    /** 单次心跳执行体 */
    private var publishAction: (suspend () -> Unit)? = null

    /**
     * 启动周期性心跳。
     *
     * 会先取消已有调度再重新开始；首次执行立即触发。
     *
     * @param scope 调度所用协程域，取消后心跳停止
     * @param publish 单次心跳执行体
     */
    fun start(scope: CoroutineScope, publish: suspend () -> Unit) {
        publishAction = publish
        stopTicks()
        tickJob = scope.launch {
            while (isActive) {
                publishAction?.invoke()
                delay(intervalMs)
            }
        }
    }

    /** 停止周期性心跳，不清空 publishAction（便于 [publishOnce] 仍可使用） */
    fun stop() {
        stopTicks()
    }

    /**
     * 立即执行一次心跳（不重置周期计时）。
     *
     * 用于 App 从后台回到前台时「补发心跳」。需传入执行用的 Scope。
     */
    fun publishOnce(scope: CoroutineScope) {
        val action = publishAction ?: return
        scope.launch { action.invoke() }
    }

    /** 是否正在调度中 */
    fun isRunning(): Boolean = tickJob?.isActive == true

    /** 取消周期任务（保留 publishAction，便于 [publishOnce] 仍可用） */
    private fun stopTicks() {
        tickJob?.cancel()
        tickJob = null
    }

    companion object {
        /** 默认应用层心跳间隔：30 秒 */
        const val DEFAULT_INTERVAL_MS = 30_000L
    }
}
