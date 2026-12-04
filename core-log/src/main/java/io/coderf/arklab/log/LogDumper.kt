package io.coderf.arklab.log

import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

/**
 * 阻塞读取 logcat 子进程输出，按 PID / 层级过滤后追加写入当日日志文件。
 *
 * 由 [LogcatHelper] 创建与生命周期管理；跨天自动换文件，写端使用缓冲并按行数批量 flush。
 *
 * @author fz
 * @version 1.3
 * @since 1.3
 * @created 2026/12/4 14:00
 */
internal class LogDumper(
    /** 本进程 PID 字符串（仅落盘本进程日志） */
    private val pid: String,
    /** 日志目录绝对路径 */
    private val dir: String,
    fileLogLevel: FileLogLevel?,
    fileNamePrefix: String?,
) : Thread("ArkLog-Dumper") {
    /** 落盘过滤层级 */
    private val fileLogLevel: FileLogLevel = fileLogLevel ?: FileLogLevel.DEBUG

    /** 文件名前缀 */
    private val fileNamePrefix: String =
        if (fileNamePrefix.isNullOrEmpty()) "log" else fileNamePrefix

    /** logcat 子进程 */
    @Volatile
    private var logcatProc: Process? = null

    /** logcat 输出读取器 */
    private var reader: BufferedReader? = null

    /** 读取循环开关 */
    @Volatile
    private var running: Boolean = true

    /** logcat 启动命令 */
    private val cmds: Array<String> = arrayOf("logcat", "-v", "threadtime")

    /** 当前已打开文件对应的日期（yyyy-MM-dd） */
    private var currentDay: String? = null

    /** 日志文件输出流（目录创建失败时为 null） */
    private var out: BufferedOutputStream? = null

    /** 自上次 flush 以来写入的行数 */
    private var linesSinceFlush: Int = 0

    init {
        try {
            val logDir = File(dir)
            if (!logDir.exists()) {
                logDir.mkdirs()
            }
            openForDay(today())
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    /** 置位停止标记，并销毁 logcat 子进程以尽快结束阻塞读。 */
    fun stopLogs() {
        running = false
        logcatProc?.destroy()
    }

    /** 读取循环：逐行读取本进程 logcat 输出，按层级过滤后写入当日文件；跨天自动换文件。 */
    override fun run() {
        try {
            logcatProc = Runtime.getRuntime().exec(cmds)
            reader = BufferedReader(
                InputStreamReader(logcatProc!!.inputStream, StandardCharsets.UTF_8),
                1024,
            )
            while (running) {
                val current = reader!!.readLine() ?: break
                if (!running) {
                    break
                }
                if (current.isEmpty()) {
                    continue
                }
                if (shouldWrite(current)) {
                    ensureOutputForToday()
                    val stream = out ?: continue
                    stream.write((current + "\n").toByteArray(StandardCharsets.UTF_8))
                    linesSinceFlush++
                    if (linesSinceFlush >= FLUSH_EVERY_LINES) {
                        stream.flush()
                        linesSinceFlush = 0
                    }
                }
            }
        } catch (e: IOException) {
            if (running) {
                e.printStackTrace()
            }
        } finally {
            closeQuietly()
        }
    }

    /** 若日期变化则关闭旧文件并打开新文件。 */
    private fun ensureOutputForToday() {
        val today = today()
        if (today == currentDay && out != null) {
            return
        }
        try {
            openForDay(today)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    /**
     * @param day yyyy-MM-dd
     */
    @Throws(IOException::class)
    private fun openForDay(day: String) {
        closeOutQuietly()
        val logDir = File(dir)
        if (!logDir.exists()) {
            logDir.mkdirs()
        }
        out = BufferedOutputStream(
            FileOutputStream(File(logDir, "$fileNamePrefix-$day.log"), true),
            BUFFER_SIZE,
        )
        currentDay = day
        linesSinceFlush = 0
    }

    private fun closeQuietly() {
        logcatProc?.destroy()
        logcatProc = null
        try {
            reader?.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        reader = null
        closeOutQuietly()
    }

    private fun closeOutQuietly() {
        try {
            out?.flush()
            out?.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        out = null
        linesSinceFlush = 0
    }

    /**
     * @param line 一条 threadtime 格式 logcat
     * @return 是否写入文件（同 PID 且层级允许）
     */
    private fun shouldWrite(line: String): Boolean {
        val matcher = THREADTIME_PATTERN.matcher(line)
        if (!matcher.matches()) {
            return false
        }
        val linePid = matcher.group(1)
        val level = matcher.group(2)
        return pid == linePid && fileLogLevel.allows(level)
    }

    companion object {
        /** threadtime 行解析：捕获 PID（组 1）与级别（组 2） */
        private val THREADTIME_PATTERN: Pattern = Pattern.compile(
            "^\\d{2}-\\d{2}\\s+\\d{2}:\\d{2}:\\d{2}\\.\\d{3}\\s+(\\d+)\\s+\\d+\\s+([VDIWEAF])\\s+.*$",
        )

        private val DAY_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        /** 写缓冲大小 */
        private const val BUFFER_SIZE = 8 * 1024

        /** 每隔多少行强制 flush，降低崩溃丢日志窗口 */
        private const val FLUSH_EVERY_LINES = 32

        private fun today(): String {
            synchronized(DAY_FORMAT) {
                return DAY_FORMAT.format(Date())
            }
        }
    }
}
