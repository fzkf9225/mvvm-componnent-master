package io.coderf.arklab.core.network.processor

import io.coderf.arklab.core.network.RequestProcessor
import io.coderf.arklab.core.network.UploadProgressListener
import io.coderf.arklab.core.network.upload.CountingRequestBody
import okhttp3.Request

/**
 * 若 Request 带有 [io.coderf.arklab.core.network.UploadProgressListener] tag 且 body 尚未包装，则用 [CountingRequestBody] 包装。
 *
 * 建议在 Builder 上挂一次；与 MultipartUploader 二选一包装，避免双重回调。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 13:40
 */
class ProgressRequestProcessor : RequestProcessor {

    override fun process(request: Request): Request {
        val listener = request.tag(UploadProgressListener::class.java) ?: return request
        val body = request.body ?: return request
        if (body is CountingRequestBody) {
            return request
        }
        val counting = CountingRequestBody(body) { written, total ->
            listener.onProgress(written, total)
        }
        return request.newBuilder().method(request.method, counting).build()
    }
}
