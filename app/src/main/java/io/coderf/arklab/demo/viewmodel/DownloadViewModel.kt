package io.coderf.arklab.demo.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.utils.download.DownloadClient
import io.coderf.arklab.common.utils.download.core.BatchDownloadConfig
import io.coderf.arklab.common.utils.download.core.DownloadConfig
import io.coderf.arklab.core.bean.RequestOptions

/**
 * 下载 Demo：数据面走 [DownloadClient]（协程栈），Loading / 错误走 [launchRequest]
 *（对齐 network / db）。Java / Rx 请走 [io.coderf.arklab.common.utils.download.DownloadManager]。
 *
 * @author fz
 * @version 2.2
 * @since 1.2.0
 * @updated 2026/12/21
 */
class DownloadViewModel(application: Application) : BaseViewModel(application) {

    private val _toast = MutableLiveData<String>()
    val toast: LiveData<String> = _toast

    /** 进度百分比 0–100；仅 [downloadWithProgressExample] 会写入，Activity 可按需观察。 */
    private val _progress = MutableLiveData<Int>()
    val progress: LiveData<Int> = _progress

    fun download(activity: Activity, url: String) {
        val config = DownloadConfig.Builder(activity, url.trim()).build()
        // 默认无全屏 Loading（通知栏进度）；失败仍进 Host。需要转圈用 cancellable().copy(...)
        launchRequest(RequestOptions.noLoading()) {
            val file = DownloadClient.getInstance().downloadResult(config).awaitSuccess()
            _toast.postValue("下载成功！\n${file.absolutePath}")
        }
    }

    fun downloadBatch(activity: Activity, urls: List<String>) {
        val config = BatchDownloadConfig.Builder(activity, urls).build()
        launchRequest(RequestOptions.noLoading()) {
            val files = DownloadClient.getInstance().downloadBatchResult(config).awaitSuccess()
            _toast.postValue("批量下载成功：${files.size} 个文件")
        }
    }

    /**
     * 进度示例（Activity 未接线，仅作写法参考）。
     *
     * - 进度：[DownloadClient.downloadResultWithProgress] 的 onProgress → [_progress] /
     *   [networkRequestUiHost.refreshLoading]
     * - 成功 / 失败：终态 [RequestResult] + [awaitSuccess]，错误仍走 Host
     */
    @Suppress("unused")
    fun downloadWithProgressExample(activity: Activity, url: String) {
        val config = DownloadConfig.Builder(activity, url.trim()).build()
        val loadingMsg = "正在下载…"
        launchRequest(RequestOptions.cancellable().copy(loadingMessage = loadingMsg)) {
            _progress.postValue(0)
            val file = DownloadClient.getInstance().downloadResultWithProgress(config) { percent ->
                    _progress.postValue(percent)
                    networkRequestUiHost.refreshLoading("$loadingMsg $percent%")
                }
                .awaitSuccess()
            _toast.postValue("下载成功！\n${file.absolutePath}")
        }
    }
}
