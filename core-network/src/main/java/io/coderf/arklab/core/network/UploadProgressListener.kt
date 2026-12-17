package io.coderf.arklab.core.network

/**
 * 请求体写出进度（挂在 [okhttp3.Request.tag] 上，由 [io.coderf.arklab.core.network.processor.ProgressRequestProcessor] 包装 body）。
 *
 * OSS 直传不走 OkHttp，不适用本监听。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 13:40
 */
fun interface UploadProgressListener {

    /**
     * @param bytesWritten 已写出字节
     * @param contentLength 总长度；未知时为 -1
     */
    fun onProgress(bytesWritten: Long, contentLength: Long)
}
