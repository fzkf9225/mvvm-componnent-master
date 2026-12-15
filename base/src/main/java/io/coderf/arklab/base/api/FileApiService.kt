package io.coderf.arklab.base.api

import io.coderf.arklab.base.bean.FileInfoBean
import io.coderf.arklab.common.api.BaseApiService
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

/**
 * 文件接口（协程 / suspend）
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2024/11/8 15:59
 */
interface FileApiService : BaseApiService {

    @Multipart
    @POST("file-server/file/upload-object")
    suspend fun performUploadFile(
        @Part filePart: MultipartBody.Part,
        @Part("metadata") metadata: RequestBody? = null,
        @Part("generateThumbnail") generateThumbnail: Boolean? = true
    ): FileInfoBean

}
