package io.coderf.arklab.demo.viewmodel

import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.core.network.api.ApiRetrofit
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.demo.bean.Person
import io.coderf.arklab.demo.state.VerifyUiState
import io.coderf.arklab.demo.repository.RoomPagingRepositoryImpl
import javax.inject.Inject

/**
 * 校验页 ViewModel：人员 + 多类型附件联合保存 / 编辑回显（协程栈）。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/23
 */
@HiltViewModel
class VerifyViewModel @Inject constructor(
    private val roomRepository: RoomPagingRepositoryImpl
) : BaseViewModel<VerifyUiState>(VerifyUiState()) {

    /** 加载编辑回显。 */
    fun loadEdit(personId: String) {
        launchRequest(saveOrLoadOptions("正在加载")) {
            val model = roomRepository.loadEditModel(personId).awaitRequest(
                deliverErrorToUi = false,
                onError = ::onEditError
            )
            updateState { it.copy(editModel = model) }
        }
    }

    /** 页面完成回显后清空，避免重复 bind。 */
    fun consumeEditModel() {
        updateState { it.copy(editModel = null) }
    }

    /**
     * 保存人员与附件。失败 Toast 后整链停止。
     */
    fun save(
        person: Person,
        images: List<AttachmentBean>?,
        videos: List<AttachmentBean>?,
        media: List<AttachmentBean>?,
        files: List<AttachmentBean>?
    ) {
        launchRequest(saveOrLoadOptions("正在保存,请稍后...")) {
            val prepared = roomRepository
                .bindAttachments(person, images, videos, media, files)
                .awaitRequest(deliverErrorToUi = false, onError = ::onSaveError)
            roomRepository.upsertPerson(prepared)
                .awaitRequest(deliverErrorToUi = false, onError = ::onSaveError)
            updateState { it.copy(saveSucceeded = true) }
        }
    }

    /** 兼容旧调用：仅保存图片附件 */
    fun add(person: Person, imageList: List<AttachmentBean>?) {
        save(person, imageList, null, null, null)
    }

    /** 页面消费保存结果后清空，避免旋转重复 finish。 */
    fun consumeSaveResult() {
        updateState { it.copy(saveSucceeded = null) }
    }

    private fun saveOrLoadOptions(loadingMessage: String) = RequestOptions(
        loadingMessage = loadingMessage,
        loadingCancelPolicy = LoadingCancelPolicy.CancelRequest,
        deliverErrorToUi = false
    )

    private fun onEditError(error: AppError) {
        LogUtil.logger(ApiRetrofit.TAG, "加载失败：$error")
        showToast(error.message)
        updateState { it.copy(saveSucceeded = false) }
    }

    private fun onSaveError(error: AppError) {
        LogUtil.logger(ApiRetrofit.TAG, "错误：$error")
        showToast(error.message)
        updateState { it.copy(saveSucceeded = false) }
    }
}
