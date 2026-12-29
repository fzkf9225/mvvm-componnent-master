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
import java.util.TimeZone

/**
 * GPX 格式文件记录器（标准轨迹格式）
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:17
 */
class GpxFileLogger : IFileLogger {

    private var writer: PrintWriter? = null
    private var currentFileName: String? = null
    private var currentFilePath: String? = null
    private val gpxDateFormat: SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    private var hasWrittenFirstPoint = false
    private var isWriterReady = false

    init {
        gpxDateFormat.timeZone = TimeZone.getTimeZone("UTC")
    }

    fun startNewLog() {
        startNewLog(null)
    }

    /**
     * @param customFileName 自定义文件名前缀（不含扩展名），为null时自动生成
     */
    fun startNewLog(customFileName: String?) {
        try {
            close()

            val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
            val fileName = if (!customFileName.isNullOrEmpty()) {
                customFileName + "_" + sdf.format(Date()) + FILE_EXTENSION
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
            hasWrittenFirstPoint = false

            LogUtil.loggerI(GpsService.TAG, "Created new GPX file: $currentFilePath")
        } catch (e: IOException) {
            LogUtil.loggerI(GpsService.TAG, "Failed to start GPX log: " + e.message)
            isWriterReady = false
        }
    }

    private fun writeHeader() {
        val w = writer ?: return

        w.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
        w.println("<gpx version=\"1.1\" creator=\"GPSLogger for Android\"")
        w.println("  xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"")
        w.println("  xmlns=\"http://www.topografix.com/GPX/1/1\"")
        w.println("  xsi:schemaLocation=\"http://www.topografix.com/GPX/1/1 http://www.topografix.com/GPX/1/1/gpx.xsd\">")
        w.println("  <metadata>")
        w.println("    <time>" + gpxDateFormat.format(Date()) + "</time>")
        w.println("  </metadata>")
        w.println("  <trk>")
        w.println("    <name>GPS Track</name>")
        w.println("    <trkseg>")
        w.flush()
    }

    private fun writeFooter() {
        val w = writer ?: return
        w.println("    </trkseg>")
        w.println("  </trk>")
        w.println("</gpx>")
        w.flush()
    }

    override fun write(loc: Location) {
        val w = writer
        if (w == null || !isWriterReady) {
            LogUtil.loggerI(GpsService.TAG, "Writer not initialized, cannot write location")
            return
        }

        val timeStr = gpxDateFormat.format(Date(loc.time))

        val sb = StringBuilder()
        sb.append("      <trkpt lat=\"").append(loc.latitude)
            .append("\" lon=\"").append(loc.longitude).append("\">\n")
        sb.append("        <ele>").append(if (loc.hasAltitude()) loc.altitude else 0).append("</ele>\n")
        sb.append("        <time>").append(timeStr).append("</time>\n")

        if (loc.hasAccuracy()) {
            sb.append("        <fix>").append(if (loc.accuracy < 10) "3d" else "2d").append("</fix>\n")
            sb.append("        <hdop>").append(loc.accuracy).append("</hdop>\n")
        }

        if (loc.hasSpeed()) {
            sb.append("        <speed>").append(loc.speed).append("</speed>\n")
        }

        if (loc.hasBearing()) {
            sb.append("        <course>").append(loc.bearing).append("</course>\n")
        }

        sb.append("      </trkpt>")

        w.println(sb.toString())
        w.flush()
        hasWrittenFirstPoint = true

        LogUtil.loggerI(GpsService.TAG, "Written to GPX: ${loc.latitude},${loc.longitude}")
    }

    override fun annotate(description: String, loc: Location) {
        val w = writer
        if (w == null || !isWriterReady) {
            LogUtil.loggerI(GpsService.TAG, "Writer not initialized, cannot write annotation")
            return
        }

        if (description.isEmpty()) return

        val timeStr = gpxDateFormat.format(Date())
        w.println("  <wpt lat=\"" + loc.latitude + "\" lon=\"" + loc.longitude + "\">")
        w.println("    <time>$timeStr</time>")
        w.println("    <name>" + escapeXml(description) + "</name>")
        w.println("  </wpt>")
        w.flush()
        LogUtil.loggerI(GpsService.TAG, "Written annotation to GPX: $description")
    }

    private fun escapeXml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    override fun close() {
        val w = writer
        if (w != null) {
            writeFooter()
            w.flush()
            w.close()
            writer = null
            isWriterReady = false
            LogUtil.loggerI(GpsService.TAG, "Closed GPX file: $currentFilePath")
        }
    }

    override fun getFileName(): String? = currentFileName

    fun getFilePath(): String? = currentFilePath

    fun isReady(): Boolean = isWriterReady && writer != null

    companion object {
        private const val FILE_EXTENSION = ".gpx"
    }
}