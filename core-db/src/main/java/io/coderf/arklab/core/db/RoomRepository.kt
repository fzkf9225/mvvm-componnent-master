package io.coderf.arklab.core.db

import io.coderf.arklab.core.bean.RequestResult
import kotlinx.coroutines.flow.Flow

/**
 * 新版 Room 协程 Repository 契约：统一 [execute] 入口，返回 [Flow]&lt;[RequestResult]&gt;。
 *
 * 对齐网络层 [io.coderf.arklab.core.network.NetworkRepository]：仓库**无 UI**；
 * Loading / 错误由 ViewModel `launchRequest` + `collectSuccess` / `awaitSuccess` 处理。
 * 业务块内使用 Dao 的 Room 原生 suspend。
 *
 * Rx 栈仍使用 [io.coderf.arklab.common.bean.RoomRequestOptions]，与本接口无关。
 *
 * @author fz
 * @version 2.1
 * @since 1.0
 * @updated 2026/12/9
 */
interface RoomRepository {
    /**
     * 执行一次本地数据库操作。
     *
     * @param timeoutSeconds 协程层超时（秒）；`<=0` 表示不额外限制。默认 15。
     * @param throwOnEmptyList 结果为 empty List 时是否抛 [io.coderf.arklab.common.base.BaseException.ErrorType.NOT_FOUND]
     * @param block 挂起代码块，通常直接调用 `dao.xxxSuspend`
     */
    fun <R> execute(
        timeoutSeconds: Long = 15L,
        throwOnEmptyList: Boolean = false,
        block: suspend () -> R
    ): Flow<RequestResult<R>>
}
