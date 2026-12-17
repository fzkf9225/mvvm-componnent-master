package io.coderf.arklab.core.bean

import io.coderf.arklab.core.request.AppError

/**
 * 统一请求结果（网络 / Room 协程栈共用）。
 *
 * ViewModel 消费 Success / Error；上传等可额外发射 [Progress]（不结束请求）。
 * [io.coderf.arklab.core.request.RequestSession.awaitSuccess] 忽略 Progress。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/8/27 15:07
 * @updated 2026/12/17
 */
sealed class RequestResult<out T> {
    data class Success<T>(val data: T) : RequestResult<T>()
    data class Error(val error: AppError) : RequestResult<Nothing>()

    /**
     * 传输进度；可多次发射；不结束请求。
     *
     * @param percent 0–100；contentLength 未知时可能长期为 0
     * @param index 批量当前项下标（从 0）；全部完成时框架补发一次 index == total、percent == 100 的终态进度
     * @param total 批量总项数；单文件为 1
     */
    data class Progress(
        val percent: Int,
        val bytesWritten: Long = 0L,
        val contentLength: Long = -1L,
        val index: Int = 0,
        val total: Int = 1
    ) : RequestResult<Nothing>()

    val isSuccess: Boolean get() = this is Success
    val isError: Boolean get() = this is Error
    val isProgress: Boolean get() = this is Progress

    fun getOrNull(): T? = (this as? Success)?.data

    fun errorOrNull(): AppError? = (this as? Error)?.error

    inline fun onSuccess(block: (T) -> Unit): RequestResult<T> {
        if (this is Success) block(data)
        return this
    }

    inline fun onError(block: (AppError) -> Unit): RequestResult<T> {
        if (this is Error) block(error)
        return this
    }

    inline fun onProgress(block: (Progress) -> Unit): RequestResult<T> {
        if (this is Progress) block(this)
        return this
    }
}
