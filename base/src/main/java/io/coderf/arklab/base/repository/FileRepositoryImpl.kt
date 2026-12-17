package io.coderf.arklab.base.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.gson.Gson
import io.coderf.arklab.base.api.FileApiService
import io.coderf.arklab.base.bean.FileInfoBean
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.network.BaseNetworkRepository
import io.coderf.arklab.core.network.upload.UploadConfig
import io.coderf.arklab.core.network.upload.UploadMode
import io.coderf.arklab.core.network.upload.upload
import io.coderf.arklab.core.network.upload.uploadMulti
import io.coderf.arklab.media.utils.ExifUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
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

    fun uploadMinio(config: UploadConfig): Flow<RequestResult<FileInfoBean>> =
        uploadRequest(allowTransientRetry = false) { onProgress ->
            apiService.multipartUploader().upload<FileInfoBean>(config, onProgress)
        }

    /**
     * 依次上传：调度与 index/total 由框架 [uploadMulti] 维护，index 为当前文件下标（从 0）。
     */
    fun uploadBatchSequential(
        context: Context,
        uriList: List<Uri>?
    ): Flow<RequestResult<List<FileInfoBean>>> {
        if (uriList.isNullOrEmpty()) {
            return flow { emit(RequestResult.Success(emptyList())) }
        }
        val configs = uriList.map { uri -> buildConfig(context, uri) }
        return uploadMultiRequest(allowTransientRetry = false) { onProgress ->
            apiService.multipartUploader().uploadMulti<FileInfoBean>(
                configs = configs,
                mode = UploadMode.SEQUENTIAL,
                onProgress = onProgress
            )
        }
    }

    /**
     * 并行上传：[uploadMulti] 按各任务已写/总字节分别累计后聚合上报，任一失败会取消其余任务；
     * 并行进度为聚合值、无单文件下标，index/total 固定 0/1。
     */
    fun uploadBatchParallel(
        context: Context,
        uriList: List<Uri>?
    ): Flow<RequestResult<List<FileInfoBean>>> {
        if (uriList.isNullOrEmpty()) {
            return flow { emit(RequestResult.Success(emptyList())) }
        }
        val configs = uriList.map { uri -> buildConfig(context, uri) }
        return uploadMultiRequest(allowTransientRetry = false) { onProgress ->
            apiService.multipartUploader().uploadMulti<FileInfoBean>(
                configs = configs,
                mode = UploadMode.PARALLEL,
                onProgress = onProgress
            )
        }
    }

    /**
     * 对齐旧 `@Multipart`：`file` Part + `metadata`(可选) + `generateThumbnail=true`。
     */
    private fun buildConfig(context: Context, uri: Uri): UploadConfig {
        val exifData: ExifUtil.ExifData? = ExifUtil.getExifData(context, uri)
        val extra = LinkedHashMap<String, String>()
        extra["generateThumbnail"] = "true"
        exifData?.let { extra["metadata"] = gson.toJson(it) }
        val displayName = queryDisplayName(context, uri)
        return UploadConfig.Builder(context, "minioc/upload")
            .setUri(uri)
            .setPartName("file")
            .setFileName(displayName)
            // 不指定 mimeType：由 MultipartUploader 按文件名扩展名推断，避免 Part 被标成 multipart/form-data
            .setExtraFields(extra)
            .build()
    }

    /** OpenableColumns.DISPLAY_NAME；查不到时回退 `"file"`。 */
    private fun queryDisplayName(context: Context, uri: Uri): String {
        val resolver = context.contentResolver
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    val name = cursor.getString(index)
                    if (!name.isNullOrEmpty()) {
                        return name
                    }
                }
            }
        }
        return "file"
    }
}
