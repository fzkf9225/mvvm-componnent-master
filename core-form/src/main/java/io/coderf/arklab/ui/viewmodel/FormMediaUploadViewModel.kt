package io.coderf.arklab.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.enums.UploadStatusEnum
import io.coderf.arklab.common.utils.common.FileUploadUtil
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.utils.CollectionUtil
import io.coderf.arklab.ui.api.MediaUploadConfig
import io.coderf.arklab.ui.bean.UploadItemUi
import io.coderf.arklab.ui.repository.MediaUploadRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 表单媒体自动上传 ViewModel。
 *
 * 由 [io.coderf.arklab.ui.form.FormMedia] 在 bindLifecycle 中通过 [Factory] 创建；
 * 选完即传 / 重试走 [uploadAttachments]，状态经 [uploadStatus] 回写 Form adapter。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 11:08
 */
class FormMediaUploadViewModel(
    application: Application,
) : BaseViewModel(application) {

    @Volatile
    var uploadUrl: String? = MediaUploadConfig.getInstance().uploadUrl

    private val repository: MediaUploadRepository by lazy {
        val api = MediaUploadConfig.getInstance().fileApiService
            ?: throw IllegalStateException(
                "FileApiService is null; inject via AppModule and MediaUploadConfig.setFileApiService",
            )
        MediaUploadRepository(api)
    }

    private val _uploadStatus = MutableLiveData<UploadItemUi>()

    /** 单条上传状态；Form 观察后调用 adapter.updateUploadStatus。 */
    val uploadStatus: LiveData<UploadItemUi> = _uploadStatus

    /**
     * 并行上传附件；单项失败不中断其它项。
     * 无全屏 Loading；失败项标 FAILURE，并可按 [RequestOptions.deliverErrorToUi] Toast。
     */
    fun uploadAttachments(context: Context, attachments: List<AttachmentBean>?) {
        if (CollectionUtil.isEmpty(attachments)) {
            return
        }
        val url = uploadUrl
            ?: throw IllegalStateException("uploadUrl is null; call setUploadUrl or MediaUploadConfig.setUploadUrl")
        val appContext = context.applicationContext
        for (attachment in attachments!!) {
            uploadOne(appContext, url, attachment)
        }
    }

    private fun uploadOne(context: Context, url: String, attachment: AttachmentBean) {
        // 选完即传：无遮罩 Loading；错误交 Host Toast
        val options = RequestOptions(showLoading = false, deliverErrorToUi = true)
        launchRequest(options) {
            val mobileId = attachment.mobileId
            emitStatus(mobileId, UploadStatusEnum.UPLOADING, "开始上传")
            val filePart = withContext(Dispatchers.IO) {
                FileUploadUtil.createTempFilePart(
                    context,
                    Uri.parse(attachment.path),
                ) { _, _, _, percent ->
                    emitStatus(
                        mobileId,
                        if (percent == 100) UploadStatusEnum.SUCCESS else UploadStatusEnum.UPLOADING,
                        percent.toString(),
                    )
                } ?: throw IllegalStateException("createTempFilePart returned null")
            }
            repository.upload(url, filePart).collectRequest(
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

    /**
     * 无 Hilt 强制依赖；[FileApiService][io.coderf.arklab.ui.api.FileApiService] 在首次上传时从 Config 懒加载。
     */
    class Factory(
        private val application: Application,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(FormMediaUploadViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
            }
            return FormMediaUploadViewModel(application) as T
        }
    }
}
