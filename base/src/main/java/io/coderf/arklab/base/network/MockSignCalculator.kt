package io.coderf.arklab.base.network

import io.coderf.arklab.core.network.processor.SignCalculator
import okhttp3.Request

/**
 * Demo：业务验签占位，挂 [io.coderf.arklab.core.network.processor.SignRequestProcessor]。
 *
 * 框架不内置签名算法；真实项目在此读 body 并算签。本类只写占位头。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 13:30
 */
class MockSignCalculator(
    private val appId: String
) : SignCalculator {

    override fun sign(request: Request): Map<String, String> {
        val timestamp = System.currentTimeMillis().toString()
        // TODO: 业务侧替换为真实签名（如 body + timestamp + secret）
        return mapOf(
            HEADER_APP_ID to appId,
            HEADER_TIMESTAMP to timestamp,
            HEADER_SIGN to "mock-sign"
        )
    }

    companion object {
        const val HEADER_APP_ID: String = "o-appId"
        const val HEADER_TIMESTAMP: String = "o-timestamp"
        const val HEADER_SIGN: String = "o-sign"
    }
}
