package io.coderf.arklab.demo.activity

import android.os.Bundle
import android.text.TextUtils
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.common.viewmodel.EmptyViewModel
import io.coderf.arklab.demo.databinding.ActivityMqttDemoBinding
import io.coderf.arklab.mqtt.MqttClient
import io.coderf.arklab.mqtt.MqttConfig
import io.coderf.arklab.mqtt.MqttConnectResult
import io.coderf.arklab.mqtt.MqttConnectionState
import io.coderf.arklab.mqtt.MqttPublishResult
import io.coderf.arklab.mqtt.presence.HeartbeatScheduler
import io.coderf.arklab.mqtt.presence.PresenceClient
import io.coderf.arklab.mqtt.presence.PresenceConfig
import io.coderf.arklab.mqtt.ui.MqttReconnectDialog
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * MQTT 组件演示页（Kotlin 协程接入）。
 *
 * 演示 [MqttClient] 的 suspend 连接 / 发布、[MqttConnectionState] 驱动重连弹窗，
 * 以及独立 [PresenceClient] 心跳通道。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/12/30 11:00
 */
@AndroidEntryPoint
class MqttDemoActivity : BaseVbActivity<EmptyViewModel, ActivityMqttDemoBinding>() {

    /** 业务推送 / 订阅通道 */
    private var mqttClient: MqttClient? = null

    /** 在线心跳通道 */
    private var presenceClient: PresenceClient? = null

    private var heartbeatScheduler: HeartbeatScheduler? = null

    private var reconnectDialog: MqttReconnectDialog? = null

    private var stateJob: Job? = null
    private var messageJob: Job? = null

    private val logBuffer = StringBuilder()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    override fun setTitleBar(): String = "MQTT 组件示例"

    override fun initView(savedInstanceState: Bundle?) {
        binding.editClientId.setText("android_demo_" + System.currentTimeMillis())
        appendLog("请填写 Broker 与账号，点击「连接」开始演示。")
        appendLog("连接后可关闭网络模拟断连，观察自动重连与弹窗。")
        binding.btnConnect.setOnClickListener { connectMqtt() }
        binding.btnDisconnect.setOnClickListener { disconnectMqtt() }
        binding.btnPublish.setOnClickListener { publishMessage() }
        binding.btnPresenceHeartbeat.setOnClickListener { demoPresenceHeartbeat() }
        binding.btnClearLog.setOnClickListener {
            logBuffer.setLength(0)
            binding.tvLog.text = ""
        }
    }

    override fun initData(bundle: Bundle?) {
        // 本页无额外数据加载
    }

    private fun connectMqtt() {
        val broker = textOf(binding.editBroker)
        val clientId = textOf(binding.editClientId)
        val username = textOf(binding.editUsername)
        val password = textOf(binding.editPassword)
        val subscribeTopic = textOf(binding.editSubscribeTopic)
        val maxReconnectAttempts = parsePositiveInt(textOf(binding.editMaxReconnectAttempts), 20)
        val reconnectIntervalSeconds = parsePositiveInt(textOf(binding.editReconnectIntervalSeconds), 5)
        if (TextUtils.isEmpty(broker) || TextUtils.isEmpty(clientId)
            || TextUtils.isEmpty(username) || TextUtils.isEmpty(password)
        ) {
            showToast("Broker、ClientId、用户名、密码不能为空")
            return
        }
        val builder = MqttConfig.builder()
            .brokerAddress(broker)
            .clientId(clientId)
            .username(username)
            .password(password)
            .keepAliveSeconds(60)
            .automaticReconnect(true)
            .maxReconnectAttempts(maxReconnectAttempts)
            .reconnectIntervalSeconds(reconnectIntervalSeconds)
            .resubscribeOnReconnect(true)
        if (!TextUtils.isEmpty(subscribeTopic)) {
            builder.subscribeTopics(subscribeTopic)
        }
        val config = builder.build()
        val client = mqttClient ?: MqttClient("MqttDemo").also { mqttClient = it }
        observeClient(client)
        dismissReconnectDialog()
        appendLog("正在连接 $broker ...")
        appendLog("重连策略: 最多 $maxReconnectAttempts 次, 间隔 $reconnectIntervalSeconds 秒")
        updateStatus("连接中...")
        lifecycleScope.launch {
            when (val result = client.connect(config)) {
                is MqttConnectResult.Success -> {
                    appendLog(if (result.reconnect) "自动重连成功" else "连接成功")
                    updateStatus("已连接")
                }
                is MqttConnectResult.Failure -> {
                    appendLog("连接失败: ${result.cause?.message ?: "unknown"}")
                    updateStatus("错误")
                }
            }
        }
    }

    private fun observeClient(client: MqttClient) {
        if (stateJob?.isActive == true) {
            return
        }
        stateJob = lifecycleScope.launch {
            client.connectionState.collect { state ->
                when (state) {
                    is MqttConnectionState.Connected -> {
                        dismissReconnectDialog()
                        updateStatus("已连接")
                    }
                    is MqttConnectionState.Reconnecting -> {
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
                    MqttConnectionState.ReconnectExhausted -> {
                        dismissReconnectDialog()
                        appendLog("已达最大重连次数，停止重连")
                        updateStatus("重连失败")
                        showToast("MQTT 重连失败，请检查网络后重新连接")
                    }
                    is MqttConnectionState.Error -> {
                        appendLog("MQTT 错误: ${state.exception?.message ?: "unknown"}")
                        updateStatus("错误")
                    }
                    MqttConnectionState.Disconnected -> updateStatus("未连接")
                    MqttConnectionState.Connecting -> updateStatus("连接中...")
                }
            }
        }
        messageJob = lifecycleScope.launch {
            client.messages.collect { raw ->
                appendLog("收到消息 [${raw.topic}]: ${raw.payloadAsUtf8()}")
            }
        }
    }

    private fun disconnectMqtt() {
        dismissReconnectDialog()
        stopPresenceDemo()
        val client = mqttClient ?: return
        lifecycleScope.launch {
            client.disconnect()
            appendLog("已主动断开连接")
            updateStatus("未连接")
        }
    }

    private fun publishMessage() {
        val client = mqttClient
        if (client == null || !client.isConnected()) {
            showToast("请先连接 MQTT")
            return
        }
        val topic = textOf(binding.editPublishTopic)
        val payload = textOf(binding.editPublishMessage)
        if (TextUtils.isEmpty(topic) || TextUtils.isEmpty(payload)) {
            showToast("发布主题与消息不能为空")
            return
        }
        lifecycleScope.launch {
            when (client.publish(topic, payload, 1, false)) {
                MqttPublishResult.Success -> appendLog("发布成功 -> $topic")
                is MqttPublishResult.Failure -> appendLog("发布失败")
            }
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
            reconnectDialog = MqttReconnectDialog(this)
                .setOnExitClickListener {
                    appendLog("用户取消重连，主动断开")
                    disconnectMqtt()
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

    private fun demoPresenceHeartbeat() {
        val broker = textOf(binding.editBroker)
        val username = textOf(binding.editUsername)
        val password = textOf(binding.editPassword)
        if (TextUtils.isEmpty(broker) || TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            showToast("请先填写 Broker 与账号")
            return
        }
        stopPresenceDemo()
        val presenceClientId = textOf(binding.editClientId) + "_presence"
        val heartbeatTopic = textOf(binding.editPublishTopic) + "/heartbeat"
        val info = PresenceConfig(
            broker,
            presenceClientId,
            username,
            password,
            60,
            "$heartbeatTopic/lwt",
            "{\"online\":false}",
            heartbeatTopic,
        )
        val client = PresenceClient()
        presenceClient = client
        appendLog("Presence 通道连接中 clientId=$presenceClientId")
        lifecycleScope.launch {
            when (val result = client.connect(info)) {
                is MqttConnectResult.Success -> {
                    if (presenceClient !== client) {
                        return@launch
                    }
                    appendLog("Presence 连接成功 reconnect=${result.reconnect}")
                    startPresenceHeartbeat(client, info)
                }
                is MqttConnectResult.Failure -> {
                    appendLog("Presence 连接失败: ${result.cause?.message ?: "unknown"}")
                }
            }
        }
    }

    private fun startPresenceHeartbeat(client: PresenceClient, info: PresenceConfig) {
        if (presenceClient !== client) {
            return
        }
        val scheduler = heartbeatScheduler ?: HeartbeatScheduler().also { heartbeatScheduler = it }
        scheduler.start(lifecycleScope) {
            if (presenceClient !== client) {
                return@start
            }
            val payload = client.buildHeartbeatPayload(10001L)
            val ok = client.publishHeartbeat(info.heartbeatTopic, payload) is MqttPublishResult.Success
            appendLog(if (ok) "Presence 心跳已发送: $payload" else "Presence 心跳发送失败")
        }
        appendLog("Presence 心跳调度已启动（30s 间隔）")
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
        mqttClient?.shutdown()
        mqttClient = null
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
    }
}
