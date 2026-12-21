package io.coderf.arklab.video

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import io.coderf.arklab.common.api.CapabilityRegistry
import io.coderf.arklab.common.inter.AttachmentVideoLauncher
import io.coderf.arklab.video.widget.VideoPlayLaunchConfig
import io.coderf.arklab.video.widget.VideoPlayerHelper

/**
 * 视频模块自动注册播放能力。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 11:20
 */
class VideoInitProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        CapabilityRegistry.setVideoLauncher(object : AttachmentVideoLauncher {
            override fun show(context: android.content.Context, path: String, title: String?) {
                VideoPlayerHelper.show(
                    context,
                    VideoPlayLaunchConfig.create(path).setTitle(title ?: path),
                )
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
