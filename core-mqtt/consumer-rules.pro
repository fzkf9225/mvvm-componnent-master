# ============================================================================
# core-mqtt consumer 混淆规则（随 AAR 发布，宿主 App 开启 R8 时自动生效）
#
# 包结构（io.coderf.arklab.mqtt.*）：
#   (root)     日常入口：Mqtt / MqttClient / MqttConfig / 状态与结果类型
#   session    Lifecycle 订退 + Overlay
#   handler    按 key 路由
#   presence   在线心跳
#   core       同步底层 MqttConnection（进阶）
#   utils      MqttLog
#   ui         重连弹窗对外类；BaseDialog / ThemeAttrs / UiUtil 允许混淆
#   internal   传输适配 / TopicDiff —— 允许混淆
#
# Eclipse Paho MQTT v5 1.2.5 的 JAR 不带 consumer ProGuard。
# 连接时走 ServiceLoader（NetworkModuleFactory）和 LoggerFactory 反射，必须整包保留。
#
# 若宿主遇到 NoSuchMethod / ClassNotFound，可临时放开：
#   -keep class io.coderf.arklab.mqtt.** { *; }
# ============================================================================

-dontwarn io.coderf.arklab.mqtt.**
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# ---------- Eclipse Paho MQTT v5：无自带规则，SPI / 日志反射依赖类名 ----------
-dontwarn org.eclipse.paho.**
-keep class org.eclipse.paho.** { *; }
-keep interface org.eclipse.paho.** { *; }
-keep class * implements org.eclipse.paho.mqttv5.client.spi.NetworkModuleFactory { *; }

# ---------- 对外 API ----------
-keep class io.coderf.arklab.mqtt.Mqtt { *; }
-keep class io.coderf.arklab.mqtt.MqttClient { *; }
-keep class io.coderf.arklab.mqtt.MqttConfig { *; }
-keep class io.coderf.arklab.mqtt.MqttConfig$* { *; }
-keep class io.coderf.arklab.mqtt.MqttLwt { *; }
-keep class io.coderf.arklab.mqtt.MqttRawMessage { *; }
-keep class io.coderf.arklab.mqtt.MqttConnectionState { *; }
-keep class io.coderf.arklab.mqtt.MqttConnectionState$* { *; }
-keep class io.coderf.arklab.mqtt.MqttOpResult { *; }
-keep class io.coderf.arklab.mqtt.MqttOpResult$* { *; }
-keep class io.coderf.arklab.mqtt.MqttConnectResult { *; }
-keep class io.coderf.arklab.mqtt.MqttConnectResult$* { *; }
-keep class io.coderf.arklab.mqtt.MqttPublishResult { *; }
-keep class io.coderf.arklab.mqtt.MqttPublishResult$* { *; }

-keep class io.coderf.arklab.mqtt.session.** { *; }
-keep interface io.coderf.arklab.mqtt.session.** { *; }

-keep class io.coderf.arklab.mqtt.handler.** { *; }
-keep interface io.coderf.arklab.mqtt.handler.** { *; }

-keep class io.coderf.arklab.mqtt.presence.** { *; }
-keep interface io.coderf.arklab.mqtt.presence.** { *; }

-keep class io.coderf.arklab.mqtt.core.** { *; }

-keep class io.coderf.arklab.mqtt.utils.** { *; }

# ---------- 可选 UI：宿主会 new / 调方法；弹窗基类与 Token 辅助允许混淆 ----------
-keep class io.coderf.arklab.mqtt.ui.MqttReconnectDialog { *; }

# ViewBinding：DialogMqttReconnectBinding.inflate
-keep class io.coderf.arklab.mqtt.databinding.** { *; }

# internal 为内部实现，允许混淆（不添加 keep）
