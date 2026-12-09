package io.coderf.arklab.media.utils

import android.content.Context
import android.location.Location
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.annotation.Nullable
import androidx.exifinterface.media.ExifInterface
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * 拍照元数据读写：GPS 使用标准 EXIF 标签，姿态角写入 USER_COMMENT（JSON）。
 * 写入失败时不抛异常，不影响原有拍照流程。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/1
 */
object ExifUtil {

    private const val TAG = "ExifUtil"

    /** USER_COMMENT 前缀，便于与系统/其他应用注释区分 */
    const val META_PREFIX: String = "ARKLAB_META:"

    class CaptureMetadata {
        @JvmField
        var pitch: Float = 0f

        @JvmField
        var yaw: Float = 0f

        @JvmField
        var roll: Float = 0f

        @JvmField
        var latitude: Double = 0.0

        @JvmField
        var longitude: Double = 0.0

        @JvmField
        var height: Double = 0.0

        @JvmField
        var hasOrientation: Boolean = false

        @JvmField
        var hasLocation: Boolean = false

        fun hasWritableData(): Boolean = hasOrientation || hasLocation

        override fun toString(): String {
            return "CaptureMetadata{" +
                    "pitch=" + pitch +
                    ", yaw=" + yaw +
                    ", roll=" + roll +
                    ", latitude=" + latitude +
                    ", longitude=" + longitude +
                    ", height=" + height +
                    ", hasOrientation=" + hasOrientation +
                    ", hasLocation=" + hasLocation +
                    '}'
        }
    }

    class ExifData {
        @JvmField
        var pitch: Float = 0f

        @JvmField
        var yaw: Float = 0f

        @JvmField
        var roll: Float = 0f

        @JvmField
        var latitude: Double = 0.0

        @JvmField
        var longitude: Double = 0.0

        /** 海拔高程（米），与 height 同义 */
        @JvmField
        var altitude: Double = 0.0

        /** 拍照海拔，读取时与 altitude 一致 */
        @JvmField
        var height: Double = 0.0

        /** 是否解析到本库/厂商写入的姿态元数据（不含仅 TAG_ORIENTATION 推导的 roll） */
        @JvmField
        var hasParsedCaptureAttitude: Boolean = false

        /** 是否解析到 EXIF GPS 经纬度 */
        @JvmField
        var hasParsedGps: Boolean = false

        override fun toString(): String {
            return "ExifData{" +
                    "pitch=" + pitch +
                    ", yaw=" + yaw +
                    ", roll=" + roll +
                    ", latitude=" + latitude +
                    ", longitude=" + longitude +
                    ", height=" + height +
                    '}'
        }

        fun toDisplayString(): String {
            return "俯仰角(pitch): " + pitch + "°\n" +
                    "偏航角(yaw): " + yaw + "°\n" +
                    "翻滚角(roll): " + roll + "°\n" +
                    "经度(longitude): " + longitude + "\n" +
                    "纬度(latitude): " + latitude + "\n" +
                    "海拔(height): " + height + " m"
        }
    }

    /**
     * 通过 Uri 读取拍照元数据（优先解析本库写入的 USER_COMMENT，其次标准 GPS / GPano 标签）。
     */
    @JvmStatic
    fun getExifData(context: Context, uri: Uri?): ExifData {
        val exifData = ExifData()
        if (context == null || uri == null) {
            return exifData
        }
        try {
            context.contentResolver.openInputStream(uri).use { inputStream ->
                if (inputStream == null) {
                    LogUtil.loggerE(TAG, "openInputStream null: $uri")
                    return exifData
                }
                fillFromExifInterface(ExifInterface(inputStream), exifData)
            }
        } catch (e: IOException) {
            LogUtil.loggerE(TAG, "read exif failed: $uri", e)
        }
        exifData.height = exifData.altitude
        return exifData
    }

    private fun fillFromExifInterface(exifInterface: ExifInterface, exifData: ExifData) {
        parseAttitudeFromUserComment(
            exifInterface.getAttribute(ExifInterface.TAG_USER_COMMENT),
            exifData
        )
        if (!hasAttitude(exifData)) {
            parseAttitudeFromUserComment(
                exifInterface.getAttribute(ExifInterface.TAG_MAKER_NOTE),
                exifData
            )
        }
        if (!hasAttitude(exifData)) {
            parseGpanoAttitude(exifInterface, exifData)
        }
        if (!hasAttitude(exifData)) {
            mapOrientationToRoll(exifInterface, exifData)
        }

        val latLong = exifInterface.latLong
        if (latLong != null && latLong.size == 2) {
            exifData.latitude = latLong[0]
            exifData.longitude = latLong[1]
            exifData.hasParsedGps = true
        }
        if (exifData.hasParsedGps) {
            exifData.altitude = exifInterface.getAltitude(0.0)
            exifData.height = exifData.altitude
        }
    }

    /**
     * 是否包含可同步的拍照元数据（姿态或 GPS），用于压缩后拷贝等场景。
     */
    @JvmStatic
    fun hasReadableCaptureMetadata(exifData: ExifData?): Boolean {
        return exifData != null && (exifData.hasParsedCaptureAttitude || exifData.hasParsedGps)
    }

    /**
     * 将源图拍照元数据写入目标图；源图无元数据或源/目标相同则不写入，兼容旧逻辑。
     *
     * @return 是否执行了写入尝试且成功
     */
    @JvmStatic
    fun copyCaptureMetadataIfPresent(context: Context?, sourceUri: Uri?, targetUri: Uri?): Boolean {
        if (context == null || sourceUri == null || targetUri == null || sourceUri == targetUri) {
            return false
        }
        val exifData = getExifData(context, sourceUri)
        if (!hasReadableCaptureMetadata(exifData)) {
            return false
        }
        return tryWriteCaptureMetadata(context, targetUri, toCaptureMetadata(exifData))
    }

    @JvmStatic
    fun toCaptureMetadata(exifData: ExifData): CaptureMetadata {
        val metadata = CaptureMetadata()
        if (exifData.hasParsedCaptureAttitude) {
            metadata.pitch = exifData.pitch
            metadata.yaw = exifData.yaw
            metadata.roll = exifData.roll
            metadata.hasOrientation = true
        }
        if (exifData.hasParsedGps) {
            metadata.latitude = exifData.latitude
            metadata.longitude = exifData.longitude
            metadata.height = if (exifData.height != 0.0) exifData.height else exifData.altitude
            metadata.hasLocation = true
        }
        return metadata
    }

    private fun hasAttitude(exifData: ExifData): Boolean {
        return exifData.pitch != 0f || exifData.yaw != 0f || exifData.roll != 0f
    }

    private fun parseGpanoAttitude(exifInterface: ExifInterface, exifData: ExifData) {
        val parsed = booleanArrayOf(false)
        parseFloatTag(exifInterface.getAttribute("GPano:PosePitchDegrees")) { value ->
            exifData.pitch = value
            parsed[0] = true
        }
        parseFloatTag(exifInterface.getAttribute("GPano:PoseYawDegrees")) { value ->
            exifData.yaw = value
            parsed[0] = true
        }
        parseFloatTag(exifInterface.getAttribute("GPano:PoseRollDegrees")) { value ->
            exifData.roll = value
            parsed[0] = true
        }
        if (parsed[0]) {
            exifData.hasParsedCaptureAttitude = true
        }
    }

    private fun mapOrientationToRoll(exifInterface: ExifInterface, exifData: ExifData) {
        val orientation = exifInterface.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_UNDEFINED,
        )
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> exifData.roll = 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> exifData.roll = 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> exifData.roll = 270f
            else -> exifData.roll = 0f
        }
    }

    private fun parseFloatTag(value: String?, consumer: (Float) -> Unit) {
        if (value == null) {
            return
        }
        try {
            consumer(value.toFloat())
        } catch (e: NumberFormatException) {
            LogUtil.loggerE(TAG, "invalid float tag: $value")
        }
    }

    private fun parseAttitudeFromUserComment(userComment: String?, exifData: ExifData) {
        if (userComment.isNullOrEmpty()) {
            return
        }
        var json = userComment
        val prefixIndex = userComment.indexOf(META_PREFIX)
        if (prefixIndex >= 0) {
            json = userComment.substring(prefixIndex + META_PREFIX.length).trim()
        } else if (!userComment.trim().startsWith("{")) {
            return
        }
        try {
            val obj = JSONObject(json)
            var parsed = false
            if (obj.has("pitch")) {
                exifData.pitch = obj.getDouble("pitch").toFloat()
                parsed = true
            }
            if (obj.has("yaw")) {
                exifData.yaw = obj.getDouble("yaw").toFloat()
                parsed = true
            }
            if (obj.has("roll")) {
                exifData.roll = obj.getDouble("roll").toFloat()
                parsed = true
            }
            if (parsed) {
                exifData.hasParsedCaptureAttitude = true
            }
        } catch (e: Exception) {
            LogUtil.loggerE(TAG, "parse attitude json failed: $json", e)
        }
    }

    /**
     * 拍照完成后尽力写入元数据；失败返回 false，不抛异常。
     */
    @JvmStatic
    fun tryWriteCaptureMetadata(context: Context?, uri: Uri?, metadata: CaptureMetadata?): Boolean {
        if (context == null || uri == null || metadata == null || !metadata.hasWritableData()) {
            return false
        }
        if (tryWriteByUri(context, uri, metadata)) {
            return true
        }
        val filePath = resolveFilePath(context, uri)
        if (filePath != null) {
            return tryWriteByFile(filePath, metadata)
        }
        return false
    }

    private fun tryWriteByUri(context: Context, uri: Uri, metadata: CaptureMetadata): Boolean {
        var pfd: ParcelFileDescriptor? = null
        try {
            pfd = context.contentResolver.openFileDescriptor(uri, "rw")
            if (pfd == null) {
                return false
            }
            val exif = ExifInterface(pfd.fileDescriptor)
            applyMetadata(exif, metadata)
            exif.saveAttributes()
            return true
        } catch (e: Exception) {
            LogUtil.loggerE(TAG, "write exif by uri failed: $uri", e)
            return false
        } finally {
            try {
                pfd?.close()
            } catch (ignored: IOException) {
            }
        }
    }

    private fun tryWriteByFile(filePath: String, metadata: CaptureMetadata): Boolean {
        try {
            val file = File(filePath)
            if (!file.exists()) {
                return false
            }
            val exif = ExifInterface(filePath)
            applyMetadata(exif, metadata)
            exif.saveAttributes()
            return true
        } catch (e: Exception) {
            LogUtil.loggerE(TAG, "write exif by file failed: $filePath", e)
            return false
        }
    }

    @Throws(IOException::class)
    private fun applyMetadata(exif: ExifInterface, metadata: CaptureMetadata) {
        if (metadata.hasLocation) {
            val location = Location("capture")
            location.latitude = metadata.latitude
            location.longitude = metadata.longitude
            if (metadata.height != 0.0) {
                location.altitude = metadata.height
            }
            exif.setGpsInfo(location)
            exif.setAttribute(
                ExifInterface.TAG_GPS_LATITUDE_REF,
                if (metadata.latitude >= 0) "N" else "S",
            )
            exif.setAttribute(
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                if (metadata.longitude >= 0) "E" else "W",
            )
        }
        if (metadata.hasOrientation) {
            val attitudeJson = "{\"pitch\":" + metadata.pitch +
                    ",\"yaw\":" + metadata.yaw +
                    ",\"roll\":" + metadata.roll + "}"
            exif.setAttribute(ExifInterface.TAG_USER_COMMENT, META_PREFIX + attitudeJson)
        }
    }

    @Nullable
    private fun resolveFilePath(context: Context, uri: Uri): String? {
        if ("file".equals(uri.scheme, ignoreCase = true)) {
            return uri.path
        }
        try {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.MediaStore.MediaColumns.DATA),
                null,
                null,
                null,
            ).use { cursor ->
                if (cursor != null && cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(android.provider.MediaStore.MediaColumns.DATA)
                    if (index >= 0) {
                        return cursor.getString(index)
                    }
                }
            }
        } catch (ignored: Exception) {
        }
        return null
    }

    /**
     * @deprecated 请使用 [tryWriteCaptureMetadata]
     */
    @Deprecated("请使用 tryWriteCaptureMetadata(Context, Uri, CaptureMetadata)")
    @JvmStatic
    fun writeExifByFile(
        filePath: String,
        latitude: Double,
        longitude: Double,
        altitude: Double,
        pitch: Float,
        yaw: Float,
        roll: Float,
    ) {
        val metadata = CaptureMetadata()
        metadata.latitude = latitude
        metadata.longitude = longitude
        metadata.height = altitude
        metadata.hasLocation = true
        metadata.pitch = pitch
        metadata.yaw = yaw
        metadata.roll = roll
        metadata.hasOrientation = true
        tryWriteByFile(filePath, metadata)
    }

    /**
     * @deprecated 请使用 [tryWriteCaptureMetadata]
     */
    @Deprecated("请使用 tryWriteCaptureMetadata(Context, Uri, CaptureMetadata)")
    @JvmStatic
    fun writeExifByUri(
        context: Context,
        uri: Uri,
        latitude: Double,
        longitude: Double,
        altitude: Double,
        pitch: Float,
        yaw: Float,
        roll: Float,
    ) {
        val metadata = CaptureMetadata()
        metadata.latitude = latitude
        metadata.longitude = longitude
        metadata.height = altitude
        metadata.hasLocation = true
        metadata.pitch = pitch
        metadata.yaw = yaw
        metadata.roll = roll
        metadata.hasOrientation = true
        tryWriteCaptureMetadata(context, uri, metadata)
    }
}