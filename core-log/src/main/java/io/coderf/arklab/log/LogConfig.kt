package io.coderf.arklab.log

/**
 * Logger 格式与本地文件日志的全局配置。
 *
 * 由宿主在 Application 中调用一次 [ArkLog.init]。
 * 各业务/框架模块只管理自己的 [LogChannel] debug 开关即可。
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/8/21 8:52
 * @updated 2026/12/4
 */
class LogConfig private constructor(
    /** 是否显示线程信息 */
    val isShowThreadInfo: Boolean,
    /** 堆栈方法层数 */
    val methodCount: Int,
    /** 跳过封装层数 */
    val methodOffset: Int,
    /** 全局默认 tag */
    val globalTag: String,
    /** 初始化时的落盘层级 */
    val fileLogLevel: FileLogLevel,
    /** 落盘文件名前缀 */
    val fileNamePrefix: String,
    /** 落盘子目录名 */
    val fileDirName: String,
) {
    class Builder {
        private var showThreadInfo: Boolean = true
        private var methodCount: Int = 0
        private var methodOffset: Int = 0
        private var globalTag: String = "ArkLab"
        private var fileLogLevel: FileLogLevel = FileLogLevel.NONE
        private var fileNamePrefix: String = "log"
        private var fileDirName: String = "log"

        /**
         * @param showThreadInfo 是否显示线程信息，默认 `true`
         */
        fun showThreadInfo(showThreadInfo: Boolean): Builder {
            this.showThreadInfo = showThreadInfo
            return this
        }

        /**
         * @param methodCount 堆栈方法层数，默认 `0`
         */
        fun methodCount(methodCount: Int): Builder {
            this.methodCount = methodCount
            return this
        }

        /**
         * @param methodOffset 跳过封装层数，默认 `0`
         */
        fun methodOffset(methodOffset: Int): Builder {
            this.methodOffset = methodOffset
            return this
        }

        /**
         * @param globalTag 全局默认 tag，空则保持原值
         */
        fun globalTag(globalTag: String?): Builder {
            if (!globalTag.isNullOrBlank()) {
                this.globalTag = globalTag.trim()
            }
            return this
        }

        /**
         * 初始化时是否自动开启本地文件日志；默认 [FileLogLevel.NONE]。
         *
         * @param fileLogLevel 落盘层级，`null` 视为 NONE
         */
        fun fileLogLevel(fileLogLevel: FileLogLevel?): Builder {
            this.fileLogLevel = fileLogLevel ?: FileLogLevel.NONE
            return this
        }

        /**
         * 本地日志文件名前缀，最终文件形如 `prefix-yyyy-MM-dd.log`。
         *
         * @param fileNamePrefix 前缀，空则保持原值
         */
        fun fileNamePrefix(fileNamePrefix: String?): Builder {
            if (!fileNamePrefix.isNullOrBlank()) {
                this.fileNamePrefix = fileNamePrefix.trim()
            }
            return this
        }

        /**
         * 相对 cache 根目录的子目录名，默认 `log`。
         * 优先写到 `externalCacheDir`；不可用时回落 `cacheDir`。
         *
         * @param fileDirName 子目录名，空则保持原值
         */
        fun fileDirName(fileDirName: String?): Builder {
            if (!fileDirName.isNullOrBlank()) {
                this.fileDirName = fileDirName.trim()
            }
            return this
        }

        /** @return 不可变配置 */
        fun build(): LogConfig = LogConfig(
            isShowThreadInfo = showThreadInfo,
            methodCount = methodCount,
            methodOffset = methodOffset,
            globalTag = globalTag,
            fileLogLevel = fileLogLevel,
            fileNamePrefix = fileNamePrefix,
            fileDirName = fileDirName,
        )
    }

    companion object {
        /** @return 新 Builder */
        @JvmStatic
        fun builder(): Builder = Builder()
    }
}
