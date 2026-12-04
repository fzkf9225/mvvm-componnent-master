package io.coderf.arklab.log

import android.content.Context
import com.orhanobut.logger.AndroidLogAdapter
import com.orhanobut.logger.Logger
import com.orhanobut.logger.PrettyFormatStrategy
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * 统一日志入口：管理 PrettyLogger 初始化与本地文件读写配置；
 * 各模块通过 [channel] 获取独立开关的 [LogChannel]。
 *
 * ```
 * // Application.onCreate
 * ArkLog.init(this, LogConfig.builder()
 *         .globalTag("ArkLab_Log")
 *         .fileLogLevel(if (BuildConfig.DEBUG) FileLogLevel.DEBUG else FileLogLevel.NONE)
 *         .build())
 *
 * // 各模块只开自己的控制台开关
 * ArkLog.channel("base").isEnableDebug = true
 * ArkLog.channel("mqtt").isEnableDebug = true
 * ArkLog.channel("gnss").isEnableDebug = true
 * ArkLog.channel("media").isEnableDebug = true
 * ```
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/8/21 8:52
 * @updated 2026/12/4
 */
object ArkLog {
    /** core-base 通道 id */
    const val MODULE_BASE: String = "base"

    /** core-mqtt 通道 id */
    const val MODULE_MQTT: String = "mqtt"

    /** core-ws 通道 id */
    const val MODULE_WS: String = "ws"

    /** core-gnss 通道 id */
    const val MODULE_GNSS: String = "gnss"

    /** core-media 通道 id */
    const val MODULE_MEDIA: String = "media"

    /** core-speak 通道 id */
    const val MODULE_SPEAK: String = "speak"

    /** 模块日志通道缓存（key 为 moduleId），同一模块全局单例 */
    private val CHANNELS = ConcurrentHashMap<String, LogChannel>()

    /** PrettyLogger 初始化锁（重建 adapter 时同步） */
    private val LOGGER_LOCK = Any()

    /** PrettyLogger 是否已初始化 */
    @Volatile
    private var loggerReady: Boolean = false

    /** 当前全局日志配置 */
    @Volatile
    private var config: LogConfig = LogConfig.builder().build()

    /** 应用 Context（Application） */
    @Volatile
    private var appContext: Context? = null

    /** 当前进程级落盘层级 */
    @Volatile
    private var currentFileLogLevel: FileLogLevel = FileLogLevel.NONE

    /**
     * 使用默认配置初始化（不写本地文件）。
     *
     * @param context Application 或任意 Context
     */
    @JvmStatic
    fun init(context: Context) {
        init(context, LogConfig.builder().build())
    }

    /**
     * 初始化 PrettyLogger 格式；若配置了非 [FileLogLevel.NONE] 则自动开启落盘。
     *
     * @param context Application 或任意 Context
     * @param logConfig 格式与落盘配置
     */
    @JvmStatic
    fun init(context: Context, logConfig: LogConfig) {
        appContext = context.applicationContext
        config = logConfig
        setupLogger(logConfig)
        if (logConfig.fileLogLevel != FileLogLevel.NONE) {
            startFileLog(appContext!!, logConfig.fileLogLevel)
        }
    }

    /**
     * 仅刷新 PrettyLogger 格式（不改动文件日志）。
     *
     * @param showThreadInfo 是否显示线程信息
     * @param methodCount 堆栈方法层数
     * @param methodOffset 跳过封装层数
     * @param globalTag 全局默认 tag
     */
    @JvmStatic
    fun initFormat(
        showThreadInfo: Boolean,
        methodCount: Int,
        methodOffset: Int,
        globalTag: String?,
    ) {
        val next = LogConfig.builder()
            .showThreadInfo(showThreadInfo)
            .methodCount(methodCount)
            .methodOffset(methodOffset)
            .globalTag(globalTag)
            .fileLogLevel(currentFileLogLevel)
            .fileNamePrefix(config.fileNamePrefix)
            .fileDirName(config.fileDirName)
            .build()
        config = next
        setupLogger(next)
    }

    /**
     * 获取（或创建）模块日志通道。同一 moduleId 返回同一实例。
     *
     * @param moduleId 模块唯一 id，如 [MODULE_GNSS]
     * @return 模块通道
     */
    @JvmStatic
    fun channel(moduleId: String): LogChannel = channel(moduleId, config.globalTag)

    /**
     * 获取模块通道，并指定该通道缺省 tag。
     *
     * 同一 `moduleId` 全局单例：`defaultTag` **仅在首次创建时生效**，
     * 后续再传不同 tag 不会覆盖已有通道。
     *
     * @param moduleId 模块唯一 id
     * @param defaultTag 缺省 tag，为空则用全局 tag
     * @return 模块通道
     */
    @JvmStatic
    fun channel(moduleId: String, defaultTag: String?): LogChannel {
        require(!moduleId.isBlank()) { "ArkLog.channel moduleId must not be null or blank" }
        val id = moduleId.trim()
        val tag = if (defaultTag.isNullOrBlank()) config.globalTag else defaultTag.trim()
        return CHANNELS.computeIfAbsent(id) { key -> LogChannel(key, tag) }
    }

    /** @return core-base 通道 */
    @JvmStatic
    fun base(): LogChannel = channel(MODULE_BASE, "ArkLab")

    /** @return core-mqtt 通道 */
    @JvmStatic
    fun mqtt(): LogChannel = channel(MODULE_MQTT, "ArkLab-Mqtt")

    /** @return core-ws 通道 */
    @JvmStatic
    fun ws(): LogChannel = channel(MODULE_WS, "ArkLab-Ws")

    /** @return core-gnss 通道 */
    @JvmStatic
    fun gnss(): LogChannel = channel(MODULE_GNSS, "ArkLab-GNSS")

    /** @return core-media 通道 */
    @JvmStatic
    fun media(): LogChannel = channel(MODULE_MEDIA, "ArkLab-Media")

    /**
     * 开启（或切换）进程级本地日志读写。多个模块请勿各自再起 Logcat 进程，统一走此方法。
     *
     * @param context Application 或任意 Context
     * @param level 落盘层级；[FileLogLevel.NONE] 表示关闭
     */
    @JvmStatic
    fun startFileLog(context: Context, level: FileLogLevel) {
        if (level == FileLogLevel.NONE) {
            stopFileLog()
            return
        }
        val ctx = context.applicationContext
        appContext = ctx
        currentFileLogLevel = level
        val helper = LogcatHelper.getInstance(ctx)
        helper.configure(ctx, config.fileDirName, config.fileNamePrefix)
        helper.stop()
        helper.start(level)
    }

    /**
     * 按当前 [LogConfig] 中的 fileLogLevel 开启；若为 NONE 则关闭。
     *
     * @param context Application 或任意 Context
     */
    @JvmStatic
    fun applyFileLogFromConfig(context: Context) {
        startFileLog(context, config.fileLogLevel)
    }

    /** 停止进程级本地落盘。 */
    @JvmStatic
    fun stopFileLog() {
        currentFileLogLevel = FileLogLevel.NONE
        appContext?.let { LogcatHelper.getInstance(it).stop() }
    }

    /**
     * 当前本地日志目录（按 [LogConfig] 的 fileDirName 解析）。
     *
     * 优先 `externalCacheDir/{fileDirName}`；无外置缓存时回落
     * `cacheDir/{fileDirName}`。尚未 [init] 时返回 `null`。
     *
     * @return 日志目录；未初始化时为 `null`
     */
    @JvmStatic
    fun getLogDir(): File? {
        val ctx = appContext ?: return null
        val helper = LogcatHelper.getInstance(ctx)
        helper.configure(ctx, config.fileDirName, config.fileNamePrefix)
        return helper.getLogDir()
    }

    /** @return 当前落盘层级 */
    @JvmStatic
    fun getFileLogLevel(): FileLogLevel = currentFileLogLevel

    /** @return 当前全局配置 */
    @JvmStatic
    fun getConfig(): LogConfig = config

    /** @return PrettyLogger 是否已初始化 */
    @JvmStatic
    fun isLoggerReady(): Boolean = loggerReady

    /** 若尚未初始化则用当前配置懒加载 PrettyLogger。 */
    @JvmStatic
    internal fun ensureLoggerReady() {
        if (!loggerReady) {
            setupLogger(config)
        }
    }

    /** 按配置重建 PrettyLogger 适配器（加锁保证幂等安全）。 */
    private fun setupLogger(logConfig: LogConfig) {
        synchronized(LOGGER_LOCK) {
            Logger.clearLogAdapters()
            val formatStrategy = PrettyFormatStrategy.newBuilder()
                .showThreadInfo(logConfig.isShowThreadInfo)
                .methodCount(logConfig.methodCount)
                .methodOffset(logConfig.methodOffset)
                .tag(logConfig.globalTag)
                .build()
            Logger.addLogAdapter(object : AndroidLogAdapter(formatStrategy) {
                override fun isLoggable(priority: Int, tag: String?): Boolean {
                    // 通道层已按模块开关拦截；此处放行，避免多模块互相清掉 adapter
                    return true
                }
            })
            loggerReady = true
        }
    }
}
