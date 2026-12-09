package io.coderf.arklab.demo.viewmodel

import android.app.Application
import androidx.lifecycle.MutableLiveData
import dagger.hilt.EntryPoints
import io.coderf.arklab.base.api.AppPropertiesConfig
import io.coderf.arklab.common.api.ApiRetrofit
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.database.AttachmentDatabase
import io.coderf.arklab.common.repository.AttachmentRepositoryImpl
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.request.AppError
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.demo.bean.Person
import io.coderf.arklab.demo.bean.PersonEditModel
import io.coderf.arklab.demo.database.PersonDatabase
import io.coderf.arklab.demo.di.AppPropertiesEntryPoint
import io.coderf.arklab.demo.repository.RoomPagingRepositoryImpl

/**
 * 校验页 ViewModel：人员 + 多类型附件联合保存 / 编辑回显（协程栈）。
 *
 * **多步串行示例**：[save] 使用 Session + [io.coderf.arklab.core.request.RequestSession.awaitRequest]
 *（先 [RoomPagingRepositoryImpl.bindAttachments]，再 [RoomPagingRepositoryImpl.upsertPerson]）。
 * 任一步失败：自定义 Toast 后整链停止；Loading / 取消仍由 [launchRequest] 统一管理。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/9
 */
class VerifyViewModel(application: Application) : BaseViewModel(application) {

    @JvmField
    val liveData = MutableLiveData<Boolean>()

    @JvmField
    val editModelLiveData = MutableLiveData<PersonEditModel>()

    private val roomRepository: RoomPagingRepositoryImpl

    init {
        val config: AppPropertiesConfig = EntryPoints.get(
            getApplication(),
            AppPropertiesEntryPoint::class.java
        ).appPropertiesConfig()
        val attachmentRoomRepositoryImpl = AttachmentRepositoryImpl(
            AttachmentDatabase.getInstance(
                getApplication(),
                config.attachmentDataBase
            ).attachmentDao
        )
        roomRepository = RoomPagingRepositoryImpl(
            PersonDatabase.getInstance(getApplication()).personDao,
            attachmentRoomRepositoryImpl
        )
    }

    fun loadEdit(personId: String) {
        launchRequest(saveOrLoadOptions("正在加载")) {
            val model = roomRepository.loadEditModel(personId).awaitRequest(
                deliverErrorToUi = false,
                onError = ::onEditError
            )
            editModelLiveData.value = model
        }
    }

    /**
     * 保存人员与附件：**写法参考** Session 内 await 串行。
     *
     * 1. [RoomPagingRepositoryImpl.bindAttachments] 回写各类附件 ID
     * 2. [RoomPagingRepositoryImpl.upsertPerson] 持久化人员
     * 任一步失败经 [onSaveError] 提示后短路，不会继续下一步。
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
            liveData.value = true
        }
    }

    /** 兼容旧调用：仅保存图片附件 */
    fun add(person: Person, imageList: List<AttachmentBean>?) {
        save(person, imageList, null, null, null)
    }

    private fun saveOrLoadOptions(loadingMessage: String) = RequestOptions(
        loadingMessage = loadingMessage,
        loadingCancelPolicy = LoadingCancelPolicy.CancelRequest,
        deliverErrorToUi = false
    )

    private fun onEditError(error: AppError) {
        LogUtil.logger(ApiRetrofit.TAG, "加载失败：$error")
        networkRequestUiHost.showToast(error.message)
        liveData.value = false
    }

    private fun onSaveError(error: AppError) {
        LogUtil.logger(ApiRetrofit.TAG, "错误：$error")
        networkRequestUiHost.showToast(error.message)
        liveData.value = false
    }
}