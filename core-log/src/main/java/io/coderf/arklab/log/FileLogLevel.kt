package io.coderf.arklab.log

/**
 * 本地日志读写层级（进程级，由 [ArkLog] 统一管理）。
 *
 * - [NONE]：不读写本地日志
 * - [DEBUG]：D / I / W / E（不含 V；控制台 `loggerV` 不会进文件）
 * - [TEST]：I / W / E
 * - [RELEASE]：W / E
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/8/21 8:53
 * @updated 2026/12/4
 */
enum class FileLogLevel {
    /** 不读写本地日志 */
    NONE,

    /** 调试：D / I / W / E（不含 V） */
    DEBUG,

    /** 测试：I / W / E */
    TEST,

    /** 发布：W / E */
    RELEASE;

    /**
     * 当前层级是否允许写入该 logcat 级别字符。
     *
     * @param level logcat 级别，如 `D`/`I`/`W`/`E`
     * @return 是否允许落盘
     */
    fun allows(level: String?): Boolean {
        if (level == null) {
            return false
        }
        return when (this) {
            DEBUG -> level == "D" || level == "I" || level == "W" || level == "E"
            TEST -> level == "I" || level == "W" || level == "E"
            RELEASE -> level == "W" || level == "E"
            else -> false
        }
    }
}
