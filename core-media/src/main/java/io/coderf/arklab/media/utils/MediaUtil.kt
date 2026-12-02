package io.coderf.arklab.media.utils

import android.annotation.SuppressLint
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.provider.OpenableColumns
import android.text.TextUtils
import androidx.annotation.ColorInt
import androidx.annotation.Nullable
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random
import kotlin.text.Regex
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.round
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withRotation

/**
 * MediaUtil 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/1
 */
object MediaUtil {

    @JvmStatic
    fun isImageType(mineType: String?): Boolean {
        if (mineType.isNullOrEmpty()) {
            return false
        }
        return mineType.startsWith("image/") || mineType.startsWith("IMAGE/")
    }

    @JvmStatic
    fun isVideoType(mineType: String?): Boolean {
        if (mineType.isNullOrEmpty()) {
            return false
        }
        return mineType.startsWith("video/") || mineType.startsWith("VIDEO/")
    }

    @JvmStatic
    fun isAudioType(mineType: String?): Boolean {
        if (mineType.isNullOrEmpty()) {
            return false
        }
        return mineType.startsWith("audio/") || mineType.startsWith("AUDIO/")
    }

    @JvmStatic
    fun isImage(uri: Uri?, context: Context?): Boolean {
        if (uri == null || context == null) return false
        try {
            val mimeType = context.contentResolver.getType(uri)
            return mimeType != null && (mimeType.startsWith("image/") || mimeType.startsWith("IMAGE/"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    @JvmStatic
    fun isVideo(uri: Uri?, context: Context?): Boolean {
        if (uri == null || context == null) return false
        try {
            val mimeType = context.contentResolver.getType(uri)
            return mimeType != null && (mimeType.startsWith("video/") || mimeType.startsWith("VIDEO/"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    @JvmStatic
    fun isAudio(uri: Uri?, context: Context?): Boolean {
        if (uri == null || context == null) return false
        try {
            val mimeType = context.contentResolver.getType(uri)
            return mimeType != null && (mimeType.startsWith("audio/") || mimeType.startsWith("AUDIO/"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    /**
     * 查询 Uri 对应文件大小（字节）。失败返回 -1。
     */
    @JvmStatic
    fun queryUriSize(context: Context?, uri: Uri?): Long {
        if (context == null || uri == null) {
            return -1
        }
        var cursor: Cursor? = null
        try {
            cursor =
                context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                var index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0) {
                    return cursor.getLong(index)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            cursor?.close()
        }
        return -1
    }

    /**
     * 获取年月日时分秒字符串，用于文件名
     * @return yyyyMMddHHmmssSSS
     */
    @JvmStatic
    fun getCurrentTime(): String {
        @SuppressLint("SimpleDateFormat")
        val sdf = SimpleDateFormat("yyyyMMddHHmmssSSS", Locale.US)
        return sdf.format(Date())
    }

    /**
     * 获取图片经度
     * @param filePath 图片路径
     * @return 经度
     */
    @JvmStatic
    fun getPictureLongitude(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return formatLongitude(readLatLong(exif))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片经度
     * @param inputStream 图片流
     * @return 经度
     */
    @JvmStatic
    fun getPictureLongitude(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return formatLongitude(readLatLong(exif))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片纬度
     * @param filePath 图片路径
     * @return 纬度
     */
    @JvmStatic
    fun getPictureLatitude(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return formatLatitude(readLatLong(exif))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片纬度
     * @param inputStream 图片流
     * @return 纬度
     */
    @JvmStatic
    fun getPictureLatitude(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return formatLatitude(readLatLong(exif))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片方向
     * @param filePath 图片路径
     * @return 图片方向
     */
    @JvmStatic
    fun getPictureOrientation(filePath: String?): Int? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片方向
     * @param inputStream 图片流
     * @return 图片方向
     */
    @JvmStatic
    fun getPictureOrientation(inputStream: InputStream?): Int? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片经纬度
     * @param filePath 图片路径
     * @return 经纬度
     */
    @JvmStatic
    fun getPictureLocation(filePath: String?): Array<String?>? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val strings = arrayOfNulls<String>(2)
            val exif = ExifInterface(filePath)
            val latLong = readLatLong(exif) ?: return null
            strings[0] = latLong[1].toString()
            strings[1] = latLong[0].toString()
            return strings
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片经纬度
     * @param inputStream 图片流
     * @return 经纬度
     */
    @JvmStatic
    fun getPictureLocation(inputStream: InputStream?): Array<String?>? {
        if (inputStream == null) {
            return null
        }
        try {
            val strings = arrayOfNulls<String>(2)
            val exif = ExifInterface(inputStream)
            val latLong = readLatLong(exif)
            if (latLong == null) {
                return null
            }
            strings[0] = latLong[1].toString()
            strings[1] = latLong[0].toString()
            return strings
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片海拔高度
     * @param filePath 图片路径
     * @return 海拔高度（米），如果不存在返回null
     */
    @JvmStatic
    fun getPictureAltitude(filePath: String?): Double? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return readAltitude(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片海拔高度
     * @param inputStream 图片流
     * @return 海拔高度（米），如果不存在返回null
     */
    @JvmStatic
    fun getPictureAltitude(inputStream: InputStream?): Double? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return readAltitude(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片拍摄时间
     * @param filePath 图片路径
     * @return 拍摄时间字符串，格式为原始EXIF格式
     */
    @JvmStatic
    fun getPictureDateTime(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return exif.getAttribute(ExifInterface.TAG_DATETIME)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片拍摄时间
     * @param inputStream 图片流
     * @return 拍摄时间字符串，格式为原始EXIF格式
     */
    @JvmStatic
    fun getPictureDateTime(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return exif.getAttribute(ExifInterface.TAG_DATETIME)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片原始拍摄时间
     * @param filePath 图片路径
     * @return 原始拍摄时间
     */
    @JvmStatic
    fun getPictureDateTimeOriginal(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片原始拍摄时间
     * @param inputStream 图片流
     * @return 原始拍摄时间
     */
    @JvmStatic
    fun getPictureDateTimeOriginal(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取设备制造商
     * @param filePath 图片路径
     * @return 设备制造商（如"Samsung", "Apple"等）
     */
    @JvmStatic
    fun getPictureMake(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return exif.getAttribute(ExifInterface.TAG_MAKE)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取设备制造商
     * @param inputStream 图片流
     * @return 设备制造商（如"Samsung", "Apple"等）
     */
    @JvmStatic
    fun getPictureMake(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return exif.getAttribute(ExifInterface.TAG_MAKE)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取设备型号
     * @param filePath 图片路径
     * @return 设备型号
     */
    @JvmStatic
    fun getPictureModel(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return exif.getAttribute(ExifInterface.TAG_MODEL)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取设备型号
     * @param inputStream 图片流
     * @return 设备型号
     */
    @JvmStatic
    fun getPictureModel(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return exif.getAttribute(ExifInterface.TAG_MODEL)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取图片宽度
     * @param filePath 图片路径
     * @return 图片宽度，如果获取失败返回-1
     */
    @JvmStatic
    fun getPictureWidth(filePath: String?): Int {
        if (filePath.isNullOrEmpty()) {
            return -1
        }
        try {
            var width = ExifInterface(filePath).getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, -1)
            if (width > 0) {
                return width
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val bounds = decodePictureBounds(filePath)
        return if (bounds[0] > 0) bounds[0] else -1
    }

    /**
     * 获取图片宽度
     * @param inputStream 图片流
     * @return 图片宽度，如果获取失败返回-1
     */
    @JvmStatic
    fun getPictureWidth(inputStream: InputStream?): Int {
        if (inputStream == null) {
            return -1
        }
        try {
            val exif = ExifInterface(inputStream)
            return exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, -1)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return -1
    }

    /**
     * 获取图片高度
     * @param filePath 图片路径
     * @return 图片高度，如果获取失败返回-1
     */
    @JvmStatic
    fun getPictureHeight(filePath: String?): Int {
        if (filePath.isNullOrEmpty()) {
            return -1
        }
        try {
            val height = ExifInterface(filePath).getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, -1)
            if (height > 0) {
                return height
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val bounds = decodePictureBounds(filePath)
        return if (bounds[1] > 0) bounds[1] else -1
    }

    /**
     * 获取图片高度
     * @param inputStream 图片流
     * @return 图片高度，如果获取失败返回-1
     */
    @JvmStatic
    fun getPictureHeight(inputStream: InputStream?): Int {
        if (inputStream == null) {
            return -1
        }
        try {
            val exif = ExifInterface(inputStream)
            return exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, -1)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return -1
    }

    /**
     * 获取ISO感光度
     * @param filePath 图片路径
     * @return ISO值，如果不存在返回null
     */
    @JvmStatic
    fun getPictureISO(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return readIso(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取ISO感光度
     * @param inputStream 图片流
     * @return ISO值，如果不存在返回null
     */
    @JvmStatic
    fun getPictureISO(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return readIso(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取光圈值
     * @param filePath 图片路径
     * @return 光圈值（如"f/2.2"）
     */
    @JvmStatic
    fun getPictureAperture(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return readAperture(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取光圈值
     * @param  inputStream 图片流
     * @return 光圈值（如"f/2.2"）
     */
    @JvmStatic
    fun getPictureAperture(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return readAperture(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取焦距
     * @param filePath 图片路径
     * @return 焦距（如"4.15"表示4.15mm）
     */
    @JvmStatic
    fun getPictureFocalLength(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return readFocalLength(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取焦距
     * @param inputStream 图片流
     * @return 焦距（如"4.15"表示4.15mm）
     */
    @JvmStatic
    fun getPictureFocalLength(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return readFocalLength(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取曝光时间
     * @param filePath 图片路径
     * @return 曝光时间（如"1/33"表示1/33秒）
     */
    @JvmStatic
    fun getPictureExposureTime(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return null
        }
        try {
            val exif = ExifInterface(filePath)
            return readExposureTime(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 获取曝光时间
     * @param inputStream 图片流
     * @return 曝光时间（如"1/33"表示1/33秒）
     */
    @JvmStatic
    fun getPictureExposureTime(inputStream: InputStream?): String? {
        if (inputStream == null) {
            return null
        }
        try {
            val exif = ExifInterface(inputStream)
            return readExposureTime(exif)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * 检查图片是否包含GPS信息
     * @param filePath 图片路径
     * @return true表示包含GPS信息，false表示不包含
     */
    @JvmStatic
    fun hasGpsInfo(filePath: String?): Boolean {
        if (filePath.isNullOrEmpty()) {
            return false
        }
        try {
            val exif = ExifInterface(filePath)
            return readLatLong(exif) != null
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    /**
     * 检查图片是否包含GPS信息
     * @param inputStream 图片流
     * @return true表示包含GPS信息，false表示不包含
     */
    @JvmStatic
    fun hasGpsInfo(inputStream: InputStream?): Boolean {
        if (inputStream == null) {
            return false
        }
        try {
            val exif = ExifInterface(inputStream)
            return readLatLong(exif) != null
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    /**
     * 将 EXIF 格式的 GPS 坐标转换为十进制格式。解析失败时返回 {@link Double#NaN}，避免和合法的 0 度混淆。
     *
     * @param coordinate EXIF 格式的坐标字符串（如 "29/1,56/1,4530/100"）
     * @param ref        参考方向（"N","S","E","W"）
     * @return 十进制坐标，失败时为 NaN
     */
    @JvmStatic
    fun convertToDecimalCoordinate(coordinate: String?, ref: String?): Double {
        if (coordinate.isNullOrEmpty() || ref.isNullOrEmpty()) {
            return Double.NaN
        }

        try {
            val parts = coordinate.split(",")
            if (parts.size != 3) {
                return Double.NaN
            }

            val degrees = parseRational(parts[0])
            val minutes = parseRational(parts[1])
            val seconds = parseRational(parts[2])

            var decimal = degrees + (minutes / 60.0) + (seconds / 3600.0)

            if (ref.equals("S", ignoreCase = true) || ref.equals("W", ignoreCase = true)) {
                decimal = -decimal
            }

            return decimal
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return Double.NaN
    }

    /**
     * 解析分数格式的字符串（如"29/1"）
     */
    private fun parseRational(rational: String?): Double {
        if (rational.isNullOrEmpty()) {
            return 0.0
        }
        try {
            val parts = rational.split("/")
            if (parts.size == 2) {
                var numerator = parts[0].toDouble()
                var denominator = parts[1].toDouble()
                return if (denominator != 0.0) numerator / denominator else 0.0
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return 0.0
    }

    private fun readLatLong(exif: ExifInterface?): DoubleArray? {
        if (exif == null) {
            return null
        }
        val latLong = exif.getLatLong()
        if (latLong == null || latLong.size < 2) {
            return null
        }
        return latLong
    }

    private fun formatLongitude(latLong: DoubleArray?): String? {
        if (latLong == null || latLong.size < 2) {
            return null
        }
        return latLong[1].toString()
    }

    private fun formatLatitude(latLong: DoubleArray?): String? {
        if (latLong == null || latLong.size < 2) {
            return null
        }
        return latLong[0].toString()
    }

    private fun readAltitude(exif: ExifInterface?): Double? {
        if (exif == null || TextUtils.isEmpty(exif.getAttribute(ExifInterface.TAG_GPS_ALTITUDE))) {
            return null
        }
        var altitude = exif.getAttributeDouble(ExifInterface.TAG_GPS_ALTITUDE, Double.NaN)
        if (java.lang.Double.isNaN(altitude)) {
            return null
        }
        if (exif.getAttributeInt(ExifInterface.TAG_GPS_ALTITUDE_REF, 0) == 1) {
            altitude = -altitude
        }
        return altitude
    }

    private fun readIso(exif: ExifInterface?): String? {
        if (exif == null) {
            return null
        }
        var iso = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
        if (TextUtils.isEmpty(iso)) {
            iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS)
        }
        if (TextUtils.isEmpty(iso)) {
            iso = exif.getAttribute(ExifInterface.TAG_RW2_ISO)
        }
        return iso
    }

    private fun readAperture(exif: ExifInterface?): String? {
        if (exif == null) {
            return null
        }
        val fNumber = exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER, Double.NaN)
        if (java.lang.Double.isNaN(fNumber) || fNumber <= 0.0) {
            return null
        }
        return "f/" + formatDecimal(fNumber)
    }

    private fun readFocalLength(exif: ExifInterface?): String? {
        if (exif == null) {
            return null
        }
        val focalLength = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, Double.NaN)
        if (java.lang.Double.isNaN(focalLength) || focalLength <= 0.0) {
            return null
        }
        return formatDecimal(focalLength)
    }

    private fun readExposureTime(exif: ExifInterface?): String? {
        if (exif == null) {
            return null
        }
        val seconds = exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, Double.NaN)
        if (java.lang.Double.isNaN(seconds) || seconds <= 0.0) {
            return exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)
        }
        if (seconds >= 1.0) {
            return formatDecimal(seconds)
        }
        val denominator = round(1.0 / seconds).toInt()
        if (denominator <= 0) {
            return exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)
        }
        return "1/$denominator"
    }

    private fun formatDecimal(value: Double): String? {
        var formatted = String.format(Locale.US, "%.2f", value)
        formatted = formatted.replace(Regex("0+$"), "").replace(Regex("\\.$"), "")
        return formatted
    }

    private fun decodePictureBounds(filePath: String?): IntArray {
        if (filePath.isNullOrEmpty()) {
            return intArrayOf(0, 0)
        }
        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true
        BitmapFactory.decodeFile(filePath, options)
        return intArrayOf(options.outWidth, options.outHeight)
    }

    private fun fillExifMap(exif: ExifInterface, exifMap: MutableMap<String, String?>) {
        val latLong = readLatLong(exif)
        exifMap["GPS Latitude"] = if (latLong == null) null else latLong[0].toString()
        exifMap["GPS Longitude"] = if (latLong == null) null else latLong[1].toString()
        val altitude = readAltitude(exif)
        exifMap["GPS Altitude"] = altitude?.toString()
        exifMap["DateTime"] = exif.getAttribute(ExifInterface.TAG_DATETIME)
        exifMap["DateTime Original"] = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
        exifMap["Make"] = exif.getAttribute(ExifInterface.TAG_MAKE)
        exifMap["Model"] = exif.getAttribute(ExifInterface.TAG_MODEL)
        exifMap["Software"] = exif.getAttribute(ExifInterface.TAG_SOFTWARE)
        exifMap["Width"] = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, -1).toString()
        exifMap["Height"] = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, -1).toString()
        exifMap["ISO"] = readIso(exif)
        exifMap["Aperture"] = readAperture(exif)
        exifMap["Focal Length"] = readFocalLength(exif)
        exifMap["Exposure Time"] = readExposureTime(exif)
        exifMap["Flash"] = exif.getAttribute(ExifInterface.TAG_FLASH)
        exifMap["White Balance"] = exif.getAttribute(ExifInterface.TAG_WHITE_BALANCE)
    }

    /**
     * 获取所有EXIF信息并以Map形式返回
     * @param filePath 图片路径
     * @return 包含所有EXIF信息的Map
     */
    @JvmStatic
    fun getAllExifInfo(filePath: String?): MutableMap<String, String?> {
        val exifMap = hashMapOf<String, String?>()
        if (filePath.isNullOrEmpty()) {
            return exifMap
        }
        try {
            fillExifMap(ExifInterface(filePath), exifMap)
            val bounds = decodePictureBounds(filePath)
            if (bounds[0] > 0) {
                exifMap["Width"] = bounds[0].toString()
            }
            if (bounds[1] > 0) {
                exifMap["Height"] = bounds[1].toString()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return exifMap
    }

    /**
     * 获取所有EXIF信息并以Map形式返回
     * @param inputStream 图片流。流会被读完，调用方不要再重复读取
     * @return 包含所有EXIF信息的Map
     */
    @JvmStatic
    fun getAllExifInfo(inputStream: InputStream?): MutableMap<String, String?> {
        val exifMap = hashMapOf<String, String?>()
        if (inputStream == null) {
            return exifMap
        }
        try {
            fillExifMap(ExifInterface(inputStream), exifMap)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return exifMap
    }

    /**
     * 复制EXIF信息从源文件到目标文件
     * @param sourceFilePath 源文件路径
     * @param destFilePath 目标文件路径
     * @return 是否复制成功
     */
    @JvmStatic
    fun copyExifInfo(sourceFilePath: String?, destFilePath: String?): Boolean {
        if (sourceFilePath.isNullOrEmpty() || destFilePath.isNullOrEmpty()) {
            return false
        }

        try {
            val sourceExif = ExifInterface(sourceFilePath)
            val destExif = ExifInterface(destFilePath)

            // 复制所有常用标签
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_LATITUDE)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_LATITUDE_REF)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_LONGITUDE)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_LONGITUDE_REF)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_ALTITUDE)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_ALTITUDE_REF)

            copyExifTag(sourceExif, destExif, ExifInterface.TAG_DATETIME)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_DATETIME_ORIGINAL)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_DATETIME_DIGITIZED)

            copyExifTag(sourceExif, destExif, ExifInterface.TAG_MAKE)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_MODEL)

            copyExifTag(sourceExif, destExif, ExifInterface.TAG_EXPOSURE_TIME)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_F_NUMBER)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_ISO_SPEED_RATINGS)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_RW2_ISO)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_FOCAL_LENGTH)

            destExif.saveAttributes()
            return true

        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    /**
     * 复制EXIF信息从源文件到目标文件
     * @param sourceFileInputStream 源文件流
     * @param destFilePath 目标文件路径
     * @return 是否复制成功
     */
    @JvmStatic
    fun copyExifInfo(sourceFileInputStream: InputStream?, destFilePath: String?): Boolean {
        if (sourceFileInputStream == null || destFilePath.isNullOrEmpty()) {
            return false
        }

        try {
            val sourceExif = ExifInterface(sourceFileInputStream)
            val destExif = ExifInterface(destFilePath)

            // 复制所有常用标签
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_LATITUDE)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_LATITUDE_REF)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_LONGITUDE)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_LONGITUDE_REF)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_ALTITUDE)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_GPS_ALTITUDE_REF)

            copyExifTag(sourceExif, destExif, ExifInterface.TAG_DATETIME)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_DATETIME_ORIGINAL)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_DATETIME_DIGITIZED)

            copyExifTag(sourceExif, destExif, ExifInterface.TAG_MAKE)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_MODEL)

            copyExifTag(sourceExif, destExif, ExifInterface.TAG_EXPOSURE_TIME)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_F_NUMBER)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_ISO_SPEED_RATINGS)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_RW2_ISO)
            copyExifTag(sourceExif, destExif, ExifInterface.TAG_FOCAL_LENGTH)

            destExif.saveAttributes()
            return true

        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    /**
     * 复制单个EXIF标签
     */
    private fun copyExifTag(source: ExifInterface, dest: ExifInterface, tag: String?): Unit {
        if (tag.isNullOrEmpty()) {
            return
        }
        try {
            val value = source.getAttribute(tag)
            if (!value.isNullOrEmpty()) {
                dest.setAttribute(tag, value)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 获取图片文件大小（单位：KB）
     * @param filePath 文件路径
     * @return 文件大小（KB），如果文件不存在返回-1
     */
    @JvmStatic
    fun getFileSizeInKB(filePath: String?): Long {
        if (filePath.isNullOrEmpty()) {
            return -1
        }
        val file = File(filePath)
        if (file.exists() && file.isFile()) {
            return file.length() / 1024
        }
        return -1
    }

    /**
     * 获取图片文件大小（带单位格式化）
     * @param filePath 文件路径
     * @return 格式化后的文件大小字符串（如"2.5 MB"）
     */
    @JvmStatic
    fun getFormattedFileSize(filePath: String?): String? {
        if (filePath.isNullOrEmpty()) {
            return "Unknown"
        }
        val file = File(filePath)
        if (!file.isFile()) {
            return "Unknown"
        }
        val sizeInBytes = file.length()
        return if (sizeInBytes < 1024) {
            "$sizeInBytes B"
        } else if (sizeInBytes < 1024 * 1024) {
            String.format(Locale.US, "%.1f KB", sizeInBytes / 1024.0)
        } else if (sizeInBytes < 1024L * 1024 * 1024) {
            String.format(Locale.US, "%.1f MB", sizeInBytes / (1024.0 * 1024.0))
        } else {
            String.format(Locale.US, "%.1f GB", sizeInBytes / (1024.0 * 1024.0 * 1024.0))
        }
    }

    @JvmStatic
    fun createWatermark(originalBitmap: Bitmap?, watermarkText: String?): Bitmap? {
        return createWatermark(originalBitmap, watermarkText, 100)
    }

    /**
     * 添加图片水印
     *
     * @param originalBitmap 图片
     * @param watermarkText  水印文字
     * @param alpha          水印透明度，0-255
     * @return 添加水印后的图片
     */
    @JvmStatic
    fun createWatermark(originalBitmap: Bitmap?, watermarkText: String?, alpha: Int): Bitmap? {
        return createWatermark(originalBitmap, watermarkText, alpha, 32f, Color.rgb(169, 169, 169))
    }

    /**
     * 添加图片水印
     *
     * @param originalBitmap 图片
     * @param watermarkText  水印文字
     * @param alpha          水印透明度，0-255
     * @param textSize       水印文字大小，单位 px
     * @param textColor      水印文字颜色
     * @return 添加水印后的图片
     */
    @JvmStatic
    fun createWatermark(
        originalBitmap: Bitmap?,
        watermarkText: String?,
        alpha: Int,
        textSize: Float,
        @ColorInt textColor: Int
    ): Bitmap? {
        val bitmap = originalBitmap ?: return null
        val text = watermarkText?.takeIf { it.isNotEmpty() } ?: return bitmap
        var watermarkAlpha = alpha
        if (watermarkAlpha < 0) {
            watermarkAlpha = 0
        } else if (watermarkAlpha > 255) {
            watermarkAlpha = 255
        }
        var watermarkTextSize = textSize
        if (watermarkTextSize <= 0) {
            watermarkTextSize = 32f
        }
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) {
            return bitmap
        }
        val resultBitmap = createBitmap(width, height)
        val canvas = Canvas(resultBitmap)
        val paint = Paint()
        paint.setColor(textColor)
        paint.textSize = watermarkTextSize
        paint.isAntiAlias = true
        canvas.drawBitmap(bitmap, 0f, 0f, paint)

        val textWidth = paint.measureText(text)
        if (textWidth <= 0f) {
            return resultBitmap
        }
        canvas.withRotation(-30f, width / 2f, height / 2f) {
            val range = hypot(width.toDouble(), height.toDouble()).toFloat()
            val stepY = max(height / 10 + 80, 1).toFloat()
            var index = 0
            var positionY = -range
            while (positionY <= range) {
                var fromX = -range + (index++ % 2) * textWidth
                var positionX = fromX
                while (positionX < range) {
                    paint.alpha = watermarkAlpha
                    drawText(text, positionX, positionY, paint)
                    positionX += textWidth * 2
                }
                positionY += stepY
            }
        }
        return resultBitmap
    }

    /**
     * 按 EXIF 方向纠正图片。不限制解码尺寸。
     *
     * @param absolutePath 照片绝对路径
     * @return 纠正方向后的图片；解码失败返回 null
     */
    @JvmStatic
    fun orientation(absolutePath: String?): Bitmap? {
        return orientation(absolutePath, 0)
    }

    /**
     * 按 EXIF 方向纠正图片，并按最长边采样，避免大图整图解码。
     *
     * @param absolutePath 照片绝对路径
     * @param maxSide      最长边像素上限，小于等于 0 时不缩放
     * @return 纠正方向后的图片；解码失败返回 null。方向读取失败时返回未旋转的原图
     */
    @JvmStatic
    fun orientation(absolutePath: String?, maxSide: Int): Bitmap? {
        if (absolutePath.isNullOrEmpty()) {
            return null
        }
        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        BitmapFactory.decodeFile(absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null
        }
        val options = BitmapFactory.Options()
        options.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        val bitmapOr = BitmapFactory.decodeFile(absolutePath, options) ?: return null
        try {
            val exif = ExifInterface(absolutePath)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }

                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }

                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                else -> return bitmapOr
            }
            val rotated = Bitmap.createBitmap(
                bitmapOr,
                0,
                0,
                bitmapOr.getWidth(),
                bitmapOr.getHeight(),
                matrix,
                true
            )
            if (rotated != bitmapOr) {
                bitmapOr.recycle()
            }
            return rotated
        } catch (e: Exception) {
            e.printStackTrace()
            return bitmapOr
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxSide: Int): Int {
        if (maxSide <= 0 || width <= 0 || height <= 0) {
            return 1
        }
        var inSampleSize = 1
        val max = max(width, height)
        while (max / inSampleSize > maxSide) {
            inSampleSize *= 2
        }
        return max(1, inSampleSize)
    }

    /**
     * 保存 bitmap。路径没有父目录时不会因为空指针中断。
     *
     * @param bmp      源图片
     * @param filePath 保存路径，已存在则覆盖
     * @return 是否写入成功
     */
    @JvmStatic
    fun saveBitmap(bmp: Bitmap?, filePath: String?): Boolean {
        if (bmp == null || filePath.isNullOrEmpty()) {
            return false
        }
        val dest = File(filePath)
        val parent = dest.getParentFile()
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return false
        }
        var extension = ""
        val dotIndex = filePath.lastIndexOf('.')
        if (dotIndex >= 0) {
            extension = filePath.substring(dotIndex)
        }
        try {
            FileOutputStream(dest).use { out ->
                if (!bmp.compress(compressFormatFromExtension(extension), 100, out)) {
                    return false
                }
                out.flush()
            }
            return true
        } catch (e: IOException) {
            e.printStackTrace()
            return false
        }
    }

    /**
     * 根据文件扩展名推断 Bitmap 压缩格式（用于压缩/水印等输出）
     *
     * @param extension 扩展名，如 .jpg、.png；不含点号时也可识别
     * @return 对应的压缩格式，默认 JPEG
     */
    @JvmStatic
    fun compressFormatFromExtension(extension: String?): Bitmap.CompressFormat {
        if (extension.isNullOrEmpty()) {
            return Bitmap.CompressFormat.JPEG
        }
        val normalized =
            if (extension.startsWith(".")) extension.lowercase(Locale.US) else ("." + extension).lowercase(
                Locale.US
            )
        if (normalized == ".png") {
            return Bitmap.CompressFormat.PNG
        }
        if (normalized == ".webp") {
            return Bitmap.CompressFormat.WEBP
        }
        return Bitmap.CompressFormat.JPEG
    }

    @JvmStatic
    fun getDefaultBasePath(mContext: Context): String? {
        val packageName = mContext.getPackageName()
        val packageArr = packageName.split("\\.")
        if (packageArr.size == 0) {
            return ""
        }
        if (packageArr.size == 1) {
            return packageArr[0]
        }
        return packageArr[1]
    }

    @JvmStatic
    fun getLastPath(path: String?, defaultPath: String?): String? {
        if (path.isNullOrEmpty()) {
            return defaultPath
        }
        val pathArr = path.split(File.separator)
        if (pathArr.isEmpty()) {
            return defaultPath
        }
        if (pathArr.size == 1) {
            return pathArr[0]
        }
        if (File.separator.equals(pathArr[pathArr.size - 1])) {
            return if (TextUtils.isEmpty(pathArr[pathArr.size - 2])) defaultPath else pathArr[pathArr.size - 2]
        }
        return if (TextUtils.isEmpty(pathArr[pathArr.size - 1])) defaultPath else pathArr[pathArr.size - 1]
    }

    /**
     * 获取basePath下不重复的文件名
     *
     * @param basePath  基础目录
     * @param prefix    默认前缀
     * @param extension 扩展名
     * @return 文件名，不带后缀名的
     */
    @JvmStatic
    fun getNoRepeatFileName(basePath: String?, prefix: String?, extension: String?): String? {
        if (basePath.isNullOrEmpty()) {
            return null
        }
        val baseFile = File(basePath)
        if (!baseFile.exists()) {
            val isCreated = baseFile.mkdirs()
        }
        val namePrefix = prefix ?: ""
        val nameExtension = extension ?: ""
        val fileName = namePrefix + MediaUtil.dateFormat(
            Date(),
            MediaUtil.DATE_TIME_FORMAT
        ) + "_" + Random().nextInt(1000)
        var file = File(baseFile, fileName + nameExtension)
        var index = 0
        //防止重名
        while (file.exists()) {
            index += 1
            file = File(baseFile, fileName + "_" + index + nameExtension)
        }
        return if (index == 0) fileName else fileName + "_" + index
    }

    /**
     * 获取basePath下不重复的文件名
     *
     * @return 如果存储路径中有重复的则自动+1，如果没有则返回文件名
     */
    @JvmStatic
    fun autoRenameFileName(baseSavePath: String?, oldName: String?): String? {
        if (oldName.isNullOrEmpty() || baseSavePath.isNullOrEmpty()) {
            return oldName
        }
        try {
            var resolvedName = oldName
            // 检查文件是否有后缀名
            if (!resolvedName.contains(".")) {
                val split = resolvedName.split(".")
                if (split.isEmpty()) {
                    return oldName
                }
                resolvedName += "." + split[split.size - 1]
            }

            // 拼接完整的文件路径
            val filePath = baseSavePath + File.separator + resolvedName

            // 判断文件是否存在
            val file = File(filePath)
            if (!file.exists()) {
                return resolvedName
            }

            // 文件已存在，查找可用的文件名
            var count = 1
            while (true) {
                val parts = resolvedName.split(".")
                val newFileName = parts[0] + count + "." + parts[parts.size - 1]
                val newFilePath = baseSavePath + File.separator + newFileName
                val newFile = File(newFilePath)
                if (!newFile.exists()) {
                    return newFileName
                }
                count++
            }
        } catch (exception: Exception) {
            exception.printStackTrace()
        }
        return oldName
    }

    /**
     * 格式化日期显示格式
     *
     * @param date   Date对象
     * @param format 格式化后日期格式
     * @return 格式化后的日期显示
     */
    @JvmStatic
    fun dateFormat(date: Date?, format: String?): String? {
        val formatter = SimpleDateFormat(format, Locale.US)
        return dateSimpleFormat(date, formatter)
    }

    /**
     * 将date转成字符串
     *
     * @param date   Date
     * @param format SimpleDateFormat
     *               <br>
     *               注： SimpleDateFormat为空时，采用默认的yyyy-MM-dd HH:mm:ss格式
     * @return yyyy-MM-dd HH:mm:ss
     */
    @JvmStatic
    fun dateSimpleFormat(date: Date?, format: SimpleDateFormat?): String {
        var formatter = format
        if (formatter == null) {
            synchronized(MediaUtil) {
                formatter = defaultDateTimeFormat.get()
            }
        }
        val resolvedFormatter = formatter ?: return ""
        return if (date == null) "" else resolvedFormatter.format(date)
    }

    @JvmField
    val defaultDateTimeFormat: ThreadLocal<SimpleDateFormat> =
        object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat {
                return SimpleDateFormat(DEFAULT_DATE_TIME_FORMAT, Locale.US)
            }
        }

    const val DEFAULT_DATE_TIME_FORMAT: String = "yyyy-MM-dd HH:mm:ss"

    const val DATE_TIME_FORMAT: String = "yyyyMMddHHmmss"
}
