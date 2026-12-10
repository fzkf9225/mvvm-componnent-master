package io.coderf.arklab.common.activity

import android.content.pm.ActivityInfo
import android.os.Bundle
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.BaseActivity
import io.coderf.arklab.common.bean.base.ToolbarConfig
import io.coderf.arklab.common.databinding.TextureViewPlayerActivityBinding
import io.coderf.arklab.common.utils.theme.EdgeToEdgeHelper
import io.coderf.arklab.common.viewmodel.VideoPlayerViewModel
import io.coderf.arklab.common.widget.dialog.MessageDialog
import io.coderf.arklab.common.widget.video.VideoPlayLaunchConfig
import io.coderf.arklab.common.widget.video.VideoPlayerClarityOption
import io.coderf.arklab.common.widget.video.VideoPlayerConfig
import io.coderf.arklab.common.widget.video.VideoPlayerController
import io.coderf.arklab.common.widget.video.VideoPlayerHostMode
import io.coderf.arklab.common.widget.video.VideoPlayerViewHelper

/**
 * 横屏 Activity 视频播放页，使用定制 [io.coderf.arklab.common.widget.video.ArkVideoPlayerView]。
 *
 * <p>支持网络地址（http/https）与本地 Uri（content:// / file://）。
 * 启动请用 [io.coderf.arklab.common.widget.video.VideoPlayerHelper] + [VideoPlayLaunchConfig]。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/6/26 9:49
 * @updated 2026/12/4 15:30
 */
@AndroidEntryPoint
open class VideoPlayerActivity :
    BaseActivity<VideoPlayerViewModel, TextureViewPlayerActivityBinding>() {

    private var controller: VideoPlayerController? = null

    override fun getLayoutId(): Int = R.layout.texture_view_player_activity

    override fun hasToolBar(): Boolean = false

    /**
     * target 35 仍强制边到边；须吃 WindowInsets，勿依赖「关闭」假象。
     */
    override fun shouldApplyEdgeToEdge(): Boolean = true

    override fun shouldHideStatusBar(): Boolean = true

    override fun setTitleBar(): String? = null

    override fun createdToolbarConfig(): ToolbarConfig {
        return ToolbarConfig(this)
            .setStatusBarColor(android.R.color.black)
            .setLightMode(false)
            .applyStatusBar()
    }

    override fun initView(savedInstanceState: Bundle?) {
        // 控制条避开导航栏 / 刘海；画面仍可全屏绘制
        EdgeToEdgeHelper.applySystemBarInsets(binding.root, false)
        val playerConfig = resolvePlayerConfig(VideoPlayLaunchConfig.fromIntent(intent))
        if (playerConfig.isDefaultLandscape) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    override fun initData(bundle: Bundle) {
        val launch = VideoPlayLaunchConfig.fromBundle(bundle)
        val playerConfig = resolvePlayerConfig(launch)
        val videoPath = resolveVideoPath(launch)
        var cacheEnable = launch.cacheEnable ?: playerConfig.isCacheEnable
        val title = launch.title

        if (videoPath.isNullOrEmpty()) {
            MessageDialog(this)
                .setCanOutSide(false)
                .setMessage(getString(R.string.video_dialog_invalid_url))
                .setPositiveText(getString(R.string.confirm))
                .setOnPositiveClickListener { dialog ->
                    dialog.dismiss()
                    finish()
                }
                .builder()
                .show()
            return
        }

        // 本地 content/file 地址关闭缓存，避免 GSY 对 content URI 做无意义的代理缓存
        if (isLocalMediaPath(videoPath)) {
            cacheEnable = false
        }

        playerConfig.setHostMode(VideoPlayerHostMode.ACTIVITY)
        playerConfig.setCacheEnable(cacheEnable)
        binding.videoPlayer.applyConfig(playerConfig)
        if (!playerConfig.hasClarityOptions()) {
            playerConfig.setClarityOptions(
                listOf(VideoPlayerClarityOption("原画", videoPath, "最高画质")),
            )
        }
        VideoPlayerViewHelper.setupPlayer(
            binding.videoPlayer,
            videoPath,
            cacheEnable,
            title,
            videoPath,
            playerConfig,
        )
        val playerController = VideoPlayerController(this, binding.videoPlayer, playerConfig)
        controller = playerController
        playerController.attach(::finish)
        playerController.bindLifecycle(this)
        playerController.bindBackPressed(onBackPressedDispatcher, this)
        VideoPlayerViewHelper.startPlay(binding.videoPlayer)
    }

    private fun resolveVideoPath(launch: VideoPlayLaunchConfig): String? {
        val uri = launch.videoUri
        if (uri != null) {
            return uri.toString()
        }
        return launch.videoPath
    }

    private fun resolvePlayerConfig(launch: VideoPlayLaunchConfig): VideoPlayerConfig {
        return launch.playerConfig ?: VideoPlayerConfig.activityDefaults()
    }

    companion object {
        /**
         * 判断是否为本地媒体地址（content / file / 绝对路径），此类地址不建议开启边播边缓存。
         */
        @JvmStatic
        fun isLocalMediaPath(path: String): Boolean {
            val lower = path.lowercase()
            return lower.startsWith("content:")
                || lower.startsWith("file:")
                || lower.startsWith("/")
        }
    }
}
