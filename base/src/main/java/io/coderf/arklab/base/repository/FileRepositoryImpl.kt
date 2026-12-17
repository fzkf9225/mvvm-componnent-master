package io.coderf.arklab.base.repository

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import io.coderf.arklab.base.api.FileApiService
import io.coderf.arklab.base.bean.FileInfoBean
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.network.BaseNetworkRepository
import io.coderf.arklab.core.network.upload.UploadConfig
import io.coderf.arklab.core.network.upload.upload
import io.coderf.arklab.media.utils.ExifUtil
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * 文件仓库：只注入 [FileApiService]，上传经 `multipartUploader()` + [uploadRequest]。
 *
 * @author fz
 * @version 3.0
 * @since 1.0
 * @created 2024/11/4 13:47
 * @updated 2026/12/17
 */
class FileRepositoryImpl @Inject constructor(
    private val apiService: FileApiService,
) : BaseNetworkRepository(boundApiService = apiService) {

    private val gson = Gson()

    /**
     * 单文件上传 Flow（含 [RequestResult.Progress]）；UI 由 ViewModel 消费。
     */
    fun uploadSingleFile(
        context: Context,
        uri: Uri
    ): Flow<RequestResult<FileInfoBean>> {
        val config = buildConfig(context, uri)
        return uploadRequest(allowTransientRetry = false) { onProgress ->
            apiService.multipartUploader().upload(config) { written, contentLength ->
                onProgress(written, contentLength, 0, 1)
            }
        }
    }

    suspend fun performUploadSingleFile(
        context: Context,
        uri: Uri
    ): FileInfoBean {
        val config = buildConfig(context, uri)
        return apiService.multipartUploader().upload(config)
    }

    suspend fun performUploadMultiFile(
        context: Context,
        uriList: List<Uri>?
    ): List<FileInfoBean> {
        if (uriList.isNullOrEmpty()) {
            return emptyList()
        }
        return uriList.map { uri -> performUploadSingleFile(context, uri) }
    }

    private fun buildConfig(context: Context, uri: Uri): UploadConfig {
        val exifData: ExifUtil.ExifData? = ExifUtil.getExifData(context, uri)
        val extra = LinkedHashMap<String, String>()
        extra["generateThumbnail"] = "true"
        exifData?.let { extra["metadata"] = gson.toJson(it) }
        return UploadConfig.Builder(context, UPLOAD_PATH)
            .setUri(uri)
            .setPartName("file")
            .setExtraFields(extra)
            .build()
    }

    companion object {
        private const val UPLOAD_PATH = "file-server/file/upload-object"
    }
}
