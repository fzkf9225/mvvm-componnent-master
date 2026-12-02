package io.coderf.arklab.gnss.track

import android.location.Location
import io.coderf.arklab.core.utils.CoreExecutors
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.service.GpsService
import io.coderf.arklab.gnss.utils.LogUtil

/**
 * 文件记录器工厂，管理当前使用的记录器
 *
 * 使用方式：
 * 1. startLogging() 时调用 init(type) - 创建新文件
 * 2. 每次定位调用 write(loc) - 追加写入
 * 3. stopLogging() 时调用 close() - 关闭文件
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:17
 */
class FileLoggerFactory private constructor() {

    companion object {
        const val TYPE_CSV: String = "csv"

        const val TYPE_GPX: String = "gpx"

        private var currentLogger: IFileLogger? = null
        private var currentLogType: String? = null

        /**
         * 初始化日志记录器，使用配置中的文件名前缀
         * @param type 日志类型
         */
        @JvmStatic
        fun init(type: String) {
            val prefix = GpsSettingConfig.getInstance().effectiveFileNamePrefix
            init(type, prefix)
        }

        /**
         * 初始化日志记录器，并指定自定义文件名前缀
         * @param type 日志类型
         * @param customFileName 自定义的文件名
         */
        @JvmStatic
        fun init(type: String, customFileName: String) {
            close()
            currentLogType = type

            when {
                TYPE_CSV.equals(type, ignoreCase = true) -> {
                    currentLogger = CsvFileLogger()
                    (currentLogger as CsvFileLogger).startNewLog(customFileName)
                }
                TYPE_GPX.equals(type, ignoreCase = true) -> {
                    currentLogger = GpxFileLogger()
                    (currentLogger as GpxFileLogger).startNewLog(customFileName)
                }
                else -> {
                    LogUtil.logger("FileLoggerFactory", "Unknown log type: $type, using CSV")
                    currentLogger = CsvFileLogger()
                    (currentLogger as CsvFileLogger).startNewLog(customFileName)
                    currentLogType = TYPE_CSV
                }
            }
        }

        /**
         * 写入位置信息（追加到当前文件）
         *
         * @param loc Location 对象
         */
        @JvmStatic
        fun write(loc: Location) {
            if (currentLogger == null) {
                LogUtil.logger(GpsService.TAG, "Logger not initialized, call init() first")
                return
            }
            val logger = currentLogger ?: return
            CoreExecutors.serial().execute { logger.write(loc) }
        }

        /**
         * 写入注解
         *
         * @param description 注解内容
         * @param loc 当前位置
         */
        @JvmStatic
        fun annotate(description: String, loc: Location) {
            val logger = currentLogger
            if (logger == null) {
                LogUtil.logger(GpsService.TAG, "Logger not initialized")
                return
            }
            logger.annotate(description, loc)
        }

        /**
         * 关闭当前记录器（停止日志时调用）
         * 关闭后不能再写入，需要重新 init 才能再次写入
         */
        @JvmStatic
        fun close() {
            val logger = currentLogger
            if (logger != null) {
                logger.close()
                currentLogger = null
            }
            currentLogType = null
            LogUtil.logger(GpsService.TAG, "FileLogger closed")
        }

        /**
         * 获取当前记录器
         */
        @JvmStatic
        fun getCurrentLogger(): IFileLogger? = currentLogger

        /**
         * 获取当前日志类型
         */
        @JvmStatic
        fun getCurrentLogType(): String? = currentLogType

        /**
         * 检查是否已初始化
         */
        @JvmStatic
        fun isInitialized(): Boolean = currentLogger != null
    }
}