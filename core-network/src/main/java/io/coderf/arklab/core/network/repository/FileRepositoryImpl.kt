package io.coderf.arklab.core.network.repository

import android.content.Context
import android.net.Uri
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.network.BaseNetworkRepository
import io.coderf.arklab.core.network.api.FileApiService
import io.coderf.arklab.core.network.upload.UploadConfig
import io.coderf.arklab.core.network.upload.UploadMode
import io.coderf.arklab.core.utils.FileUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.lang.reflect.Type

/**
 * 文件仓库模板：只注入 [io.coderf.arklab.core.network.api.FileApiService]，上传经 `uploader()` + [uploadRequest] / [uploadMultiRequest]。
 * 具体 Uploader 由该 FileApiService 所属 [io.coderf.arklab.core.network.api.ApiRetrofit.Builder.setUploader] 决定。
 *
 * 泛型 [T] 为单文件上传成功 data 类型；批量上传返回 `List<T>`。
 * 框架只内置最基础的 [buildConfig] 骨架（Uri / partName / fileName 推断），
 * 差异点由业务子类覆写：
 * - [uploadUrl]：上传地址（默认空，必须覆写）
 * - [partName]：multipart 表单字段名（默认 `file`）
 * - [buildExtraFields]：额外表单字段（默认空；generateThumbnail / metadata(exif) 等业务字段在此补充）
 * - [buildConfig] / [resolveFileName]：整体配置与文件名策略
 *
 * 注意：泛型类无法被 Hilt 直接注入，业务侧需建薄子类绑定类型（含 [dataType]），如：
 * ```
 * @Singleton
 * class AppFileRepository @Inject constructor(api: FileApiService) :
 *     FileRepositoryImpl<FileInfoBean>(api, FileInfoBean::class.java) {
 *     override fun uploadUrl() = "minioc/upload"
 * }
 * ```
 *
 * @author fz
 * @version 3.1
 * @since 1.0
 * @created 2026/12/18
 * @updated 2026/12/18
 */
open class FileRepositoryImpl<T>(
    protected val apiService: FileApiService,
    /** 成功 data 反序列化类型（交给 ApiRetrofit Converter）；泛型集合请传 TypeToken 结果。 */
    private val dataType: Type,
) : BaseNetworkRepository(boundApiService = apiService) {

    /**
     * 上传地址：相对 path 或绝对 URL。默认空字符串，业务子类必须覆写，
     * 否则 [io.coderf.arklab.core.network.upload.UploadConfig] 构建期会因 url 为空直接失败。
     */
    protected open fun uploadUrl(): String = ""

    /**
     * multipart 表单字段名，默认 `file`。
     */
    protected open fun partName(): String = "file"

    /**
     * 额外表单字段，默认空 Map。
     * 如 `generateThumbnail=true`、`metadata={exif json}` 等业务字段由子类补充。
     */
    protected open fun buildExtraFields(context: Context, uri: Uri): Map<String, String> = emptyMap()

    /**
     * 上传文件名，默认按 Uri 查询 [android.provider.OpenableColumns.DISPLAY_NAME] 推断。
     */
    protected open fun resolveFileName(context: Context, uri: Uri): String =
        FileUtil.getFileName(context, uri) ?: "file"

    /**
     * 构建单文件上传配置：组合 [uploadUrl] / [partName] / [buildExtraFields] / [resolveFileName]。
     * 不指定 mimeType：由 MultipartUploader 按文件名扩展名推断，避免 Part 被标成 multipart/form-data。
     */
    protected open fun buildConfig(context: Context, uri: Uri): UploadConfig =
        UploadConfig.Builder(context, uploadUrl())
            .setUri(uri)
            .setPartName(partName())
            .setFileName(resolveFileName(context, uri))
            .setExtraFields(buildExtraFields(context, uri))
            .build()

    /**
     * 单文件上传（外部构建的 [UploadConfig]，URL 由 config 自带）。
     */
    fun upload(config: UploadConfig): Flow<RequestResult<T>> =
        uploadRequest(allowTransientRetry = false) { onProgress ->
            apiService.uploader().upload(config, dataType, onProgress)
        }

    /**
     * 单文件上传便捷重载：内部按 [buildConfig] 构建配置。
     */
    fun upload(context: Context, uri: Uri): Flow<RequestResult<T>> =
        upload(buildConfig(context, uri))

    /**
     * 依次上传（外部构建的 configs）：调度与 index/total 由框架 [uploadMulti] 维护，
     * index 为当前文件下标（从 0）。
     */
    fun uploadBatchSequential(configs: List<UploadConfig>): Flow<RequestResult<List<T>>> =
        uploadMultiRequest(allowTransientRetry = false) { onProgress ->
            apiService.uploader().uploadMulti(
                configs = configs,
                dataType = dataType,
                mode = UploadMode.SEQUENTIAL,
                onProgress = onProgress
            )
        }

    /**
     * 依次上传便捷重载：空列表直接成功返回空集合。
     */
    fun uploadBatchSequential(context: Context, uriList: List<Uri>?): Flow<RequestResult<List<T>>> {
        if (uriList.isNullOrEmpty()) {
            return flow { emit(RequestResult.Success(emptyList())) }
        }
        return uploadBatchSequential(uriList.map { buildConfig(context, it) })
    }

    /**
     * 并行上传（外部构建的 configs）：[uploadMulti] 按各任务已写/总字节分别累计后聚合上报，
     * 任一失败会取消其余任务；并行进度为聚合值、无单文件下标，index/total 固定 0/1。
     */
    fun uploadBatchParallel(configs: List<UploadConfig>): Flow<RequestResult<List<T>>> =
        uploadMultiRequest(allowTransientRetry = false) { onProgress ->
            apiService.uploader().uploadMulti(
                configs = configs,
                dataType = dataType,
                mode = UploadMode.PARALLEL,
                onProgress = onProgress
            )
        }

    /**
     * 并行上传便捷重载：空列表直接成功返回空集合。
     */
    fun uploadBatchParallel(context: Context, uriList: List<Uri>?): Flow<RequestResult<List<T>>> {
        if (uriList.isNullOrEmpty()) {
            return flow { emit(RequestResult.Success(emptyList())) }
        }
        return uploadBatchParallel(uriList.map { buildConfig(context, it) })
    }
}