# ============================================================================
# core-ws consumer 混淆规则（随 AAR 发布，宿主 App 开启 R8 时自动生效）
#
# 包结构（io.coderf.arklab.ws.*）：
#   (root)     日常入口：Ws / WsClient / WsConfig / 状态与结果类型 / Binder 接口
#   session    Lifecycle 频道编排 + Overlay
#   handler    按 key 路由
#   presence   在线心跳
#   core       底层 WsConnection（进阶）
#   utils      WsLog
#   ui         重连弹窗对外类；BaseDialog / ThemeAttrs / UiUtil 允许混淆
#   internal   传输适配 / ChannelDiff / 事件接口 —— 允许混淆
#
# 若宿主遇到 NoSuchMethod / ClassNotFound，可临时放开：
#   -keep class io.coderf.arklab.ws.** { *; }
# ============================================================================

-dontwarn io.coderf.arklab.ws.**
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# ---------- OkHttp / Okio：握手与帧收发依赖，整包保留 ----------
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keep class okio.** { *; }
-keep interface okio.** { *; }

# ---------- 对外 API ----------
-keep class io.coderf.arklab.ws.Ws { *; }
-keep class io.coderf.arklab.ws.WsClient { *; }
-keep class io.coderf.arklab.ws.WsConfig { *; }
-keep class io.coderf.arklab.ws.WsConfig$* { *; }
-keep class io.coderf.arklab.ws.WsRawMessage { *; }
-keep class io.coderf.arklab.ws.WsException { *; }
-keep class io.coderf.arklab.ws.WsConnectionState { *; }
-keep class io.coderf.arklab.ws.WsConnectionState$* { *; }
-keep class io.coderf.arklab.ws.WsOpResult { *; }
-keep class io.coderf.arklab.ws.WsOpResult$* { *; }
-keep class io.coderf.arklab.ws.WsConnectResult { *; }
-keep class io.coderf.arklab.ws.WsConnectResult$* { *; }
-keep class io.coderf.arklab.ws.WsSendResult { *; }
-keep class io.coderf.arklab.ws.WsSendResult$* { *; }

# 宿主实现 / 调用的 SAM 接口
-keep interface io.coderf.arklab.ws.WsChannelBinder { *; }
-keep interface io.coderf.arklab.ws.WsAuthTokenProvider { *; }

-keep class io.coderf.arklab.ws.session.** { *; }
-keep interface io.coderf.arklab.ws.session.** { *; }

-keep class io.coderf.arklab.ws.handler.** { *; }
-keep interface io.coderf.arklab.ws.handler.** { *; }

-keep class io.coderf.arklab.ws.presence.** { *; }
-keep interface io.coderf.arklab.ws.presence.** { *; }

-keep class io.coderf.arklab.ws.core.** { *; }

-keep class io.coderf.arklab.ws.utils.** { *; }

# ---------- 可选 UI：宿主会 new / 调方法 ----------
-keep class io.coderf.arklab.ws.ui.WsReconnectDialog { *; }

# ViewBinding：DialogWsReconnectBinding.inflate
-keep class io.coderf.arklab.ws.databinding.** { *; }

# internal 为内部实现，允许混淆（不添加 keep）
