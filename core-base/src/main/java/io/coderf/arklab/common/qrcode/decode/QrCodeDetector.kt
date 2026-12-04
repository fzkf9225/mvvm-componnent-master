package io.coderf.arklab.common.qrcode.decode

import android.graphics.Bitmap
import android.graphics.RectF
import com.google.zxing.Result
import com.google.zxing.ResultPoint
import io.coderf.arklab.common.qrcode.model.QrCodeHit
import io.coderf.arklab.common.qrcode.model.QrCodeScanResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

/**
 * 异步识码：协程解码 + 按 sourceKey 缓存；支持多码；宿主销毁时 [cancelAll]。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 14:14
 */
class QrCodeDetector {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val cache = ConcurrentHashMap<String, QrCodeScanResult>()
    private val jobs = ConcurrentHashMap<String, Job>()

    /**
     * @param bitmapProvider 在后台线程调用；可返回 ImageView 当前 Drawable 对应 Bitmap
     * @param callback 主线程回调；无码时 hits 为空（静默兜底）
     */
    fun detect(
        sourceKey: String,
        bitmapProvider: () -> Bitmap?,
        callback: (QrCodeScanResult) -> Unit,
    ) {
        cache[sourceKey]?.let { cached ->
            scope.launch(Dispatchers.Main.immediate) {
                callback(cached.copy(fromCache = true))
            }
            return
        }
        jobs[sourceKey]?.cancel()
        jobs[sourceKey] = scope.launch {
            val result = try {
                val bitmap = bitmapProvider()
                if (bitmap == null || bitmap.isRecycled) {
                    QrCodeScanResult(sourceKey)
                } else {
                    decode(sourceKey, bitmap)
                }
            } catch (_: Exception) {
                QrCodeScanResult(sourceKey)
            }
            cache[sourceKey] = result
            withContext(Dispatchers.Main) {
                callback(result)
            }
        }
    }

    fun cancel(sourceKey: String) {
        jobs.remove(sourceKey)?.cancel()
    }

    fun cancelAll() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        scope.coroutineContext.cancelChildren()
    }

    fun clearCache() {
        cache.clear()
    }

    private fun decode(sourceKey: String, source: Bitmap): QrCodeScanResult {
        var scaled: Bitmap? = null
        try {
            val target = scaleForDecode(source).also {
                if (it !== source) scaled = it
            }
            val scaleX = source.width / target.width.toFloat()
            val scaleY = source.height / target.height.toFloat()
            val zxingResults: List<Result> = QRCodeUtil.getAllRawResults(target)
            if (zxingResults.isEmpty()) {
                return QrCodeScanResult(
                    sourceKey = sourceKey,
                    bitmapWidth = source.width,
                    bitmapHeight = source.height,
                )
            }
            val hits = zxingResults.mapNotNull { zxingResult ->
                val raw = zxingResult.text?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val bounds = pointsToBounds(zxingResult.resultPoints)?.let { rect ->
                    RectF(
                        rect.left * scaleX,
                        rect.top * scaleY,
                        rect.right * scaleX,
                        rect.bottom * scaleY,
                    )
                }
                QrCodeHit(
                    rawValue = raw,
                    formatName = zxingResult.barcodeFormat?.name,
                    boundsInBitmap = bounds,
                    sourceKey = sourceKey,
                )
            }
            return QrCodeScanResult(
                sourceKey = sourceKey,
                hits = hits,
                bitmapWidth = source.width,
                bitmapHeight = source.height,
            )
        } finally {
            scaled?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    private fun scaleForDecode(source: Bitmap, maxSide: Int = MAX_DECODE_SIDE): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxSide) {
            return source
        }
        val scale = maxSide / longest.toFloat()
        val w = max(1, (source.width * scale).toInt())
        val h = max(1, (source.height * scale).toInt())
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    private fun pointsToBounds(points: Array<ResultPoint>?): RectF? {
        if (points.isNullOrEmpty()) {
            return null
        }
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE
        for (p in points) {
            if (p == null) continue
            minX = min(minX, p.x)
            minY = min(minY, p.y)
            maxX = max(maxX, p.x)
            maxY = max(maxY, p.y)
        }
        if (minX == Float.MAX_VALUE) {
            return null
        }
        // 略微外扩，便于点选
        val pad = max(8f, (maxX - minX) * 0.08f)
        return RectF(minX - pad, minY - pad, maxX + pad, maxY + pad)
    }

    companion object {
        private const val MAX_DECODE_SIDE = 1280
    }
}
