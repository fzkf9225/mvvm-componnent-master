# core-mqtt

可复用的 Android MQTT 组件库（Eclipse Paho MQTT **v5**），面向多通道、可配置。对外以 **Kotlin 协程 + Flow** 为唯一接入方式。

当前版本：**2.0.0**  
Maven 坐标：`io.coderf.arklab.mqtt:mqtt:2.0.0`

正式版将钉 `2.0.0`。`1.6.4` 仍可在 Maven 解析，仅作回滚兜底。

> **边界**：本库只提供连接 / 订退 / Presence / Lifecycle 编排等基础能力。  
> 业务信封、bizCode、设备 SN 匹配等请在宿主项目二次扩展，不要写进框架。  
> **不提供** `BaseViewModel` / `ScreenUiState`：连接态与消息流对齐 `core-gnss`（`sessionState` / `locations`），页面 UiState 由宿主映射。

---

## 30 秒接入（推荐）

```kotlin
import io.coderf.arklab.mqtt.Mqtt
import io.coderf.arklab.mqtt.MqttConnectResult
import kotlinx.coroutines.launch

// 1) 客户端
val client = Mqtt.createClient("BizMqtt")

// 2) 生命周期自动订退（Activity / Fragment / DialogFragment 均可）
val session = Mqtt.createSession(client)
session.observe(this) { listOf("push/#", "room/$roomId/osd") }

// 3) 收集状态与消息（默认在 Main 可见）
lifecycleScope.launch {
    client.connectionState.collect { state -> /* 更新 UI / 重连弹窗 */ }
}
lifecycleScope.launch {
    client.messages.collect { raw -> /* 解析 payload */ }
}

// 4) 挂起连接；连上后 Session 会自动 flush（autoFlushOnConnected 默认 true）
lifecycleScope.launch {
    when (val result = client.connect(Mqtt.simpleConfig(broker, clientId, user, pass))) {
        is MqttConnectResult.Success -> { /* 已连接 reconnect=${result.reconnect} */ }
        is MqttConnectResult.Failure -> { /* 日志 / 稍后重试 */ }
    }
}
```

调试日志：

```kotlin
Mqtt.enableDebug(application, true)
```

---

## 与页面 UiState 的边界

| 能力 | 库内是否内置 UiState / ViewModel | 宿主怎么用 |
|------|----------------------------------|------------|
| `MqttClient` | 否。只暴露 `StateFlow<MqttConnectionState>` + 消息 `SharedFlow` | 页面 collect 后写入 chrome 或独立 UI |
| `MqttSession` | 否 | 只做 Lifecycle 订退编排 |
| Presence | 否 | Application 级协调 |
| Handler 路由 | 否 | 宿主解析 key 后分发 |
| `MqttReconnectDialog` | 否。宿主 collect `connectionState` 后调 `updateReconnectState` | 可完全自绘 |
| 高频 OSD / 运行态 | 宿主自己的 Runtime 状态 | **不要**塞进整页 `ScreenUiState.copy()` |

### 消息流契约

- `messages` / `textMessages` 为热流、**不 replay**。
- 额外缓冲默认 **64**（`MqttClient.MESSAGE_BUFFER_CAPACITY`），溢出 **丢弃最旧**，避免反压拖死 Paho 回调线程。
- `disconnect` **不会**取消或清空 collector；再次 `connect` 后，仍存活的 collector 继续收消息。
- Paho 回调线程只 `tryEmit`。请在 **Main** 收集（Client 默认把连接状态切到 `Main.immediate`）。
- 后台通道（Presence 心跳）的 **publish 执行** 在 MQTT 专用串行 Dispatcher，不会在 Main 调阻塞 Paho。

---

## 类名怎么记？

| 推荐类名 | 做什么 | 不要用混 |
|---------|--------|----------|
| **`Mqtt`** | 静态快捷入口（建客户端 / 简配 / debug） | — |
| **`MqttClient`** | 协程建连 / 订退 / 发布；`connectionState` / `messages` | ≠ Paho 的 `MqttClient`；≠ `PresenceClient` |
| **`MqttConfig`** | 连接参数 Builder | — |
| **`MqttConnectionState`** | 连接状态 sealed | 替代旧 `MqttListener` 连接回调 |
| **`MqttConnectResult` / `MqttPublishResult` / `MqttOpResult`** | suspend 操作结果 | — |
| **`MqttSession`** | Lifecycle 自动订退 + Overlay | 不是网络 Session |
| **`MqttSubscribePolicy`** | 焦点栈如何贡献页面主题 | — |
| **`core.MqttConnection`** | 同步底层（进阶） | 一般业务别直接用；保留同步 `publish(): Boolean` |
| **`presence.PresenceClient`** | 在线心跳专用通道 | 与业务推送通道分开实例 |
| **`presence.PresenceManager`** | 宿主实现的在线生命周期接口 | — |
| **`utils.MqttLog`** | 本模块日志（委托 core-log） | 落盘请用 `ArkLog.startFileLog` |

公开回调 `MqttListener` / `AbstractMqttListener` / `PresenceListener` 已删除。无过渡双轨 API。

---

## 迁移对照（1.6.x → 2.0）

| 旧 | 新 |
|----|----|
| `client.connect(config, listener, onConnected)` | `suspend client.connect(config): MqttConnectResult` + collect `connectionState` |
| `MqttListener.onMessage` / `addMessageListener` | collect `messages` 或 `textMessages` |
| `publish(..., callback)` | `suspend publish(...): MqttPublishResult` |
| `disconnect()` fire-and-forget | `suspend disconnect()`；需要时再 `launch` |
| `syncTopics` fire-and-forget | `suspend syncTopics` |
| `PresenceClient.connect(info, listener)` | `suspend PresenceClient.connect(info)` |
| `HeartbeatScheduler` + 主线程 Handler | `scheduler.start(scope) { suspend publish }` |
| `MqttReconnectDialog` + `onReconnecting` | collect `connectionState` 中的 `Reconnecting` |
| `dispatchXxxOnMainThread` | 删除；Client 统一派发 |
| `onDeliveryComplete` | 2.0 移除 |

回滚：Maven 钉回 `1.6.4` **并且** 宿主适配代码一并回退。

---

## Dialog：替换 vs 与页面并存（Overlay）

`MqttSession` 绑定的是 **`LifecycleOwner`**，不限于 Activity / Fragment。

| 场景 | 写法 |
|------|------|
| Activity / Fragment | `session.observe(this, topics)` |
| **DialogFragment** | `session.observe(this, topics)` 或 `observe(viewLifecycleOwner, …)` |
| **ComponentDialog**（AndroidX） | 本身是 LifecycleOwner：`session.observe(dialog, topics)` |
| 经典 Dialog **替换**页面订阅 | `session.observeDialog(dialog, topics)` |
| 经典 Dialog **与页面并存** | `session.bindOverlayTopics(dialog, topics)` ← **推荐** |

### 1）替换（焦点栈）

```kotlin
val dialog = Dialog(context)
val bridge = session.observeDialog(dialog) { listOf("dialog/$id/cmd") }
dialog.show()
bridge.destroy() // 弹窗彻底不用时
```

弹窗叠在页面上时，Broker 订阅切到弹窗主题；dismiss 后恢复下层仍 resumed 的页面主题。

### 2）并存（Overlay / Union）

最终 Broker 订阅 = **页面侧主题 ∪ 全部 Overlay**（与焦点栈正交）。

```kotlin
session.observe(this) { listOf("room/1/osd", "room/1/video") }
session.bindOverlayTopics(dialog, "room/1/flight_before_check")
session.unbindOverlayTopics(dialog)
```

| API | 语义 |
|-----|------|
| `bindOverlayTopics(token, …)` | 绑定/覆盖该 token 的叠加主题 |
| `unbindOverlayTopics(token)` | 移除该 token |
| `clearOverlayTopics()` | 清空全部 Overlay |
| `getOverlayTopics()` / `getEffectiveTopics()` | 调试用快照 |

策略（构造 `MqttSession` / `Mqtt.createSession` 时传入）：

| `MqttSubscribePolicy` | 页面侧主题 |
|----------------------|------------|
| `FOCUS_REPLACE`（默认） | 仅焦点栈顶 Owner |
| `UNION_RESUMED` | 栈内所有仍 resumed Owner 取并集 |

两种策略下 **Overlay 都会并入**最终集合。订退为 latest-wins；快速 pause / resume 后最终订阅等于最新 effective 集合。

---

## 页面内动态改订阅

| API | 语义 |
|-----|------|
| `updateTopics(owner, topics)` | **全量替换**目标集合 |
| `addTopics(owner, …)` | **追加**（已存在则忽略） |
| `removeTopics(owner, …)` | **移除**（不存在则忽略） |
| `getTopics(owner)` | 查看当前缓存的目标主题 |

调用 `addTopics` / `removeTopics` / `updateTopics` 后，pause/resume 会保持这批手动主题；再次 `observe` 同一 Owner 会重新以 provider 为准。

---

## 包结构

```
io.coderf.arklab.mqtt          ★ 日常入口（Mqtt / MqttClient / MqttConfig / MqttConnectionState）
├── session/                   Lifecycle 订退 + Overlay（MqttSession、MqttSubscribePolicy、OverlayTopicBook）
├── handler/                   按 key 路由（可选；key 由宿主从 payload 自行解析）
├── presence/                  在线心跳（PresenceClient / PresenceManager / HeartbeatScheduler）
├── ui/                        弹窗与主题（MqttReconnectDialog / BaseDialog / MqttThemeAttrs）
├── core/                      同步底层 MqttConnection（进阶）
├── utils/                     MqttLog（委托 core-log）
└── internal/                  传输适配 / TopicDiff（勿依赖）
```

---

## 混淆

库自身 `minifyEnabled = false`。宿主开启 R8 时，规则随 AAR 的 `consumer-rules.pro` 自动生效，无需在 App 里再抄一份。

- 保留对外 API：根包入口、`session` / `handler` / `presence` / `core` / `utils`、`ui.MqttReconnectDialog`
- `internal` 与弹窗辅助类（`BaseDialog` / `MqttThemeAttrs` / `MqttUiUtil`）允许混淆
- Eclipse Paho MQTT v5 **不带** consumer 规则；连接走 `ServiceLoader` 与日志反射，本模块会整包保留 `org.eclipse.paho.**`

---

## 可选能力

### Handler 路由（宿主解析 key 后分发）

```kotlin
val registry = MqttHandlerRegistry()
registry.register(deviceOsdHandler)
registry.start(lifecycleScope, client.messages) { raw ->
    parser.extractBizCode(raw.payloadAsUtf8())
}
```

### Presence 在线心跳

```kotlin
val presence = PresenceClient()
lifecycleScope.launch {
    when (presence.connect(info)) {
        is MqttConnectResult.Success -> {
            heartbeatScheduler.start(lifecycleScope) {
                presence.publishHeartbeat(
                    info.heartbeatTopic,
                    presence.buildHeartbeatPayload(userId),
                )
            }
        }
        is MqttConnectResult.Failure -> { }
    }
}
```

完整 App 生命周期请实现 `PresenceManager`（`init` / `start` / `stop` / `reconnectIfNeeded`）。登出须先 `publishOffline` 再 `disconnect`。

### 重连 UI

`MqttReconnectDialog` 继承模块内简易 `BaseDialog`：默认 `surfaceContainerHigh` + 16dp 圆角、宽 4/5 屏，Token 走宿主 M3 Theme。不依赖 `core-base`。可用 `setWidthRatio` / `setBgDrawable` / `setCanOutSide` 覆盖。

```kotlin
lifecycleScope.launch {
    client.connectionState.collect { state ->
        if (state is MqttConnectionState.Reconnecting) {
            dialog.updateReconnectState(
                state.attempt,
                state.maxAttempts,
                state.nextRetryDelaySeconds,
            )
        }
    }
}
```

配置可用：`Mqtt.reconnectConfig(broker, id, user, pass, 20, 5)`。

---

## 重连策略

| `maxReconnectAttempts` | 行为 |
|------------------------|------|
| `null`（默认） | Paho `automaticReconnect`，指数退避约 1s→120s，无限重试；**不**进入 `Reconnecting`；成功后 `Connected(reconnect=true)` |
| `>0` | 固定间隔 `reconnectIntervalSeconds`（默认 5s），发出 `Reconnecting`；超限进入 `ReconnectExhausted` |

**首次连接失败不进入自定义重连。** 主动 `disconnect()` 不会重连。自定义重连在 Client 的 Scope 内 `delay`，阻塞 `connect` 在专用单线程 Dispatcher 执行。

---

## 2.0.0 变更摘要

- 真协程：`suspend` connect / disconnect / subscribe / unsubscribe / `syncTopics` / publish
- `StateFlow<MqttConnectionState>` + `SharedFlow` 消息；删除公开 Listener
- 自定义重连由 Client 协程驱动；Presence / HeartbeatScheduler 协程化
- Session 订退 latest-wins；Connected 后默认可自动 flush
- 同步 `MqttConnection.publish` 仍返回 Boolean，供「当下必须知道能否发出」的进阶场景

---

## 依赖

```gradle
implementation 'io.coderf.arklab.mqtt:mqtt:2.0.0'
```

宿主 Manifest 需声明：

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

`kotlinx-coroutines-android` / `core` 随 AAR `api` 传递。

---

## 本地发布

```bash
./gradlew :core-mqtt:publishToMavenLocal
./gradlew :core-mqtt:publish
```

正式仓库推送需配置环境变量 `ALIYUN_USER_NAME` / `ALIYUN_PASSWORD`。

---

## 作者

- **author**: fz
- **module version**: 2.0.0
