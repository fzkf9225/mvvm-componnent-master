package io.coderf.arklab.ui.api

import io.coderf.arklab.common.api.BaseApiService
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Url

/**
 * 附件上传，未初始化，需要单独初始化，使用 retrofit 代理。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2025/9/9 9:30
 * @updated 2026/12/7 10:19
 */
interface FileApiService : BaseApiService {
    /**
     * 单文件上传
     * @param url 接口相对路径
     */
    @Multipart
    @POST
    suspend fun performUpload(
        @Url url: String,
        @Part filePart: MultipartBody.Part,
    ): Map<String, Any?>
}
