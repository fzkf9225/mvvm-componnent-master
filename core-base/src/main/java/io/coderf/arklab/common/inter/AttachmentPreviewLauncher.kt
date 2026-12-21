package io.coderf.arklab.common.inter

import android.content.Context
import android.graphics.drawable.Drawable
import android.net.Uri
import io.coderf.arklab.common.bean.AttachmentBean

/**
 * 打开大图预览。由 gallery 模块注册实现。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
interface AttachmentPreviewLauncher {

    /**
     * 按附件列表打开预览。
     */
    fun showAttachments(
        context: Context,
        attachments: List<AttachmentBean>,
        position: Int,
        placeholder: Drawable?,
        error: Drawable?,
        configureListener: AttachmentPreviewConfigureListener?,
    )

    /** 按图片路径打开预览 */
    fun showPaths(context: Context, paths: List<String>)

    /** 按 Uri 打开预览 */
    fun showUris(context: Context, uris: List<Uri>)
}
