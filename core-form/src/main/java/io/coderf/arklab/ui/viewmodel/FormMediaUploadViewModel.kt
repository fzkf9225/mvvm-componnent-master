package io.coderf.arklab.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.gson.reflect.TypeToken
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.enums.UploadStatusEnum
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.network.upload.UploadConfig
import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.utils.CollectionUtil
import io.coderf.arklab.ui.api.MediaUploadConfig
import io.coderf.arklab.ui.bean.UploadItemUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import java.lang.reflect.Type

/**
 * 表单媒体自动上传：经 [MediaUploadConfig.fileApiService.multipartUploader]，
 * 进度以 [RequestResult.Progress] 交给本 ViewModel 更新 UI。
 *
 * @author fz
 * @version 3.0
 * @since 1.0
 * @created 2026/12/7 11:08
 * @updated 2026/12/17
 */
class FormMediaUploadViewModel(
    application: Application,
) : BaseViewModel(application) {

    @Volatile
    var uploadUrl: String? = MediaUploadConfig.getInstance().uploadUrl

    private val fileApi by lazy {
        MediaUploadConfig.getInstance().fileApiService
            ?: throw IllegalStateException(
                "FileApiService is null; Application 中 MediaUploadConfig.setFileApiService(...)"
            )
    }

    private val _uploadStatus = MutableLiveData<UploadItemUi>()
    val uploadStatus: LiveData<UploadItemUi> = _uploadStatus

    fun uploadAttachments(context: Context, attachments: List<AttachmentBean>?) {
        if (CollectionUtil.isEmpty(attachments)) {
            return
        }
        val url = uploadUrl
            ?: throw IllegalStateException("uploadUrl is null; MediaUploadConfig.setUploadUrl")
        val appContext = context.applicationContext
        for (attachment in attachments.orEmpty()) {
            uploadOne(appContext, url, attachment)
        }
    }

    private fun uploadOne(context: Context, url: String, attachment: AttachmentBean) {
        val options = RequestOptions(showLoading = false, deliverErrorToUi = true)
        launchRequest(options) {
            val mobileId = attachment.mobileId
            emitStatus(mobileId, UploadStatusEnum.UPLOADING, "开始上传")
            val uri = Uri.parse(attachment.path)
            val config = UploadConfig.Builder(context, url)
                .setUri(uri)
                .setPartName("file")
                .build()
            callbackFlow {
                try {
                    val data = fileApi.multipartUploader().upload<Map<String, Any?>>(config, MAP_TYPE) { written, total ->
                        val percent = if (total > 0L) {
                            ((written * 100) / total).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        trySend(
                            RequestResult.Progress(
                                percent = percent,
                                bytesWritten = written,
                                contentLength = total
                            )
                        )
                    }
                    @Suppress("UNCHECKED_CAST")
                    trySend(RequestResult.Success(data as Map<String, Any?>))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    trySend(RequestResult.Error(AppError.from(e)))
                } finally {
                    close()
                }
                awaitClose { }
            }.collectRequest(
                onProgress = { p ->
                    emitStatus(mobileId, UploadStatusEnum.UPLOADING, p.percent.toString())
                },
                onSuccess = { body ->
                    attachment.setUploadInfo(body)
                    emitStatus(mobileId, UploadStatusEnum.SUCCESS, "上传成功")
                },
                onError = {
                    emitStatus(mobileId, UploadStatusEnum.FAILURE, "点击重试")
                },
            )
        }
    }

    private fun emitStatus(mobileId: String?, status: UploadStatusEnum, message: String) {
        val ui = UploadItemUi(mobileId, status, message)
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            _uploadStatus.value = ui
        } else {
            _uploadStatus.postValue(ui)
        }
    }

    class Factory(
        private val application: Application,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(FormMediaUploadViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
            return FormMediaUploadViewModel(application) as T
        }
    }

    companion object {
        private val MAP_TYPE: Type =
            object : TypeToken<Map<String, Any?>>() {}.type
    }
}
