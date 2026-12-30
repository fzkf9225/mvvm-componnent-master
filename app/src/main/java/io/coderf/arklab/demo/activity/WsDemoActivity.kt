package io.coderf.arklab.demo.activity

import android.os.Bundle
import android.text.TextUtils
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.common.viewmodel.EmptyViewModel
import io.coderf.arklab.demo.databinding.ActivityWsDemoBinding
import io.coderf.arklab.ws.Ws
import io.coderf.arklab.ws.WsClient
import io.coderf.arklab.ws.WsConfig
import io.coderf.arklab.ws.WsConnectResult
import io.coderf.arklab.ws.WsConnectionState
import io.coderf.arklab.ws.WsSendResult
import io.coderf.arklab.ws.presence.HeartbeatScheduler
import io.coderf.arklab.ws.presence.PresenceClient
import io.coderf.arklab.ws.presence.PresenceConfig
import io.coderf.arklab.ws.session.WsSession
import io.coderf.arklab.ws.ui.WsReconnectDialog
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * WebSocket 组件演示页（Kotlin 协程接入）。
 *
 * 演示 [WsClient] 的 suspend 连接 / 发送、[WsConnectionState] 驱动重连弹窗、
 * [WsSession] + ChannelBinder 逻辑频道，以及独立 [PresenceClient] 心跳通道。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/10/30
 * @updated 2026/12/30 11:00
 */
@AndroidEntryPoint
class WsDemoActivity : BaseVbActivity<EmptyViewModel, ActivityWsDemoBinding>() {

    /** 业务 WebSocket 通道 */
    private var wsClient: WsClient? = null

    private var wsSession: WsSession? = null

    /** 在线心跳通道 */
    private var presenceClient: PresenceClient? = null

    private var heartbeatScheduler: HeartbeatScheduler? = null

    private var reconnectDialog: WsReconnectDialog? = null

    private var stateJob: Job? = null
    private var messageJob: Job? = null

    private val logBuffer = StringBuilder()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    override fun setTitleBar(): String = "WebSocket 组件示例"

    override fun initView(savedInstanceState: Bundle?) {
        appendLog("填写可达的 ws/wss 地址后连接。Token 为空时走匿名直连。")
        appendLog("公共 echo 若 DNS 失败（Unable to resolve host），请改成本机/内网服务端。")
        appendLog("逻辑频道变更只会回调 binder（本页打印日志），业务信封请宿主自行编码。")
        binding.btnConnect.setOnClickListener { connectWs() }
        binding.btnDisconnect.setOnClickListener { disconnectWs() }
        binding.btnSend.setOnClickListener { sendMessage() }
        binding.btnPresenceHeartbeat.setOnClickListener { demoPresenceHeartbeat() }
        binding.btnClearLog.setOnClickListener {
            logBuffer.setLength(0)
            binding.tvLog.text = ""
        }
    }

    override fun initData(bundle: Bundle?) {
        // 本页无额外数据加载
    }

    private fun connectWs() {
        val url = textOf(binding.editUrl)
        val token = textOf(binding.editToken)
        val maxReconnectAttempts = parsePositiveInt(textOf(binding.editMaxReconnectAttempts), 20)
        val reconnectIntervalSeconds = parsePositiveInt(textOf(binding.editReconnectIntervalSeconds), 5)
        val channels = parseChannels(textOf(binding.editChannels))
        if (TextUtils.isEmpty(url)) {
            showToast("URL 不能为空")
            return
        }
        val client = wsClient ?: Ws.createClient("WsDemo").also { created ->
            wsClient = created
            created.setChannelBinder { desired, added, removed ->
                appendLog("ChannelBinder desired=$desired added=$added removed=$removed")
            }
            wsSession = Ws.createSession(created)
        }
        val session = wsSession
        if (session != null) {
            session.updateChannels(this, channels)
        }
        val builder = WsConfig.builder()
            .url(url)
            .authToken(token)
            .requireAuth(token.isNotEmpty())
            .authInQuery(binding.switchAuthQuery.isChecked)
            .authHeaderName(if (binding.switchAuthQuery.isChecked) "Blade-Auth" else "Authorization")
            .pingIntervalSeconds(30)
            .automaticReconnect(true)
            .maxReconnectAttempts(maxReconnectAttempts)
            .reconnectIntervalSeconds(reconnectIntervalSeconds)
            .resubscribeOnReconnect(true)
        if (channels.isNotEmpty()) {
            builder.subscribeChannels(*channels.toTypedArray())
        }
        observeClient(client)
        dismissReconnectDialog()
        appendLog("正在连接 $url ...")
        appendLog(
            if (token.isEmpty()) {
                "鉴权：匿名直连"
            } else {
                "鉴权：Token via ${if (binding.switchAuthQuery.isChecked) "Query" else "Header"}"
            },
        )
        appendLog("重连策略: 最多 $maxReconnectAttempts 次, 间隔 $reconnectIntervalSeconds 秒")
        updateStatus("连接中...")
        lifecycleScope.launch {
            when (val result = client.connect(builder.build())) {
                is WsConnectResult.Success -> {
                    appendLog(if (result.reconnect) "自动重连成功" else "连接成功")
                    updateStatus("已连接")
                }
                is WsConnectResult.Failure -> {
                    appendLog("连接失败: ${result.cause?.message ?: "unknown"}")
                    updateStatus("未连接")
                }
            }
        }
    }

    private fun observeClient(client: WsClient) {
        if (stateJob?.isActive == true) {
            return
        }
        stateJob = lifecycleScope.launch {
            client.connectionState.collect { state ->
                when (state) {
                    is WsConnectionState.Connected -> {
                        dismissReconnectDialog()
                        updateStatus("已连接")
                    }
                    is WsConnectionState.Reconnecting -> {
                        appendLog(
                            "安排第 ${state.attempt}/${state.maxAttempts} 次重连，" +
                                "${state.nextRetryDelaySeconds} 秒后尝试",
                        )
                        updateStatus("重连中...")
                        showOrUpdateReconnectDialog(
                            state.attempt,
                            state.maxAttempts,
                            state.nextRetryDelaySeconds,
                        )
                    }
                    WsConnectionState.ReconnectExhausted -> {
                        dismissReconnectDialog()
                        appendLog("已达最大重连次数，停止重连")
                        updateStatus("重连失败")
                        showToast("WS 重连失败，请检查网络后重新连接")
                    }
                    is WsConnectionState.Error -> {
                        appendLog("错误: ${state.exception?.message ?: "unknown"}")
                        updateStatus("错误")
                    }
                    WsConnectionState.Disconnected -> updateStatus("未连接")
                    WsConnectionState.Connecting -> updateStatus("连接中...")
                }
            }
        }
        messageJob = lifecycleScope.launch {
            client.textMessages.collect { text ->
                appendLog("收到: $text")
            }
        }
    }

    private fun disconnectWs() {
        dismissReconnectDialog()
        stopPresenceDemo()
        val client = wsClient ?: return
        lifecycleScope.launch {
            client.disconnect()
            appendLog("已主动断开")
            updateStatus("未连接")
        }
    }

    private fun sendMessage() {
        val client = wsClient
        if (client == null || !client.isConnected()) {
            showToast("请先连接")
            return
        }
        val msg = textOf(binding.editSendMessage)
        if (msg.isEmpty()) {
            showToast("消息不能为空")
            return
        }
        lifecycleScope.launch {
            when (client.send(msg)) {
                WsSendResult.Success -> appendLog("已发送")
                is WsSendResult.Failure -> appendLog("发送失败")
            }
        }
    }

    private fun demoPresenceHeartbeat() {
        val url = textOf(binding.editUrl)
        val token = textOf(binding.editToken)
        if (TextUtils.isEmpty(url)) {
            showToast("URL 不能为空")
            return
        }
        stopPresenceDemo()
        val info = PresenceConfig(
            url = url,
            authToken = token,
            authHeaderName = if (binding.switchAuthQuery.isChecked) "Blade-Auth" else "Authorization",
            authInQuery = binding.switchAuthQuery.isChecked,
            requireAuth = token.isNotEmpty(),
        )
        val client = PresenceClient()
        presenceClient = client
        appendLog("Presence 通道连接中")
        lifecycleScope.launch {
            when (val result = client.connect(info)) {
                is WsConnectResult.Success -> {
                    if (presenceClient !== client) {
                        return@launch
                    }
                    appendLog(if (result.reconnect) "Presence 重连成功" else "Presence 已连接")
                    startPresenceHeartbeat(client)
                }
                is WsConnectResult.Failure -> {
                    appendLog("Presence 连接失败: ${result.cause?.message ?: "unknown"}")
                }
            }
        }
    }

    private fun startPresenceHeartbeat(client: PresenceClient) {
        if (presenceClient !== client) {
            return
        }
        // start() 内部会先取消已有调度，重连时不会叠加多个任务
        val scheduler = heartbeatScheduler ?: HeartbeatScheduler().also { heartbeatScheduler = it }
        scheduler.start(lifecycleScope) {
            if (presenceClient !== client) {
                return@start
            }
            val payload = client.buildHeartbeatPayload(1L)
            val ok = client.sendHeartbeat(payload) is WsSendResult.Success
            appendLog(if (ok) "Presence 心跳已发" else "Presence 心跳失败")
        }
    }

    private fun stopPresenceDemo() {
        heartbeatScheduler?.stop()
        heartbeatScheduler = null
        presenceClient?.let { client ->
            lifecycleScope.launch { client.disconnect() }
            presenceClient = null
            appendLog("Presence 通道已断开")
        }
    }

    private fun showOrUpdateReconnectDialog(
        attempt: Int,
        maxAttempts: Int,
        nextRetryDelaySeconds: Int,
    ) {
        if (isFinishing || isDestroyed) {
            return
        }
        val dialog = reconnectDialog
        if (dialog == null || !dialog.isShowing) {
            reconnectDialog = WsReconnectDialog(this)
                .setOnExitClickListener {
                    appendLog("用户取消重连，主动断开")
                    disconnectWs()
                }
                .builder()
                .also { it.show() }
        }
        reconnectDialog?.updateReconnectState(attempt, maxAttempts, nextRetryDelaySeconds)
    }

    private fun dismissReconnectDialog() {
        reconnectDialog?.dismiss()
        reconnectDialog = null
    }

    private fun updateStatus(status: String) {
        binding.tvStatus.text = "状态：$status"
    }

    private fun appendLog(line: String) {
        runOnUiThread {
            logBuffer.append('[')
                .append(timeFormat.format(Date()))
                .append("] ")
                .append(line)
                .append('\n')
            binding.tvLog.text = logBuffer.toString()
        }
    }

    override fun onDestroy() {
        dismissReconnectDialog()
        heartbeatScheduler?.stop()
        heartbeatScheduler = null
        presenceClient?.shutdown()
        presenceClient = null
        wsClient?.shutdown()
        wsClient = null
        super.onDestroy()
    }

    companion object {
        private fun textOf(editText: android.widget.EditText): String {
            return editText.text?.toString()?.trim().orEmpty()
        }

        private fun parsePositiveInt(value: String, defaultValue: Int): Int {
            if (TextUtils.isEmpty(value)) {
                return defaultValue
            }
            return try {
                val parsed = value.toInt()
                if (parsed > 0) parsed else defaultValue
            } catch (_: NumberFormatException) {
                defaultValue
            }
        }

        private fun parseChannels(raw: String): List<String> {
            if (raw.isEmpty()) {
                return emptyList()
            }
            return raw.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
    }
}
