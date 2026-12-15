package io.coderf.arklab.base.repository

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import io.coderf.arklab.base.api.FileApiService
import io.coderf.arklab.base.bean.FileInfoBean
import io.coderf.arklab.common.listener.FileUploadProgressListener
import io.coderf.arklab.common.utils.common.FileUploadUtil
import io.coderf.arklab.core.network.BaseNetworkRepository
import io.coderf.arklab.media.utils.ExifUtil
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

/**
 * 文件仓库（Flow / [BaseNetworkRepository]）
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2024/11/4 13:47
 */
class FileRepositoryImpl @Inject constructor(val apiService: FileApiService) : BaseNetworkRepository(boundApiService = apiService) {
    suspend fun performUploadSingleFile(
        context: Context,
        uri: Uri,
        uploadListener: FileUploadProgressListener? = null
    ): FileInfoBean {
        val exifData: ExifUtil.ExifData? = ExifUtil.getExifData(context, uri)
        return apiService.performUploadFile(
            FileUploadUtil.createTempFilePart(context, uri, uploadListener),
            exifData?.let { Gson().toJson(it)?.toRequestBody("text/plain".toMediaType()) }
        )
    }

    /**
     * 多文件顺序上传，行为对齐旧 Rx concatMap。
     */
    suspend fun performUploadMultiFile(
        context: Context,
        uriList: List<Uri>?,
        onProgress: ((String) -> Unit)? = null): List<FileInfoBean> {
        if (uriList.isNullOrEmpty()) {
            return emptyList()
        }
        val result = ArrayList<FileInfoBean>(uriList.size)
        uriList.forEachIndexed { index, uri ->
            val position = index + 1
            onProgress?.invoke("上传中（$position/${uriList.size}）")
            val bean = performUploadSingleFile(context, uri) { _, _, _, percent ->
                onProgress?.invoke("上传中（$position/${uriList.size}）：${percent}%")
            }
            result.add(bean)
        }
        return result
    }
}
