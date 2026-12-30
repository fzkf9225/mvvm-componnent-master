package io.coderf.arklab.mqtt

import androidx.lifecycle.LifecycleOwner
import io.coderf.arklab.mqtt.session.MqttSession
import io.coderf.arklab.mqtt.session.MqttSubscribePolicy
import io.coderf.arklab.mqtt.session.MqttTopicsProvider
import android.app.Application
import io.coderf.arklab.log.ArkLog
import io.coderf.arklab.log.FileLogLevel
import io.coderf.arklab.mqtt.utils.MqttLog
import kotlinx.coroutines.CoroutineScope

/**
 * 降低接入门槛的静态入口：建客户端、绑生命周期订阅、组装配置。
 *
 * ## 最快路径
 * ```
 * val client = Mqtt.createClient("BizMqtt")
 * val session = Mqtt.createSession(client)
 * session.observe(activity) { listOf("push/#") }
 * client.connect(Mqtt.simpleConfig(broker, clientId, user, pass))
 * ```
 *
 * 业务消息解析（信封 / bizCode 等）请在宿主模块自行扩展，本入口不提供。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/30 11:00
 */
object Mqtt {

    /**
     * 创建协程客户端。
     *
     * @param tag 日志 Tag，便于多通道区分
     * @param parentScope 可选宿主 Scope
     */
    @JvmStatic
    @JvmOverloads
    fun createClient(
        tag: String = "Mqtt",
        parentScope: CoroutineScope? = null,
    ): MqttClient = MqttClient(tag, parentScope)

    /**
     * 创建 Lifecycle 订阅会话。
     *
     * @param client 协程 MQTT 客户端
     * @param subscribePolicy 焦点栈策略；Overlay 始终与页面主题取并集
     */
    @JvmStatic
    @JvmOverloads
    fun createSession(
        client: MqttClient,
        subscribePolicy: MqttSubscribePolicy = MqttSubscribePolicy.FOCUS_REPLACE,
    ): MqttSession = MqttSession(client, subscribePolicy)

    /**
     * 一站式：创建 session 并绑定 Owner。连接成功后 Session 可自动 flush，也可显式 [MqttSession.flushPendingSubscriptions]。
     */
    @JvmStatic
    fun bindTopics(
        client: MqttClient,
        owner: LifecycleOwner,
        topicsProvider: MqttTopicsProvider,
        unsubscribeOnPause: Boolean = true,
        subscribePolicy: MqttSubscribePolicy = MqttSubscribePolicy.FOCUS_REPLACE,
    ): MqttSession {
        requireNotNull(client) { "Mqtt.bindTopics client must not be null" }
        requireNotNull(owner) { "Mqtt.bindTopics LifecycleOwner must not be null" }
        requireNotNull(topicsProvider) { "Mqtt.bindTopics topicsProvider must not be null" }
        val session = MqttSession(client, subscribePolicy)
        session.observe(owner, topicsProvider, unsubscribeOnPause)
        return session
    }

    /**
     * 最简连接配置：Broker + 鉴权 + 可选初始订阅主题。
     * 默认：keepAlive 60s、Paho 无限自动重连。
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
     * 本地落盘请用 [ArkLog.startFileLog]。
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
