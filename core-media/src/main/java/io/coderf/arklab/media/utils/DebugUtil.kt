package io.coderf.arklab.media.utils

import android.app.Application
import io.coderf.arklab.log.ArkLog
import io.coderf.arklab.log.FileLogLevel

/**
 * Media 模块 debug 开关（控制台）。本地落盘请优先使用 [ArkLog.startFileLog]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/1
 */
object DebugUtil {

    /** 是否开启 Media 模块控制台 debug（Java 侧字段名保持 enableDebug） */
    @JvmField
    var enableDebug: Boolean = false

    private var applicationRef: Application? = null

    /**
     * 开启 debug 日志，默认不写本地文件（NONE）
     */
    @JvmStatic
    @JvmName("enableDebug")
    fun enableDebugDefault(application: Application?, enable: Boolean) {
        enableDebugWithLevel(application, enable, FileLogLevel.NONE)
    }

    /**
     * @param application Application
     * @param enable 是否开启 Media 模块控制台 debug
     * @param fileLogLevel 若非 NONE，则触发进程级本地落盘（由 core-log 统一管理）
     */
    @JvmStatic
    @JvmName("enableDebug")
    fun enableDebugWithLevel(
        application: Application?,
        enable: Boolean,
        fileLogLevel: FileLogLevel?,
    ) {
        applicationRef = application
        enableDebug = enable
        ArkLog.media().isEnableDebug = enable
        if (application != null && fileLogLevel != null && fileLogLevel != FileLogLevel.NONE) {
            ArkLog.startFileLog(application, fileLogLevel)
        }
    }

    @JvmStatic
    fun isEnableDebug(): Boolean = ArkLog.media().isEnableDebug

    @JvmStatic
    fun getApplication(): Application? = applicationRef
}
