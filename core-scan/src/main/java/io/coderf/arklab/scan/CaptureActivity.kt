package io.coderf.arklab.scan

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.zxing.Result
import com.google.zxing.ResultPoint
import com.google.zxing.client.android.Intents
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.CaptureManager
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.scan.R
import io.coderf.arklab.common.base.BaseActivity
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.core.request.LoadingTicket
import io.coderf.arklab.scan.databinding.ActivityCaptureBinding
import io.coderf.arklab.scan.action.DefaultQrCodeActionHandler
import io.coderf.arklab.scan.action.OnQrCodeActionListener
import io.coderf.arklab.scan.action.OnQrCodeRiskListener
import io.coderf.arklab.scan.decode.QRCodeUtil
import io.coderf.arklab.scan.model.QrCodeConfig
import io.coderf.arklab.scan.model.QrCodeHit
import io.coderf.arklab.scan.scan.QrScanConfig
import io.coderf.arklab.scan.scan.QrScanRiskRegistry
import io.coderf.arklab.scan.widget.CustomViewfinderView
import io.coderf.arklab.scan.widget.QrCodeMarkerOverlay
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.common.utils.theme.ThemeAttrs
import io.coderf.arklab.common.viewmodel.EmptyViewModel
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetAction
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetConfig
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetDialog
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min

/**
 * 自定义扫码页：支持冻帧多码点选、页内名单/风险/打开。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2023/11/8 11:10
 * @updated 2026/12/11 16:34
 */
@AndroidEntryPoint
open class CaptureActivity : BaseActivity<EmptyViewModel, ActivityCaptureBinding>() {

    private lateinit var capture: CaptureManager
    private lateinit var scanConfig: QrScanConfig
    private var requestId: Long = -1L
    private var freezeBitmap: Bitmap? = null
    private var pickingMulti: Boolean = false
    private val decodeExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    /** 相册识别占用的 chrome Loading 票据；未占用时为 [LoadingTicket.NONE]。 */
    private var decodeLoadingTicket: LoadingTicket = LoadingTicket.NONE

    /** 与 MediaHelper PICK 一致：系统 Photo Picker */
    private val openGalleryRequest = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            handleImage(uri)
        }
    }

    override fun enableImmersionBar(): Boolean = true

    override fun getLayoutId(): Int = R.layout.activity_capture

    override fun setTitleBar(): String = ""

    override fun hasToolBar(): Boolean = false

    override fun shouldHideStatusBar(): Boolean = true

    override fun initView(savedInstanceState: Bundle?) {
        scanConfig = QrScanConfig.fromIntent(intent)
        requestId = intent?.getLongExtra(QrScanRiskRegistry.EXTRA_REQUEST_ID, -1L) ?: -1L

        binding.scanFlashLight.setOnClickListener { switchFlashLight() }
        binding.scanPhoto.setOnClickListener { openGallery() }

        capture = object : CaptureManager(this, binding.dbvCustom) {
            override fun returnResult(rawResult: BarcodeResult) {
                onCameraBarcode(rawResult)
            }
        }
        capture.initializeFromIntent(intent, savedInstanceState)
        capture.decode()
    }

    override fun initData(bundle: Bundle?) {
        val scanColor = if (scanConfig.scanColor != QrScanConfig.SCAN_COLOR_UNSET) {
            scanConfig.scanColor
        } else {
            ThemeAttrs.primary(this)
        }
        val finder = binding.dbvCustom.findViewById<CustomViewfinderView>(R.id.zxing_viewfinder_view)
        finder.setLineColor(scanColor)
        finder.setScanLineColor(scanColor)

        binding.scanFlashLight.visibility =
            if (scanConfig.showFlashLight && isSupportFlashLight()) View.VISIBLE else View.GONE
        binding.scanPhoto.visibility =
            if (scanConfig.showGallery) View.VISIBLE else View.GONE
    }

    private fun onCameraBarcode(rawResult: BarcodeResult) {
        if (pickingMulti) {
            return
        }
        if (!scanConfig.multiCodePickEnabled) {
            onQrHitSelected(
                QrCodeHit(
                    rawValue = rawResult.text.orEmpty(),
                    sourceKey = "camera",
                ),
            )
            return
        }
        val frame = rawResult.bitmap
        if (frame == null || frame.isRecycled) {
            onQrHitSelected(
                QrCodeHit(
                    rawValue = rawResult.text.orEmpty(),
                    sourceKey = "camera",
                ),
            )
            return
        }
        processDecodedBitmap(frame, "camera_frame", preferText = rawResult.text)
    }

    private fun processDecodedBitmap(
        bitmap: Bitmap,
        sourceKey: String,
        preferText: String? = null,
    ) {
        val results = QRCodeUtil.getAllRawResults(bitmap)
        if (results.isEmpty()) {
            if (!preferText.isNullOrBlank()) {
                onQrHitSelected(
                    QrCodeHit(
                        rawValue = preferText,
                        sourceKey = sourceKey,
                    ),
                )
            } else {
                Toast.makeText(this, "未找到二维码", Toast.LENGTH_SHORT).show()
                resumeScanning()
            }
            return
        }
        val hits = results.mapNotNull { toHit(it, sourceKey) }
        if (hits.isEmpty()) {
            Toast.makeText(this, "未找到二维码", Toast.LENGTH_SHORT).show()
            resumeScanning()
            return
        }
        if (!scanConfig.multiCodePickEnabled || hits.size == 1) {
            onQrHitSelected(hits.first())
            return
        }
        showMultiPick(bitmap, hits)
    }

    private fun showMultiPick(bitmap: Bitmap, hits: List<QrCodeHit>) {
        pickingMulti = true
        binding.dbvCustom.pause()
        freezeBitmap?.takeIf { it !== bitmap && !it.isRecycled }?.recycle()
        freezeBitmap = bitmap

        val qrConfig = scanConfig.effectiveQrCodeConfig()
        val useMarker = qrConfig.multiCodePickMode == QrCodeConfig.MultiCodePickMode.MARKER &&
            QrCodeMarkerOverlay.hitsWithBounds(hits).size == hits.size

        if (!useMarker) {
            showMultiList(hits)
            return
        }

        binding.captureFreezeLayer.visibility = View.VISIBLE
        binding.captureFreezePhoto.setImageBitmap(bitmap)
        binding.previewQrMarkerOverlay.showMarkers(
            binding.captureFreezePhoto,
            hits,
            bitmap.width,
            bitmap.height,
            { hit -> onQrHitSelected(hit) },
            { resumeScanning() },
        )
    }

    private fun showMultiList(hits: List<QrCodeHit>) {
        var selected = false
        val actions = hits.mapIndexed { index, hit ->
            val label = getString(
                R.string.preview_qr_pick_list_item,
                index + 1,
                truncate(hit.rawValue, 36),
            )
            PreviewActionSheetAction("qr_$index", label) { dialog ->
                selected = true
                dialog.dismiss()
                onQrHitSelected(hit)
            }
        }
        val sheet = PreviewActionSheetDialog(this)
            .setConfig(PreviewActionSheetConfig.empty())
            .setActions(actions)
            .build()
        sheet.setOnDismissListener {
            if (!selected) {
                resumeScanning()
            }
        }
        sheet.show()
    }

    /**
     * 选中一码后的处理；可被子类覆盖。
     */
    protected open fun onQrHitSelected(hit: QrCodeHit) {
        clearFreezeUi(recycleBitmap = false)
        val qrConfig = scanConfig.effectiveQrCodeConfig()
        val actionListener = resolveActionListener()
        if (actionListener?.onQrCodeAction(hit) == true) {
            finishWithContent(hit.rawValue)
            return
        }
        if (!scanConfig.handleResultInPage || !qrConfig.defaultActionEnabled) {
            finishWithContent(hit.rawValue)
            return
        }
        DefaultQrCodeActionHandler.handle(
            this,
            hit,
            qrConfig,
            resolveRiskListener(),
        ) { closeHost ->
            if (closeHost) {
                finishWithContent(hit.rawValue)
            } else {
                resumeScanning()
            }
        }
    }

    /**
     * 黑名单风险钩子；子类可覆盖。返回 true 表示已处理。
     * 注册表监听器优先于本方法。
     */
    protected open fun onQrCodeRisk(hit: QrCodeHit): Boolean = false

    private fun resolveActionListener(): OnQrCodeActionListener? {
        return if (requestId > 0) QrScanRiskRegistry.peekAction(requestId) else null
    }

    private fun resolveRiskListener(): OnQrCodeRiskListener {
        val registered = if (requestId > 0) QrScanRiskRegistry.peekRisk(requestId) else null
        return OnQrCodeRiskListener { hit ->
            registered?.onQrCodeRisk(hit) == true || onQrCodeRisk(hit)
        }
    }

    private fun finishWithContent(content: String) {
        val data = Intent(Intents.Scan.ACTION).putExtra(Intents.Scan.RESULT, content)
        setResult(Activity.RESULT_OK, data)
        if (requestId > 0) {
            QrScanRiskRegistry.clear(requestId)
        }
        finish()
    }

    private fun resumeScanning() {
        pickingMulti = false
        clearFreezeUi(recycleBitmap = true)
        try {
            binding.dbvCustom.resume()
            capture.decode()
        } catch (e: Exception) {
            LogUtil.logger(TAG, "恢复扫码失败：$e")
        }
    }

    private fun clearFreezeUi(recycleBitmap: Boolean) {
        binding.previewQrMarkerOverlay.clear()
        binding.captureFreezeLayer.visibility = View.GONE
        binding.captureFreezePhoto.setImageDrawable(null)
        if (recycleBitmap) {
            freezeBitmap?.takeIf { !it.isRecycled }?.recycle()
            freezeBitmap = null
        }
    }

    private fun openGallery() {
        openGalleryRequest.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    private fun handleImage(uri: Uri) {
        showDecodeLoading()
        decodeExecutor.execute {
            try {
                val bitmap = QRCodeUtil.decodeUri(this, uri)
                if (bitmap == null) {
                    mainHandler.post {
                        hideDecodeLoading()
                        Toast.makeText(this, "识别失败", Toast.LENGTH_SHORT).show()
                    }
                    return@execute
                }
                val results = QRCodeUtil.getAllRawResults(bitmap)
                val hits = results.mapNotNull { toHit(it, uri.toString()) }
                mainHandler.post {
                    hideDecodeLoading()
                    if (isFinishing || isDestroyed) {
                        return@post
                    }
                    applyGalleryDecodeResult(bitmap, uri.toString(), hits)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                LogUtil.logger(TAG, "识别失败：$e")
                mainHandler.post {
                    hideDecodeLoading()
                    Toast.makeText(this, "识别失败", Toast.LENGTH_SHORT).show()
                }
            } catch (oom: OutOfMemoryError) {
                LogUtil.logger(TAG, "识别失败 OOM：$oom")
                mainHandler.post {
                    hideDecodeLoading()
                    Toast.makeText(this, "图片过大，识别失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /** 相册识别 Loading 写入 chrome，由宿主渲染。 */
    private fun showDecodeLoading() {
        hideDecodeLoading()
        decodeLoadingTicket = mViewModel.openLoading(
            getString(R.string.preview_qr_recognizing),
            true,
            LoadingCancelPolicy.None,
        )
    }

    /** 关闭本次相册识别 Loading。 */
    private fun hideDecodeLoading() {
        if (!decodeLoadingTicket.isActive) {
            return
        }
        mViewModel.closeLoading(decodeLoadingTicket)
        decodeLoadingTicket = LoadingTicket.NONE
    }

    private fun applyGalleryDecodeResult(
        bitmap: Bitmap,
        sourceKey: String,
        hits: List<QrCodeHit>,
    ) {
        if (hits.isEmpty()) {
            Toast.makeText(this, "未找到二维码", Toast.LENGTH_SHORT).show()
            resumeScanning()
            return
        }
        if (!scanConfig.multiCodePickEnabled || hits.size == 1) {
            onQrHitSelected(hits.first())
            return
        }
        showMultiPick(bitmap, hits)
    }

    private fun switchFlashLight() {
        if (!isSupportFlashLight()) {
            Toast.makeText(this, "您的设备不支持手电筒功能", Toast.LENGTH_SHORT).show()
            return
        }
        if (binding.scanFlashLight.isSelected) {
            binding.scanFlashLight.isSelected = false
            binding.dbvCustom.setTorchOff()
        } else {
            binding.scanFlashLight.isSelected = true
            binding.dbvCustom.setTorchOn()
        }
    }

    private fun isSupportFlashLight(): Boolean {
        return packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
    }

    override fun onResume() {
        super.onResume()
        if (!pickingMulti) {
            capture.onResume()
        }
    }

    override fun onPause() {
        super.onPause()
        capture.onPause()
    }

    override fun onDestroy() {
        hideDecodeLoading()
        decodeExecutor.shutdownNow()
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
        capture.onDestroy()
        if (requestId > 0) {
            QrScanRiskRegistry.clear(requestId)
        }
        freezeBitmap?.takeIf { !it.isRecycled }?.recycle()
        freezeBitmap = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        capture.onSaveInstanceState(outState)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        capture.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (pickingMulti && keyCode == KeyEvent.KEYCODE_BACK) {
            resumeScanning()
            return true
        }
        return binding.dbvCustom.onKeyDown(keyCode, event) || super.onKeyDown(keyCode, event)
    }

    companion object {
        private fun toHit(result: Result, sourceKey: String): QrCodeHit? {
            val raw = result.text?.takeIf { it.isNotBlank() } ?: return null
            return QrCodeHit(
                rawValue = raw,
                formatName = result.barcodeFormat?.name,
                boundsInBitmap = pointsToBounds(result.resultPoints),
                sourceKey = sourceKey,
            )
        }

        private fun pointsToBounds(points: Array<ResultPoint>?): RectF? {
            if (points.isNullOrEmpty()) {
                return null
            }
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = Float.MIN_VALUE
            var maxY = Float.MIN_VALUE
            var any = false
            for (p in points) {
                any = true
                minX = min(minX, p.x)
                minY = min(minY, p.y)
                maxX = max(maxX, p.x)
                maxY = max(maxY, p.y)
            }
            if (!any) {
                return null
            }
            val pad = max(8f, (maxX - minX) * 0.08f)
            return RectF(minX - pad, minY - pad, maxX + pad, maxY + pad)
        }

        private fun truncate(text: String, maxLen: Int): String {
            val t = text.trim()
            return if (t.length <= maxLen) t else t.substring(0, maxLen) + "…"
        }
    }
}
