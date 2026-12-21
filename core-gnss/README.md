# core-gnss

可选定位能力库：GNSS / NMEA 及 GPX/CSV 等轨迹记录辅助。实时位置上报请由宿主接入 `core-ws` / HTTP 等通道，本库不再内置 Socket 上传。

当前版本：**4.2.0**  
Maven：`io.coderf.arklab.gnss:core-gnss:4.2.0`  
namespace：`io.coderf.arklab.gnss`

**4.2.0**：删除 `GnssWebViewActivity` / `WebViewGnssLocationEngine`；不再依赖 `core-base`。以后如需 WebView 定位增强，再以 `core-webview-gnss` 加回。  
**4.1.4**：拓展`JsBridge`的拓展  
**4.1.3**：小修（权限 / 清单等）。  
**4.1.0**：宿主推荐入口收敛为 `GpsStarter`；抽取可测 `LocationPipeline`；叶节点 Kotlin 化；显式 `api` 传递 `lifecycle` / `coroutines`。  
**4.0.2**：fallback 前台通知与业务渠道复用；坐标系转换等增强。  
**4.0.0（破坏性）**：模块由 `googlegps` 重命名为 `core-gnss`；包名 `io.coderf.arklab.googlegps` → `io.coderf.arklab.gnss`；Maven 坐标改为 `io.coderf.arklab.gnss:core-gnss`（无旧坐标兼容）。另含可选系统 Fused / `getCurrentLocation` / `LocationRequest` 等增强。  
**3.4.0**：删除未完成的 Netty TCP `socket` 上传通道及 `DeviceIdUtil`；去掉 `netty` / `commons-lang3` 依赖；实时上报请宿主自接 `core-ws` / HTTP 等。  
**3.3.0**：按职责重划包结构（`api` / `service` / `permission` / `location` / `track` / `ui` / `utils`），旧 `common.*` 等路径废弃（见下方「包结构」）；同步精简 `consumer-rules.pro`。  
**3.2.0**：确认框 `colorPrimary` 在 `values-night` 对齐宿主浅色 Primary（`#A9C7FF`），避免深色表面上仍是亮色品牌蓝。

---

## 职责

- GPS / 定位服务与监听回调
- 网络定位 / 日志记录相关封装（按需使用）
- WebView 定位增强壳本轮已删除；定位能力仍由 `GpsStarter` 提供

---

## 推荐接入

宿主应通过 **`GpsStarter`** 启停定位（权限引导、bind、Flow/回调、pause/resume），不要直接 `bindService(GpsService)`。

```kotlin
class MyActivity : AppCompatActivity() {
    private lateinit var gpsStarter: GpsStarter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gpsStarter = GpsStarter(this, this)
        gpsStarter.startContinuousLocation(MyGpsCallback()) { location ->
            // 主线程回调
        }
    }

    override fun onDestroy() {
        gpsStarter.onDestroy()
        super.onDestroy()
    }
}
```

### 前台服务（FGS）时序

必须保证通知在系统超时前就绪，顺序为：

1. `GpsService.setPendingGpsCallback(callback)`（可选，但自定义通知强烈建议）
2. `context.startForegroundService(intent)`（由 `GpsStarter` 内部完成）
3. `GpsService.onCreate` → 立即 `startForeground`（轻量 **fallback** 通知，不依赖 Bitmap/业务构建）
4. `onStartCommand` → 用业务 `GpsCallback.getNotification()` 升级同一 notificationId
5. 若业务已配置 `notificationChannelId`，优先复用业务渠道，并删除历史 fallback 渠道，避免设置页重复入口

`FALLBACK_NOTIFICATION_ID` / `FALLBACK_CHANNEL_ID` 仅在 config/callback 尚未就绪时兜底，**不要删除**。

---

## 包结构

`io.coderf.arklab.gnss.*`，按职责分层：

| 包 | 内容 | 说明 |
| --- | --- | --- |
| `api` | `GpsStarter` / `GpsCallback` / `GpsSettingConfig` / `LocationFilter` / `CoordinateSystem` | **宿主唯一需要依赖的对外 API** |
| `service` | `GpsService` / `Session` | 前台定位服务（Manifest 注册）与会话运行态 |
| `permission` | `GpsLifecycleObserver` / `PermissionsChecker` | GPS 开关、前/后台定位权限引导流程 |
| `location` | `GnssLocationListener` / `NmeaLocationListener` / `NmeaSentence` / `LocationPipeline` | 系统定位监听、NMEA 解析与可测过滤管道（内部） |
| `track` | `IFileLogger` / `CsvFileLogger` / `GpxFileLogger` / `FileLoggerFactory` / `Files` / `GpsFileParser`（写盘走 `CoreExecutors.serial()`，读/解析可用 IO） | 轨迹文件记录与解析 |
| `ui` | `GPSConfirmDialog` / `UiUtil` | 权限引导确认弹窗（内部） |
| `utils` | `AppUtil` / `DebugUtil` / `EsriUtil` / `CoordinateConverter` / `LogUtil` | 通用工具 |

> 自 3.3.0 起包路径调整，旧版 `common.*` / `listener.*` / `logger.*` / `dialog.*` 已废弃，升级时只需批量替换 import：
> `common.GpsStarter|GpsCallback|GpsSettingConfig|LocationFilter` → `api.*`，`common.Session` → `service.Session`，
> `common.GpsLifecycleObserver` → `permission.*`，`logger.*` / `utils.GpsFileParser` → `track.*`。

### Session 线程约定

| 写入方 | 典型字段 | 线程 |
| --- | --- | --- |
| `LocationPipeline` / `onLocationChanged` | 当前点、时间戳、里程、history | **定位回调线程**（可能非主线程） |
| `GpsService` 启停 / Alarm | `started`、单次模式、pause | 主线程为主 |
| 宿主 / 通知刷新 | 读 `currentLongitude` 等展示 | 主线程（经 Observer/`handler.post`） |

观察者分发经 `GpsService` 主线程 `Handler`；过滤管道保持在回调线程同步执行，不切 `Dispatchers.Main`。

---

## 输出坐标系（可选）

系统定位原始值为 **WGS84**。可通过配置统一转换为国内常用坐标系后再回调 / 写轨迹；质量过滤与里程计算仍在 WGS84 上完成，避免混用坐标系。

```java
GpsSettingConfig.getInstance()
    .setCoordinateSystem(CoordinateSystem.GCJ02); // 或 BD09；默认 WGS84，不配置则行为与升级前一致
```

| 值 | 说明 |
| --- | --- |
| `WGS84` | 默认，系统原始输出 |
| `GCJ02` | 国测局火星坐标（高德 / 腾讯等） |
| `BD09` | 百度坐标 |

转换依赖 `core-utils` 的 `GeoMapUtil`；境外点保持 WGS84。转换后的 `Location.extras` 中带有 `coord_sys` 标记。

---

## 混淆

`consumer-rules.pro` 随 AAR 发布，宿主无需额外配置：`api` / `service` / `permission` / `track` / `utils` 全量保留，
`location` / `ui` 为内部实现允许混淆；`LocationFilter` 实现类保留类名（日志中的过滤器名称可读）。

---

## 依赖

工程内：

- `api project(':core-log')`
- `implementation project(':core-utils')`（坐标系等）
- `api`：`androidx.lifecycle:lifecycle-runtime-ktx`、`kotlinx-coroutines-android`（`GpsStarter` Flow 所需，随 AAR 传递）

Maven 宿主引入 `core-gnss` 后即可使用 Flow API，无需再手写补齐上述 `api` 依赖（仍需自身 AppCompat / Material 等）。

---

## 何时依赖

App 需要定位能力时按需引入：

```gradle
implementation 'io.coderf.arklab.gnss:core-gnss:4.1.3'
// 或
implementation project(':core-gnss')
```

业务侧可按项目在 case `:base` 再包一层 Gateway（与 media/mqtt 同样模式），本库本身不强制 Gateway。

---

## 发布

```bash
./gradlew :core-gnss:publish
```

## 回归清单（发版前）

1. 冷启动：无闪退、5s 内进入前台通知（fallback → 业务通知）
2. 连续定位 / 单次定位
3. 高功耗开/关与闹钟唤醒
4. 权限拒绝 / GPS 关闭引导
5. 轨迹 CSV/GPX 写入与解析
6. 进程被杀后 `START_STICKY` / 重连（若启用）
7. 通知渠道不出现重复「定位服务」入口
8. 通知栏「结束」经 `GpsStarter.STOP_ACTION` 可停服
