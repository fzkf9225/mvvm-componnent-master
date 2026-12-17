package io.coderf.arklab.core.network.processor

import io.coderf.arklab.core.network.RequestProcessor
import okhttp3.Request

/**
 * 验签挂载点：框架不算签，由业务 [SignCalculator] 根据请求计算要写入的头。
 *
 * @param calculator 业务签名实现
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 13:30
 */
class SignRequestProcessor(
    private val calculator: SignCalculator
) : RequestProcessor {

    override fun process(request: Request): Request {
        val signedHeaders = calculator.sign(request) ?: return request
        if (signedHeaders.isEmpty()) return request
        val builder = request.newBuilder()
        signedHeaders.forEach { (key, value) ->
            if (key.isNotBlank() && value.isNotBlank()) {
                builder.header(key, value)
            }
        }
        return builder.build()
    }
}

/**
 * 业务签名计算器；返回要写入（或覆盖）的请求头。
 */
fun interface SignCalculator {
    /**
     * @param request 当前请求（已含内置头 / HeaderProvider / Token）
     * @return 签名相关头；null 或空表示不改写
     */
    fun sign(request: Request): Map<String, String>?
}
