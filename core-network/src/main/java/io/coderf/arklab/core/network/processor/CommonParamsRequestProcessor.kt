package io.coderf.arklab.core.network.processor

import io.coderf.arklab.core.network.RequestProcessor
import okhttp3.HttpUrl
import okhttp3.Request

/**
 * 注入公共头或 query；参数由业务 [headers] / [query] 供应商提供（可每次动态计算）。
 *
 * 已存在的同名头 / query 不覆盖。
 *
 * @param headers 返回要补充的请求头；null / 空则跳过
 * @param query 返回要补充的 query；null / 空则跳过
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 13:30
 */
class CommonParamsRequestProcessor(
    private val headers: () -> Map<String, String>? = { null },
    private val query: () -> Map<String, String>? = { null }
) : RequestProcessor {

    constructor(headers: Map<String, String>?, query: Map<String, String>? = null) : this(
        headers = { headers },
        query = { query }
    )

    override fun process(request: Request): Request {
        var builder = request.newBuilder()
        var changed = false

        headers()?.forEach { (key, value) ->
            if (key.isBlank() || request.header(key) != null) return@forEach
            builder = builder.header(key, value)
            changed = true
        }

        val q = query()
        if (!q.isNullOrEmpty()) {
            val url = mergeQuery(request.url, q)
            if (url != request.url) {
                builder = builder.url(url)
                changed = true
            }
        }

        return if (changed) builder.build() else request
    }

    private fun mergeQuery(url: HttpUrl, params: Map<String, String>): HttpUrl {
        val ub = url.newBuilder()
        params.forEach { (key, value) ->
            if (key.isBlank()) return@forEach
            if (url.queryParameter(key) != null) return@forEach
            ub.addQueryParameter(key, value)
        }
        return ub.build()
    }
}
