package io.coderf.arklab.gnss.utils

import android.app.Application
import io.coderf.arklab.log.ArkLog
import io.coderf.arklab.log.FileLogLevel

/**
 * GPS 模块 debug 开关（控制台）。本地落盘请优先使用 [ArkLog.startFileLog]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:18
 */
object DebugUtil {

    @JvmField
    var enableDebug: Boolean = false

    private var application: Application? = null

    /**
     * 开启 debug 日志，默认不写本地文件（NONE）
     */
    @JvmStatic
    fun enableDebug(application: Application, enableDebug: Boolean) {
        enableDebug(application, enableDebug, FileLogLevel.NONE)
    }

    /**
     * @param application  Application
     * @param enableDebug  是否开启 GPS 模块控制台 debug
     * @param fileLogLevel 若非 NONE，则触发进程级本地落盘（由 core-log 统一管理）
     */
    @JvmStatic
    fun enableDebug(application: Application, enableDebug: Boolean, fileLogLevel: FileLogLevel) {
        DebugUtil.application = application
        DebugUtil.enableDebug = enableDebug
        ArkLog.gnss().isEnableDebug = enableDebug
        if (application != null && fileLogLevel != FileLogLevel.NONE) {
            ArkLog.startFileLog(application, fileLogLevel)
        }
    }

    @JvmStatic
    fun isEnableDebug(): Boolean = ArkLog.gnss().isEnableDebug

    @JvmStatic
    fun getApplication(): Application? = application
}