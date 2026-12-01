package io.coderf.arklab.media.utils

import io.coderf.arklab.log.ArkLog
import io.coderf.arklab.log.LogChannel

/**
 * Media 模块日志入口，委托 [ArkLog.media]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/1
 */
object LogUtil {

    private val LOG: LogChannel = ArkLog.media()

    @JvmStatic
    fun init() {
        // PrettyLogger 由宿主 ArkLog.init 统一初始化
    }

    @JvmStatic
    fun init(showThreadInfo: Boolean, methodCount: Int, methodOffset: Int, globalTag: String?) {
        ArkLog.initFormat(showThreadInfo, methodCount, methodOffset, globalTag)
    }

    @JvmStatic
    fun loggerV(tag: String?, str: String?) {
        LOG.loggerV(tag, str)
    }

    @JvmStatic
    fun v(tag: String?, str: String?) {
        LOG.v(tag, str)
    }

    @JvmStatic
    fun loggerD(tag: String?, str: String?) {
        LOG.loggerD(tag, str)
    }

    @JvmStatic
    fun d(tag: String?, str: String?) {
        LOG.d(tag, str)
    }

    @JvmStatic
    fun logger(tag: String?, str: String?) {
        LOG.logger(tag, str)
    }

    @JvmStatic
    fun show(tag: String?, str: String?) {
        LOG.show(tag, str)
    }

    @JvmStatic
    fun loggerI(tag: String?, str: String?) {
        LOG.loggerI(tag, str)
    }

    @JvmStatic
    fun i(tag: String?, str: String?) {
        LOG.i(tag, str)
    }

    @JvmStatic
    fun loggerW(tag: String?, msg: String?) {
        LOG.loggerW(tag, msg)
    }

    @JvmStatic
    fun w(tag: String?, msg: String?) {
        LOG.w(tag, msg)
    }

    @JvmStatic
    fun loggerW(tag: String?, msg: String?, throwable: Throwable?) {
        LOG.loggerW(tag, msg, throwable)
    }

    @JvmStatic
    fun w(tag: String?, msg: String?, throwable: Throwable?) {
        LOG.w(tag, msg, throwable)
    }

    @JvmStatic
    fun e(tag: String?, error: String?) {
        LOG.e(tag, error)
    }

    @JvmStatic
    fun loggerE(tag: String?, error: String?) {
        LOG.loggerE(tag, error)
    }

    @JvmStatic
    fun e(exception: Throwable?) {
        LOG.e(exception)
    }

    @JvmStatic
    fun loggerE(tag: String?, msg: String?, throwable: Throwable?) {
        LOG.loggerE(tag, msg, throwable)
    }

    @JvmStatic
    fun e(tag: String?, msg: String?, throwable: Throwable?) {
        LOG.e(tag, msg, throwable)
    }

    @JvmStatic
    fun json(json: String?) {
        LOG.json(json)
    }

    @JvmStatic
    fun json(tag: String?, json: String?) {
        LOG.json(tag, json)
    }

    @JvmStatic
    fun xml(xml: String?) {
        LOG.xml(xml)
    }

    @JvmStatic
    fun xml(tag: String?, xml: String?) {
        LOG.xml(tag, xml)
    }
}
