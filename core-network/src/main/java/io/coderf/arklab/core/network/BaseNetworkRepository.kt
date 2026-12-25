package io.coderf.arklab.core.network

import io.coderf.arklab.core.network.api.BaseApiService
import io.coderf.arklab.common.base.BaseException
import io.coderf.arklab.core.network.impl.DefaultExceptionConverter
import io.coderf.arklab.core.network.inter.ExceptionConverter
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.bean.RetryPolicy
import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.request.AppErrorThrowable
import io.coderf.arklab.core.request.RequestErrorMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.pow
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import java.net.SocketException
import javax.net.ssl.SSLException

/**
 * [NetworkRepository] 业务基类（Flow）。不依赖旧 BaseRepository，可独立单测。
 *
 * [TokenRefresher] 解析顺序（按 ApiRetrofit 实例，非进程全局）：
 * 1. 构造参数 [tokenRefresher] 非空 → 局部覆盖
 * 2. [boundApiService] 对应 `ApiRetrofit.Builder` 上的 tokenRefresher
 * 3. Builder 未配置 → 本仓库不做鉴权重试
 *
 * **[boundApiService] 必传**：业务仓库须绑定主 ApiService，否则无法从该 Retrofit 实例解析刷新器。
 *
 * ```
 * class UserRepository(private val api: UserApi) :
 *   BaseNetworkRepository(api) {
 *   fun loadUser() = request { api.getUser() }
 *   fun login() = request(enableAuthRetry = false, allowTransientRetry = false) {
 *     api.login()
 *   }
 *   fun save() = request(allowTransientRetry = false) { api.save(body) }
 * }
 * // ViewModel（单次，推荐 Flow 重载）：
 * launchRequest(flow = { userRepository.loadUser() }) { user -> ... }
 * // ViewModel（多步，Session + awaitSuccess）：
 * launchRequest(RequestOptions.cancellable()) {
 *   val user = userRepository.loadUser().awaitSuccess()
 *   userRepository.save(user).awaitSuccess()
 * }
 * ```
 *
 * Loading / Toast / deliverError 等 UI 由 ViewModel `launchRequest` 配置；
 * 本类只接受 [enableAuthRetry] / [retryPolicy] / [timeoutMs] / [allowTransientRetry] 等数据面参数。
 *
 * @author fz
 * @version 3.4
 * @since 1.0
 * @updated 2026/12/10
 */
open class BaseNetworkRepository(
    private val boundApiService: BaseApiService,
    private val tokenRefresher: TokenRefresher? = null,
    private val exceptionConverter: ExceptionConverter = DefaultExceptionConverter()
) : NetworkRepository {

    /**
     * 当前生效的鉴权刷新器：局部构造参数 → 当前绑定 ApiService 的 Builder 配置。
     */
    protected fun resolveTokenRefresher(): TokenRefresher? {
        tokenRefresher?.let { return it }
        return boundApiService.retrofit?.builder?.tokenRefresher
    }

    /**
     * 发起请求，返回 [RequestResult] Flow（无 Loading / Toast；UI 在 ViewModel `launchRequest`）。
     *
     * @param enableAuthRetry 是否在鉴权失败时走 [TokenRefresher] 刷新并重试。
     *   默认 `true`；登录 / 验证码 / 刷新 token 自身等应传 `false`，避免递归刷新。
     * @param retryPolicy 瞬时网络失败（超时、断网等）的指数退避策略；`null` 时按
     *   [allowTransientRetry] 选用 [RetryPolicy.Default] 或 [RetryPolicy.None]。
     *   业务错误（[io.coderf.arklab.common.base.BaseException]）不会走本策略。
     * @param timeoutMs 协程层**单次 attempt**超时（毫秒）。`null` / `<=0` 表示不额外限制。
     *   不改写 OkHttp connect/read/write；长连接仍以 ApiRetrofit.Builder 超时为准。
     * @param allowTransientRetry 写操作请传 `false`（避免 POST 等重复提交）；显式 [retryPolicy] 优先。
     * @param block 实际 suspend API 调用；成功值封装为 [RequestResult.Success]，异常为 [RequestResult.Error]。
     */
    override fun <T> request(
        enableAuthRetry: Boolean,
        retryPolicy: RetryPolicy?,
        timeoutMs: Long?,
        allowTransientRetry: Boolean,
        block: suspend () -> T
    ): Flow<RequestResult<T>> {
        val policy =
            retryPolicy ?: if (allowTransientRetry) RetryPolicy.Default else RetryPolicy.None

        return flow {
            val data = if (timeoutMs != null && timeoutMs > 0) {
                withTimeout(timeoutMs.milliseconds) { block() }
            } else {
                block()
            }
            @Suppress("UNCHECKED_CAST") emit(RequestResult.Success(data) as RequestResult<T>)
        }.retryWhen { cause, attempt ->
                if (cause is CancellationException && cause !is TimeoutCancellationException) {
                    return@retryWhen false
                }

                val refresher = resolveTokenRefresher()
                if (enableAuthRetry && refresher != null) {
                    if (refresher.shouldRefresh(cause)) {
                        // 鉴权重试单独封顶，不占用 / 混入瞬时退避预算
                        if (attempt >= 1L) {
                            return@retryWhen false
                        }
                        return@retryWhen try {
                            refresher.refresh()
                            true
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            false
                        }
                    }
                    if (refresher.isAuthFailure(cause)) {
                        return@retryWhen false
                    }
                }

                // 通用退避仅对瞬时网络失败；业务 BaseException 等与旧栈一致不重试
                if (!isTransientFailure(cause)) return@retryWhen false
                if (attempt >= policy.maxRetries) return@retryWhen false
                val exp = (policy.initialDelayMs * policy.factor.pow(attempt.toDouble())).toLong()
                    .coerceAtMost(policy.maxDelayMs)
                // full jitter：均匀落在 [0, exp]
                val delayMs = if (exp <= 0L) 0L else Random.nextLong(exp + 1L)
                delay(delayMs.milliseconds)
                true
            }.catch { throwable ->
                emit(RequestResult.Error(toAppError(throwable)))
            }.flowOn(Dispatchers.IO)
    }

    /**
     * 批量上传等带进度的请求：鉴权刷新 / 瞬时重试与 [request] 一致，并额外发射 [RequestResult.Progress]。
     *
     * [block] 接收进度回调 `(bytesWritten, contentLength, index, total)`：
     * - `index/total` 由业务按批次语义传入（如 `uploadMulti` 的依次上传：当前文件下标 / 批次总数），
     *   Repository 不感知批量策略，只负责计算 `percent` 并透传；
     * - 请求成功时若 `index < total`，会补发一次 `percent = 100`、`index = total` 的终态进度，
     *   避免 UI 停在最后一个文件的 `1/2`；
     * - Progress 只用于刷新 UI，不结束请求，由 ViewModel `onProgress` 消费。
     *
     * ```
     * fun uploadBatch(configs: List<UploadConfig>) =
     *     uploadMultiRequest(allowTransientRetry = false) { onProgress ->
     *         fileApi.uploader().uploadMulti<MinioVo>(configs, onProgress = onProgress)
     *     }
     * ```
     */
    protected fun <T> uploadMultiRequest(
        enableAuthRetry: Boolean = true,
        retryPolicy: RetryPolicy? = null,
        timeoutMs: Long? = null,
        allowTransientRetry: Boolean = false,
        block: suspend (
            onProgress: (
                bytesWritten: Long, contentLength: Long, index: Int, total: Int
            ) -> Unit
        ) -> T
    ): Flow<RequestResult<T>> = channelFlow {
        // UNLIMITED：OkHttp 写线程 trySend 进度时不丢；再由本协程转发给下游
        val progressChannel = Channel<RequestResult.Progress>(Channel.UNLIMITED)
        val progressJob = launch {
            for (p in progressChannel) {
                send(p)
            }
        }
        val lastIndex = AtomicInteger(0)
        val lastTotal = AtomicInteger(1)
        val lastWritten = AtomicLong(0L)
        val lastLength = AtomicLong(-1L)
        val onProgress: (Long, Long,Int,Int) -> Unit = { written, total,position,totalCount ->
            lastIndex.set(position)
            lastTotal.set(totalCount)
            lastWritten.set(written)
            lastLength.set(total)
            progressChannel.trySend(buildProgress(written, total, position, totalCount))
        }
        try {
            request(
                enableAuthRetry = enableAuthRetry,
                retryPolicy = retryPolicy,
                timeoutMs = timeoutMs,
                allowTransientRetry = allowTransientRetry
            ) {
                block(onProgress)
            }.collect { result ->
                if (result is RequestResult.Success) {
                    emitCompletedProgress(
                        progressChannel = progressChannel,
                        lastIndex = lastIndex.get(),
                        lastTotal = lastTotal.get(),
                        lastWritten = lastWritten.get(),
                        lastLength = lastLength.get()
                    )
                }
                send(result)
            }
        } finally {
            progressChannel.close()
            progressJob.join()
        }
    }

    /**
     * 单文件上传等带进度的请求：鉴权刷新 / 瞬时重试与 [request] 一致，并额外发射 [RequestResult.Progress]。
     *
     * [block] 的进度回调为 `(bytesWritten, contentLength)`；Repository 负责计算 `percent` 并透传，
     * 请求成功后补发一次 `percent = 100`、`index = 1`、`total = 1` 的终态进度；
     * Progress 只用于刷新 UI，不结束请求，由 ViewModel `onProgress` 消费。
     *
     * ```
     * fun upload(config: UploadConfig) = uploadRequest(allowTransientRetry = false) { onProgress ->
     *     fileApi.uploader().upload<MinioVo>(config, onProgress)
     * }
     * ```
     */
    protected fun <T> uploadRequest(
        enableAuthRetry: Boolean = true,
        retryPolicy: RetryPolicy? = null,
        timeoutMs: Long? = null,
        allowTransientRetry: Boolean = false,
        block: suspend (
            onProgress: (
                bytesWritten: Long, contentLength: Long
            ) -> Unit
        ) -> T
    ): Flow<RequestResult<T>> = channelFlow {
        // UNLIMITED：OkHttp 写线程 trySend 进度时不丢；再由本协程转发给下游
        val progressChannel = Channel<RequestResult.Progress>(Channel.UNLIMITED)
        val progressJob = launch {
            for (p in progressChannel) {
                send(p)
            }
        }
        val lastWritten = AtomicLong(0L)
        val lastLength = AtomicLong(-1L)
        val onProgress: (Long, Long) -> Unit = { written, total ->
            lastWritten.set(written)
            lastLength.set(total)
            progressChannel.trySend(buildProgress(written, total, 0, 1))
        }
        try {
            request(
                enableAuthRetry = enableAuthRetry,
                retryPolicy = retryPolicy,
                timeoutMs = timeoutMs,
                allowTransientRetry = allowTransientRetry
            ) {
                block(onProgress)
            }.collect { result ->
                if (result is RequestResult.Success) {
                    emitCompletedProgress(
                        progressChannel = progressChannel,
                        lastIndex = 0,
                        lastTotal = 1,
                        lastWritten = lastWritten.get(),
                        lastLength = lastLength.get()
                    )
                }
                send(result)
            }
        } finally {
            progressChannel.close()
            progressJob.join()
        }
    }

    private fun buildProgress(
        written: Long,
        contentLength: Long,
        index: Int,
        total: Int
    ): RequestResult.Progress {
        val percent = if (contentLength > 0L) {
            ((written * 100) / contentLength).toInt().coerceIn(0, 100)
        } else {
            0
        }
        return RequestResult.Progress(
            percent = percent,
            bytesWritten = written,
            contentLength = contentLength,
            index = index,
            total = total
        )
    }

    /**
     * 请求成功后补发终态进度：`percent = 100` 且 `index == total`，
     * 避免 UI 停留在最后一个文件的 `(total - 1)/total` 或单文件的 `0/1`。
     */
    private fun emitCompletedProgress(
        progressChannel: Channel<RequestResult.Progress>,
        lastIndex: Int,
        lastTotal: Int,
        lastWritten: Long,
        lastLength: Long
    ) {
        val total = lastTotal.coerceAtLeast(1)
        if (lastIndex >= total) return
        val done = lastLength.takeIf { it > 0L } ?: lastWritten.takeIf { it > 0L } ?: 1L
        progressChannel.trySend(buildProgress(done, done, total, total))
    }

    /**
     * BaseException 直接映射；其余先走 [ExceptionConverter]（保留 HttpException errorBody 解析）。
     */
    private fun toAppError(throwable: Throwable): AppError {
        if (throwable is BaseException) {
            return RequestErrorMapper.toAppError(throwable)
        }
        return RequestErrorMapper.toAppError(exceptionConverter.convert(throwable))
    }

    companion object {
        /**
         * 瞬时失败才走 [RetryPolicy]；业务码 / 解析错误等直接失败。
         */
        @JvmStatic
        fun isTransientFailure(cause: Throwable?): Boolean {
            if (cause == null) return false
            when (cause) {
                is TimeoutCancellationException, is SocketTimeoutException, is ConnectException, is UnknownHostException -> return true

                // 非超时的中断 IO / 连接重置：按瞬时网络失败
                is InterruptedIOException, is SocketException -> return true

                is AppErrorThrowable -> {
                    return cause.appError is AppError.Network || cause.appError is AppError.Timeout
                }

                is BaseException -> {
                    val code = cause.errorCode
                    return code == BaseException.ErrorType.CONNECT_TIMEOUT.code || code == BaseException.ErrorType.OPERATION_TIMEOUT.code || code == BaseException.ErrorType.BAD_NETWORK.code || code == BaseException.ErrorType.CONNECT_ERROR.code || code == BaseException.ErrorType.NETWORK_UNAVAILABLE.code || code == BaseException.ErrorType.PROXY_ERROR.code || code == BaseException.ErrorType.SERVICE_UNAVAILABLE.code
                    // SSL_ERROR 不重试
                }
                // SSL / 其它 IO（含未细分异常）不重试
                is SSLException -> return false
                is IOException -> return false
                else -> return false
            }
        }
    }
}
