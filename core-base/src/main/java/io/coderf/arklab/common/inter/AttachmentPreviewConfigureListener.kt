package io.coderf.arklab.common.inter

/**
 * 大图预览弹出前的配置回调。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
fun interface AttachmentPreviewConfigureListener {

    /**
     * @param host 即将显示的预览宿主
     */
    fun onConfigure(host: AttachmentPreviewHost)
}
