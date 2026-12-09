package io.coderf.arklab.ui.repository

import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.network.BaseNetworkRepository
import io.coderf.arklab.ui.api.FileApiService
import kotlinx.coroutines.flow.Flow
import okhttp3.MultipartBody

/**
 * 表单媒体附件上传仓库（协程 Flow）。
 *
 * 绑定 [FileApiService]（由业务 DI 注入后写入 [io.coderf.arklab.ui.api.MediaUploadConfig]）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 11:08
 */
class MediaUploadRepository(
    private val api: FileApiService,
) : BaseNetworkRepository(api) {

    /**
     * 单文件上传。
     *
     * @param url 相对或完整地址，对应 [FileApiService.performUpload] 的 `@Url`
     */
    fun upload(url: String, filePart: MultipartBody.Part): Flow<RequestResult<Map<String, Any?>>> {
        return request {
            api.performUpload(url, filePart)
        }
    }
}
