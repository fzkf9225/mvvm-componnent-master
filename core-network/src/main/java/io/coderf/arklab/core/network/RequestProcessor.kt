package io.coderf.arklab.core.network

import okhttp3.Request

/**
 * 应用层请求改写钩子（在内置头合并之后、`addInterceptor` 之前执行）。
 *
 * 通过 [io.coderf.arklab.core.network.api.ApiRetrofit.Builder.addRequestProcessor] 挂载；
 * 框架合成单个 OkHttp Interceptor 按添加顺序调用本接口。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 13:30
 */
fun interface RequestProcessor {

    /**
     * 在 [okhttp3.Interceptor.Chain.proceed] 前改写 [request]，返回最终 Request。
     */
    fun process(request: Request): Request
}
