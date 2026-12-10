package io.coderf.arklab.core.db

import io.coderf.arklab.common.base.BaseException
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.request.AppError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * Room 协程仓库基类（对齐 [io.coderf.arklab.core.network.BaseNetworkRepository]）。
 *
 * **不负责 UI**：Loading / Toast / 业务错误由 ViewModel
 * [io.coderf.arklab.common.base.BaseViewModel.launchRequest] +
 * `collectSuccess` / `awaitSuccess` 处理。
 *
 * 本类只接受数据面参数：[timeoutSeconds] / [throwOnEmptyList]。
 * Rx 栈请继续使用 [io.coderf.arklab.common.bean.RoomRequestOptions]。
 *
 * ```kotlin
 * class PersonRoomRepository(private val dao: PersonDao) : BaseRoomRepository() {
 *     fun loadAll() = execute { dao.findAllSuspend() }
 *     fun loadRequired() = execute(throwOnEmptyList = true) { dao.findAllSuspend() }
 * }
 * // ViewModel（单次）：
 * launchRequest(flow = { repository.loadAll() }) { list -> ... }
 * // ViewModel（多步依赖结果）：
 * launchRequest(RequestOptions.cancellable()) {
 *     val data = repository.loadAll().awaitSuccess()
 *     repository.save(data).awaitSuccess()
 * }
 * ```
 *
 * @author fz
 * @version 3.1
 * @since 1.0
 * @updated 2026/12/9
 */
open class BaseRoomRepository : RoomRepository {

    /**
     * @param timeoutSeconds 超时秒数；`<=0` 不额外限制
     * @param throwOnEmptyList 空 List 是否按 NOT_FOUND 处理
     * @param tableName 表名（日志用，可取 Dao 名）
     * @param operation 操作名
     * @param payload 可选载荷
     */
    protected open fun <R> executeInternal(
        timeoutSeconds: Long = 15L,
        throwOnEmptyList: Boolean = false,
        tableName: String,
        operation: String,
        payload: Any? = null,
        block: suspend () -> R
    ): Flow<RequestResult<R>> {
        val sessionHolder = arrayOfNulls<RoomLog.Session>(1)
        return flow {
            val raw = if (timeoutSeconds > 0) {
                withTimeout(timeoutSeconds.seconds) { block() }
            } else {
                block()
            }
            @Suppress("UNCHECKED_CAST")
            val data = raw as R
            if (throwOnEmptyList && data is List<*> && data.isEmpty()) {
                throw BaseException(BaseException.ErrorType.NOT_FOUND)
            }
            sessionHolder[0]?.success(data)
            @Suppress("UNCHECKED_CAST")
            emit(RequestResult.Success(data) as RequestResult<R>)
        }
            .onStart {
                sessionHolder[0] = RoomLog.begin(
                    this@BaseRoomRepository.javaClass.simpleName,
                    operation,
                    tableName,
                    timeoutSeconds,
                    throwOnEmptyList,
                    payload
                )
            }
            .catch { throwable ->
                // withTimeout 抛 TimeoutCancellationException（也是 CancellationException）；
                // 须映射为 Error，否则 launchRequest 无 Toast / awaitSuccess 无结果。
                if (throwable is CancellationException
                    && throwable !is TimeoutCancellationException
                ) {
                    throw throwable
                }
                sessionHolder[0]?.error(throwable)
                emit(RequestResult.Error(AppError.from(throwable)))
            }
            .flowOn(Dispatchers.IO)
    }

    /**
     * @param timeoutSeconds 协程层超时（秒）；`<=0` 表示不额外限制。默认 15。
     * @param throwOnEmptyList 结果为 empty List 时是否抛 NOT_FOUND
     * @param block 实际 suspend Dao 调用
     */
    override fun <R> execute(
        timeoutSeconds: Long,
        throwOnEmptyList: Boolean,
        block: suspend () -> R
    ): Flow<RequestResult<R>> =
        executeInternal(timeoutSeconds, throwOnEmptyList, "-", "EXECUTE", null, block)
}
