package io.coderf.arklab.common.widget.video

import android.app.Activity
import android.content.Context
import android.content.Intent
import io.coderf.arklab.common.activity.VideoPlayerActivity

/**
 * 视频播放页一键启动：拼装 Intent，附带读 Uri 权限，非 Activity Context 时补 [Intent.FLAG_ACTIVITY_NEW_TASK]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:30
 */
object VideoPlayerHelper {

    @JvmStatic
    fun show(context: Context, config: VideoPlayLaunchConfig) {
        show(context, config, VideoPlayerActivity::class.java)
    }

    @JvmStatic
    fun show(
        context: Context,
        config: VideoPlayLaunchConfig,
        activityClass: Class<out Activity>,
    ) {
        context.startActivity(createIntent(context, config, activityClass))
    }

    @JvmStatic
    @JvmOverloads
    fun createIntent(
        context: Context,
        config: VideoPlayLaunchConfig,
        activityClass: Class<out Activity> = VideoPlayerActivity::class.java,
    ): Intent {
        return Intent(context, activityClass).apply {
            config.writeToIntent(this)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
