package io.coderf.arklab.core.network.upload

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.Buffer
import okio.BufferedSink
import okio.ForwardingSink
import okio.Sink
import okio.buffer

/**
 * 带字节进度的 RequestBody 包装（上传数据面专用）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 10:08
 */
class CountingRequestBody(
    private val delegate: RequestBody,
    private val onProgress: (bytesWritten: Long, contentLength: Long) -> Unit
) : RequestBody() {

    override fun contentType(): MediaType? = delegate.contentType()

    override fun contentLength(): Long = delegate.contentLength()

    override fun writeTo(sink: BufferedSink) {
        val countingSink = CountingSink(sink, contentLength())
        val buffered = countingSink.buffer()
        delegate.writeTo(buffered)
        buffered.flush()
    }

    private inner class CountingSink(
        sink: Sink,
        private val total: Long
    ) : ForwardingSink(sink) {
        private var bytesWritten = 0L

        override fun write(source: Buffer, byteCount: Long) {
            super.write(source, byteCount)
            bytesWritten += byteCount
            onProgress(bytesWritten, total)
        }
    }
}
