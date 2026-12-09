package io.coderf.arklab.base.gateway

import android.net.Uri
import io.coderf.arklab.base.gateway.media.GatewayImageCompressOptions
import io.coderf.arklab.base.gateway.media.GatewayVideoCompressOptions

/**
 * 媒体能力抽象（case / :base，非框架）。
 * 业务只依赖本接口；app 组装层把框架 MediaHelper 适配进来。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/7 pickVideos / compressMedia
 */
fun interface MediaResultCallback {
    fun onResult(uris: List<Uri>)
}

interface MediaGateway {
    fun pickImages(maxCount: Int = 9, onResult: MediaResultCallback)

    /**
     * 选视频 / 录像（相册 + 拍摄）。
     */
    fun pickVideos(maxCount: Int = 9, onResult: MediaResultCallback)

    /**
     * Java 友好两参重载；等价于使用 [GatewayImageCompressOptions.Default]。
     */
    fun compressImages(uris: List<Uri>, onResult: MediaResultCallback) {
        compressImages(uris, GatewayImageCompressOptions.Default, onResult)
    }

    fun compressImages(
        uris: List<Uri>,
        options: GatewayImageCompressOptions,
        onResult: MediaResultCallback,
    )

    /**
     * Java 友好两参重载；等价于使用 [GatewayVideoCompressOptions.Default]。
     */
    fun compressVideos(uris: List<Uri>, onResult: MediaResultCallback) {
        compressVideos(uris, GatewayVideoCompressOptions.Default, onResult)
    }

    fun compressVideos(
        uris: List<Uri>,
        options: GatewayVideoCompressOptions,
        onResult: MediaResultCallback,
    )

    /**
     * 按 MIME 分流压缩图片/视频（串行），结果 Uri 列表顺序与输入一致意图由实现保证。
     */
    fun compressMedia(uris: List<Uri>, onResult: MediaResultCallback)

    fun previewImages(uris: List<Uri>, startIndex: Int = 0)

    fun isAvailable(): Boolean = true
}

object NoOpMediaGateway : MediaGateway {
    override fun pickImages(maxCount: Int, onResult: MediaResultCallback) {
        onResult.onResult(emptyList())
    }

    override fun pickVideos(maxCount: Int, onResult: MediaResultCallback) {
        onResult.onResult(emptyList())
    }

    override fun compressImages(
        uris: List<Uri>,
        options: GatewayImageCompressOptions,
        onResult: MediaResultCallback,
    ) {
        onResult.onResult(uris)
    }

    override fun compressVideos(
        uris: List<Uri>,
        options: GatewayVideoCompressOptions,
        onResult: MediaResultCallback,
    ) {
        onResult.onResult(uris)
    }

    override fun compressMedia(uris: List<Uri>, onResult: MediaResultCallback) {
        onResult.onResult(uris)
    }

    override fun previewImages(uris: List<Uri>, startIndex: Int) = Unit

    override fun isAvailable(): Boolean = false
}
