package io.coderf.arklab.core.network.api

import io.coderf.arklab.core.network.api.ApiRetrofit
import io.coderf.arklab.core.network.api.BaseApiService
import io.coderf.arklab.core.network.upload.MultipartUploader
import io.coderf.arklab.core.network.upload.Uploader

/**
 * 文件上传 ApiService：挂载 ApiRetrofit 后即可用 [uploader] 直传，
 * 与业务请求共享 Token / Converter / Processor。
 *
 * 使用哪一种 [Uploader] 在 [ApiRetrofit.Builder.setUploader] 指定；
 * 未设置时默认 [MultipartUploader]。
 *
 * 业务侧可定义子接口追加自有 Retrofit 方法，勿再单独 Provide UploadClient。
 *
 * @author fz
 * @version 3.2
 * @since 1.0
 * @created 2026/12/18
 * @updated 2026/12/18
 */
interface FileApiService : BaseApiService {

    /**
     * 本 [ApiRetrofit] 绑定的上传执行器。
     * 由 [io.coderf.arklab.core.network.impl.ApiServiceWrapper] 转发到 [ApiRetrofit.getUploader]。
     */
    fun uploader(): Uploader
}
