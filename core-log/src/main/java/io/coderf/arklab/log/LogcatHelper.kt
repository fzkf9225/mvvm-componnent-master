package io.coderf.arklab.log

import android.content.Context
import java.io.File

/**
 * 进程级 Logcat 落盘（单例）：管理目录配置与 [LogDumper] 生命周期。
 * 层级与目录由 [ArkLog] / [LogConfig] 统一配置。
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/8/21 8:53
 * @updated 2026/12/4
 */
internal class LogcatHelper private constructor(context: Context) {
    /** Logcat 文件目录绝对路径 */
    private var pathLogcat: String? = null

    /** 落盘文件名前缀 */
    private var fileNamePrefix: String = "log"

    /** 当前落盘线程（未启动为 null） */
    private var logDumper: LogDumper? = null

    /** 当前进程 PID（仅落盘本进程日志） */
    private val pid: Int = android.os.Process.myPid()

    /** 当前落盘层级 */
    private var fileLogLevel: FileLogLevel = FileLogLevel.DEBUG

    init {
        initPath(context, "log")
    }

    /**
     * 配置落盘目录与文件名前缀（需在 [start] 前调用）。
     *
     * @param context Application Context
     * @param dirName 相对 cache 根目录的子目录名
     * @param fileNamePrefix 文件名前缀，最终为 `prefix-yyyy-MM-dd.log`
     */
    fun configure(context: Context, dirName: String?, fileNamePrefix: String?) {
        initPath(context, dirName)
        if (!fileNamePrefix.isNullOrBlank()) {
            this.fileNamePrefix = fileNamePrefix.trim()
        }
    }

    /**
     * @param context Context
     * @param dirName 子目录名，空则用 `log`
     */
    private fun initPath(context: Context, dirName: String?) {
        val name = if (dirName.isNullOrBlank()) "log" else dirName.trim()
        // 无外置缓存时回落到内部 cache（与 CacheUtil 等模块习惯一致）
        val cacheRoot = context.externalCacheDir ?: context.cacheDir
        pathLogcat = cacheRoot.absolutePath + File.separator + name
        val file = File(pathLogcat!!)
        if (!file.exists()) {
            file.mkdirs()
        }
    }

    /**
     * 开始落盘；已在运行则忽略。
     *
     * @param level 落盘层级，`null`/[FileLogLevel.NONE] 直接返回
     */
    fun start(level: FileLogLevel?) {
        if (level == null || level == FileLogLevel.NONE) {
            return
        }
        fileLogLevel = level
        if (logDumper == null) {
            logDumper = LogDumper(
                pid = pid.toString(),
                dir = pathLogcat!!,
                fileLogLevel = fileLogLevel,
                fileNamePrefix = fileNamePrefix,
            ).also { it.start() }
        }
    }

    /** 停止落盘线程，并主动销毁 logcat 子进程。 */
    fun stop() {
        logDumper?.stopLogs()
        logDumper = null
    }

    /** @return 当前落盘层级 */
    fun getFileLogLevel(): FileLogLevel = fileLogLevel

    /**
     * @return 当前日志目录；路径尚未初始化时为 `null`
     */
    fun getLogDir(): File? {
        val path = pathLogcat
        if (path.isNullOrEmpty()) {
            return null
        }
        return File(path)
    }

    companion object {
        @Volatile
        private var INSTANCE: LogcatHelper? = null

        /**
         * @param context Application Context
         * @return 单例
         */
        @JvmStatic
        @Synchronized
        fun getInstance(context: Context): LogcatHelper {
            return INSTANCE ?: LogcatHelper(context.applicationContext).also { INSTANCE = it }
        }
    }
}
