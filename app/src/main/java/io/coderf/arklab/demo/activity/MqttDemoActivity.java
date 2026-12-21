package io.coderf.arklab.demo.activity;
import androidx.annotation.NonNull;
import android.os.Bundle;
import android.text.TextUtils;

import androidx.annotation.Nullable;

import org.eclipse.paho.mqttv5.common.MqttException;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.databinding.ActivityMqttDemoBinding;
import io.coderf.arklab.mqtt.AbstractMqttListener;
import io.coderf.arklab.mqtt.MqttClient;
import io.coderf.arklab.mqtt.MqttConfig;
import io.coderf.arklab.mqtt.presence.HeartbeatAction;
import io.coderf.arklab.mqtt.presence.HeartbeatScheduler;
import io.coderf.arklab.mqtt.presence.PresenceConfig;
import io.coderf.arklab.mqtt.presence.PresenceConnectCallback;
import io.coderf.arklab.mqtt.presence.PresenceClient;
import io.coderf.arklab.mqtt.widget.MqttReconnectDialog;

/**
 * MQTT 组件演示页（Java 接入示例）。
 * <p>
 * 演示内容：
 * <ul>
 *     <li>{@link MqttClient} + {@link MqttConfig.Builder} 建立连接、订阅、发布（推荐入口）</li>
 *     <li>{@link AbstractMqttListener} 接收连接与下行消息</li>
 *     <li>意外断连后的自定义自动重连（{@code maxReconnectAttempts} / {@code reconnectIntervalSeconds}）</li>
 *     <li>{@link MqttReconnectDialog} 展示重连进度，支持「直接退出」</li>
 *     <li>{@link PresenceClient} + {@link HeartbeatScheduler} 在线心跳（独立通道示例）</li>
 * </ul>
 * <p>
 * 默认 Broker 为 EMQX 公共测试节点，仅供联调；生产环境请替换为服务端下发的连接参数。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@AndroidEntryPoint
public class MqttDemoActivity extends BaseVbActivity<EmptyViewModel, ActivityMqttDemoBinding> {
/** 业务推送 / 订阅通道（核心 API 示例） */
    private MqttClient mqttClient;

    /** 在线心跳通道（与上方独立实例，互不影响） */
    @Nullable
    private PresenceClient presenceClient;

    @Nullable
    private HeartbeatScheduler heartbeatScheduler;

    @Nullable
    private MqttReconnectDialog reconnectDialog;

    private final StringBuilder logBuffer = new StringBuilder();
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    @Override
    public String setTitleBar() {
        return "MQTT 组件示例";
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        getBinding().editClientId.setText("android_demo_" + System.currentTimeMillis());
        appendLog("请填写 Broker 与账号，点击「连接」开始演示。");
        appendLog("连接后可关闭网络模拟断连，观察自动重连与弹窗。");

        getBinding().btnConnect.setOnClickListener(v -> connectMqtt());
        getBinding().btnDisconnect.setOnClickListener(v -> disconnectMqtt());
        getBinding().btnPublish.setOnClickListener(v -> publishMessage());
        getBinding().btnPresenceHeartbeat.setOnClickListener(v -> demoPresenceHeartbeat());
        getBinding().btnClearLog.setOnClickListener(v -> {
            logBuffer.setLength(0);
            getBinding().tvLog.setText("");
        });
    }

    @Override
    public void initData(Bundle bundle) {
        // 本页无额外数据加载
    }

    /**
     * 核心层示例：Java 通过 Builder 组装 {@link MqttConfig} 并连接。
     * 配置自定义重连策略后，意外断连将自动重试并在 UI 展示 {@link MqttReconnectDialog}。
     */
    private void connectMqtt() {
        String broker = textOf(getBinding().editBroker);
        String clientId = textOf(getBinding().editClientId);
        String username = textOf(getBinding().editUsername);
        String password = textOf(getBinding().editPassword);
        String subscribeTopic = textOf(getBinding().editSubscribeTopic);
        int maxReconnectAttempts = parsePositiveInt(textOf(getBinding().editMaxReconnectAttempts), 20);
        int reconnectIntervalSeconds = parsePositiveInt(textOf(getBinding().editReconnectIntervalSeconds), 5);

        if (TextUtils.isEmpty(broker) || TextUtils.isEmpty(clientId)
                || TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            showToast("Broker、ClientId、用户名、密码不能为空");
            return;
        }

        MqttConfig.Builder builder = MqttConfig.builder()
                .brokerAddress(broker)
                .clientId(clientId)
                .username(username)
                .password(password)
                .keepAliveSeconds(60)
                .automaticReconnect(true)
                .maxReconnectAttempts(maxReconnectAttempts)
                .reconnectIntervalSeconds(reconnectIntervalSeconds)
                .resubscribeOnReconnect(true)
                .dispatchConnectOnMainThread(true);

        if (!TextUtils.isEmpty(subscribeTopic)) {
            builder.subscribeTopics(subscribeTopic);
        }

        MqttConfig config = builder.build();

        if (mqttClient == null) {
            mqttClient = new MqttClient("MqttDemo");
        }

        dismissReconnectDialog();
        appendLog("正在连接 " + broker + " ...");
        appendLog("重连策略: 最多 " + maxReconnectAttempts + " 次, 间隔 " + reconnectIntervalSeconds + " 秒");
        updateStatus("连接中...");

        mqttClient.connect(config, new AbstractMqttListener() {
            @Override
            public void onConnected(boolean reconnect) {
                dismissReconnectDialog();
                appendLog(reconnect ? "自动重连成功" : "连接成功");
                updateStatus("已连接");
            }

            @Override
            public void onDisconnected() {
                appendLog("意外断连，即将自动重连...");
                updateStatus("重连中...");
            }

            @Override
            public void onReconnecting(int attempt, int maxAttempts, int nextRetryDelaySeconds) {
                appendLog("安排第 " + attempt + "/" + maxAttempts + " 次重连，"
                        + nextRetryDelaySeconds + " 秒后尝试");
                showOrUpdateReconnectDialog(attempt, maxAttempts, nextRetryDelaySeconds);
            }

            @Override
            public void onReconnectExhausted() {
                dismissReconnectDialog();
                appendLog("已达最大重连次数，停止重连");
                updateStatus("重连失败");
                showToast("MQTT 重连失败，请检查网络后重新连接");
            }

            @Override
            public void onError(@Nullable MqttException exception) {
                appendLog("MQTT 错误: " + (exception != null ? exception.getMessage() : "unknown"));
                updateStatus("错误");
            }

            @Override
            public void onMessage(String topic, String payload) {
                appendLog("收到消息 [" + topic + "]: " + payload);
            }

            @Override
            public void onDeliveryComplete() {
                appendLog("消息投递完成");
            }
        });
    }

    private void disconnectMqtt() {
        dismissReconnectDialog();
        stopPresenceDemo();
        if (mqttClient != null) {
            mqttClient.disconnect();
            appendLog("已主动断开连接");
        }
        updateStatus("未连接");
    }

    private void publishMessage() {
        if (mqttClient == null || !mqttClient.isConnected()) {
            showToast("请先连接 MQTT");
            return;
        }
        String topic = textOf(getBinding().editPublishTopic);
        String payload = textOf(getBinding().editPublishMessage);
        if (TextUtils.isEmpty(topic) || TextUtils.isEmpty(payload)) {
            showToast("发布主题与消息不能为空");
            return;
        }
        mqttClient.publish(topic, payload, 1, false, ok ->
                appendLog(ok ? "发布成功 -> " + topic : "发布失败"));
    }

    private void showOrUpdateReconnectDialog(int attempt, int maxAttempts, int nextRetryDelaySeconds) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (reconnectDialog == null || !reconnectDialog.isShowing()) {
            reconnectDialog = new MqttReconnectDialog(this)
                    .setOnExitClickListener(() -> {
                        appendLog("用户取消重连，主动断开");
                        disconnectMqtt();
                    })
                    .builder();
            reconnectDialog.show();
        }
        reconnectDialog.updateReconnectState(attempt, maxAttempts, nextRetryDelaySeconds);
    }

    private void dismissReconnectDialog() {
        if (reconnectDialog != null) {
            reconnectDialog.dismiss();
            reconnectDialog = null;
        }
    }

    /**
     * Presence 层示例：独立 {@link PresenceClient} 建连并启动应用层心跳。
     * <p>
     * 与上方 {@link #mqttClient} 使用不同 clientId，可同时在线。
     */
    private void demoPresenceHeartbeat() {
        String broker = textOf(getBinding().editBroker);
        String username = textOf(getBinding().editUsername);
        String password = textOf(getBinding().editPassword);
        if (TextUtils.isEmpty(broker) || TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            showToast("请先填写 Broker 与账号");
            return;
        }

        stopPresenceDemo();

        String presenceClientId = textOf(getBinding().editClientId) + "_presence";
        String heartbeatTopic = textOf(getBinding().editPublishTopic) + "/heartbeat";

        PresenceConfig info = new PresenceConfig(
                broker,
                presenceClientId,
                username,
                password,
                60,
                heartbeatTopic + "/lwt",
                "{\"online\":false}",
                heartbeatTopic
        );

        PresenceClient client = new PresenceClient();
        presenceClient = client;
        appendLog("Presence 通道连接中 clientId=" + presenceClientId);

        client.connect(info, new PresenceConnectCallback() {
            @Override
            public void onConnected(boolean reconnect) {
                // 已 stop / 被新实例替换时，忽略迟到的旧连接回调
                if (presenceClient != client) {
                    return;
                }
                appendLog("Presence 连接成功 reconnect=" + reconnect);
                startPresenceHeartbeat(client, info);
            }
        });
    }

    private void startPresenceHeartbeat(@NonNull PresenceClient client, PresenceConfig info) {
        if (presenceClient != client) {
            return;
        }
        if (heartbeatScheduler == null) {
            heartbeatScheduler = new HeartbeatScheduler();
        }
        HeartbeatScheduler scheduler = heartbeatScheduler;
        HeartbeatAction action = () -> {
            // stopPresenceDemo 后字段已清空；复用本地 client 仍需判空字段，避免迟到 tick NPE
            if (presenceClient != client) {
                return;
            }
            String payload = client.buildHeartbeatPayload(10001L);
            boolean ok = client.publishHeartbeat(info.heartbeatTopic, payload);
            runOnUiThread(() -> appendLog(ok
                    ? "Presence 心跳已发送: " + payload
                    : "Presence 心跳发送失败"));
        };
        // start() 内部会先取消已有调度，重连时不会叠加多个闹钟
        scheduler.start(action);
        action.run();
        appendLog("Presence 心跳调度已启动（30s 间隔）");
    }

    private void stopPresenceDemo() {
        if (heartbeatScheduler != null) {
            heartbeatScheduler.stop();
            heartbeatScheduler = null;
        }
        if (presenceClient != null) {
            presenceClient.disconnect();
            presenceClient = null;
            appendLog("Presence 通道已断开");
        }
    }

    private void updateStatus(String status) {
        getBinding().tvStatus.setText("状态：" + status);
    }

    private void appendLog(String line) {
        runOnUiThread(() -> {
            logBuffer.append('[')
                    .append(timeFormat.format(new Date()))
                    .append("] ")
                    .append(line)
                    .append('\n');
            getBinding().tvLog.setText(logBuffer.toString());
        });
    }

    private static String textOf(android.widget.EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private static int parsePositiveInt(String value, int defaultValue) {
        if (TextUtils.isEmpty(value)) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed > 0 ? parsed : defaultValue;
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    @Override
    protected void onDestroy() {
        dismissReconnectDialog();
        stopPresenceDemo();
        if (mqttClient != null) {
            mqttClient.disconnect();
            mqttClient = null;
        }
        super.onDestroy();
    }
}
