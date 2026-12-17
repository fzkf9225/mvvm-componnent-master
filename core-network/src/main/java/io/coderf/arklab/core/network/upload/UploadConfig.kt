package io.coderf.arklab.core.network.upload

import android.content.Context
import android.net.Uri
import java.util.UUID

/**
 * 单文件上传配置（不可变，通过 [Builder] 构建）。
 *
 * 文件来源支持 [filePath] 与 [uri]（二选一，优先 filePath）。
 * URL 可为相对 path 或绝对地址；响应解析走绑定 ApiRetrofit 的 Converter。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/17
 */
class UploadConfig private constructor(
    /** Application Context，用于读 Uri / 写缓存，避免持有 Activity。 */
    val appContext: Context,
    /** 上传地址：相对 path 或绝对 URL；OSS 也可作 endpoint 回退。 */
    val url: String,
    /** 本地文件绝对路径；与 [uri] 二选一，优先本字段。 */
    val filePath: String?,
    /** 内容 Uri；无 [filePath] 时必填。 */
    val uri: Uri?,
    /** multipart 表单字段名，默认 `file`。 */
    val partName: String,
    /** 上传文件名；null 时从 path / Uri 推断。 */
    val fileName: String?,
    /** MIME；null 时按扩展名推断。 */
    val mimeType: String?,
    /** 单次额外 HTTP 头（可覆盖）；鉴权头优先走 ApiRetrofit 拦截器。 */
    val headers: Map<String, String>?,
    /** 额外表单字段，或 OSS 凭证键（见 [OssUploader]）。 */
    val extraFields: Map<String, String>?,
    val connectTimeoutSec: Int,
    val readTimeoutSec: Int,
    val writeTimeoutSec: Int,
    /** 任务 id，用于取消与日志。 */
    val taskId: String,
    /** 预留；写操作默认 false。 */
    val allowTransientRetry: Boolean,
    /** 上传通道 key；null 时由调用方选择 Uploader。 */
    val uploaderKey: String?
) {
    init {
        require(url.isNotBlank()) { "UploadConfig.url must not be blank" }
        require(!filePath.isNullOrBlank() || uri != null) {
            "UploadConfig requires filePath or uri"
        }
    }

    class Builder(context: Context, private val url: String) {
        private val appContext: Context = context.applicationContext
        private var filePath: String? = null
        private var uri: Uri? = null
        private var partName: String = "file"
        private var fileName: String? = null
        private var mimeType: String? = null
        private var headers: Map<String, String>? = null
        private var extraFields: Map<String, String>? = null
        private var connectTimeoutSec: Int = DEFAULT_CONNECT_TIMEOUT_SEC
        private var readTimeoutSec: Int = DEFAULT_READ_TIMEOUT_SEC
        private var writeTimeoutSec: Int = DEFAULT_WRITE_TIMEOUT_SEC
        private var taskId: String? = null
        private var allowTransientRetry: Boolean = false
        private var uploaderKey: String? = null

        fun setFilePath(path: String?) = apply { this.filePath = path }
        fun setUri(uri: Uri?) = apply { this.uri = uri }
        fun setPartName(name: String) = apply { this.partName = name.ifBlank { "file" } }
        fun setFileName(name: String?) = apply { this.fileName = name }
        fun setMimeType(mime: String?) = apply { this.mimeType = mime }
        fun setHeaders(headers: Map<String, String>?) = apply {
            this.headers = headers?.let { HashMap(it) }
        }
        fun setExtraFields(fields: Map<String, String>?) = apply {
            this.extraFields = fields?.let { HashMap(it) }
        }
        fun setTimeoutsSec(connect: Int, read: Int, write: Int) = apply {
            this.connectTimeoutSec = connect
            this.readTimeoutSec = read
            this.writeTimeoutSec = write
        }
        fun setTaskId(id: String?) = apply { this.taskId = id }
        fun setAllowTransientRetry(allow: Boolean) = apply { this.allowTransientRetry = allow }
        fun setUploaderKey(key: String?) = apply { this.uploaderKey = key }

        fun build(): UploadConfig {
            return UploadConfig(
                appContext = appContext,
                url = url.trim(),
                filePath = filePath,
                uri = uri,
                partName = partName,
                fileName = fileName,
                mimeType = mimeType,
                headers = headers,
                extraFields = extraFields,
                connectTimeoutSec = connectTimeoutSec,
                readTimeoutSec = readTimeoutSec,
                writeTimeoutSec = writeTimeoutSec,
                taskId = taskId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                allowTransientRetry = allowTransientRetry,
                uploaderKey = uploaderKey
            )
        }
    }

    companion object {
        const val DEFAULT_CONNECT_TIMEOUT_SEC = 30
        const val DEFAULT_READ_TIMEOUT_SEC = 120
        const val DEFAULT_WRITE_TIMEOUT_SEC = 120
    }
}
