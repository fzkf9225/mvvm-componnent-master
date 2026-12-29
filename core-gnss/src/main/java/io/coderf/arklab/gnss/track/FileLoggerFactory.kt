package io.coderf.arklab.gnss.track

import android.location.Location
import io.coderf.arklab.core.utils.CoreExecutors
import io.coderf.arklab.gnss.service.GpsService
import io.coderf.arklab.gnss.utils.LogUtil

/**
 * 轨迹文件记录器。每个 [io.coderf.arklab.gnss.service.GnssEngine] 持有一个实例，会话隔离。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/1 10:24
 * @updated 2026/12/29 10:50
 */
class FileLoggerFactory {

    /** 当前会话的记录器；[close] 后为 null。 */
    private var currentLogger: IFileLogger? = null

    /** 当前记录类型 csv / gpx。 */
    private var currentLogType: String? = null

    /** 按类型初始化；文件名由记录器自行生成。 */
    fun init(type: String) {
        init(type, "")
    }

    /**
     * 按类型与文件名初始化记录器。
     *
     * @param type csv 或 gpx
     * @param customFileName 目标文件名，空则由记录器按时间生成
     */
    fun init(type: String, customFileName: String) {
        close()
        currentLogType = type
        when {
            TYPE_CSV.equals(type, ignoreCase = true) -> {
                currentLogger = CsvFileLogger().also { it.startNewLog(customFileName) }
            }
            TYPE_GPX.equals(type, ignoreCase = true) -> {
                currentLogger = GpxFileLogger().also { it.startNewLog(customFileName) }
            }
            else -> {
                LogUtil.logger(GpsService.TAG, "Unknown log type: $type, using CSV")
                currentLogger = CsvFileLogger().also { it.startNewLog(customFileName) }
                currentLogType = TYPE_CSV
            }
        }
    }

    /** 异步写入一个已接受点。 */
    fun write(loc: Location) {
        val logger = currentLogger
        if (logger == null) {
            LogUtil.logger(GpsService.TAG, "Logger not initialized, call init() first")
            return
        }
        CoreExecutors.serial().execute { logger.write(loc) }
    }

    /** 写入标注。 */
    fun annotate(description: String, loc: Location) {
        val logger = currentLogger
        if (logger == null) {
            LogUtil.logger(GpsService.TAG, "Logger not initialized")
            return
        }
        logger.annotate(description, loc)
    }

    /** 关闭当前记录器。 */
    fun close() {
        currentLogger?.close()
        currentLogger = null
        currentLogType = null
        LogUtil.logger(GpsService.TAG, "FileLogger closed")
    }

    /** 当前记录器；未 init 为 null。 */
    fun getCurrentLogger(): IFileLogger? = currentLogger

    /** 当前记录类型；未 init 为 null。 */
    fun getCurrentLogType(): String? = currentLogType

    /** 是否已初始化记录器。 */
    fun isInitialized(): Boolean = currentLogger != null

    companion object {
        /** CSV 轨迹类型。 */
        const val TYPE_CSV: String = "csv"

        /** GPX 轨迹类型。 */
        const val TYPE_GPX: String = "gpx"
    }
}
