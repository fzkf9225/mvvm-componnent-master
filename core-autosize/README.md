# core-autosize

今日头条密度适配（JessYan AndroidAutoSize）独立模块：通过 `InitProvider` 自动初始化，改写 `DisplayMetrics` 实现全局 dp/sp 等比缩放。

当前版本：**1.1.0**  
Maven：`io.coderf.arklab.core:autosize:1.1.0`  
namespace / 包：`io.coderf.arklab.core.autosize`  
子包：`strategy` / `lifecycle` / `external` / `unit` / `util` / `internal`；公开 API：`CustomAdapt` / `CancelAdapt` / `OnAdaptListener` 在根包  

语言：模块内已 Kotlin 化；Java 仍可直接调用（`@JvmStatic` / 方法名保持）。

---

## 职责

- `AutoSize` / `AutoSizeCompat` / `AutoSizeConfig`：密度换算与启停（共用 `DensityCalculator`）
- `InitProvider`：ContentProvider 自动 init（authority = `${applicationId}.autosize-init-provider`）
- `CustomAdapt` / `CancelAdapt`：单页自定义或取消适配
- Dialog 等场景可配合 `AutoSizeCompat` 在 inflate 前同步宿主密度

---

## 1.1.0 变更要点

| 项 | 说明 |
|----|------|
| MetaData | **同步**读 `design_width_in_dp` / `design_height_in_dp`，消除首帧默认尺寸竞态 |
| 计算统一 | `AutoSize` 与 `AutoSizeCompat` 共用计算器（横屏基准 + xdpi） |
| 缓存 | `metricsGeneration` 变化时失效缓存（旋转 / 分屏 / 字体等） |
| 减负 | Created/Started 适配签名未变则跳过重复 apply |
| ScreenUtils | `useDeviceSize=false` 时优先 WindowInsets 内容区高度 |
| 日志 | `InitProvider` 默认 `setLog(false)` |
| Fragment | 仅保留一支 AndroidX Fragment 回调 |
| MIUI | 仅 MiuiResources/XResources 且字段可访问时反射 |
| per-Activity | `setUsePerActivityConfiguration(true)` 时不写 Application 全局 metrics（**默认 false**） |
| Kotlin DSL | `AutoSizeConfig.configure { setDesignWidthInDp(360); setExcludeFontScale(true) }` |

---

## 依赖

- 无其它工程 `project` 依赖
- `implementation` → Kotlin BOM、`androidx.core:core-ktx`、`androidx.appcompat`

本仓库内由 `:core-base` `api` 引用，经 `common` facade 传递。

---

## 何时依赖

一般经 `core-base` / `common` 间接使用；仅需屏幕适配、避免拉基座时可显式：

```gradle
implementation 'io.coderf.arklab.core:autosize:1.1.0'
// 或
implementation project(':core-autosize')
```

宿主 Manifest（可选）：

```xml
<meta-data
    android:name="design_width_in_dp"
    android:value="360" />
<meta-data
    android:name="design_height_in_dp"
    android:value="640" />
```

框架侧开关见 `Config.setAutoSizeEnabled`（须在 `Config.init` 前设置才对首个 Activity 生效）。

Kotlin 配置示例：

```kotlin
AutoSizeConfig.configure {
    setExcludeFontScale(true)
    setDesignWidthInDp(360)
}
```

不跟随系统字体（Android 14+ 已兼容）：

```java
AutoSizeConfig.getInstance().setExcludeFontScale(true);
```

下游应用（如 dlap-laea-serm-app）：升版本至 `1.1.0` 后回归驾驶舱 / Dialog 即可，`CustomAdapt` / `AutoSizeCompat` 调用一般无需改代码。

---

## 发布

```bash
./gradlew :core-autosize:publish
```
