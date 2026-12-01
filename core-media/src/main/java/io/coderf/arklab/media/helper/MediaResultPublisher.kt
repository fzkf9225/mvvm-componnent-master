package io.coderf.arklab.media.helper

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import io.coderf.arklab.media.bean.MediaBean
import io.coderf.arklab.media.bean.MediaResult
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 统一分发 [MediaResult]：LiveData + SharedFlow。
 *
 * 业务通过 [getMediaResultLiveData] / [getMediaResultFlow] 单路观察
 * [MediaResult.Pick] / [MediaResult.Compress] / [MediaResult.WaterMark]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/1
 */
class MediaResultPublisher {

    /** 统一结果 LiveData：Pick / Compress / WaterMark */
    private val unifiedLiveData = MutableLiveData<MediaResult>()

    /**
     * 统一结果 Flow（协程友好）。
     * extraBufferCapacity=1 + DROP_OLDEST：无订阅者时最多缓存 1 条，避免阻塞压缩线程。
     */
    private val unifiedFlow = MutableSharedFlow<MediaResult>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /** 统一结果 LiveData */
    fun getMediaResultLiveData(): LiveData<MediaResult> = unifiedLiveData

    /** 统一结果 SharedFlow，Kotlin 协程侧使用 */
    fun getMediaResultFlow(): SharedFlow<MediaResult> = unifiedFlow.asSharedFlow()

    /** 分发选择类结果 */
    fun postPick(mediaBean: MediaBean) {
        dispatch(MediaResult.Pick(mediaBean))
    }

    /** 分发压缩结果 */
    fun postCompress(mediaBean: MediaBean) {
        dispatch(MediaResult.Compress(mediaBean))
    }

    /** 分发水印结果 */
    fun postWaterMark(mediaBean: MediaBean) {
        dispatch(MediaResult.WaterMark(mediaBean))
    }

    /** 写入统一 LiveData / Flow */
    private fun dispatch(result: MediaResult) {
        unifiedLiveData.postValue(result)
        unifiedFlow.tryEmit(result)
    }
}
