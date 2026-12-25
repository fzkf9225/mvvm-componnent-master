package io.coderf.arklab.demo.viewmodel

import android.content.Context
import android.net.Uri
import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.base.repository.AppFileRepository
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.network.upload.UploadConfig
import io.coderf.arklab.demo.state.UploadUiState
import javax.inject.Inject

/**
 * 上传 Demo：进度与结果写入 [UploadUiState]。
 *
 * @author fz
 * @version 4.0
 * @since 1.0
 * @created 2026/12/17 9:30
 * @updated 2026/12/23
 */
@HiltViewModel
class UploadViewModel @Inject constructor(
    private val iRepository: AppFileRepository
) : BaseViewModel<UploadUiState>(UploadUiState()) {

    var uploadPathOverride: String? = null

    fun defaultUploadPath(): String = DEFAULT_MULTIPART_PATH

    /** 单文件上传；[context] 仅用于解析 Uri，不在 ViewModel 内保存。 */
    fun uploadUri(context: Context, uri: Uri, fileName: String? = null) {
        val config = buildMultipart(context, uri, fileName)
        val loadingMsg = "正在上传"
        launchRequest(
            RequestOptions.cancellable().copy(loadingMessage = loadingMsg, showLoading = false)
        ) {
            iRepository.upload(config).collectRequest(
                onProgress = { p -> updateState { it.copy(progress = p) } }
            ) { vo ->
                LogUtil.logger(TAG, "uploadUri success: $vo")
                val msg = vo.toString()
                updateState { it.copy(resultMessage = msg) }
                showToast(msg)
            }
        }
    }

    /** 并行批量上传。 */
    fun uploadBatchParallel(context: Context, uris: List<Uri>) {
        val configs = uris.map { buildMultipart(context, it) }
        val loadingMsg = "并行上传"
        launchRequest(
            RequestOptions.cancellable().copy(loadingMessage = loadingMsg, showLoading = false)
        ) {
            iRepository.uploadBatchParallel(configs).collectRequest(
                onProgress = { p -> updateState { it.copy(progress = p) } }
            ) { list ->
                LogUtil.logger(TAG, "uploadBatchParallel success size=${list.size}")
                val msg = "并行上传完成 ${list.size} 个\n" + list.joinToString("\n") { it.toString() }
                updateState { it.copy(resultMessage = msg) }
                showToast(msg)
            }
        }
    }

    /** 顺序批量上传。 */
    fun uploadBatchSequential(context: Context, uris: List<Uri>) {
        val configs = uris.map { buildMultipart(context, it) }
        val loadingMsg = "依次上传"
        launchRequest(
            RequestOptions.cancellable().copy(loadingMessage = loadingMsg, showLoading = false)
        ) {
            iRepository.uploadBatchSequential(configs).collectRequest(
                onProgress = { p -> updateState { it.copy(progress = p) } }
            ) { list ->
                LogUtil.logger(TAG, "uploadBatchSequential success size=${list.size}")
                val msg = "顺序上传完成 ${list.size} 个\n" + list.joinToString("\n") { it.toString() }
                updateState { it.copy(resultMessage = msg) }
                showToast(msg)
            }
        }
    }

    private fun buildMultipart(context: Context, uri: Uri, fileName: String? = null): UploadConfig {
        val path = uploadPathOverride?.takeIf { it.isNotBlank() } ?: DEFAULT_MULTIPART_PATH
        return UploadConfig.Builder(context.applicationContext, path)
            .setUri(uri)
            .setFileName(fileName)
            .setPartName("file")
            .build()
    }

    companion object {
        private const val DEFAULT_MULTIPART_PATH = "minioc/upload"
    }
}
