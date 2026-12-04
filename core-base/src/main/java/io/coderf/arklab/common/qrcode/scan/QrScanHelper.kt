package io.coderf.arklab.common.qrcode.scan

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.fragment.app.Fragment
import com.google.zxing.client.android.Intents
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanIntentResult
import com.journeyapps.barcodescanner.ScanOptions
import io.coderf.arklab.common.activity.CaptureActivity
import io.coderf.arklab.common.qrcode.action.OnQrCodeActionListener
import io.coderf.arklab.common.qrcode.action.OnQrCodeRiskListener

/**
 * 一键启动 [CaptureActivity] 并订阅扫码结果。
 * 名单 / 风险 / 打开由扫码页内处理；本类只负责 launch 与回调。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/8/27
 * @updated 2026/12/4 14:38
 */
class QrScanHelper {

    fun interface Callback {
        fun onSuccess(content: String)

        fun onCancel() {}

        fun onError(message: String) {}
    }

    private val launcher: ActivityResultLauncher<ScanOptions>
    private var defaultConfig: QrScanConfig? = null
    private var actionListener: OnQrCodeActionListener? = null
    private var riskListener: OnQrCodeRiskListener? = null

    constructor(activity: ComponentActivity, callback: Callback) {
        launcher = activity.registerForActivityResult(ScanContract()) { result ->
            dispatchResult(result, callback)
        }
    }

    constructor(fragment: Fragment, callback: Callback) {
        launcher = fragment.registerForActivityResult(ScanContract()) { result ->
            dispatchResult(result, callback)
        }
    }

    fun setDefaultConfig(config: QrScanConfig?): QrScanHelper {
        defaultConfig = config
        return this
    }

    /** 可选：注入页内动作/风险回调（短生命周期，按 requestId 注册） */
    fun setOnQrCodeActionListener(listener: OnQrCodeActionListener?): QrScanHelper {
        actionListener = listener
        return this
    }

    fun setOnQrCodeRiskListener(listener: OnQrCodeRiskListener?): QrScanHelper {
        riskListener = listener
        return this
    }

    fun launch() {
        launch(defaultConfig ?: QrScanConfig.getGlobalDefaults())
    }

    fun launch(config: QrScanConfig) {
        val requestId = QrScanRiskRegistry.nextRequestId()
        QrScanRiskRegistry.put(requestId, actionListener, riskListener)
        val options = buildScanOptions(config, requestId)
        launcher.launch(options)
    }

    companion object {
        @JvmStatic
        @JvmOverloads
        fun buildScanOptions(
            config: QrScanConfig,
            requestId: Long = QrScanRiskRegistry.nextRequestId(),
        ): ScanOptions {
            val options = ScanOptions()
            options.setCaptureActivity(CaptureActivity::class.java)
            options.setBeepEnabled(config.beepEnabled)
            options.setBarcodeImageEnabled(false)
            options.setTorchEnabled(config.torchEnabled)
            options.setOrientationLocked(config.orientationLocked)
            options.setPrompt(config.prompt ?: "")
            options.setCameraId(0)
            val formats = config.barcodeFormats
            if (formats.isNotEmpty()) {
                options.setDesiredBarcodeFormats(formats.toList())
            } else {
                options.setDesiredBarcodeFormats(listOf(ScanOptions.QR_CODE))
            }
            val extras = Intent()
            config.writeToIntent(extras)
            extras.putExtra(QrScanRiskRegistry.EXTRA_REQUEST_ID, requestId)
            for (key in extras.extras?.keySet().orEmpty()) {
                options.addExtra(key, extras.extras?.get(key))
            }
            return options
        }

        private fun dispatchResult(result: ScanIntentResult, callback: Callback) {
            val content = result.contents
            if (content != null) {
                callback.onSuccess(content)
                return
            }
            val original = result.originalIntent
            if (original != null && original.hasExtra(Intents.Scan.MISSING_CAMERA_PERMISSION)) {
                callback.onError("无摄像头权限")
                return
            }
            callback.onCancel()
        }
    }
}
