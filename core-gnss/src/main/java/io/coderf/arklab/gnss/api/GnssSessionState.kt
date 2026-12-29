package io.coderf.arklab.gnss.api

import android.location.Location

/**
 * 会话级只读摘要，供通知与页面投影。完整点流请订阅 [GpsStarter.locations]。
 *
 * 禁止放入页面专属 UI（地图 zoom、业务文案等）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:12
 */
data class GnssSessionState(
    /** 当前会话阶段，驱动启停/暂停 UI。 */
    val phase: GnssPhase = GnssPhase.Idle,
    /** 本会话是否为单次定位；持续巡护为 false。 */
    val once: Boolean = false,
    /** 是否暂停点分发与写盘；硬件仍可能在采点。 */
    val paused: Boolean = false,
    /** 最近一次通过过滤的 Accepted 点；已按配置转换坐标系。 */
    val lastAcceptedLocation: Location? = null,
    /** [lastAcceptedLocation] 的水平精度（米）；无精度时保持上一值或 null。 */
    val lastAccuracyMeters: Float? = null,
    /** 当前可见卫星数；无 GNSS 状态回调时为 0。 */
    val satelliteCount: Int = 0,
    /** 本会话累计里程（米），按 Accepted 点折线累加。 */
    val totalTravelledMeters: Double = 0.0,
    /** 会话启动时刻（epoch millis）；未启动为 0。 */
    val startedAtMillis: Long = 0L,
    /** 最近一次可读状态文案，例如权限失败原因。 */
    val statusMessage: String? = null,
    /**
     * 待宿主消费的一次性事件。处理完应调用 [GpsStarter.consumeEvent]，
     * 避免配置变更后重复提示。
     */
    val pendingEvents: List<GnssSessionEvent> = emptyList(),
)

/**
 * 定位会话阶段。
 *
 * 页面根据该值切换启停按钮与加载态；Idle 表示当前无进行中的会话。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:38
 */
sealed interface GnssPhase {
    /** 无会话，或会话已完整 teardown。 */
    data object Idle : GnssPhase

    /** 正在检查定位权限 / GPS 开关，尚未拉起 FGS。 */
    data object CheckingPermission : GnssPhase

    /** 服务已启动，引擎正在初始化采点。 */
    data object Starting : GnssPhase

    /** 持续或单次会话正在采点。 */
    data object Running : GnssPhase

    /** 会话仍在，点分发与写盘已暂停。 */
    data object Paused : GnssPhase

    /** 正在 teardown，随后进入 [Idle]。 */
    data object Stopping : GnssPhase
}

/**
 * 需要宿主显式消费的一次性会话事件。
 *
 * 与持续变化的 [GnssSessionState] 不同，事件不会因 collect 自动消失，
 * 须调用 [GpsStarter.consumeEvent] 按 [id] 移除。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:38
 */
sealed interface GnssSessionEvent {
    /** 事件编号，用于 [GpsStarter.consumeEvent] 去重消费。 */
    val id: Long

    /**
     * 权限不足或 GPS/网络定位未开启，会话未能启动。
     *
     * @param message 失败原因，可直接用于提示
     */
    data class PermissionOrGpsFailed(
        override val id: Long,
        val message: String,
    ) : GnssSessionEvent

    /**
     * 达到配置的最大记录时长。
     *
     * 默认只回调；是否库内停服取决于 `autoStopOnMaxTrackDuration`。
     *
     * @param maxMinutes 配置的上限（分钟）
     */
    data class LimitTracking(
        override val id: Long,
        val maxMinutes: Long,
    ) : GnssSessionEvent

    /**
     * 单次定位失败（无 Accepted 点）。权限/GPS 未开启仍走 [PermissionOrGpsFailed]。
     *
     * @param reason 失败原因
     */
    data class OnceFailed(
        override val id: Long,
        val reason: String,
    ) : GnssSessionEvent
}
