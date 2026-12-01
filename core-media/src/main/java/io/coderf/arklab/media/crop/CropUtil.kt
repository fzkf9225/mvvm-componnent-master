package io.coderf.arklab.media.crop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.net.Uri
import android.text.TextUtils
import androidx.exifinterface.media.ExifInterface
import io.coderf.arklab.media.utils.MediaUtil
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.core.graphics.scale
import androidx.core.graphics.createBitmap

/**
 * 图片裁剪工具方法：解码、EXIF 纠正、按矩阵裁剪、圆形蒙版、保存文件。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/7/31 15:51
 * @updated 2026/12/1
 */
object CropUtil {

    /** 解码时最长边上限，避免 OOM */
    private const val MAX_DECODE_SIZE = 4096

    /**
     * 从 Uri 或 File 路径加载并按 EXIF 纠正方向的 Bitmap
     */
    @JvmStatic
    fun loadBitmap(
        context: Context,
        sourceUri: Uri?,
        sourcePath: String?,
    ): Bitmap? {
        try {
            if (sourceUri != null) {
                return decodeUri(context, sourceUri)
            }
            if (!TextUtils.isEmpty(sourcePath)) {
                val path = sourcePath ?: return null
                val oriented = MediaUtil.orientation(path, MAX_DECODE_SIZE)
                if (oriented != null) {
                    return oriented
                }
                return decodeFilePath(path)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    @Throws(Exception::class)
    private fun decodeUri(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        context.contentResolver.openInputStream(uri).use { inputStream ->
            if (inputStream == null) {
                return null
            }
            BitmapFactory.decodeStream(inputStream, null, bounds)
        }
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_SIZE)
        val options = BitmapFactory.Options()
        options.inSampleSize = sample
        options.inPreferredConfig = Bitmap.Config.ARGB_8888
        val bitmap: Bitmap?
        context.contentResolver.openInputStream(uri).use { inputStream ->
            if (inputStream == null) {
                return null
            }
            bitmap = BitmapFactory.decodeStream(inputStream, null, options)
        }
        if (bitmap == null) {
            return null
        }
        var orientation = ExifInterface.ORIENTATION_NORMAL
        try {
            context.contentResolver.openInputStream(uri).use { inputStream ->
                if (inputStream != null) {
                    val exif = ExifInterface(inputStream)
                    orientation = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                }
            }
        } catch (_: Exception) {
        }
        return applyExifOrientation(bitmap, orientation)
    }

    private fun decodeFilePath(path: String): Bitmap? {
        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        BitmapFactory.decodeFile(path, bounds)
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_SIZE)
        val options = BitmapFactory.Options()
        options.inSampleSize = sample
        options.inPreferredConfig = Bitmap.Config.ARGB_8888
        return BitmapFactory.decodeFile(path, options)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxSide: Int): Int {
        var inSampleSize = 1
        var max = max(width, height)
        while (max / inSampleSize > maxSide) {
            inSampleSize *= 2
        }
        return max(1, inSampleSize)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }

            else -> return bitmap
        }
        val result = Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true,
        )
        if (result !== bitmap) {
            bitmap.recycle()
        }
        return result
    }

    /**
     * 根据 ShapeableImageView 矩阵与裁剪框，从源图裁出区域
     */
    @JvmStatic
    fun cropBitmap(
        sourceBitmap: Bitmap,
        imageMatrix: Matrix,
        cropRect: RectF,
        cropShape: CropShapeEnum,
        maxOutputSize: Int,
    ): Bitmap? {
        val inverse = Matrix()
        if (!imageMatrix.invert(inverse)) {
            return null
        }
        val srcRect = RectF(cropRect)
        inverse.mapRect(srcRect)

        val left = max(0, srcRect.left.roundToInt())
        val top = max(0, srcRect.top.roundToInt())
        val right = min(sourceBitmap.width, srcRect.right.roundToInt())
        val bottom = min(sourceBitmap.height, srcRect.bottom.roundToInt())
        val width = right - left
        val height = bottom - top
        if (width <= 0 || height <= 0) {
            return null
        }

        var cropped = Bitmap.createBitmap(sourceBitmap, left, top, width, height)
        if (maxOutputSize > 0) {
            val maxSide = max(cropped.width, cropped.height)
            if (maxSide > maxOutputSize) {
                val scale = maxOutputSize * 1f / maxSide
                val outW = max(1, (cropped.width * scale).roundToInt())
                val outH = max(1, (cropped.height * scale).roundToInt())
                val scaled = cropped.scale(outW, outH)
                if (scaled !== cropped) {
                    cropped.recycle()
                }
                cropped = scaled
            }
        }

        if (cropShape == CropShapeEnum.CIRCLE) {
            val circle = toCircleBitmap(cropped)
            if (circle !== cropped) {
                cropped.recycle()
            }
            return circle
        }
        return cropped
    }

    @JvmStatic
    fun toCircleBitmap(source: Bitmap): Bitmap {
        val size = min(source.width, source.height)
        val output = createBitmap(size, size)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        path.addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW)
        canvas.drawPath(path, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val left = (source.width - size) / 2
        val top = (source.height - size) / 2
        canvas.drawBitmap(source, -left.toFloat(), -top.toFloat(), paint)
        return output
    }

    @JvmStatic
    fun saveBitmap(bitmap: Bitmap, outFile: File, isPng: Boolean): Boolean {
        val parent = outFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        return try {
            FileOutputStream(outFile).use { fos ->
                if (isPng) {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                } else {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
                fos.flush()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    @JvmStatic
    fun resolveOutputFile(
        outputDir: String,
        outputFileName: String?,
        cropShape: CropShapeEnum,
    ): File {
        val dir = File(outputDir)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val preferPng = cropShape == CropShapeEnum.CIRCLE
        val extension = if (preferPng) {
            ImageCropBuilder.DEFAULT_OUTPUT_EXTENSION_PNG
        } else {
            ImageCropBuilder.DEFAULT_OUTPUT_EXTENSION_JPG
        }
        val name = if (TextUtils.isEmpty(outputFileName)) {
            "CROP_" + MediaUtil.getCurrentTime() + extension
        } else {
            var resolvedName = outputFileName
            if (resolvedName != null && !resolvedName.contains(".")) {
                resolvedName += extension
            }
            resolvedName ?: ("CROP_" + MediaUtil.getCurrentTime() + extension)
        }
        return File(dir, name)
    }
}