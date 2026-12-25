package io.coderf.arklab.demo.viewmodel

import android.app.Activity
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.utils.download.DownloadClient
import io.coderf.arklab.common.utils.download.core.config.BatchDownloadConfig
import io.coderf.arklab.common.utils.download.core.config.DownloadConfig
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.demo.state.DownloadUiState

/**
 * 下载 Demo：数据面走 [DownloadClient]，进度与结果写入 [DownloadUiState]。
 *
 * Activity 仅作为本次下载配置的一次性参数，不保存在 ViewModel。
 *
 * @author fz
 * @version 3.1
 * @since 1.2.0
 * @updated 2026/12/25
 */
class DownloadViewModel : BaseViewModel<DownloadUiState>(DownloadUiState()) {

    /**
     * 单文件下载，进度写入 uiState。
     *
     * @param activity 用于权限与落盘目录，仅本次调用使用
     * @param url 下载地址
     */
    fun download(activity: Activity, url: String) {
        val config = DownloadConfig.Builder(activity, url.trim()).build()
        val loadingMsg = "正在下载…"
        launchRequest(RequestOptions.cancellable().copy(loadingMessage = loadingMsg)) {
            updateState { it.copy(progress = 0, resultMessage = null) }
            val file = DownloadClient.getInstance().downloadResultWithProgress(config) { percent ->
                updateState { it.copy(progress = percent) }
                refreshLoading("$loadingMsg $percent%")
            }.awaitSuccess()
            val msg = "下载成功！\n${file.absolutePath}"
            updateState { it.copy(progress = 100, resultMessage = msg) }
            showToast(msg)
        }
    }

    /**
     * 批量下载。
     *
     * @param activity 用于权限与落盘目录，仅本次调用使用
     * @param urls 下载地址列表
     */
    fun downloadBatch(activity: Activity, urls: List<String>) {
        val config = BatchDownloadConfig.Builder(activity, urls).build()
        launchRequest(RequestOptions.noLoading()) {
            updateState { it.copy(progress = 0, resultMessage = null) }
            val files = DownloadClient.getInstance().downloadBatchResult(config).awaitSuccess()
            val msg = "批量下载成功：${files.size} 个文件"
            updateState { it.copy(progress = 100, resultMessage = msg) }
            showToast(msg)
        }
    }
}
