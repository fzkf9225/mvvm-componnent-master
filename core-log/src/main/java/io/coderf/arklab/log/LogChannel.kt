package io.coderf.arklab.log

import android.util.Log
import com.orhanobut.logger.Logger

/**
 * 模块级日志通道：各自只管理自己的 debug 开关；WARN/ERROR 始终输出。
 *
 * 通过 [ArkLog.channel] 获取，同一 `moduleId` 全局单例。
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/8/21 8:53
 * @updated 2026/12/4
 */
class LogChannel internal constructor(
    /** 模块唯一 id */
    val moduleId: String,
    /** 缺省 tag（业务 tag 为空时使用） */
    private val defaultTag: String,
) {
    /**
     * 控制台 V/D/I 开关（W/E 不受影响）。
     * Java：`isEnableDebug()` / `setEnableDebug(boolean)`。
     */
    @Volatile
    var isEnableDebug: Boolean = false

    // ==================== Verbose ====================

    /**
     * PrettyLogger Verbose；debug 开关关闭时忽略。
     *
     * @param tag 业务 tag，空则用缺省 tag
     * @param str 内容
     */
    fun loggerV(tag: String?, str: String?) {
        if (!isEnableDebug) return
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).v(resolveMsg(str))
    }

    /**
     * 系统 Log.v；debug 开关关闭时忽略。
     *
     * @param tag 业务 tag
     * @param str 内容
     */
    fun v(tag: String?, str: String?) {
        if (!isEnableDebug) return
        Log.v(resolveTag(tag), resolveMsg(str))
    }

    // ==================== Debug ====================

    /**
     * PrettyLogger Debug；debug 开关关闭时忽略。
     *
     * @param tag 业务 tag
     * @param str 内容
     */
    fun loggerD(tag: String?, str: String?) {
        if (!isEnableDebug) return
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).d(resolveMsg(str))
    }

    /**
     * 系统 Log.d；debug 开关关闭时忽略。
     *
     * @param tag 业务 tag
     * @param str 内容
     */
    fun d(tag: String?, str: String?) {
        if (!isEnableDebug) return
        Log.d(resolveTag(tag), resolveMsg(str))
    }

    /**
     * PrettyLogger Debug。
     *
     * @param tag 业务 tag
     * @param str 内容
     */
    fun logger(tag: String?, str: String?) {
        if (!isEnableDebug) return
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).d(resolveMsg(str))
    }

    /**
     * 系统 Log.d。
     *
     * @param tag 业务 tag
     * @param str 内容
     */
    fun show(tag: String?, str: String?) {
        if (!isEnableDebug) return
        Log.d(resolveTag(tag), resolveMsg(str))
    }

    // ==================== Info ====================

    /**
     * PrettyLogger Info；debug 开关关闭时忽略。
     *
     * @param tag 业务 tag
     * @param str 内容
     */
    fun loggerI(tag: String?, str: String?) {
        if (!isEnableDebug) return
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).i(resolveMsg(str))
    }

    /**
     * 系统 Log.i；debug 开关关闭时忽略。
     *
     * @param tag 业务 tag
     * @param str 内容
     */
    fun i(tag: String?, str: String?) {
        if (!isEnableDebug) return
        Log.i(resolveTag(tag), resolveMsg(str))
    }

    // ==================== Warn（始终记录） ====================

    /**
     * PrettyLogger Warn；始终记录，不受 debug 开关影响。
     *
     * @param tag 业务 tag
     * @param msg 内容
     */
    fun loggerW(tag: String?, msg: String?) {
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).w(resolveMsg(msg))
    }

    /**
     * 系统 Log.w；始终记录。
     *
     * @param tag 业务 tag
     * @param msg 内容
     */
    fun w(tag: String?, msg: String?) {
        Log.w(resolveTag(tag), resolveMsg(msg))
    }

    /**
     * PrettyLogger Warn（带异常）；始终记录。
     *
     * @param tag 业务 tag
     * @param msg 内容
     * @param throwable 异常
     */
    fun loggerW(tag: String?, msg: String?, throwable: Throwable?) {
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).w(resolveMsg(msg), throwable)
    }

    /**
     * 系统 Log.w（带异常）；始终记录。
     *
     * @param tag 业务 tag
     * @param msg 内容
     * @param throwable 异常
     */
    fun w(tag: String?, msg: String?, throwable: Throwable?) {
        Log.w(resolveTag(tag), resolveMsg(msg), throwable)
    }

    // ==================== Error（始终记录） ====================

    /**
     * 系统 Log.e；始终记录。
     *
     * @param tag 业务 tag
     * @param error 内容
     */
    fun e(tag: String?, error: String?) {
        Log.e(resolveTag(tag), resolveMsg(error))
    }

    /**
     * PrettyLogger Error；始终记录。
     *
     * @param tag 业务 tag
     * @param error 内容
     */
    fun loggerE(tag: String?, error: String?) {
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).e(resolveMsg(error))
    }

    /**
     * PrettyLogger Error（仅异常）；始终记录。
     *
     * @param exception 异常，为 null 则忽略
     */
    fun e(exception: Throwable?) {
        if (exception == null) return
        ArkLog.ensureLoggerReady()
        Logger.e(exception, resolveMsg(exception.message))
    }

    /**
     * PrettyLogger Error（带异常）；始终记录。
     *
     * @param tag 业务 tag
     * @param msg 内容
     * @param throwable 异常
     */
    fun loggerE(tag: String?, msg: String?, throwable: Throwable?) {
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).e(throwable, resolveMsg(msg))
    }

    /**
     * 系统 Log.e（带异常）；始终记录。
     *
     * @param tag 业务 tag
     * @param msg 内容
     * @param throwable 异常
     */
    fun e(tag: String?, msg: String?, throwable: Throwable?) {
        Log.e(resolveTag(tag), resolveMsg(msg), throwable)
    }

    // ==================== JSON / XML ====================

    /**
     * PrettyLogger JSON 格式化；debug 开关关闭时忽略。
     *
     * @param json JSON 字符串
     */
    fun json(json: String?) {
        if (!isEnableDebug || json == null) return
        ArkLog.ensureLoggerReady()
        Logger.json(json)
    }

    /**
     * PrettyLogger JSON 格式化（带 tag）；debug 开关关闭时忽略。
     *
     * @param tag 业务 tag
     * @param json JSON 字符串
     */
    fun json(tag: String?, json: String?) {
        if (!isEnableDebug || json == null) return
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).json(json)
    }

    /**
     * PrettyLogger XML 格式化；debug 开关关闭时忽略。
     *
     * @param xml XML 字符串
     */
    fun xml(xml: String?) {
        if (!isEnableDebug || xml == null) return
        ArkLog.ensureLoggerReady()
        Logger.xml(xml)
    }

    /**
     * PrettyLogger XML 格式化（带 tag）；debug 开关关闭时忽略。
     *
     * @param tag 业务 tag
     * @param xml XML 字符串
     */
    fun xml(tag: String?, xml: String?) {
        if (!isEnableDebug || xml == null) return
        ArkLog.ensureLoggerReady()
        Logger.t(resolveTag(tag)).xml(xml)
    }

    /**
     * @param tag 自定义 tag，空则返回缺省 tag
     * @return 实际使用的 tag
     */
    private fun resolveTag(tag: String?): String {
        return if (!tag.isNullOrBlank()) tag else defaultTag
    }

    companion object {
        /**
         * 系统 [Log] 对 null msg 会 NPE；统一成空串。
         *
         * @param msg 原始内容
         * @return 非 null 内容
         */
        private fun resolveMsg(msg: String?): String = msg ?: ""
    }
}
