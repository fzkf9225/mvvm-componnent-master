package io.coderf.arklab.demo.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.network.upload.UploadConfig
import io.coderf.arklab.demo.repository.DemoUploadRepository
import javax.inject.Inject

/**
 * 上传 Demo：注入 [DemoUploadRepository]（内部仅 FileApiService）。
 * 进度经 [io.coderf.arklab.core.bean.RequestResult.Progress] 在本类更新 UI。
 *
 * @author fz
 * @version 3.0
 * @since 1.0
 * @created 2026/12/17 9:30
 * @updated 2026/12/17
 */
@HiltViewModel
class UploadViewModel @Inject constructor(
    application: Application,
    private val iRepository: DemoUploadRepository
) : BaseViewModel(application) {

    private val _toast = MutableLiveData<String>()
    val toast: LiveData<String> = _toast

    private val _progress = MutableLiveData<RequestResult.Progress>()
    val progress: LiveData<RequestResult.Progress> = _progress

    var uploadPathOverride: String? = null

    fun defaultUploadPath(): String = DEFAULT_MULTIPART_PATH

    fun uploadUri(uri: Uri, fileName: String? = null) {
        val config = buildMultipart(uri = uri, fileName = fileName)
        val loadingMsg = "正在上传"
        launchRequest(
            RequestOptions.cancellable().copy(loadingMessage = loadingMsg, showLoading = false)
        ) {
            iRepository.uploadMinio(config).collectRequest(
                onProgress = { p ->
                    _progress.postValue(p)
//                    networkRequestUiHost.refreshLoading("$loadingMsg ${p.percent}%")
                }
            ) { vo ->
                LogUtil.logger(TAG, "uploadUri success: $vo")
                _toast.postValue(vo.toString())
            }
        }
    }

    fun uploadBatchParallel(uris: List<Uri>) {
        val configs = uris.map { buildMultipart(uri = it) }
        val loadingMsg = "并行上传"
        launchRequest(
            RequestOptions.cancellable().copy(loadingMessage = loadingMsg, showLoading = false)
        ) {
            iRepository.uploadBatchParallel(configs).collectRequest(
                onProgress = { p ->
                    _progress.postValue(p)
                }
            ) { list ->
                LogUtil.logger(TAG, "uploadBatchParallel success size=${list.size}")
                _toast.postValue(
                    "并行上传完成 ${list.size} 个\n" + list.joinToString("\n") { it.toString() }
                )
            }
        }
    }

    fun uploadBatchSequential(uris: List<Uri>) {
        val configs = uris.map { buildMultipart(uri = it) }
        val loadingMsg = "依次上传"
        launchRequest(
            RequestOptions.cancellable().copy(loadingMessage = loadingMsg, showLoading = false)
        ) {
            iRepository.uploadBatchSequential(configs).collectRequest(
                onProgress = { p ->
                    _progress.postValue(p)
//                    networkRequestUiHost.refreshLoading("$loadingMsg ${p.percent}%")
                }
            ) { list ->
                LogUtil.logger(TAG, "uploadBatchSequential success size=${list.size}")
                _toast.postValue(
                    "顺序上传完成 ${list.size} 个\n" + list.joinToString("\n") { it.toString() }
                )
            }
        }
    }

    /**
     * 参考：多步链式 `awaitSuccess` + 上传进度。
     * 进度走 [awaitSuccess] 的 [onProgress]；成功值仍返回，可继续下一步。
     */
    @Suppress("unused")
    fun uploadThenBindExample(uri: Uri, fileName: String? = null) {
        val config = buildMultipart(uri = uri, fileName = fileName)
        val loadingMsg = "正在上传"
        launchRequest(
            RequestOptions.cancellable().copy(loadingMessage = loadingMsg, showLoading = false)
        ) {
            val vo = iRepository.uploadMinio(config).awaitSuccess { p ->
                _progress.postValue(p)
//                networkRequestUiHost.refreshLoading("$loadingMsg ${p.percent}%")
            }
            // 下一步示例：用上传结果继续业务请求（此处仅演示链式，无真实 bind API）
            LogUtil.logger(TAG, "uploadThenBindExample uploaded: $vo")
            networkRequestUiHost.refreshLoading("上传完成，处理结果…")
            _toast.postValue(vo.toString())
        }
    }

    private fun buildMultipart(uri: Uri, fileName: String? = null): UploadConfig {
        val path = uploadPathOverride?.takeIf { it.isNotBlank() } ?: DEFAULT_MULTIPART_PATH
        return UploadConfig.Builder(getApplication(), path)
            .setUri(uri)
            .setFileName(fileName)
            .setPartName("file")
            .build()
    }

    companion object {
        private const val DEFAULT_MULTIPART_PATH = "minioc/upload"
    }
}
