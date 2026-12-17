package io.coderf.arklab.core.network.processor

import io.coderf.arklab.core.network.RequestProcessor
import okhttp3.Request
import java.util.UUID

/**
 * 为每次请求写入 TraceId（默认头名 `X-Request-Id`）；请求已有该头时不覆盖。
 *
 * @param headerName 写入的请求头名
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 13:30
 */
class TraceIdRequestProcessor(
    private val headerName: String = DEFAULT_HEADER
) : RequestProcessor {

    override fun process(request: Request): Request {
        if (request.header(headerName) != null) {
            return request
        }
        return request.newBuilder()
            .header(headerName, UUID.randomUUID().toString())
            .build()
    }

    companion object {
        const val DEFAULT_HEADER: String = "X-Request-Id"
    }
}
