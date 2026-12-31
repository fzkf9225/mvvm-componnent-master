package io.coderf.arklab.gnss.api

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import io.coderf.arklab.gnss.permission.GpsLifecycleObserver
import io.coderf.arklab.gnss.permission.PermissionsChecker
import io.coderf.arklab.gnss.service.GnssLocationHub
import io.coderf.arklab.gnss.service.GpsService
import io.coderf.arklab.gnss.utils.LogUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

/**
 * GPS 统一入口：显式 [start]/[stop]，[locations] 为稳定热流。
 *
 * **寿命（默认）**
 * - 持续会话：`start(once=false)` 后即使无订阅者，FGS 仍采点/写盘。
 * - 取消 `locations` 收集 **不停服**。
 * - 有 [lifecycleOwner] 时，构造后自动 [attach]，页面销毁时自动 [onDestroy]。
 * - [onDestroy] 默认只 detach/unbind，**不停服**；可用 [stopServiceOnDestroy] 改为销毁时停服。
 * - 停服：`stop()` / 通知 STOP / 单次完成 /（可选）最大时长库内自动停。
 *
 * Java 侧可调用 [start]、[stop]、[startLocationFlow]、[requestOnce]、[addLocationListener]。
 *
 * @param context 上下文
 * @param lifecycleOwner 权限弹窗与 Client 寿命宿主；纯后台且已授权可为 null
 * @param stopServiceOnDestroy true 时 [onDestroy] 会 [stop]（页面级定位）；默认 false（后台长轨迹）
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/9/1 22:51
 * @updated 2026/12/29 14:57
 */
class GpsStarter @JvmOverloads constructor(
    /** 用于启停服务、读 LocationManager 的上下文。 */
    private val context: Context,
    /**
     * 权限弹窗与 Client 寿命宿主。非空时自动 [attach]，并在销毁时自动 [onDestroy]。
     * 纯后台且已授权可为 null，此时由宿主手动 [attach] / [onDestroy]。
     */
    private val lifecycleOwner: LifecycleOwner? = null,
    /** true 时 [onDestroy] 会 [stop]；默认 false，后台长轨迹不停服。 */
    private val stopServiceOnDestroy: Boolean = false,
) {

    /** 兼容旧构造：`(lifecycleOwner, context)`，销毁不停服。 */
    constructor(
        lifecycleOwner: LifecycleOwner,
        context: Context,
    ) : this(context, lifecycleOwner, stopServiceOnDestroy = false)

    companion object {
        /** 与 [GpsService] 共用 TAG，方便宿主按同一关键字过滤定位日志。 */
        private val TAG: String = GpsService.TAG

        /** [attach] / [requestOnce] 等待绑定成功并同步 sessionState 的超时。 */
        private const val ATTACH_TIMEOUT_MS = 2000L

        /** 通知栏「停止」等场景发给 GpsService 的 Action */
        const val STOP_ACTION = "io.coderf.arklab.gnss.STOP_SERVICE"

        /**
         * 构建停止定位服务的 Intent（供通知 PendingIntent 等使用）。
         */
        @JvmStatic
        fun buildStopServiceIntent(context: Context): Intent {
            return Intent(context, GpsService::class.java).apply {
                action = STOP_ACTION
            }
        }
    }

    /** 权限检查 Observer；无 LifecycleOwner 时为 null。 */
    private var gpsObserver: GpsLifecycleObserver? = null

    /** Client 寿命观察者：页面销毁时自动 [onDestroy]。 */
    private val clientLifecycleObserver = object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) {
            onDestroy()
        }
    }

    /** 实际注册 [clientLifecycleObserver] 的 Lifecycle；Fragment 优先 viewLifecycle。 */
    private var boundClientLifecycle: Lifecycle? = null

    /** 当前是否已绑定 [GpsService]。 */
    private var serviceBound = false

    /** 已连接的服务实例；未绑定或断开后为 null。 */
    private var gpsService: GpsService? = null

    /** Starter 内部协程域；[onDestroy] 时取消。 */
    private val starterScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    /** 本 Client 是否认为会话在跑；[attach] 到已启动服务后也会为 true。 */
    private var isRunning = false

    /** 最近一次 [start] 是否请求单次模式。 */
    private var currentOnceMode: Boolean = false

    /** 本 Client 传入的业务 Callback，可空。 */
    private var sessionDelegate: GnssSessionDelegate? = null

    /** 服务断开后的重连失败次数，用于退避。 */
    private var reconnectFailCount = 0

    /** 重连退避间隔（毫秒）。 */
    private val reconnectDelaysMs = longArrayOf(1000L, 3000L, 10000L, 10000L, 10000L)

    /** 当前重连任务。 */
    private var reconnectJob: Job? = null

    /** 权限通过后继续执行的启动动作。 */
    private var pendingAfterPermission: (() -> Unit)? = null

    /** [addLocationListener] / [requestOnce] 产生的收集 Job。 */
    private val collectJobs = CopyOnWriteArrayList<Job>()

    /** 把服务或本地 Hub 桥到稳定 [locations] / [sessionState] 的任务。 */
    private var hubBridgeJob: Job? = null

    /** 当前单次定位 Job；再次 [requestOnce] 时取消上一次。 */
    private var onceJob: Job? = null

    /** [onDestroy] 之后忽略后续 start。 */
    private var destroyed = false

    /** 本 Client 在 [start] 时传入了 Callback，持续启动时允许接管服务侧 Callback。 */
    private var ownsSessionCallback = false

    /** 本 Client 自己拉起了单次会话；取消 Job 时才允许 [stop]。 */
    private var ownsOnceSession = false

    /** 等待 [attach] 绑定结果的回调。 */
    private val attachWaiters = CopyOnWriteArrayList<(Boolean) -> Unit>()

    /** 未绑上服务时，权限失败等先写入本地 Hub。 */
    private val localHub = GnssLocationHub()

    /** 对外 [locations] 的可变源；bind 前后身份不变。 */
    private val _locations = MutableSharedFlow<Location>(
        replay = 1,
        extraBufferCapacity = 64,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )

    /** 对外 [sessionState] 的可变源；bind 前后身份不变。 */
    private val _sessionState = MutableStateFlow(GnssSessionState())

    /** 热流：身份稳定；bind 前后都订这一条。取消收集不停服。 */
    val locations: SharedFlow<Location> = _locations.asSharedFlow()

    /** 会话摘要；bind 前后都订这一条。 */
    val sessionState: StateFlow<GnssSessionState> = _sessionState.asStateFlow()

    /** 权限检查结果：失败写入 Hub，成功则继续 [pendingAfterPermission]。 */
    private val permissionCallback: (Boolean, String) -> Unit = { isGranted, message ->
        if (!isGranted) {
            localHub.publishPermissionFailed(message)
            pendingAfterPermission = null
            isRunning = false
        } else {
            pendingAfterPermission?.invoke()
            pendingAfterPermission = null
        }
    }

    /** 绑定 GpsService；连上后桥接热流，并按规则决定是否接管 Callback。 */
    private var serviceConnection: ServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            reconnectFailCount = 0
            cancelServiceReconnect()
            val binder = service as? GpsService.GpsBinder
            gpsService = binder?.getService()
            maybeTakeOverCallback(binder)
            serviceBound = gpsService != null
            if (gpsService?.isLogging() == true) {
                isRunning = true
            }
            gpsService?.getLocationHub()?.let { bridgeHub(it) }
            notifyAttachWaiters(serviceBound)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            gpsService = null
            serviceBound = false
            if (isRunning && !destroyed) {
                scheduleServiceReconnect()
            }
        }
    }

    init {
        bridgeHub(localHub)
        if (lifecycleOwner != null) {
            val observer = when (lifecycleOwner) {
                is Fragment -> GpsLifecycleObserver(
                    fragment = lifecycleOwner,
                    checkBackPermission = true,
                    callback = permissionCallback,
                    configProvider = { currentConfig() },
                )
                is ComponentActivity -> GpsLifecycleObserver(
                    activity = lifecycleOwner,
                    checkBackPermission = true,
                    callback = permissionCallback,
                    configProvider = { currentConfig() },
                )
                else -> {
                    val activity = context as? ComponentActivity
                        ?: throw IllegalArgumentException(
                            "GpsStarter requires Fragment or ComponentActivity LifecycleOwner " +
                                "(or Context as ComponentActivity) when lifecycleOwner is set",
                        )
                    GpsLifecycleObserver(
                        activity = activity,
                        checkBackPermission = true,
                        callback = permissionCallback,
                        configProvider = { currentConfig() },
                    )
                }
            }
            gpsObserver = observer
            lifecycleOwner.lifecycle.addObserver(observer)
            bindClientLifecycle()
            attach()
        }
    }

    /**
     * 把 Client 解绑挂到页面寿命上。
     * Fragment 在 View 已创建时跟 viewLifecycle，避免 View 销毁后仍占着绑定。
     */
    private fun bindClientLifecycle() {
        val owner = lifecycleOwner ?: return
        val lifecycle = if (owner is Fragment) {
            try {
                owner.viewLifecycleOwner.lifecycle
            } catch (_: IllegalStateException) {
                owner.lifecycle
            }
        } else {
            owner.lifecycle
        }
        boundClientLifecycle = lifecycle
        lifecycle.addObserver(clientLifecycleObserver)
    }

    /** 当前生效配置：优先本 Client Callback，否则进程默认。 */
    private fun currentConfig(): GpsSettingConfig =
        sessionDelegate?.config ?: GpsSettingConfig.getInstance()

    /** 已绑定服务上的 Hub；未绑定时为 null。 */
    private fun engineHub(): GnssLocationHub? = gpsService?.getLocationHub()

    /**
     * 将指定 Hub 的点流与摘要转发到本 Starter 的稳定 Flow。
     * 切 Hub 时先取消旧桥，避免双源同时写入。
     */
    private fun bridgeHub(hub: GnssLocationHub) {
        hubBridgeJob?.cancel()
        hubBridgeJob = starterScope.launch {
            launch {
                hub.locations.collect { location ->
                    _locations.tryEmit(location)
                }
            }
            launch {
                hub.sessionState.collect { state ->
                    // 仅当从 Running/Paused/Stopping 回到 Idle 时，才把本 Client 标为未运行
                    val previousPhase = _sessionState.value.phase
                    _sessionState.value = state
                    if (state.phase == GnssPhase.Idle) {
                        @OptIn(ExperimentalCoroutinesApi::class)
                        _locations.resetReplayCache()
                        if (previousPhase == GnssPhase.Running ||
                            previousPhase == GnssPhase.Paused ||
                            previousPhase == GnssPhase.Stopping
                        ) {
                            isRunning = false
                        }
                    }
                }
            }
        }
    }

    /**
     * 消费一条一次性会话事件。
     *
     * @param id 事件编号
     */
    fun consumeEvent(id: Long) {
        engineHub()?.consumeEvent(id) ?: localHub.consumeEvent(id)
    }

    /**
     * 仅检测权限和 GPS 状态，不触发定位。
     *
     * @param checkBackPermission 是否检查后台定位权限
     * @param onResult `(是否通过, 提示信息)`
     */
    @JvmOverloads
    fun checkPermissionsOnly(
        checkBackPermission: Boolean = true,
        onResult: (Boolean, String) -> Unit,
    ) {
        val observer = gpsObserver
        if (observer == null) {
            onResult(false, "无 LifecycleOwner，无法弹出权限引导")
            return
        }
        observer.startCheck(checkBackPermission, onResult)
    }

    /**
     * 启动定位会话。持续模式与 [locations] 订阅解耦。
     *
     * @param sessionDelegate 通知、配置与点回调，可空
     * @param once true 为单次定位
     * @param checkBackPermission 是否检查后台定位权限
     */
    @JvmOverloads
    fun start(
        sessionDelegate: GnssSessionDelegate? = null,
        once: Boolean = false,
        checkBackPermission: Boolean = true,
    ) {
        if (destroyed) {
            LogUtil.loggerE(TAG, "GpsStarter 已销毁，忽略 start")
            return
        }
        this.sessionDelegate = sessionDelegate
        currentOnceMode = once
        ownsSessionCallback = sessionDelegate != null
        ownsOnceSession = once
        // 持续巡护已在跑时，once 请求只搭车取点，不把本地 Hub 改成单次
        val piggybackOnContinuous = once && isContinuousLogging()
        if (!piggybackOnContinuous) {
            localHub.prepareStart(once)
            _sessionState.value = localHub.sessionState.value
        }

        // 权限通过（或无需弹窗）后真正拉起 FGS 并绑定
        val afterOk: () -> Unit = {
            isRunning = true
            reconnectFailCount = 0
            cancelServiceReconnect()
            startServiceAndBind(sessionDelegate, once)
        }

        if (lifecycleOwner != null && gpsObserver != null) {
            pendingAfterPermission = afterOk
            gpsObserver?.startCheck(checkBackPermission, permissionCallback)
            return
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val gpsOn = lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
            lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        if (!gpsOn) {
            failWithoutUi("GPS/网络定位未开启")
            return
        }
        val checker = PermissionsChecker.getInstance()
        if (checker.lacksPermissions(context, Manifest.permission.ACCESS_COARSE_LOCATION)) {
            failWithoutUi("缺少定位权限（无 LifecycleOwner 无法申请）")
            return
        }
        if (checker.lacksPermissions(context, Manifest.permission.ACCESS_FINE_LOCATION)) {
            failWithoutUi("缺少精确位置权限（无 LifecycleOwner 无法申请）")
            return
        }
        if (checkBackPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            checker.lacksPermissions(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        ) {
            failWithoutUi("缺少后台定位权限（无 LifecycleOwner 无法申请）")
            return
        }
        afterOk()
    }

    /**
     * 单次定位未拿到 Accepted 点时写入 [GnssSessionEvent.OnceFailed]。
     * 权限失败已由 [GnssSessionEvent.PermissionOrGpsFailed] 表达，这里不再重复。
     */
    private fun publishOnceFailed(reason: String) {
        val hub = engineHub() ?: localHub
        hub.publishOnceFailed(reason)
        if (hub === localHub) {
            _sessionState.value = localHub.sessionState.value
        }
    }

    /** 无 LifecycleOwner 无法弹窗时，把失败写入本地 Hub。 */
    private fun failWithoutUi(message: String) {
        localHub.publishPermissionFailed(message)
        _sessionState.value = localHub.sessionState.value
    }

    /**
     * 完整停服（teardown）。
     * [onDestroy] 之后仍可调用：页面销毁只解绑，离开页停服仍靠本方法。
     */
    fun stop() {
        isRunning = false
        pendingAfterPermission = null
        cancelServiceReconnect()
        cancelCollectJobs()
        try {
            context.stopService(Intent(context, GpsService::class.java))
        } catch (e: Exception) {
            LogUtil.loggerE(TAG, "stopService: ${e.message}")
        }
        unbindQuietly()
        gpsService = null
        ownsSessionCallback = false
        ownsOnceSession = false
        localHub.markIdle()
        @OptIn(ExperimentalCoroutinesApi::class)
        _locations.resetReplayCache()
        _sessionState.value = GnssSessionState()
        if (!destroyed) {
            bridgeHub(localHub)
        }
    }

    /** 暂停点分发与写盘；硬件可继续运行。 */
    fun pause() {
        gpsService?.setPaused(true)
        engineHub()?.setPaused(true) ?: localHub.setPaused(true)
    }

    /** 恢复点分发与写盘。 */
    fun resume() {
        gpsService?.setPaused(false)
        engineHub()?.setPaused(false) ?: localHub.setPaused(false)
    }

    /** 会话是否处于启动/运行/暂停。attach 到已在跑的服务后也会为 true。 */
    fun isRunning(): Boolean {
        if (gpsService?.isLogging() == true) return true
        val phase = sessionState.value.phase
        return isRunning ||
            phase == GnssPhase.Running ||
            phase == GnssPhase.Paused ||
            phase == GnssPhase.Starting
    }

    /** 当前是否有持续会话在跑（非单次）。 */
    fun isContinuousLogging(): Boolean {
        if (gpsService?.isContinuousLogging() == true) return true
        val state = sessionState.value
        return !state.once &&
            (state.phase == GnssPhase.Running || state.phase == GnssPhase.Paused)
    }

    /** 当前是否暂停分发。 */
    fun isPaused(): Boolean = gpsService?.isPaused() == true || sessionState.value.paused

    /**
     * 运行时切换高功耗模式，写入当前 callback 配置。
     */
    @JvmOverloads
    fun setHighPowerMode(enabled: Boolean, intervalMillis: Long = 1000L) {
        currentConfig().setHighPowerMode(enabled, intervalMillis)
        gpsService?.applyHighPowerMode()
    }

    /**
     * 重新绑定到可能仍在运行的 GpsService，不重置会话、不覆盖 Callback。
     * 有 [lifecycleOwner] 时构造阶段已自动调用；需要绑定结果或稍后重挂时再显式调用。
     *
     * @param onResult `true` 表示已绑上正在运行的服务；服务未启动则为 `false`
     */
    @JvmOverloads
    fun attach(onResult: ((Boolean) -> Unit)? = null) {
        if (destroyed) {
            onResult?.invoke(false)
            return
        }
        if (serviceBound && gpsService != null) {
            if (gpsService?.isLogging() == true) {
                isRunning = true
            }
            onResult?.invoke(true)
            return
        }
        onResult?.let { attachWaiters.add(it) }
        try {
            val intent = Intent(context, GpsService::class.java)
            val bound = context.bindService(intent, serviceConnection, 0)
            if (!bound) {
                serviceBound = false
                notifyAttachWaiters(false)
            }
        } catch (e: Exception) {
            LogUtil.loggerE(TAG, "attach failed: ${e.message}")
            notifyAttachWaiters(false)
        }
    }

    /**
     * 取消本 Client 收集/重连，unbind，移除权限 Observer。
     * 默认 **不停服**；[stopServiceOnDestroy]==true 时先 [stop]。
     * 有 [lifecycleOwner] 时页面销毁会自动调用；重复调用会被忽略。
     */
    fun onDestroy() {
        if (destroyed) {
            return
        }
        destroyed = true
        onceJob = null
        if (stopServiceOnDestroy) {
            stop()
        } else {
            pendingAfterPermission = null
            cancelServiceReconnect()
            cancelCollectJobs()
            unbindQuietly()
            isRunning = false
        }
        gpsObserver?.let { observer ->
            lifecycleOwner?.lifecycle?.removeObserver(observer)
        }
        gpsObserver = null
        boundClientLifecycle?.removeObserver(clientLifecycleObserver)
        boundClientLifecycle = null
        hubBridgeJob?.cancel()
        notifyAttachWaiters(false)
        starterScope.cancel()
    }

    /**
     * 单次定位：等待首个 **Accepted** 点；权限失败或取消时回调 null。
     *
     * 若进程内已有持续会话，只读取当前/下一点，不改 once、不停服、不覆盖 Callback。
     * 自己拉起的单次会话在 Job 取消时会 [stop]；页面销毁导致的取消不停服。
     *
     * @return 可用于取消的 Job
     */
    @JvmOverloads
    fun requestOnce(
        sessionDelegate: GnssSessionDelegate? = null,
        checkBackPermission: Boolean = false,
        onResult: (Location?) -> Unit,
    ): Job {
        onceJob?.cancel()
        ownsOnceSession = false
        val job = starterScope.launch {
            // 已有持续会话则只取点，不 start 单次、不停服
            val reusedContinuous = awaitContinuousSession()
            if (reusedContinuous) {
                val existing = sessionState.value.lastAcceptedLocation
                if (existing != null) {
                    onResult(existing)
                    return@launch
                }
                try {
                    val terminal = sessionState.first { state ->
                        state.lastAcceptedLocation != null ||
                            state.phase == GnssPhase.Idle
                    }
                    val loc = terminal.lastAcceptedLocation
                    if (loc == null) {
                        publishOnceFailed(terminal.statusMessage ?: "单次定位失败")
                    }
                    onResult(loc)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    publishOnceFailed("单次定位失败")
                    onResult(null)
                }
                return@launch
            }
            start(sessionDelegate, once = true, checkBackPermission = checkBackPermission)
            ownsOnceSession = true
            try {
                val terminal = sessionState.first { state ->
                    state.lastAcceptedLocation != null ||
                        state.pendingEvents.any { it is GnssSessionEvent.PermissionOrGpsFailed } ||
                        (
                            state.phase == GnssPhase.Idle &&
                                !state.statusMessage.isNullOrEmpty()
                            )
                }
                val loc = terminal.lastAcceptedLocation
                if (loc == null) {
                    val permissionFails = terminal.pendingEvents
                        .filterIsInstance<GnssSessionEvent.PermissionOrGpsFailed>()
                    permissionFails.forEach { consumeEvent(it.id) }
                    if (permissionFails.isEmpty()) {
                        publishOnceFailed(terminal.statusMessage ?: "单次定位失败")
                    }
                }
                onResult(loc)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onResult(null)
            }
        }
        job.invokeOnCompletion { cause ->
            if (cause is CancellationException &&
                !destroyed &&
                ownsOnceSession &&
                !isContinuousLogging()
            ) {
                stop()
            }
            ownsOnceSession = false
        }
        onceJob = job
        collectJobs.add(job)
        return job
    }

    /**
     * 持续糖方法：先 [start]，再 collect。
     * **取消返回的 Job 只退订，不停服。**
     */
    @JvmOverloads
    fun startLocationFlow(
        sessionDelegate: GnssSessionDelegate? = null,
        checkBackPermission: Boolean = true,
        onStart: (() -> Unit)? = null,
        onLocation: (Location) -> Unit,
    ): Job {
        start(sessionDelegate, once = false, checkBackPermission = checkBackPermission)
        onStart?.invoke()
        return addLocationListener(onLocation)
    }

    /**
     * Java / 回调风格订阅热流。取消返回 Job 只退订，不停服。
     *
     * @param onLocation 每个点回调（可能丢中间点，可靠上传请用 [GnssSessionDelegate.onLocationAccepted]）
     */
    fun addLocationListener(onLocation: (Location) -> Unit): Job {
        val job = starterScope.launch {
            locations.collect { onLocation(it) }
        }
        collectJobs.add(job)
        return job
    }

    /** 取消本 Client 的点收集与单次 Job，不停服。 */
    private fun cancelCollectJobs() {
        collectJobs.forEach { it.cancel() }
        collectJobs.clear()
        onceJob = null
    }

    /** 从 Binder 取出 Service 后再决定是否接管 Callback。 */
    private fun maybeTakeOverCallback(binder: GpsService.GpsBinder?) {
        maybeTakeOverCallback(binder?.getService())
    }

    /**
     * 持续会话运行中，once / 观察者 Client 不得覆盖已有 Callback。
     * 持续 `start()` 仍视为会话主人，允许接管通知与上报。
     */
    private fun maybeTakeOverCallback(service: GpsService?) {
        val callback = sessionDelegate ?: return
        val target = service ?: return
        // once 或观察者 Client 不得覆盖巡护 Callback；持续 start 仍可接管
        val piggybackOnContinuous = target.isContinuousLogging() &&
            (currentOnceMode || !ownsSessionCallback)
        if (piggybackOnContinuous) {
            LogUtil.loggerI(TAG, "持续会话运行中，跳过覆盖 GnssSessionDelegate")
            return
        }
        target.setSessionDelegate(callback)
    }

    /** 通知所有正在等待 [attach] 的回调，并清空队列。 */
    private fun notifyAttachWaiters(success: Boolean) {
        val waiters = attachWaiters.toList() // 先拷贝再清空，避免回调里再次 attach
        attachWaiters.clear()
        waiters.forEach { waiter ->
            try {
                waiter(success)
            } catch (t: Throwable) {
                LogUtil.loggerE(TAG, "attach callback: ${t.message}")
            }
        }
    }

    /**
     * 尝试挂到已在跑的持续会话。成功时 [sessionState] 已同步服务侧摘要。
     */
    private suspend fun awaitContinuousSession(): Boolean {
        if (isContinuousLogging() && sessionState.value.lastAcceptedLocation != null) {
            return true
        }
        // 绑定已在跑的服务；超时视为当前没有可复用会话
        val attached = withTimeoutOrNull(ATTACH_TIMEOUT_MS.milliseconds) {
            suspendCancellableCoroutine { cont ->
                attach { success ->
                    if (cont.isActive) {
                        cont.resume(success)
                    }
                }
            }
        } ?: false
        if (!attached) return false
        // 等摘要同步到持续 Running/Paused；Idle 表示服务已停，不再复用
        withTimeoutOrNull(ATTACH_TIMEOUT_MS.milliseconds) {
            sessionState.first { state ->
                gpsService?.isContinuousLogging() == true ||
                    (
                        !state.once &&
                            (state.phase == GnssPhase.Running || state.phase == GnssPhase.Paused)
                        ) ||
                    state.phase == GnssPhase.Idle
            }
        }
        return isContinuousLogging()
    }

    /** 解除绑定；未绑定或已解绑时忽略异常。 */
    private fun unbindQuietly() {
        if (serviceBound) {
            try {
                context.unbindService(serviceConnection)
            } catch (_: IllegalArgumentException) {
            }
            serviceBound = false
        }
    }

    /**
     * 构建启动 GpsService 的 Intent。
     *
     * @param once true 时写入 [GpsSettingConfig.EXTRA_ONCE]
     */
    private fun buildServiceIntent(once: Boolean): Intent {
        val intent = Intent(context, GpsService::class.java)
        if (once) {
            intent.putExtra(GpsSettingConfig.EXTRA_ONCE, true)
        }
        return intent
    }

    /**
     * 启动前台服务并绑定。
     * 若本 Client 已绑定，仍会再次 bind；Callback 通过 [maybeTakeOverCallback] 按规则注入。
     */
    private fun startServiceAndBind(sessionDelegate: GnssSessionDelegate?, once: Boolean) {
        try {
            // 搭车 once 时不把 pending Callback 交给服务，避免覆盖巡护通知
            val piggyback = once && (gpsService?.isContinuousLogging() == true || isContinuousLogging())
            if (!piggyback) {
                sessionDelegate?.let { GpsService.setPendingSessionDelegate(it) }
            }
            val intent = buildServiceIntent(once)
            context.startForegroundService(intent)
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
            serviceBound = true
            maybeTakeOverCallback(gpsService)
            reconnectFailCount = 0
        } catch (e: Exception) {
            LogUtil.loggerE(TAG, "startForegroundService failed: ${e.message}")
            scheduleServiceReconnect()
        }
    }

    /** 服务意外断开且本 Client 仍认为在跑时，按退避重连。 */
    private fun scheduleServiceReconnect() {
        if (!isRunning || serviceBound || destroyed) return
        if (reconnectFailCount >= reconnectDelaysMs.size) return
        reconnectJob?.cancel()
        val delayMs = reconnectDelaysMs[reconnectFailCount]
        reconnectJob = starterScope.launch {
            delay(delayMs.milliseconds)
            if (!isActive) return@launch
            performServiceReconnectAttempt()
        }
    }

    /** 取消尚未执行的重连。 */
    private fun cancelServiceReconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
    }

    /** 执行一次 startForegroundService + bind；失败则累计次数并继续退避。 */
    private fun performServiceReconnectAttempt() {
        if (!isRunning || serviceBound || destroyed) return
        if (reconnectFailCount >= reconnectDelaysMs.size) {
            LogUtil.loggerE(TAG, "GpsService reconnect aborted after $reconnectFailCount failed attempts")
            return
        }
        try {
            sessionDelegate?.let { GpsService.setPendingSessionDelegate(it) }
            val intent = buildServiceIntent(currentOnceMode)
            context.startForegroundService(intent)
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
            serviceBound = true
        } catch (e: Exception) {
            LogUtil.loggerE(TAG, "Reconnect attempt failed: ${e.message}")
            reconnectFailCount++
            scheduleServiceReconnect()
        }
    }
}
