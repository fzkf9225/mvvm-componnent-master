package io.coderf.arklab.base.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Demo：通过 [Interceptor] + [io.coderf.arklab.common.api.ApiRetrofit.Builder.addInterceptor]
 * 挂载业务验签的示例。
 *
 * <p>框架不内置签名算法；真实项目在此读取请求体并计算签名后写入请求头。
 * 本类仅模拟能力挂载点，写入占位头，非真实验签。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/8 15:45
 */
class MockRequestSignInterceptor(
    private val appId: String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val timestamp = System.currentTimeMillis().toString()
        // TODO: 业务侧在此替换为真实签名（如 body + timestamp + secret）
        val mockSign = "mock-sign"
        val request = chain.request().newBuilder()
            .header(HEADER_APP_ID, appId)
            .header(HEADER_TIMESTAMP, timestamp)
            .header(HEADER_SIGN, mockSign)
            .build()
        return chain.proceed(request)
    }

    companion object {
        const val HEADER_APP_ID: String = "o-appId"
        const val HEADER_TIMESTAMP: String = "o-timestamp"
        const val HEADER_SIGN: String = "o-sign"
    }
}
