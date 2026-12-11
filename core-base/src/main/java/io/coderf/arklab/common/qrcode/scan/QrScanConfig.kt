package io.coderf.arklab.common.qrcode.scan

import android.content.Intent
import android.os.Bundle
import androidx.annotation.ColorInt
import com.journeyapps.barcodescanner.ScanOptions
import io.coderf.arklab.common.qrcode.model.QrCodeConfig
import io.coderf.arklab.common.widget.gallery.config.PreviewGalleryConfig

/**
 * 扫码页启动配置：UI / ZXing 参数 + 共用 [QrCodeConfig]。
 *
 * <p>Intent Extra key 仅在本类维护；[io.coderf.arklab.common.activity.CaptureActivity]
 * 通过 [fromIntent] 读取后应用 UI。</p>
 *
 * @author fz
 * @version 2.1
 * @since 1.0
 * @created 2026/8/27 16:44
 * @updated 2026/12/11 16:34
 */
class QrScanConfig private constructor() {

    @ColorInt
    var scanColor: Int = SCAN_COLOR_UNSET
        private set
    var showFlashLight: Boolean = true
        private set
    var showGallery: Boolean = true
        private set
    var beepEnabled: Boolean = true
        private set
    var torchEnabled: Boolean = false
        private set
    var orientationLocked: Boolean = false
        private set
    var prompt: String? = ""
        private set
    var barcodeFormats: Collection<String> = listOf(ScanOptions.QR_CODE)
        private set

    /** 冻帧多码点选；false 时相机/相册均只取一码 */
    var multiCodePickEnabled: Boolean = true
        private set

    /**
     * 识码结果处理；null 表示使用 [PreviewGalleryConfig.getGlobalQrCodeConfig]。
     */
    var qrCodeConfig: QrCodeConfig? = null
        private set

    /**
     * 在扫码页内执行默认打开/风险处理；
     * false 时只 [android.app.Activity.setResult] 回传选中文本（如 WebView H5）。
     */
    var handleResultInPage: Boolean = true
        private set

    fun setScanColor(@ColorInt scanColor: Int): QrScanConfig {
        this.scanColor = scanColor
        return this
    }

    fun setShowFlashLight(showFlashLight: Boolean): QrScanConfig {
        this.showFlashLight = showFlashLight
        return this
    }

    fun setShowGallery(showGallery: Boolean): QrScanConfig {
        this.showGallery = showGallery
        return this
    }

    fun setBeepEnabled(beepEnabled: Boolean): QrScanConfig {
        this.beepEnabled = beepEnabled
        return this
    }

    fun setTorchEnabled(torchEnabled: Boolean): QrScanConfig {
        this.torchEnabled = torchEnabled
        return this
    }

    fun setOrientationLocked(orientationLocked: Boolean): QrScanConfig {
        this.orientationLocked = orientationLocked
        return this
    }

    fun setPrompt(prompt: String?): QrScanConfig {
        this.prompt = prompt
        return this
    }

    fun setBarcodeFormats(barcodeFormats: Collection<String>?): QrScanConfig {
        this.barcodeFormats = barcodeFormats?.takeIf { it.isNotEmpty() }
            ?: listOf(ScanOptions.QR_CODE)
        return this
    }

    fun setBarcodeFormats(vararg formats: String): QrScanConfig {
        this.barcodeFormats = if (formats.isEmpty()) {
            listOf(ScanOptions.QR_CODE)
        } else {
            formats.toList()
        }
        return this
    }

    fun setMultiCodePickEnabled(enabled: Boolean): QrScanConfig {
        this.multiCodePickEnabled = enabled
        return this
    }

    fun setQrCodeConfig(config: QrCodeConfig?): QrScanConfig {
        this.qrCodeConfig = config
        return this
    }

    fun setHandleResultInPage(handleResultInPage: Boolean): QrScanConfig {
        this.handleResultInPage = handleResultInPage
        return this
    }

    /** 单次配置优先，否则全局识码配置 */
    fun effectiveQrCodeConfig(): QrCodeConfig {
        return qrCodeConfig ?: PreviewGalleryConfig.getGlobalQrCodeConfig()
    }

    fun copy(): QrScanConfig {
        return defaults()
            .setScanColor(scanColor)
            .setShowFlashLight(showFlashLight)
            .setShowGallery(showGallery)
            .setBeepEnabled(beepEnabled)
            .setTorchEnabled(torchEnabled)
            .setOrientationLocked(orientationLocked)
            .setPrompt(prompt)
            .setBarcodeFormats(barcodeFormats)
            .setMultiCodePickEnabled(multiCodePickEnabled)
            .setQrCodeConfig(qrCodeConfig)
            .setHandleResultInPage(handleResultInPage)
    }

    fun writeToIntent(intent: Intent) {
        if (scanColor != SCAN_COLOR_UNSET) {
            intent.putExtra(EXTRA_SCAN_COLOR, scanColor)
        }
        intent.putExtra(EXTRA_SHOW_FLASH_LIGHT, showFlashLight)
        intent.putExtra(EXTRA_SHOW_GALLERY, showGallery)
        intent.putExtra(EXTRA_MULTI_CODE_PICK, multiCodePickEnabled)
        intent.putExtra(EXTRA_HANDLE_RESULT_IN_PAGE, handleResultInPage)
        writeQrCodeConfig(intent, effectiveQrCodeConfig())
    }

    companion object {
        const val SCAN_COLOR_UNSET: Int = 0

        /** 扫描框与扫描线颜色 */
        const val EXTRA_SCAN_COLOR: String = "scanColor"

        /** 是否显示底部闪光灯按钮，默认 true */
        const val EXTRA_SHOW_FLASH_LIGHT: String = "showFlashLight"

        /** 是否显示底部相册识码按钮，默认 true */
        const val EXTRA_SHOW_GALLERY: String = "showGallery"

        const val EXTRA_MULTI_CODE_PICK: String = "arklab_qr_multi_code_pick"
        const val EXTRA_HANDLE_RESULT_IN_PAGE: String = "arklab_qr_handle_in_page"
        const val EXTRA_QR_CONFIRM: String = "arklab_qr_confirm_before_open"
        const val EXTRA_QR_DEFAULT_ACTION: String = "arklab_qr_default_action"
        const val EXTRA_QR_HTTP_MODE: String = "arklab_qr_http_mode"
        const val EXTRA_QR_MULTI_MODE: String = "arklab_qr_multi_mode"
        const val EXTRA_QR_DENY_ENABLED: String = "arklab_qr_deny_enabled"
        const val EXTRA_QR_ALLOW_ENABLED: String = "arklab_qr_allow_enabled"
        const val EXTRA_QR_DENY_HOSTS: String = "arklab_qr_deny_hosts"
        const val EXTRA_QR_ALLOW_HOSTS: String = "arklab_qr_allow_hosts"
        const val EXTRA_QR_MENU_TEXT: String = "arklab_qr_menu_text"

        @Volatile
        private var globalDefaults: QrScanConfig? = null

        @JvmStatic
        fun defaults(): QrScanConfig = QrScanConfig()

        @JvmStatic
        fun setGlobalDefaults(config: QrScanConfig?) {
            globalDefaults = config?.copy()
        }

        @JvmStatic
        fun getGlobalDefaults(): QrScanConfig {
            return globalDefaults?.copy() ?: defaults()
        }

        /**
         * 合并：全局默认 ← 单次覆盖（非默认字段由 [overlay] 写入 Intent 后读回）。
         * 启动时用 [fromIntent] 直接读 Intent。
         */
        @JvmStatic
        fun fromIntent(intent: Intent?): QrScanConfig {
            val base = getGlobalDefaults()
            if (intent == null) {
                return base
            }
            if (intent.hasExtra(EXTRA_SCAN_COLOR)) {
                base.setScanColor(intent.getIntExtra(EXTRA_SCAN_COLOR, SCAN_COLOR_UNSET))
            }
            if (intent.hasExtra(EXTRA_SHOW_FLASH_LIGHT)) {
                base.setShowFlashLight(
                    intent.getBooleanExtra(EXTRA_SHOW_FLASH_LIGHT, true),
                )
            }
            if (intent.hasExtra(EXTRA_SHOW_GALLERY)) {
                base.setShowGallery(intent.getBooleanExtra(EXTRA_SHOW_GALLERY, true))
            }
            if (intent.hasExtra(EXTRA_MULTI_CODE_PICK)) {
                base.setMultiCodePickEnabled(
                    intent.getBooleanExtra(EXTRA_MULTI_CODE_PICK, true),
                )
            }
            if (intent.hasExtra(EXTRA_HANDLE_RESULT_IN_PAGE)) {
                base.setHandleResultInPage(
                    intent.getBooleanExtra(EXTRA_HANDLE_RESULT_IN_PAGE, true),
                )
            }
            if (intent.hasExtra(EXTRA_QR_DEFAULT_ACTION) ||
                intent.hasExtra(EXTRA_QR_DENY_ENABLED) ||
                intent.hasExtra(EXTRA_QR_ALLOW_ENABLED)
            ) {
                base.setQrCodeConfig(readQrCodeConfig(intent))
            }
            return base
        }

        @JvmStatic
        fun fromBundle(bundle: Bundle?): QrScanConfig {
            if (bundle == null) {
                return getGlobalDefaults()
            }
            val intent = Intent().putExtras(bundle)
            return fromIntent(intent)
        }

        private fun writeQrCodeConfig(intent: Intent, config: QrCodeConfig) {
            intent.putExtra(EXTRA_QR_CONFIRM, config.confirmBeforeOpen)
            intent.putExtra(EXTRA_QR_DEFAULT_ACTION, config.defaultActionEnabled)
            intent.putExtra(EXTRA_QR_HTTP_MODE, config.httpOpenMode.name)
            intent.putExtra(EXTRA_QR_MULTI_MODE, config.multiCodePickMode.name)
            intent.putExtra(EXTRA_QR_DENY_ENABLED, config.denyListEnabled)
            intent.putExtra(EXTRA_QR_ALLOW_ENABLED, config.allowListEnabled)
            intent.putExtra(EXTRA_QR_DENY_HOSTS, ArrayList(config.denyHosts))
            intent.putExtra(EXTRA_QR_ALLOW_HOSTS, ArrayList(config.allowHosts))
            if (config.menuText != null) {
                intent.putExtra(EXTRA_QR_MENU_TEXT, config.menuText)
            }
        }

        private fun readQrCodeConfig(intent: Intent): QrCodeConfig {
            val httpMode = runCatching {
                QrCodeConfig.HttpOpenMode.valueOf(
                    intent.getStringExtra(EXTRA_QR_HTTP_MODE)
                        ?: QrCodeConfig.HttpOpenMode.INTERNAL_WEBVIEW.name,
                )
            }.getOrDefault(QrCodeConfig.HttpOpenMode.INTERNAL_WEBVIEW)
            val multiMode = runCatching {
                QrCodeConfig.MultiCodePickMode.valueOf(
                    intent.getStringExtra(EXTRA_QR_MULTI_MODE)
                        ?: QrCodeConfig.MultiCodePickMode.MARKER.name,
                )
            }.getOrDefault(QrCodeConfig.MultiCodePickMode.MARKER)
            @Suppress("UNCHECKED_CAST")
            val deny = (intent.getSerializableExtra(EXTRA_QR_DENY_HOSTS) as? ArrayList<String>)
                ?.toSet()
                ?: emptySet()
            @Suppress("UNCHECKED_CAST")
            val allow = (intent.getSerializableExtra(EXTRA_QR_ALLOW_HOSTS) as? ArrayList<String>)
                ?.toSet()
                ?: emptySet()
            return QrCodeConfig(
                enabled = true,
                defaultActionEnabled = intent.getBooleanExtra(EXTRA_QR_DEFAULT_ACTION, true),
                confirmBeforeOpen = intent.getBooleanExtra(EXTRA_QR_CONFIRM, false),
                httpOpenMode = httpMode,
                menuText = intent.getStringExtra(EXTRA_QR_MENU_TEXT),
                multiCodePickMode = multiMode,
                denyListEnabled = intent.getBooleanExtra(EXTRA_QR_DENY_ENABLED, false),
                denyHosts = deny,
                allowListEnabled = intent.getBooleanExtra(EXTRA_QR_ALLOW_ENABLED, false),
                allowHosts = allow,
            )
        }
    }
}
