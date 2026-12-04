package io.coderf.arklab.common.widget.gallery.helper

import android.content.Context
import android.view.View
import io.coderf.arklab.common.R
import io.coderf.arklab.common.qrcode.action.DefaultQrCodeActionHandler
import io.coderf.arklab.common.qrcode.action.OnQrCodeActionListener
import io.coderf.arklab.common.qrcode.action.OnQrCodeRiskListener
import io.coderf.arklab.common.qrcode.decode.QrCodeBitmapUtil
import io.coderf.arklab.common.qrcode.decode.QrCodeDetector
import io.coderf.arklab.common.qrcode.model.QrCodeConfig
import io.coderf.arklab.common.qrcode.model.QrCodeConfig.MultiCodePickMode
import io.coderf.arklab.common.qrcode.model.QrCodeHit
import io.coderf.arklab.common.qrcode.model.QrCodeScanResult
import io.coderf.arklab.common.qrcode.widget.QrCodeMarkerOverlay
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetAction
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetConfig
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetDialog
import io.coderf.arklab.common.widget.gallery.impl.PhotoView

/**
 * 大图预览长按：可选保存 + 长按触发识码后动态加入「识别图中二维码」。
 * 单码直接处理且不画框；多码点击菜单后画框点选（无包围盒或配置为 LIST 时用列表）。
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 14:14
 */
object PreviewLongPressHelper {

    /**
     * @return 是否已消费长按
     */
    @JvmStatic
    @JvmOverloads
    fun handle(
        anchor: View,
        photoView: PhotoView,
        sourceKey: String?,
        canSave: Boolean,
        saveConfig: PreviewActionSheetConfig?,
        onSaveConfirm: Runnable?,
        qrConfig: QrCodeConfig,
        detector: QrCodeDetector?,
        qrActionListener: OnQrCodeActionListener?,
        qrRiskListener: OnQrCodeRiskListener? = null,
    ): Boolean {
        val qrEnabled = qrConfig.enabled && detector != null
        if (!canSave && !qrEnabled) {
            return false
        }
        // 长按前清掉可能残留的多码遮罩
        QrCodeMarkerOverlay.findFrom(photoView)?.clear()

        if (!qrEnabled) {
            if (canSave && onSaveConfirm != null) {
                showSheet(
                    context = anchor.context,
                    photoView = photoView,
                    saveConfig = saveConfig,
                    showSave = true,
                    onSaveConfirm = onSaveConfirm,
                    scanResult = null,
                    qrConfig = qrConfig,
                    qrActionListener = qrActionListener,
                    qrRiskListener = qrRiskListener,
                )
                return true
            }
            return false
        }

        val key = sourceKey?.takeIf { it.isNotBlank() }
            ?: "preview_${System.identityHashCode(photoView)}"
        detector!!.detect(
            key,
            { QrCodeBitmapUtil.fromImageView(photoView) },
        ) { result ->
            if (!anchor.isAttachedToWindow) {
                return@detect
            }
            if (!canSave && !result.hasQrCode) {
                return@detect
            }
            showSheet(
                context = anchor.context,
                photoView = photoView,
                saveConfig = saveConfig,
                showSave = canSave && onSaveConfirm != null,
                onSaveConfirm = onSaveConfirm,
                scanResult = result.takeIf { it.hasQrCode },
                qrConfig = qrConfig,
                qrActionListener = qrActionListener,
                qrRiskListener = qrRiskListener,
            )
        }
        return true
    }

    private fun showSheet(
        context: Context,
        photoView: PhotoView,
        saveConfig: PreviewActionSheetConfig?,
        showSave: Boolean,
        onSaveConfirm: Runnable?,
        scanResult: QrCodeScanResult?,
        qrConfig: QrCodeConfig,
        qrActionListener: OnQrCodeActionListener?,
        qrRiskListener: OnQrCodeRiskListener?,
    ) {
        val actions = ArrayList<PreviewActionSheetAction>()
        val sheetCfg = saveConfig ?: PreviewActionSheetConfig.empty()
        if (showSave && onSaveConfirm != null) {
            val saveText = saveConfig?.actionText
                ?: context.getString(R.string.save_to_local)
            actions.add(
                PreviewActionSheetAction(
                    PreviewActionSheetAction.ID_SAVE,
                    saveText,
                    saveConfig?.actionTextColor,
                    saveConfig?.actionTextSizePx,
                    saveConfig?.actionTextBold,
                ) { dialog ->
                    dialog.dismiss()
                    onSaveConfirm.run()
                },
            )
        }
        if (scanResult != null && scanResult.hasQrCode) {
            val menuText = qrConfig.menuText
                ?: context.getString(R.string.preview_recognize_qr_in_image)
            actions.add(
                PreviewActionSheetAction(
                    PreviewActionSheetAction.ID_RECOGNIZE_QR,
                    menuText,
                ) { dialog ->
                    dialog.dismiss()
                    onRecognizeClicked(
                        context = context,
                        photoView = photoView,
                        scanResult = scanResult,
                        qrConfig = qrConfig,
                        qrActionListener = qrActionListener,
                        qrRiskListener = qrRiskListener,
                    )
                },
            )
        }
        if (actions.isEmpty()) {
            return
        }
        PreviewActionSheetDialog(context)
            .setConfig(sheetCfg)
            .setActions(actions)
            .build()
            .show()
    }

    private fun onRecognizeClicked(
        context: Context,
        photoView: PhotoView,
        scanResult: QrCodeScanResult,
        qrConfig: QrCodeConfig,
        qrActionListener: OnQrCodeActionListener?,
        qrRiskListener: OnQrCodeRiskListener?,
    ) {
        val hits = scanResult.hits
        if (hits.isEmpty()) {
            return
        }
        if (hits.size == 1) {
            // 单码：直接处理，不画框
            dispatchQrAction(context, hits[0], qrConfig, qrActionListener, qrRiskListener)
            return
        }
        val markerHits = QrCodeMarkerOverlay.hitsWithBounds(hits)
        val useMarker = qrConfig.multiCodePickMode == MultiCodePickMode.MARKER &&
            markerHits.size == hits.size &&
            scanResult.bitmapWidth > 0 &&
            scanResult.bitmapHeight > 0
        if (useMarker) {
            val overlay = QrCodeMarkerOverlay.findFrom(photoView)
            if (overlay != null) {
                overlay.showMarkers(
                    photoView,
                    markerHits,
                    scanResult.bitmapWidth,
                    scanResult.bitmapHeight,
                    { hit -> dispatchQrAction(context, hit, qrConfig, qrActionListener, qrRiskListener) },
                    null,
                )
                return
            }
        }
        showMultiPickList(context, hits, qrConfig, qrActionListener, qrRiskListener)
    }

    private fun showMultiPickList(
        context: Context,
        hits: List<QrCodeHit>,
        qrConfig: QrCodeConfig,
        qrActionListener: OnQrCodeActionListener?,
        qrRiskListener: OnQrCodeRiskListener?,
    ) {
        val actions = hits.mapIndexed { index, hit ->
            val label = context.getString(
                R.string.preview_qr_pick_list_item,
                index + 1,
                truncate(hit.rawValue, 36),
            )
            PreviewActionSheetAction("qr_$index", label) { dialog ->
                dialog.dismiss()
                dispatchQrAction(context, hit, qrConfig, qrActionListener, qrRiskListener)
            }
        }
        PreviewActionSheetDialog(context)
            .setConfig(PreviewActionSheetConfig.empty())
            .setActions(actions)
            .build()
            .show()
    }

    private fun truncate(text: String, max: Int): String {
        val t = text.trim()
        return if (t.length <= max) t else t.substring(0, max) + "…"
    }

    @JvmStatic
    @JvmOverloads
    fun dispatchQrAction(
        context: Context,
        hit: QrCodeHit,
        qrConfig: QrCodeConfig,
        qrActionListener: OnQrCodeActionListener?,
        qrRiskListener: OnQrCodeRiskListener? = null,
    ) {
        val consumed = qrActionListener?.onQrCodeAction(hit) == true
        if (consumed) {
            return
        }
        if (!qrConfig.defaultActionEnabled) {
            return
        }
        DefaultQrCodeActionHandler.handle(context, hit, qrConfig, qrRiskListener)
    }
}
