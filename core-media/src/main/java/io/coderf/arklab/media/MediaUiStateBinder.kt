package io.coderf.arklab.media

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.coderf.arklab.media.bean.MediaResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 生命周期感知的结果订阅入口，在宿主处于 STARTED 状态时分发并消费媒体结果。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/24 10:03
 */
object MediaUiStateBinder {
    /**
     * 订阅媒体结果；回调成功返回后自动消费对应事件。
     * @param owner 接收结果的生命周期宿主
     * @param helper 媒体会话
     * @param callback 结果处理回调
     */
    @JvmStatic
    fun bindResults(
        owner: LifecycleOwner,
        helper: MediaHelper,
        callback: MediaResultCallback,
    ): Job = owner.lifecycleScope.launch {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            helper.uiState.collect { state ->
                state.pendingResults.forEach { event ->
                    callback.onResult(event.result)
                    helper.consumeResult(event.id)
                }
            }
        }
    }

    fun interface MediaResultCallback {
        /**
         * 处理一条媒体结果。
         * @param result 选择、压缩或水印结果
         */
        fun onResult(result: MediaResult)
    }
}
