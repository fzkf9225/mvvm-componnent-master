# core-gnss

可选定位能力库：GNSS / NMEA 及 GPX/CSV 轨迹记录。实时上报请由宿主接入 `core-ws` / HTTP 等，本库不内置 Socket 上传。

当前版本：**5.0.0**（破坏性）  
Maven：`io.coderf.arklab.gnss:core-gnss:5.0.0`  
namespace：`io.coderf.arklab.gnss`

**本库不依赖 `core-base`，不提供 ViewModel。** 页面 UDF 请在宿主 collect `sessionState` / `locations` 后投影。

## 版本更新说明

目前版本为`5.*版本`，适配迁移，可以参考下面的说明

### 5.0.4 （未发布）
- 修复持续轨迹不再做 60 秒择优
- 修复单次 getCurrentLocation 失败后继续采
- 系统 GPS 关着时不再空等 15 秒
- 修复Android 12+ 大致位置

### 5.0.3
- 修复「首个 network 点当轨迹起点偏移过大」：可选冷启动等待 GPS（`gpsAcquireTimeoutSeconds`）；**库默认 0（不等待）**，轨迹场景用 `GpsScene.ContinuousTrack` 或自行设为 15
- 新增场景预设 `GpsScene` + `GpsSettingConfig.forScene`：`OnceCoarse` / `OncePrecise` / `ContinuousTrack` / `PowerSave` / `GpsOnly`（不改写 `getInstance()`）
- `GpsCallback` 名称迁移为 `GnssSessionDelegate`；`setGpsCallback` → `setSessionDelegate`，字段 `gpsCallback` → `sessionDelegate`
- `ContinuousTrack` / `setTrackingQualityMode` 关闭窗口择优，持续轨迹按点输出
- 单次 `getCurrentLocation` 结果被过滤或为空时，回退持续订阅
- 冷启动等 GPS 仅在系统 GPS Provider 开启时生效
- Android 12+ 仅授予大致位置时，引导升级精确位置，不再当成完全未授权

### 5.0.2
- 优化一些样式

### 5.0.1 
- 修复GPS+Network定位是可能会造成的定位回放的问题，新增过滤算法

### 5.0.0 引擎形态（Kotlin / 协程）

- `GpsService`：**薄壳**——FGS、通知、Alarm、`serviceScope`；`onDestroy` 取消 Scope。
- `GnssEngine`：会话启停、Provider 注册、`LocationPipeline`、写盘、绝对超时（协程 `delay`）、`GnssLocationHub`。
- `Session`：**Kotlin** 会话实例（非单例）。
- `FileLoggerFactory`：由 [GnssEngine] 持有实例，会话之间互不共享。
- `GnssLocationHub`：热流 `locations` + `sessionState`。
- `GnssLocationListener`：**Kotlin**，经 `LocationHost` 回调到 Engine。
- `LocationUpdates.kt`：`callbackFlow` 工具。
- **Provider 主路径**：GPS / NETWORK / FUSED / PASSIVE 均走 `callbackFlow`；Job cancel 对称 `removeUpdates` / GNSS 注销。
- **低功耗 / Alarm**：点间隔仍由 Alarm 唤醒下一次采集，与页面 collect 解耦。
- `GnssSessionDelegate` / `LocationFilter` / `CoordinateSystem` / `IFileLogger`：已 Kotlin 化。
- `GpsStarter`：显式 `start`/`stop`，收集取消不停服。有 `lifecycleOwner` 时自动 `attach` / 页面销毁自动 `onDestroy`。


---

## 5.0.0 变更摘要

| 主题 | 说明 |
|------|------|
| 寿命 | 持续会话与页面/`locations` 收集解耦；默认取消收集、`onDestroy` **不停服** |
| 启停 | 显式 `start()` / `stop()`；热流 `locations`；`sessionState` 摘要 |
| Session | **去单例**，每会话实例 |
| 配置 | `autoStopOnMaxTrackDuration`；Starter `stopServiceOnDestroy` |
| 删除 | `startSingleLocation` / `startContinuousLocation` / 旧冷流 `locationFlow` / `Session.getInstance()` |

---

# core-gnss 4.x → 5.0.0 迁移说明

详细语义与示例见 `core-gnss/README.md`。

## Maven

```gradle
implementation "io.coderf.arklab.gnss:core-gnss:5.0.0"
```

## 必改

1. 删除 `startSingleLocation` / `startContinuousLocation` / 旧 `locationFlow` / `Session.getInstance()`。
2. 持续定位：`start()` + collect `locations`；停服用 `stop()` 或通知 STOP。
3. `onDestroy` 默认不停服：后台任务勿依赖销毁自动停；页面级定位用 `stopServiceOnDestroy=true`。有 `lifecycleOwner` 时构造后自动 `attach`，页面销毁自动 `onDestroy`。
4. 最大时长：默认仍只回调 `toLimitTracking`；需要库内停服设 `setAutoStopOnMaxTrackDuration(true)`。
5. 跨页读取当前点：有 `lifecycleOwner` 时不必手写 `attach()`；需要绑定结果时再 `attach { }`。巡护进行中 `requestOnce` 只取点，不停服、不改 once、不覆盖 Callback。

## 建议

- 上传走 `GnssSessionDelegate.onLocationAccepted`
- UI 摘要走 `sessionState`

---

## 寿命语义（必读）

| 动作 | 是否停服 |
|------|----------|
| `start(once=false)` | 启动 FGS 会话（无订阅者也采点/写盘） |
| `locations.collect` 取消 | **否**（只退订） |
| `GpsStarter.onDestroy()` / 页面销毁自动 detach | **默认否**；`stopServiceOnDestroy=true` 时为是 |
| `stop()` / 通知 STOP | **是** |
| 单次 Accepted | **是**（自动 teardown） |
| `requestOnce` 的 Job 取消 | 自己拉起的单次：**是**；复用持续会话：**否** |
| `startLocationFlow` 的 Job 取消 | **否** |
| 达到 `maxTrackDurationMinutes` | 默认只回调 `toLimitTracking`；`autoStopOnMaxTrackDuration=true` 时库内 **是** |

后台长轨迹：`stopServiceOnDestroy=false`（默认）。  
页面级定位、离开即停：`GpsStarter(context, this, stopServiceOnDestroy = true)`。

---

## 推荐接入（5.0.0）

```kotlin
class MyActivity : AppCompatActivity() {
    private lateinit var gpsStarter: GpsStarter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 默认销毁页不停服；需要离开即停则 stopServiceOnDestroy = true
        // 有 lifecycleOwner 时会自动 attach，销毁时自动 detach，默认不停服
        gpsStarter = GpsStarter(context = this, lifecycleOwner = this)

        gpsStarter.start(sessionDelegate = MyGnssSessionDelegate(), once = false)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    gpsStarter.locations.collect { location ->
                        // 画点；可靠上传请优先 GnssSessionDelegate.onLocationAccepted
                    }
                }
                launch {
                    gpsStarter.sessionState.collect { state ->
                        // phase / lastAccepted / pendingEvents → 页面 UiState
                        state.pendingEvents.forEach { ev ->
                            // 处理权限失败、时长上限等
                            gpsStarter.consumeEvent(ev.id)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy() // GpsStarter 随 lifecycle 自动 detach，默认不停服
    }
}
```

单次：

```kotlin
gpsStarter.requestOnce(sessionDelegate) { location -> /* 可能为 null */ }
// 或
gpsStarter.start(once = true, sessionDelegate = cb)
```

跨页复用已在跑的巡护会话：有 `lifecycleOwner` 时构造后已自动 `attach()`，再读 `sessionState`。  
`lifecycleOwner == null` 时仍需手动 `attach()`。  
此时 `requestOnce` 只返回当前/下一个 Accepted 点，不会把持续会话改成单次，也不会覆盖原 `GnssSessionDelegate`。

```kotlin
gpsStarter.attach { bound ->
    if (!bound) return@attach
    val last = gpsStarter.sessionState.value.lastAcceptedLocation
}
```

停止：

```kotlin
gpsStarter.stop()
// 或通知 PendingIntent：GpsStarter.buildStopServiceIntent(context)
```

Java 侧可直接调用同一入口（回调即可，不必改成 Flow）：

```java
GpsStarter starter = new GpsStarter(this, this, false); // 有 LifecycleOwner 时自动 attach / 销毁 detach
starter.start(new GnssSessionDelegate(), false, true);
starter.addLocationListener(location -> { /* 画点 */ });
starter.requestOnce(new GnssSessionDelegate(), location -> { /* 可能为 null */ });
starter.stop();
```

### 配置项（新增）

```kotlin
config.setMaxTrackDurationMinutes(120)
config.setAutoStopOnMaxTrackDuration(true) // 到点库内 stop；默认 false 由宿主 stop

GpsStarter(this, this, stopServiceOnDestroy = true) // 页面销毁停服
```

### 前台服务（FGS）时序

1. `GpsService.setPendingSessionDelegate(callback)`（自定义通知强烈建议）
2. `startForegroundService`（Starter 内部）
3. `onCreate` → 立即 fallback `startForeground`
4. `onStartCommand` → 业务通知升级同一 notificationId  
**不要删除** fallback 通知相关逻辑。

### 线程约定

- `LocationPipeline.process`：系统回调线程同步执行，不切 Main/Default
- 同会话点处理串行
- `GnssSessionDelegate.onLocationAccepted` / `onLocationFiltered`：与 Pipeline 同线程
- `locations` / `sessionState`：由订阅方决定收集线程
- 轨迹写盘：`CoreExecutors.serial()`

---

## 从 4.x 迁移对照

| 4.x | 5.0.0 |
|-----|--------|
| `GpsStarter(owner, context)` | 仍可用；推荐 `GpsStarter(context, owner, stopServiceOnDestroy=…)` |
| `startSingleLocation(cb) { }` | `requestOnce(cb) { }` 或 `start(once=true)` |
| `startContinuousLocation(cb) { }` 返回 `() -> Unit` | `start(cb)` + `locations.collect`；停服用 `stop()` |
| `locationFlow()` 冷流，取消即停服 | **删除**。用 `start()` + `locations`（热流，取消不停服） |
| `startLocationFlow(..., once=true/false)` | 持续：`startLocationFlow`（取消 Job **不停服**）；单次：`requestOnce` |
| `stopFlow()` | 取消对应 Job；停服仍用 `stop()` |
| `onDestroy()` 停服 | 默认 **不停服**；需要则 `stopServiceOnDestroy=true` 或显式 `stop()` |
| `Session.getInstance()` | **删除**。有 `lifecycleOwner` 时自动 `attach`，再读 `sessionState`；持续会话中的 `requestOnce` 只取点不停服 |
| Observer 列表分发 | **删除**。宿主只依赖 `locations` / `sessionState` / Callback |

### 迁移检查清单

1. 全局搜索并删除：`startSingleLocation`、`startContinuousLocation`、`locationFlow(`、`Session.getInstance`
2. 持续定位：确保有明确的 `stop()` 或通知 STOP（不要依赖页面销毁）
3. 上传逻辑放在 `GnssSessionDelegate.onLocationAccepted`（`locations` 缓冲可能丢中间点）
4. 通知文案：不要再读 Session 单例。覆盖 `GnssSessionDelegate.getNotification(context, sessionState)`，用 `lastAcceptedLocation` / `totalTravelledMeters` / `startedAtMillis`
5. 升版本到 `5.0.0` 后重新发布 Maven，再改业务工程

---

## 包结构

| 包 | 内容 |
|----|------|
| `api` | `GpsStarter` / `GnssSessionDelegate` / `GpsSettingConfig` / `GnssSessionState` / `LocationFilter` / `CoordinateSystem` |
| `service` | `GpsService`（壳）/ `GnssEngine` / `Session` / `GnssLocationHub` |
| `permission` | `GpsLifecycleObserver` / `PermissionsChecker` |
| `location` | Listener / `LocationPipeline` |
| `track` | CSV/GPX / `FileLoggerFactory` / `GpsFileParser` |
| `ui` / `utils` | 弹窗与工具 |

宿主请通过 **`GpsStarter`** 启停，不要直接 `bindService(GpsService)`（除非高级定制）。

---

## 版本历史（摘录）

- **5.0.0**：会话实例化；热流寿命；`sessionState`；可配置到点停服 / 销毁停服；有 `lifecycleOwner` 时自动 attach / 销毁 detach；删除 4.x 冷流双轨 API。
- **4.2.0**：删除 WebView GNSS 壳；不依赖 core-base。
- **4.1.0**：`GpsStarter` 入口；`LocationPipeline`。
- **4.0.0**：模块重命名 `core-gnss`。

---

## 职责

- GPS / 网络 / 被动 /（可选）Fused 定位与过滤
- 前台服务、通知、Alarm 低功耗间隔
- GPX/CSV 轨迹
- 不负责：页面 MVVM、实时上报通道、WebView 壳
