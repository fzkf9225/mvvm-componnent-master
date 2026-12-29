package io.coderf.arklab.gnss.service

import android.location.Location
import io.coderf.arklab.gnss.api.GnssPhase
import io.coderf.arklab.gnss.api.GnssSessionEvent
import io.coderf.arklab.gnss.api.GnssSessionState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Service 级热流与会话状态枢纽。
 * [locations] 取消收集不停服；[stop] 后清空 replay，避免下一会话吃到旧点。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:11
 */
class GnssLocationHub {

    /** 一次性事件自增编号。 */
    private val eventIds = AtomicLong(0L)

    /** Accepted 点热流源；replay=1 便于新订阅者拿到最后一点。 */
    private val _locations = MutableSharedFlow<Location>(
        replay = 1,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** 对外点流；取消收集不停服。 */
    val locations: SharedFlow<Location> = _locations.asSharedFlow()

    /** 会话摘要可变源。 */
    private val _sessionState = MutableStateFlow(GnssSessionState())

    /** 对外会话摘要。 */
    val sessionState: StateFlow<GnssSessionState> = _sessionState.asStateFlow()

    /**
     * 发出一个 Accepted 点，并刷新摘要中的点位、精度、里程与启动时间。
     *
     * @param location 已按配置转换坐标系的对外点
     * @param session 当前引擎会话，用于读卫星数与里程
     */
    fun emitAccepted(location: Location, session: Session) {
        _locations.tryEmit(location)
        _sessionState.update { prev ->
            prev.copy(
                phase = if (prev.paused) GnssPhase.Paused else GnssPhase.Running,
                lastAcceptedLocation = location,
                lastAccuracyMeters = if (location.hasAccuracy()) location.accuracy else prev.lastAccuracyMeters,
                satelliteCount = session.visibleSatelliteCount,
                totalTravelledMeters = session.totalTravelled,
                startedAtMillis = session.startTimeStamp,
            )
        }
    }

    /** lastKnown 等仅展示点：进流但不改 lastAccepted 摘要语义时可只 emit。 */
    fun emitDisplayOnly(location: Location) {
        _locations.tryEmit(location)
    }

    /**
     * 更新阶段与 once 标记。
     *
     * @param phase 目标阶段
     * @param once 是否单次会话，默认沿用当前值
     */
    fun setPhase(phase: GnssPhase, once: Boolean = _sessionState.value.once) {
        _sessionState.update { it.copy(phase = phase, once = once) }
    }

    /**
     * 新会话启动前清空上次 Accepted 点，避免 [io.coderf.arklab.gnss.api.GpsStarter.requestOnce] 吃到旧结果。
     *
     * @param once 是否单次
     */
    fun prepareStart(once: Boolean) {
        _sessionState.value = GnssSessionState(
            phase = GnssPhase.CheckingPermission,
            once = once,
        )
    }

    /**
     * 同步暂停标记。Idle / Stopping 时不改阶段，避免 teardown 被暂停态覆盖。
     *
     * @param paused true 暂停分发
     */
    fun setPaused(paused: Boolean) {
        _sessionState.update {
            it.copy(
                paused = paused,
                phase = when {
                    it.phase == GnssPhase.Idle || it.phase == GnssPhase.Stopping -> it.phase
                    paused -> GnssPhase.Paused
                    else -> GnssPhase.Running
                },
            )
        }
    }

    /** 更新可读状态文案；null 表示清空。 */
    fun setStatusMessage(message: String?) {
        _sessionState.update { it.copy(statusMessage = message) }
    }

    /** 卫星数变化时刷新摘要，不必等到下一个 Accepted 点。 */
    fun updateSatelliteCount(count: Int) {
        _sessionState.update { it.copy(satelliteCount = count) }
    }

    /**
     * 标记引擎开始初始化；会重置整份摘要。
     *
     * @param once 是否单次
     */
    fun markStarting(once: Boolean) {
        _sessionState.value = GnssSessionState(
            phase = GnssPhase.Starting,
            once = once,
        )
    }

    /**
     * 会话已启动，把 Session 上的暂停、里程、卫星数同步到摘要。
     *
     * @param session 当前引擎会话
     * @param once 是否单次
     */
    fun markRunning(session: Session, once: Boolean) {
        _sessionState.update {
            it.copy(
                phase = if (session.isPaused) GnssPhase.Paused else GnssPhase.Running,
                once = once,
                paused = session.isPaused,
                startedAtMillis = session.startTimeStamp,
                totalTravelledMeters = session.totalTravelled,
                satelliteCount = session.visibleSatelliteCount,
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    /** 会话结束：清空点流 replay，阶段回到 Idle。 */
    fun markIdle() {
        _locations.resetReplayCache()
        _sessionState.update {
            it.copy(
                phase = GnssPhase.Idle,
                paused = false,
            )
        }
    }

    /** 标记正在 teardown。 */
    fun markStopping() {
        _sessionState.update { it.copy(phase = GnssPhase.Stopping) }
    }

    /** 追加一条待消费事件。 */
    fun offerEvent(event: GnssSessionEvent) {
        _sessionState.update { it.copy(pendingEvents = it.pendingEvents + event) }
    }

    /** 生成下一个事件编号。 */
    fun nextEventId(): Long = eventIds.incrementAndGet()

    /**
     * 按编号移除已处理事件。
     *
     * @param id [GnssSessionEvent.id]
     */
    fun consumeEvent(id: Long) {
        _sessionState.update { state ->
            state.copy(pendingEvents = state.pendingEvents.filterNot { it.id == id })
        }
    }

    /**
     * 发布权限/GPS 失败事件，并把阶段打回 Idle。
     *
     * @param message 失败原因
     */
    fun publishPermissionFailed(message: String) {
        val id = nextEventId()
        offerEvent(GnssSessionEvent.PermissionOrGpsFailed(id, message))
        _sessionState.update {
            it.copy(phase = GnssPhase.Idle, statusMessage = message)
        }
    }

    /**
     * 发布达到最大记录时长事件。
     *
     * @param maxMinutes 配置上限（分钟）
     */
    fun publishLimitTracking(maxMinutes: Long) {
        offerEvent(GnssSessionEvent.LimitTracking(nextEventId(), maxMinutes))
    }

    /**
     * 发布单次定位失败事件。不改变阶段，由调用方决定是否 teardown。
     *
     * @param reason 失败原因
     */
    fun publishOnceFailed(reason: String) {
        offerEvent(GnssSessionEvent.OnceFailed(nextEventId(), reason))
        _sessionState.update { it.copy(statusMessage = reason) }
    }
}
