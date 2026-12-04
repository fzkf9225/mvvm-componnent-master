package io.coderf.arklab.common.widget.video

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle

/**
 * 视频播放页启动配置：地址 / 标题 / 缓存开关，以及可选的 [VideoPlayerConfig]。
 *
 * <p>与 [VideoPlayerConfig] 职责分离：本类只管「怎么启动 Activity」，
 * [VideoPlayerConfig] 只管播放器 UI / 行为。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:30
 */
class VideoPlayLaunchConfig private constructor() {

    /** 播放地址（http / 本地路径 / Uri.toString()） */
    var videoPath: String? = null
        private set

    /** 媒体 Uri（content:// / file:// 等）；与 [videoPath] 同时存在时优先 Uri */
    var videoUri: Uri? = null
        private set

    /** 标题，可为空 */
    var title: String? = null
        private set

    /**
     * 是否边播边缓存。
     * null 表示未显式指定，Activity 侧回落到 [playerConfig] 或 [VideoPlayerConfig.activityDefaults] 的缓存开关。
     */
    var cacheEnable: Boolean? = null
        private set

    /** 可选播放器行为配置；null 时 Activity 使用 [VideoPlayerConfig.activityDefaults] */
    var playerConfig: VideoPlayerConfig? = null
        private set

    fun setVideoPath(videoPath: String?): VideoPlayLaunchConfig {
        this.videoPath = videoPath
        return this
    }

    fun setVideoUri(videoUri: Uri?): VideoPlayLaunchConfig {
        this.videoUri = videoUri
        return this
    }

    fun setTitle(title: String?): VideoPlayLaunchConfig {
        this.title = title
        return this
    }

    fun setCacheEnable(cacheEnable: Boolean): VideoPlayLaunchConfig {
        this.cacheEnable = cacheEnable
        return this
    }

    fun setPlayerConfig(playerConfig: VideoPlayerConfig?): VideoPlayLaunchConfig {
        this.playerConfig = playerConfig
        return this
    }

    fun copy(): VideoPlayLaunchConfig {
        val copied = defaults()
            .setVideoPath(videoPath)
            .setVideoUri(videoUri)
            .setTitle(title)
            .setPlayerConfig(playerConfig)
        val cache = cacheEnable
        if (cache != null) {
            copied.setCacheEnable(cache)
        }
        return copied
    }

    fun toBundle(): Bundle {
        return Bundle().apply {
            putString(EXTRA_TITLE, title)
            val uri = videoUri
            if (uri != null) {
                putParcelable(EXTRA_URI, uri)
                putString(EXTRA_PATH, uri.toString())
            } else {
                putString(EXTRA_PATH, videoPath)
            }
            val cache = cacheEnable
            if (cache != null) {
                putBoolean(EXTRA_CACHE_ENABLE, cache)
            }
            val config = playerConfig
            if (config != null) {
                config.setHostMode(VideoPlayerHostMode.ACTIVITY)
                putSerializable(EXTRA_PLAYER_CONFIG, config)
            }
        }
    }

    fun writeToIntent(intent: Intent) {
        intent.putExtras(toBundle())
    }

    companion object {
        const val EXTRA_PATH: String = "videoPath"
        const val EXTRA_URI: String = "videoUri"
        const val EXTRA_TITLE: String = "videoTitle"
        const val EXTRA_CACHE_ENABLE: String = "cacheEnable"
        const val EXTRA_PLAYER_CONFIG: String = "playerConfig"

        @JvmStatic
        fun defaults(): VideoPlayLaunchConfig = VideoPlayLaunchConfig()

        /** 以 String 地址创建（网络 URL / 本地路径 / Uri.toString()） */
        @JvmStatic
        fun create(videoPath: String): VideoPlayLaunchConfig {
            return VideoPlayLaunchConfig().setVideoPath(videoPath)
        }

        /** 以 Uri 创建；本地媒体默认关闭边播边缓存 */
        @JvmStatic
        fun create(videoUri: Uri): VideoPlayLaunchConfig {
            return VideoPlayLaunchConfig()
                .setVideoUri(videoUri)
                .setCacheEnable(false)
        }

        @JvmStatic
        fun fromBundle(bundle: Bundle?): VideoPlayLaunchConfig {
            if (bundle == null) {
                return defaults()
            }
            val config = defaults()
                .setTitle(bundle.getString(EXTRA_TITLE))
                .setVideoPath(bundle.getString(EXTRA_PATH))
                .setVideoUri(readUri(bundle))
                .setPlayerConfig(readPlayerConfig(bundle))
            if (bundle.containsKey(EXTRA_CACHE_ENABLE)) {
                config.setCacheEnable(bundle.getBoolean(EXTRA_CACHE_ENABLE, true))
            }
            return config
        }

        @JvmStatic
        fun fromIntent(intent: Intent?): VideoPlayLaunchConfig {
            return fromBundle(intent?.extras)
        }

        private fun readUri(bundle: Bundle): Uri? {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bundle.getParcelable(EXTRA_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                bundle.getParcelable(EXTRA_URI) as? Uri
            }
        }

        private fun readPlayerConfig(bundle: Bundle): VideoPlayerConfig? {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bundle.getSerializable(EXTRA_PLAYER_CONFIG, VideoPlayerConfig::class.java)
            } else {
                @Suppress("DEPRECATION")
                bundle.getSerializable(EXTRA_PLAYER_CONFIG) as? VideoPlayerConfig
            }
        }
    }
}
