package io.coderf.arklab.gnss.track

import android.location.Location
import io.coderf.arklab.gnss.api.GpsSettingConfig
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Arrays
import java.util.Date
import java.util.Locale

/**
 * 日志文件解析工具类
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/1 10:17
 */
class GpsFileParser {

    companion object {
        /**
         * 获取所有日志文件
         */
        @JvmStatic
        fun getAllLogFiles(): List<File> {
            val app = GpsSettingConfig.getInstance().application ?: return emptyList()
            val folder = Files.storageFolder(app)
            val files = folder.listFiles { _, name ->
                name.endsWith(".csv") || name.endsWith(".gpx")
            }
            return if (files != null) listOf(*files) else ArrayList()
        }

        /**
         * 解析 CSV 文件为 Location 列表
         */
        @JvmStatic
        fun parseCsvFile(csvFile: File): List<Location> {
            val locations = ArrayList<Location>()
            var reader: BufferedReader? = null
            try {
                reader = BufferedReader(FileReader(csvFile))
                var line: String?
                var isFirstLine = true
                while (reader.readLine().also { line = it } != null) {
                    val current = line ?: continue
                    if (current.startsWith("#") || isFirstLine) {
                        isFirstLine = false
                        continue
                    }
                    val parts = current.split(",")
                    if (parts.size >= 3) {
                        val loc = Location("FILE")
                        try {
                            loc.time = parseCsvTime(parts[0])
                            loc.latitude = parts[1].toDouble()
                            loc.longitude = parts[2].toDouble()
                            if (parts.size > 3 && parts[3].isNotEmpty()) {
                                loc.altitude = parts[3].toDouble()
                            }
                            if (parts.size > 4 && parts[4].isNotEmpty()) {
                                loc.accuracy = parts[4].toFloat()
                            }
                            if (parts.size > 5 && parts[5].isNotEmpty()) {
                                loc.speed = parts[5].toFloat()
                            }
                            if (parts.size > 6 && parts[6].isNotEmpty()) {
                                loc.bearing = parts[6].toFloat()
                            }
                            locations.add(loc)
                        } catch (_: NumberFormatException) {
                        }
                    }
                }
            } catch (e: IOException) {
                e.printStackTrace()
            } finally {
                reader?.close()
            }
            return locations
        }

        /**
         * 解析 GPX 文件为 Location 列表
         */
        @JvmStatic
        fun parseGpxFile(gpxFile: File): List<Location> {
            val locations = ArrayList<Location>()
            // 简化实现，实际可用 XML 解析器如 XmlPullParser
            // 这里只做示意，完整实现需要 XML 解析
            return locations
        }

        private fun parseCsvTime(timeStr: String): Long {
            return try {
                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                val date = sdf.parse(timeStr)
                date?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }

        /**
         * 将 Location 列表转换为 CSV 格式字符串
         */
        @JvmStatic
        fun locationsToCsv(locations: List<Location>): String {
            val sb = StringBuilder()
            sb.append("Time,Latitude,Longitude,Altitude(m),Accuracy(m),Speed(m/s),Bearing(°),Satellites,Provider,Annotation\n")
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
            for (loc in locations) {
                sb.append(sdf.format(Date(loc.time))).append(",")
                sb.append(loc.latitude).append(",")
                sb.append(loc.longitude).append(",")
                sb.append(if (loc.hasAltitude()) loc.altitude else 0).append(",")
                sb.append(if (loc.hasAccuracy()) loc.accuracy else 0).append(",")
                sb.append(if (loc.hasSpeed()) loc.speed else 0).append(",")
                sb.append(if (loc.hasBearing()) loc.bearing else 0).append(",")
                sb.append("0,") // satellites
                sb.append(loc.provider).append(",")
                sb.append("\n")
            }
            return sb.toString()
        }
    }
}