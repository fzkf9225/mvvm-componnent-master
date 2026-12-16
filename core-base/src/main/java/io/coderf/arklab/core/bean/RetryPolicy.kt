package io.coderf.arklab.core.bean

/**
 *
 * 重试策略（仅用于瞬时网络失败的通用退避；业务 BaseException 不会走本策略）。
 * 配置入口： [io.coderf.arklab.core.network.BaseNetworkRepository] 。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/16 10:34
 */
data class RetryPolicy(
    /** 最大重试次数（不含首次请求）；0 表示不重试。 */
    val maxRetries: Long = 2,
    /** 首次重试前的等待时间（毫秒）。 */
    val initialDelayMs: Long = 500,
    /** 单次退避上限（毫秒），避免指数增长过大。 */
    val maxDelayMs: Long = 5_000,
    /** 指数退避倍率：下次 delay ≈ min(上次 delay × factor, maxDelayMs)。 */
    val factor: Double = 2.0
) {
    companion object {
        /** 读请求瞬时失败退避（默认）。 */
        @JvmField
        val Default = RetryPolicy()

        /** 不重试：写操作（POST/PUT/PATCH/DELETE）或失败即停场景。 */
        @JvmField
        val None = RetryPolicy(maxRetries = 0)

        /** 写请求别名，等同 [None]。 */
        @JvmField
        val Write = None
    }
}
