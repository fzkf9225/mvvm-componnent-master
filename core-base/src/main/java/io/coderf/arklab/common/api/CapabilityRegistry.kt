package io.coderf.arklab.common.api

import android.content.Context
import android.widget.Toast
import io.coderf.arklab.common.inter.AttachmentPreviewLauncher
import io.coderf.arklab.common.inter.AttachmentVideoLauncher
import io.coderf.arklab.common.inter.InternalPageOpener
import io.coderf.arklab.common.inter.QrScanBridgeLauncher

/**
 * 可选能力注册表：预览、视频、内置页、扫码 Bridge。
 *
 * 对应模块接入后注册实现；未接入时调用方给出明确失败提示。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
object CapabilityRegistry {

    @Volatile
    private var previewLauncher: AttachmentPreviewLauncher? = null

    @Volatile
    private var videoLauncher: AttachmentVideoLauncher? = null

    @Volatile
    private var internalPageOpener: InternalPageOpener? = null

    @Volatile
    private var qrScanBridgeLauncher: QrScanBridgeLauncher? = null

    /** 注册大图预览实现 */
    @JvmStatic
    fun setPreviewLauncher(launcher: AttachmentPreviewLauncher?) {
        previewLauncher = launcher
    }

    /** 注册视频播放实现 */
    @JvmStatic
    fun setVideoLauncher(launcher: AttachmentVideoLauncher?) {
        videoLauncher = launcher
    }

    /** 注册应用内页面打开实现 */
    @JvmStatic
    fun setInternalPageOpener(opener: InternalPageOpener?) {
        internalPageOpener = opener
    }

    /** 注册 WebView 扫码 Bridge 启动器 */
    @JvmStatic
    fun setQrScanBridgeLauncher(launcher: QrScanBridgeLauncher?) {
        qrScanBridgeLauncher = launcher
    }

    @JvmStatic
    fun previewLauncher(): AttachmentPreviewLauncher? = previewLauncher

    @JvmStatic
    fun videoLauncher(): AttachmentVideoLauncher? = videoLauncher

    @JvmStatic
    fun internalPageOpener(): InternalPageOpener? = internalPageOpener

    @JvmStatic
    fun qrScanBridgeLauncher(): QrScanBridgeLauncher? = qrScanBridgeLauncher

    /** 未接入预览模块时的提示 */
    @JvmStatic
    fun toastPreviewMissing(context: Context) {
        Toast.makeText(context, "未接入大图预览模块", Toast.LENGTH_SHORT).show()
    }

    /** 未接入视频模块时的提示 */
    @JvmStatic
    fun toastVideoMissing(context: Context) {
        Toast.makeText(context, "未接入视频播放模块", Toast.LENGTH_SHORT).show()
    }
}
