package io.coderf.arklab.gnss.track

import android.location.Location
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.service.GpsService
import io.coderf.arklab.gnss.utils.LogUtil
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * CSV 格式文件记录器
 * 格式: 时间,纬度,经度,海拔,精度,速度,方向,卫星数,提供者,注解
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:17
 */
class CsvFileLogger : IFileLogger {

    private var writer: PrintWriter? = null
    private var currentFileName: String? = null
    private var currentFilePath: String? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
    private var isWriterReady = false

    /**
     * 开始新的日志文件（每次 startLogging 调用时创建新文件）
     */
    fun startNewLog() {
        startNewLog(null)
    }

    /**
     * 开始新的日志文件，指定文件名文件名
     * @param customFileName 自定义文件名（含扩展名），为null时自动生成
     */
    fun startNewLog(customFileName: String?) {
        try {
            close()

            val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
            val fileName = if (!customFileName.isNullOrEmpty()) {
                customFileName
            } else {
                "gps_track_" + sdf.format(Date()) + FILE_EXTENSION
            }

            val app = GpsSettingConfig.getInstance().application
                ?: throw IllegalStateException("GpsSettingConfig.init(application) 尚未调用")
            val folder = Files.storageFolder(app)
            if (!folder.exists()) {
                folder.mkdirs()
            }

            val file = File(folder, fileName)
            currentFilePath = file.absolutePath
            currentFileName = fileName

            writer = PrintWriter(FileWriter(file, false), true)
            isWriterReady = true

            writeHeader()

            LogUtil.loggerI(GpsService.TAG, "Created new log file: $currentFilePath")
        } catch (e: IOException) {
            LogUtil.loggerI(GpsService.TAG, "Failed to start log: " + e.message)
            isWriterReady = false
        }
    }

    private fun writeHeader() {
        val w = writer ?: return

        val sb = StringBuilder()
        sb.append("Time").append(DELIMITER)
        sb.append("Latitude").append(DELIMITER)
        sb.append("Longitude").append(DELIMITER)
        sb.append("Altitude(m)").append(DELIMITER)
        sb.append("Accuracy(m)").append(DELIMITER)
        sb.append("Speed(m/s)").append(DELIMITER)
        sb.append("Bearing(°)").append(DELIMITER)
        sb.append("Satellites").append(DELIMITER)
        sb.append("Provider").append(DELIMITER)
        sb.append("Annotation")

        w.println(sb.toString())
        w.flush()
    }

    override fun write(loc: Location) {
        val w = writer
        if (w == null || !isWriterReady) {
            LogUtil.loggerI(GpsService.TAG, "Writer not initialized, cannot write location")
            return
        }

        val timeStr = dateFormat.format(Date(loc.time))

        val sb = StringBuilder()
        sb.append(timeStr).append(DELIMITER)
        sb.append(loc.latitude).append(DELIMITER)
        sb.append(loc.longitude).append(DELIMITER)
        sb.append(if (loc.hasAltitude()) loc.altitude else 0).append(DELIMITER)
        sb.append(if (loc.hasAccuracy()) loc.accuracy else 0).append(DELIMITER)
        sb.append(if (loc.hasSpeed()) loc.speed else 0).append(DELIMITER)
        sb.append(if (loc.hasBearing()) loc.bearing else 0).append(DELIMITER)

        var satellites = 0
        loc.extras?.let { satellites = it.getInt("SATELLITES_FIX", 0) }
        sb.append(satellites).append(DELIMITER)

        sb.append(if (loc.provider != null) loc.provider else "unknown").append(DELIMITER)
        sb.append("") // 注解占位

        w.println(sb.toString())
        w.flush()

        LogUtil.loggerI(GpsService.TAG, "Written to CSV: $timeStr,${loc.latitude},${loc.longitude}")
    }

    override fun annotate(description: String, loc: Location) {
        val w = writer
        if (w == null || !isWriterReady) {
            LogUtil.loggerI(GpsService.TAG, "Writer not initialized, cannot write annotation")
            return
        }

        if (description.isEmpty()) return

        val timeStr = dateFormat.format(Date())
        w.println("# $timeStr$DELIMITER" + "ANNOTATION$DELIMITER$description")
        w.flush()
        LogUtil.loggerI(GpsService.TAG, "Written annotation: $description")
    }

    override fun close() {
        val w = writer
        if (w != null) {
            w.flush()
            w.close()
            writer = null
            isWriterReady = false
            LogUtil.loggerI(GpsService.TAG, "Closed log file: $currentFilePath")
        }
    }

    override fun getFileName(): String? = currentFileName

    fun getFilePath(): String? = currentFilePath

    fun isReady(): Boolean = isWriterReady && writer != null

    companion object {
        private const val FILE_EXTENSION = ".csv"
        private const val DELIMITER = ","
    }
}