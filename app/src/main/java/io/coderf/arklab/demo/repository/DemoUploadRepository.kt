package io.coderf.arklab.demo.repository

import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.network.BaseNetworkRepository
import io.coderf.arklab.core.network.upload.UploadConfig
import io.coderf.arklab.core.network.upload.upload
import io.coderf.arklab.demo.bean.MinioBean
import io.coderf.arklab.ui.api.FileApiService
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Demo 上传仓库：只依赖文件服 [FileApiService]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 14:00
 */
@Singleton
class DemoUploadRepository @Inject constructor(
    private val fileApi: FileApiService
) : BaseNetworkRepository(fileApi) {

    fun uploadMinio(config: UploadConfig): Flow<RequestResult<MinioBean>> =
        uploadRequest(allowTransientRetry = false) { onProgress ->
            fileApi.multipartUploader().upload<MinioBean>(config, onProgress)
        }

    fun uploadBatchSequential(configs: List<UploadConfig>): Flow<RequestResult<List<MinioBean>>> =
        uploadRequest(allowTransientRetry = false) { onProgress ->
            val out = ArrayList<MinioBean>(configs.size)
            configs.forEach { config ->
                out.add(fileApi.multipartUploader().upload<MinioBean>(config, onProgress))
            }
            out
        }
}
