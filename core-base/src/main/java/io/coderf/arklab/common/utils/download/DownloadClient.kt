package io.coderf.arklab.common.utils.download

import io.coderf.arklab.common.base.BaseException
import io.coderf.arklab.common.utils.download.core.config.BatchDownloadConfig
import io.coderf.arklab.common.utils.download.core.config.DownloadConfig
import io.coderf.arklab.common.utils.download.core.engine.DownloadEngine
import io.coderf.arklab.common.utils.download.core.engine.DownloadState
import io.coderf.arklab.common.utils.download.core.engine.DownloadTask
import io.coderf.arklab.common.utils.download.listener.DownloadListener
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.request.AppError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * 协程文件下载客户端（单例，真内核）。
 *
 * 调度 / 权限 / 写盘均使用协程。历史 Rx 下载实现见 https://github.com/fzkf9225/mvvm-rx-demo 。
 *
 * **只做下载数据面**，不管理 Loading / 错误 Toast：ViewModel 场景请用
 * [io.coderf.arklab.common.base.BaseViewModel.launchRequest] + [downloadResult] /
 * [downloadResultWithProgress] / [downloadBatchResult] 的
 * [io.coderf.arklab.core.request.RequestSession.awaitSuccess]
 * （对齐 network / db 协程栈）。无 ViewModel 的旁路（如 [UpdateManager]）自行 catch。
 *
 * ```
 * // 默认：无全屏转圈（通知栏进度），失败仍进 Host
 * launchRequest(RequestOptions.noLoading()) {
 *     val file = DownloadClient.getInstance().downloadResult(config).awaitSuccess()
 * }
 * // 需要可取消遮罩 + 进度：
 * launchRequest(RequestOptions.cancellable().copy(loadingMessage = "正在下载…")) {
 *     val file = DownloadClient.getInstance()
 *         .downloadResultWithProgress(config) { percent -> /* 更新 UI */ }
 *         .awaitSuccess()
 * }
 * ```
 *
 * @author fz
 * @version 2.1
 * @since 1.2.0
 * @updated 2026/12/21
 */
class DownloadClient private constructor() {

    /** Java 调用协程下载时使用的轻量回调。 */
    interface DownloadCallback {
        fun onSuccess(file: File)
        fun onError(error: Throwable)
    }

    private val tasks = ConcurrentHashMap<String, DownloadTask>()
    private val waitingQueue = ConcurrentLinkedQueue<DownloadTask>()
    private val scheduleLock = Any()
    private var runningCount = 0

    @Volatile
    private var maxParallel = 0

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ========== 调度配置 ==========

    /**
     * 设置全局最大并行下载数。
     *
     * @param maxParallel `<= 0` 不限制；`>= 1` 时超出部分进入排队
     */
    fun setMaxParallel(maxParallel: Int) {
        this.maxParallel = maxParallel
        trySchedule()
    }

    fun getMaxParallel(): Int = maxParallel

    // ========== 任务查询 / 控制 ==========

    fun getDownloadingUrls(): List<String> {
        val urls = ArrayList<String>()
        for (task in tasks.values) {
            if (task.isActive && !urls.contains(task.url)) {
                urls.add(task.url)
            }
        }
        return urls
    }

    fun getDownloadingTasks(): List<DownloadTask> {
        return tasks.values.filter { it.isActive }
    }

    fun getDownloadTask(url: String?): DownloadTask? {
        if (url == null) return null
        return tasks.values.firstOrNull { url == it.url && it.isActive }
    }

    fun getDownloadTaskById(taskId: String?): DownloadTask? {
        if (taskId == null) return null
        return tasks[taskId]
    }

    fun isDownloading(url: String?): Boolean = getDownloadTask(url) != null

    fun cancel(url: String?): Boolean {
        if (url == null) return false
        var canceled = false
        for (task in ArrayList(tasks.values)) {
            if (url == task.url && task.isActive) {
                if (cancelTaskInternal(task, fromApi = true)) {
                    canceled = true
                }
            }
        }
        return canceled
    }

    fun cancelTask(taskId: String?): Boolean {
        if (taskId == null) return false
        val task = tasks[taskId] ?: return false
        if (!task.isActive) return false
        return cancelTaskInternal(task, fromApi = true)
    }

    fun cancelAll() {
        for (task in ArrayList(tasks.values)) {
            if (task.isActive) {
                cancelTaskInternal(task, fromApi = true)
            }
        }
    }

    // ========== 推荐 API（数据面；UI 由 launchRequest 管） ==========

    /**
     * 单文件下载：进度与结果以 [DownloadEvent] 流式输出。
     * 不含 Loading / Host 错误交付；需要进 [launchRequest] 时优先 [downloadResult]。
     */
    fun download(config: DownloadConfig): Flow<DownloadEvent> {
        requireNotNull(config.context) { "DownloadConfig.context must not be null" }
        return downloadInternal(config)
    }

    /**
     * 单文件下载为 [RequestResult]，供 [io.coderf.arklab.core.request.RequestSession.awaitSuccess] /
     * `collectSuccess` 使用（失败进 Host 由 Session 按 [io.coderf.arklab.core.bean.RequestOptions] 处理）。
     * 主动取消抛 [CancellationException]，不发 [RequestResult.Error]。
     *
     * 无进度需求时用本方法；需要进度请用 [downloadResultWithProgress]。
     */
    fun downloadResult(config: DownloadConfig): Flow<RequestResult<File>> = flow {
        try {
            emit(RequestResult.Success(downloadAwait(config)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(RequestResult.Error(AppError.from(e)))
        }
    }

    /**
     * 单文件下载为 [RequestResult]，并在进度更新时回调 [onProgress]（0–100）。
     *
     * 供 [io.coderf.arklab.core.request.RequestSession.awaitSuccess] 使用：终态仍是
     * [RequestResult]，失败进 Host；主动取消抛 [CancellationException]，不发 Error。
     *
     * [onProgress] 与底层 [io.coderf.arklab.common.utils.download.listener.DownloadListener]
     * 一致，在**主线程**触发，可直接写入 uiState / 刷新 Loading 文案。
     *
     * ```
     * launchRequest(RequestOptions.cancellable().copy(loadingMessage = "正在下载…")) {
     *     val file = DownloadClient.getInstance()
     *         .downloadResultWithProgress(config) { percent ->
     *             _progress.value = percent
     *         }
     *         .awaitSuccess()
     * }
     * ```
     */
    fun downloadResultWithProgress(
        config: DownloadConfig,
        onProgress: (percent: Int) -> Unit = {}
    ): Flow<RequestResult<File>> = flow {
        try {
            download(config).collect { event ->
                when (event) {
                    is DownloadEvent.Progress -> onProgress(event.percent)
                    is DownloadEvent.Success -> emit(RequestResult.Success(event.file))
                    is DownloadEvent.Failed -> emit(RequestResult.Error(AppError.from(event.error)))
                    is DownloadEvent.Canceled -> throw CancellationException("download canceled")
                    else -> Unit
                }
            }
        } catch (e: CancellationException) {
            throw e
        }
    }

    /**
     * 单文件下载，仅返回最终 [File]。
     * 失败抛异常；主动取消抛 [CancellationException]。无 ViewModel 旁路可直接调用并自行 catch。
     */
    suspend fun downloadAwait(config: DownloadConfig): File {
        when (val event = download(config).first {
            it is DownloadEvent.Success || it is DownloadEvent.Failed || it is DownloadEvent.Canceled
        }) {
            is DownloadEvent.Success -> return event.file
            is DownloadEvent.Failed -> throw event.error
            is DownloadEvent.Canceled -> throw CancellationException("download canceled")
            else -> error("unexpected event: $event")
        }
    }

    /**
     * 批量下载：全部成功返回文件列表；任一失败则抛出该异常。
     */
    suspend fun downloadBatchAwait(config: BatchDownloadConfig): List<File> {
        return coroutineScope {
            val urls = config.urlList.distinct().filter { !it.isNullOrBlank() }
            val semaphore = Semaphore(config.maxConcurrency.coerceAtLeast(1))
            urls.map { url ->
                async {
                    semaphore.withPermit {
                        downloadAwait(
                            DownloadConfig.Builder(config.context, url)
                                .setSaveBasePath(config.saveBasePath)
                                .setVerifyRepeatDownload(config.isVerifyRepeatDownload)
                                .setHeaders(config.headers)
                                .setShowToast(config.isShowToast)
                                .setTimeoutsSec(
                                    config.connectTimeoutSec,
                                    config.readTimeoutSec,
                                    config.writeTimeoutSec
                                )
                                .build()
                        )
                    }
                }
            }.awaitAll()
        }
    }

    /**
     * 批量下载为 [RequestResult]，供 Session [awaitSuccess] 等使用。
     */
    fun downloadBatchResult(config: BatchDownloadConfig): Flow<RequestResult<List<File>>> = flow {
        try {
            emit(RequestResult.Success(downloadBatchAwait(config)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(RequestResult.Error(AppError.from(e)))
        }
    }

    /**
     * 批量下载事件流：每个文件完成后发 [DownloadEvent.Success]，全部结束关闭；
     * 任一失败发 [DownloadEvent.Failed] 并关闭。
     */
    fun downloadBatch(config: BatchDownloadConfig): Flow<DownloadEvent> = callbackFlow {
        val job = launch {
            try {
                val files = downloadBatchAwait(config)
                files.forEach { trySend(DownloadEvent.Success(it)) }
                close()
            } catch (e: CancellationException) {
                trySend(DownloadEvent.Canceled)
                close()
            } catch (e: Exception) {
                trySend(DownloadEvent.Failed(e))
                close(e)
            }
        }
        awaitClose { job.cancel() }
    }

    // ========== 内部实现 ==========

    private fun downloadInternal(config: DownloadConfig): Flow<DownloadEvent> = callbackFlow {
        try {
            DownloadSupport.validateUrl(config.fileUrl)
            DownloadSupport.checkRepeatDownload(
                isDownloading(config.fileUrl),
                config.isVerifyRepeatDownload
            )
            DownloadPermissionHelper.awaitStoragePermission(config.context)
        } catch (e: CancellationException) {
            trySend(DownloadEvent.Canceled)
            close()
            return@callbackFlow
        } catch (e: Exception) {
            trySend(DownloadEvent.Failed(e))
            close(e)
            return@callbackFlow
        }

        if (config.isVerifyRepeatDownload && isDownloading(config.fileUrl)) {
            val err = BaseException(BaseException.ErrorType.DOWNLOADING_ERROR)
            trySend(DownloadEvent.Failed(err))
            close(err)
            return@callbackFlow
        }

        val taskId = UUID.randomUUID().toString()
        val task = DownloadTask(taskId, config.fileUrl, config.saveBasePath, config.saveFileName)
        val eventListener = wrapListener(config.downloadListener, task) { event ->
            trySend(event)
        }

        val job = Job(parent = scope.coroutineContext[Job])
        task.setAbortNetwork { job.cancel() }
        task.setCancelAction { cancelTaskInternal(task, fromApi = true) }
        task.setCancelNotifier {
            trySend(DownloadEvent.Canceled)
            close()
        }
        task.setStarter {
            startNetworkDownload(task, config, eventListener, job) { event ->
                when (event) {
                    is DownloadEvent.Success -> {
                        trySend(event)
                        close()
                    }
                    is DownloadEvent.Failed -> {
                        trySend(event)
                        close(event.error)
                    }
                    is DownloadEvent.Canceled -> {
                        trySend(event)
                        close()
                    }
                    else -> trySend(event)
                }
            }
        }

        tasks[taskId] = task
        waitingQueue.offer(task)
        trySchedule()

        awaitClose {
            cancelTaskInternal(task, fromApi = false)
        }
    }

    private fun startNetworkDownload(
        task: DownloadTask,
        config: DownloadConfig,
        listener: DownloadListener,
        job: Job,
        onTerminal: (DownloadEvent) -> Unit
    ) {
        if (task.state == DownloadState.CANCELED || !job.isActive) {
            releaseRunningSlot(task)
            return
        }
        task.state = DownloadState.RUNNING
        scope.launch(job) {
            try {
                val file = DownloadEngine.download(config, listener)
                if (task.state != DownloadState.CANCELED) {
                    task.state = DownloadState.SUCCESS
                    task.progress = 100
                }
                releaseRunningSlot(task)
                if (task.state != DownloadState.CANCELED) {
                    onTerminal(DownloadEvent.Success(file))
                }
            } catch (e: CancellationException) {
                if (task.state != DownloadState.CANCELED) {
                    task.state = DownloadState.CANCELED
                }
                releaseRunningSlot(task)
                onTerminal(DownloadEvent.Canceled)
                throw e
            } catch (e: Exception) {
                if (task.state != DownloadState.CANCELED) {
                    task.state = DownloadState.FAILED
                    releaseRunningSlot(task)
                    onTerminal(DownloadEvent.Failed(e))
                } else {
                    releaseRunningSlot(task)
                }
            }
        }
        if (task.state == DownloadState.CANCELED) {
            job.cancel()
            releaseRunningSlot(task)
        }
    }

    private fun trySchedule() {
        val toStart = ArrayList<Runnable>()
        synchronized(scheduleLock) {
            while (true) {
                if (maxParallel > 0 && runningCount >= maxParallel) break
                val next = pollNextWaitingTask() ?: break
                next.state = DownloadState.RUNNING
                runningCount++
                val starter = next.starter
                if (starter != null) {
                    toStart.add(starter)
                } else {
                    runningCount--
                    next.markSlotReleased()
                    tasks.remove(next.taskId, next)
                }
            }
        }
        for (starter in toStart) {
            starter.run()
        }
    }

    private fun pollNextWaitingTask(): DownloadTask? {
        while (true) {
            val next = waitingQueue.poll() ?: return null
            if (next.state == DownloadState.QUEUED && next.starter != null) {
                return next
            }
        }
    }

    private fun releaseRunningSlot(task: DownloadTask) {
        if (!task.markSlotReleased()) return
        tasks.remove(task.taskId, task)
        synchronized(scheduleLock) {
            if (runningCount > 0) runningCount--
        }
        trySchedule()
    }

    private fun cancelTaskInternal(task: DownloadTask, fromApi: Boolean): Boolean {
        val state = task.state
        if (state.isTerminal) return false

        if (state == DownloadState.QUEUED) {
            task.state = DownloadState.CANCELED
            waitingQueue.remove(task)
            tasks.remove(task.taskId, task)
            if (fromApi) {
                runCancelNotifier(task)
            }
            return true
        }

        if (state == DownloadState.RUNNING) {
            task.state = DownloadState.CANCELED
            task.abortNetwork()
            releaseRunningSlot(task)
            if (fromApi) {
                runCancelNotifier(task)
            }
            return true
        }
        return false
    }

    private fun runCancelNotifier(task: DownloadTask) {
        task.cancelNotifier?.run()
    }

    private fun wrapListener(
        original: DownloadListener?,
        task: DownloadTask,
        emit: (DownloadEvent) -> Unit
    ): DownloadListener {
        return object : DownloadListener {
            override fun onStart() {
                task.state = DownloadState.RUNNING
                emit(DownloadEvent.Started)
                original?.onStart()
            }

            override fun onProgress(progress: Int) {
                task.progress = progress
                emit(DownloadEvent.Progress(progress))
                original?.onProgress(progress)
            }

            override fun onFinish(file: File) {
                task.progress = 100
                task.state = DownloadState.SUCCESS
                original?.onFinish(file)
            }

            override fun onError(e: Exception) {
                if (task.state != DownloadState.CANCELED) {
                    task.state = DownloadState.FAILED
                }
                original?.onError(e)
            }

            override fun onCancel() {
                task.state = DownloadState.CANCELED
                original?.onCancel()
            }
        }
    }

    companion object {
        @JvmStatic
        fun getInstance(): DownloadClient = Holder.INSTANCE

        /** Java 侧适配入口；下载仍由协程实现，并在传入的作用域内交付结果。 */
        @JvmStatic
        fun downloadAsync(
            config: DownloadConfig,
            scope: CoroutineScope,
            callback: DownloadCallback
        ): Job = scope.launch {
            try {
                callback.onSuccess(getInstance().downloadAwait(config))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                callback.onError(e)
            }
        }

        private object Holder {
            val INSTANCE = DownloadClient()
        }
    }
}
