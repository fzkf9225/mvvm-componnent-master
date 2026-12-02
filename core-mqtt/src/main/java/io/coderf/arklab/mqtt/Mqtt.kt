package io.coderf.arklab.mqtt

import androidx.lifecycle.LifecycleOwner
import io.coderf.arklab.mqtt.session.MqttSession
import io.coderf.arklab.mqtt.session.MqttSubscribePolicy
import io.coderf.arklab.mqtt.session.MqttTopicsProvider
import android.app.Application
import io.coderf.arklab.log.ArkLog
import io.coderf.arklab.log.FileLogLevel
import io.coderf.arklab.mqtt.utils.MqttLog

/**
 * 降低接入门槛的静态入口：三步完成「建客户端 → 绑生命周期订阅 → 连接」。
 *
 * ## 最快路径（Java）
 * ```java
 * MqttClient client = Mqtt.createClient("BizMqtt");
 * MqttSession session = Mqtt.createSession(client);
 * session.observe(activity, () -> Arrays.asList("push/#"));
 * // 弹窗主题与页面并存（不抢占焦点）：
 * // session.bindOverlayTopics(dialog, "tmp/cmd");
 * client.connect(Mqtt.simpleConfig(broker, clientId, user, pass, "push/#"), listener, ok -> {
 *     if (ok) session.flushPendingSubscriptions();
 * });
 * ```
 *
 * ## 类名对照（避免与其它模块混淆）
 * | 推荐 | 含义 |
 * |------|------|
 * | [MqttClient] | 业务异步客户端（日常入口） |
 * | [MqttConfig] | 连接参数 |
 * | [MqttSession] | Lifecycle 自动订退 + Overlay |
 * | [io.coderf.arklab.mqtt.core.MqttConnection] | 同步底层（一般别直接用） |
 * | [io.coderf.arklab.mqtt.presence.PresenceClient] | 在线心跳专用通道 |
 *
 * 业务消息解析（信封 / bizCode 等）请在宿主模块自行扩展，本入口不提供。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
object Mqtt {

    /**
     * 创建异步客户端。
     *
     * @param tag 日志 Tag，便于多通道区分
     */
    @JvmStatic
    @JvmOverloads
    fun createClient(tag: String = "Mqtt"): MqttClient = MqttClient(tag)

    /**
     * 创建 Lifecycle 订阅会话。
     *
     * @param client 异步 MQTT 客户端
     * @param subscribePolicy 焦点栈策略；Overlay 始终与页面主题取并集，见 [MqttSubscribePolicy]
     */
    @JvmStatic
    @JvmOverloads
    fun createSession(
        client: MqttClient,
        subscribePolicy: MqttSubscribePolicy = MqttSubscribePolicy.FOCUS_REPLACE,
    ): MqttSession = MqttSession(client, subscribePolicy)

    /**
     * 一站式：创建 session 并绑定 Owner（仍需自行 [MqttClient.connect] + [MqttSession.flushPendingSubscriptions]）。
     *
     * @param client 异步 MQTT 客户端
     * @param owner 订阅随其生命周期的宿主（Activity / Fragment / Dialog 等）
     * @param topicsProvider 返回当前期望订阅的主题集合
     * @param unsubscribeOnPause 是否在 onPause 时退订
     * @param subscribePolicy 焦点栈策略
     */
    @JvmStatic
    @JvmOverloads
    fun bindTopics(
        client: MqttClient,
        owner: LifecycleOwner,
        topicsProvider: MqttTopicsProvider,
        unsubscribeOnPause: Boolean = true,
        subscribePolicy: MqttSubscribePolicy = MqttSubscribePolicy.FOCUS_REPLACE,
    ): MqttSession {
        // 客户端 / 生命周期宿主 / 主题提供者业务必填，不做静默空绑定。
        requireNotNull(client) { "Mqtt.bindTopics client must not be null" }
        requireNotNull(owner) { "Mqtt.bindTopics LifecycleOwner must not be null" }
        requireNotNull(topicsProvider) { "Mqtt.bindTopics topicsProvider must not be null" }
        val session = MqttSession(client, subscribePolicy)
        session.observe(owner, topicsProvider, unsubscribeOnPause)
        return session
    }

    /**
     * 最简连接配置：Broker + 鉴权 + 可选初始订阅主题。
     * 默认：keepAlive 60s、自动重连（Paho 无限）、主线程回调由 [MqttClient.connect] 强制打开。
     *
     * @param brokerAddress Broker 地址
     * @param clientId 客户端 ID
     * @param username 用户名
     * @param password 密码
     * @param subscribeTopics 初始订阅主题
     */
    @JvmStatic
    @JvmOverloads
    fun simpleConfig(
        brokerAddress: String,
        clientId: String,
        username: String,
        password: String,
        vararg subscribeTopics: String,
    ): MqttConfig {
        val builder = MqttConfig.builder()
            .brokerAddress(brokerAddress)
            .clientId(clientId)
            .username(username)
            .password(password)
        if (subscribeTopics.isNotEmpty()) {
            builder.subscribeTopics(*subscribeTopics)
        }
        return builder.build()
    }

    /**
     * 带有限次固定间隔重连的配置（适合展示重连 UI）。
     *
     * @param brokerAddress Broker 地址
     * @param clientId 客户端 ID
     * @param username 用户名
     * @param password 密码
     * @param maxReconnectAttempts 最大重连次数
     * @param reconnectIntervalSeconds 重连固定间隔（秒）
     * @param subscribeTopics 初始订阅主题
     */
    @JvmStatic
    @JvmOverloads
    fun reconnectConfig(
        brokerAddress: String,
        clientId: String,
        username: String,
        password: String,
        maxReconnectAttempts: Int = 20,
        reconnectIntervalSeconds: Int = 5,
        vararg subscribeTopics: String,
    ): MqttConfig {
        val builder = MqttConfig.builder()
            .brokerAddress(brokerAddress)
            .clientId(clientId)
            .username(username)
            .password(password)
            .maxReconnectAttempts(maxReconnectAttempts)
            .reconnectIntervalSeconds(reconnectIntervalSeconds)
        if (subscribeTopics.isNotEmpty()) {
            builder.subscribeTopics(*subscribeTopics)
        }
        return builder.build()
    }

    /**
     * 打开 MQTT 模块控制台 debug。
     * 本地落盘请用 [ArkLog.startFileLog]（进程级统一配置）；若传入非 [FileLogLevel.NONE] 也会触发落盘。
     *
     * @param application 宿主 Application
     * @param enable 是否开启控制台 debug
     * @param fileLogLevel 文件日志级别；NONE 时不落盘
     */
    @JvmStatic
    @JvmOverloads
    fun enableDebug(
        application: Application,
        enable: Boolean = true,
        fileLogLevel: FileLogLevel = FileLogLevel.NONE,
    ) {
        MqttLog.setEnableDebug(enable)
        if (fileLogLevel != FileLogLevel.NONE) {
            ArkLog.startFileLog(application, fileLogLevel)
        }
    }
}
