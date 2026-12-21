package io.coderf.arklab.gallery

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.drawable.Drawable
import android.net.Uri
import io.coderf.arklab.common.api.CapabilityRegistry
import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.inter.AttachmentPreviewConfigureListener
import io.coderf.arklab.common.inter.AttachmentPreviewHost
import io.coderf.arklab.common.inter.AttachmentPreviewLauncher
import io.coderf.arklab.gallery.bean.PreviewItemMapper

/**
 * 预览模块自动注册大图打开能力。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 11:20
 */
class GalleryInitProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        CapabilityRegistry.setPreviewLauncher(object : AttachmentPreviewLauncher {
            override fun showAttachments(
                context: Context,
                attachments: List<AttachmentBean>,
                position: Int,
                placeholder: Drawable?,
                error: Drawable?,
                configureListener: AttachmentPreviewConfigureListener?,
            ) {
                val dialog = PreviewPhotoDialog(context, PreviewItemMapper.from(attachments), position)
                if (placeholder != null) {
                    dialog.setPlaceholderImage(placeholder)
                }
                if (error != null) {
                    dialog.setErrorImage(error)
                }
                configureListener?.onConfigure(object : AttachmentPreviewHost {
                    override fun setPlaceholderImage(placeholderImage: Drawable?) {
                        dialog.setPlaceholderImage(placeholderImage)
                    }

                    override fun setErrorImage(errorImage: Drawable?) {
                        dialog.setErrorImage(errorImage)
                    }
                })
                dialog.show()
            }

            override fun showPaths(context: Context, paths: List<String>) {
                PreviewPhotoDialog(context)
                    .createImageInfo(paths)
                    .currentPosition(0)
                    .show()
            }

            override fun showUris(context: Context, uris: List<Uri>) {
                PreviewPhotoDialog(context)
                    .createUriImageInfo(uris)
                    .currentPosition(0)
                    .show()
            }
        })
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
