package io.coderf.arklab.gnss.api

/**
 * 定位场景预设，配合 [GpsSettingConfig.forScene] / [GpsSettingConfig.applyScene] 使用。
 *
 * 覆盖常见用法即可；更细差异请在预设上链式覆盖，或完全自定义 [GpsSettingConfig]。
 *
 * @author fz
 * @version 1.0
 * @since 5.0.3
 * @created 2026/12/30 22:17
 */
enum class GpsScene {
    /**
     * 单次粗定位：天气、城市、大致位置。
     * 尽快有点；不等待 GPS；放宽精度；不写轨迹文件。
     */
    OnceCoarse,

    /**
     * 单次较精确：打卡、选点、需要较好精度的一次定位。
     * 高精度源 + getCurrentLocation；仍不等待冷启动 GPS（避免拖慢一次请求）。
     */
    OncePrecise,

    /**
     * 持续轨迹：巡护、运动轨迹等。
     * 轨迹质量过滤 + GPS 优先 + network 回放过滤 + 冷启动等 GPS 15s。
     */
    ContinuousTrack,

    /**
     * 长时省电后台记录。
     */
    PowerSave,

    /**
     * 仅卫星定位（野外无网）。
     */
    GpsOnly,
}
