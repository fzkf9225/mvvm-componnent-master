package io.coderf.arklab.base.repository

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import io.coderf.arklab.base.bean.MinioBean
import io.coderf.arklab.core.network.api.FileApiService
import io.coderf.arklab.core.network.repository.FileRepositoryImpl
import io.coderf.arklab.media.utils.ExifUtil
import java.lang.reflect.Type
import javax.inject.Inject

/**
 * 项目预设文件仓库薄封装：在框架 [FileRepositoryImpl] 基础骨架上补充项目默认值，
 * 业务侧只需一行子类绑定泛型类型即可被 Hilt 注入：
 * ```
 * @Singleton
 * class DemoFileRepository @Inject constructor(api: FileApiService) :
 *     BaseFileRepository<MinioBean>(api, MinioBean::class.java)
 * ```
 *
 * 预设差异点：
 * - [uploadUrl]：`minioc/upload`
 * - [buildExtraFields]：`generateThumbnail=true` + `metadata={exif json}`
 *
 * @author fz
 * @version 3.0
 * @since 1.0
 * @created 2024/11/4 13:47
 * @updated 2026/12/18
 */
class AppFileRepository @Inject constructor(
    apiService: FileApiService,
) : FileRepositoryImpl<MinioBean>(apiService, MinioBean::class.java) {

    private val gson = Gson()

    /**
     * minio 上传地址。
     */
    override fun uploadUrl(): String = "minioc/upload"

    /**
     * 额外表单字段：缩略图开关 + EXIF 元数据（对齐旧 `@Multipart` 上传参数）。
     */
    override fun buildExtraFields(context: Context, uri: Uri): Map<String, String> {
        val exifData: ExifUtil.ExifData = ExifUtil.getExifData(context, uri)
        return LinkedHashMap<String, String>().apply {
            put("generateThumbnail", "true")
            put("metadata", gson.toJson(exifData))
        }
    }
}
