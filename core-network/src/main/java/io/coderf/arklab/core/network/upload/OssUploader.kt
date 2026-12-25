package io.coderf.arklab.core.network.upload

import com.amazonaws.ClientConfiguration
import com.amazonaws.auth.AWSSessionCredentials
import com.amazonaws.event.ProgressEvent
import com.amazonaws.regions.Region
import com.amazonaws.regions.Regions
import com.amazonaws.services.s3.AmazonS3Client
import com.amazonaws.services.s3.model.ObjectMetadata
import com.amazonaws.services.s3.model.PutObjectRequest
import io.coderf.arklab.core.network.api.ApiRetrofit
import io.coderf.arklab.common.utils.log.LogUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.File
import java.io.FileInputStream
import java.lang.reflect.Type
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * S3 / MinIO 兼容直传（AWS SDK）。不走 OkHttp，故无 RequestProcessor / Token 头。
 *
 * 凭证：ApiRetrofit.ossOptions / [UploadConfig.extraFields]（`oss.*`）。
 * 成功合成 JSON 后仍经该 ApiRetrofit 的 Converter 反序列化为 [T]。
 *
 * @author fz
 * @version 3.0
 * @since 1.0
 * @updated 2026/12/17
 */
open class OssUploader(
    private val apiRetrofit: ApiRetrofit
) : Uploader {

    override suspend fun <T> upload(
        config: UploadConfig,
        dataType: Type,
        onProgress: (bytesWritten: Long, contentLength: Long) -> Unit
    ): T = withContext(Dispatchers.IO) {
        coroutineContext.ensureActive()
        val opts = resolveOptions(config)
        val resolved = resolveLocalFile(config)
        val file = resolved.file
        val s3Ref = AtomicReference<AmazonS3Client?>(null)
        val aborted = AtomicBoolean(false)
        try {
            val contentLength = file.length().coerceAtLeast(0L)
            val fileName = config.fileName?.takeIf { it.isNotBlank() } ?: file.name
            val objectKey = config.extraFields?.get(KEY_OBJECT_KEY)?.takeIf { it.isNotBlank() }
                ?: fileName

            LogUtil.logger(
                TAG,
                "oss upload start taskId=${config.taskId} endpoint=${opts.endpoint} " +
                        "bucket=${opts.bucket} region=${opts.region} key=$objectKey size=$contentLength"
            )

            val s3 = AmazonS3Client(
                object : AWSSessionCredentials {
                    override fun getAWSAccessKeyId(): String = opts.accessKey
                    override fun getAWSSecretKey(): String = opts.secretKey
                    override fun getSessionToken(): String = opts.sessionToken
                },
                resolveRegion(opts.region),
                ClientConfiguration()
            )
            s3.setEndpoint(opts.endpoint)
            s3Ref.set(s3)

            val cancelHandle = coroutineContext[Job]?.invokeOnCompletion { cause ->
                if (cause != null) {
                    aborted.set(true)
                    runCatching { s3.shutdown() }
                }
            }

            val metadata = ObjectMetadata().apply {
                this.contentLength = contentLength
                config.mimeType?.takeIf { it.isNotBlank() }?.let { contentType = it }
            }

            var transferred = 0L
            var lastPercent = -1
            try {
                FileInputStream(file).use { input ->
                    val request = PutObjectRequest(opts.bucket, objectKey, input, metadata)
                        .withGeneralProgressListener { event: ProgressEvent ->
                            if (aborted.get()) {
                                throw CancellationException("oss upload canceled")
                            }
                            val delta = event.bytesTransferred
                            if (delta <= 0L) return@withGeneralProgressListener
                            transferred += delta
                            val total = contentLength.coerceAtLeast(1L)
                            val percent = ((transferred * 100) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(transferred.coerceAtMost(contentLength), contentLength)
                            }
                        }
                    coroutineContext.ensureActive()
                    if (aborted.get()) {
                        throw CancellationException("oss upload canceled")
                    }
                    s3.putObject(request)
                }
            } finally {
                cancelHandle?.dispose()
            }
            if (aborted.get()) {
                throw CancellationException("oss upload canceled")
            }
            if (lastPercent != 100) {
                onProgress(contentLength, contentLength)
            }

            val success = OssPutSuccess(
                objectKey = objectKey,
                fileName = fileName,
                endpoint = opts.endpoint,
                bucket = opts.bucket,
                size = contentLength
            )
            val json = success.toSyntheticJson()
            LogUtil.logger(TAG, "oss upload ok taskId=${config.taskId} $json")
            val body = json.toResponseBody("application/json".toMediaType())
            @Suppress("UNCHECKED_CAST")
            return@withContext apiRetrofit.convertResponseBody(body, dataType) as T
        } finally {
            runCatching { s3Ref.get()?.shutdown() }
            if (resolved.deleteAfter) {
                runCatching { file.delete() }
            }
        }
    }

    /**
     * 批量上传：复用通用调度 [executeUploadMulti]，逐个调用本类 [upload]。
     * OSS 如需自有批量策略（并发度、分片等）可在此独立扩展。
     */
    override suspend fun <T> uploadMulti(
        configs: List<UploadConfig>,
        dataType: Type,
        mode: UploadMode,
        onProgress: (bytesWritten: Long, contentLength: Long, index: Int, total: Int) -> Unit
    ): List<T> = executeUploadMulti(configs, mode, onProgress) { config, onProgress ->
        upload(config, dataType, onProgress)
    }

    private fun resolveOptions(config: UploadConfig): OssOptions {
        val instance = apiRetrofit.ossOptions
        val extra = config.extraFields.orEmpty()
        fun pick(key: String, vararg candidates: String?): String {
            return extra[key]?.takeIf { it.isNotBlank() }
                ?: candidates.firstOrNull { !it.isNullOrBlank() }
                ?: ""
        }
        val endpoint = pick(KEY_ENDPOINT, instance?.endpoint)
            .ifBlank { config.url.trim() }
        val accessKey = pick(KEY_ACCESS_KEY, instance?.accessKey)
        val secretKey = pick(KEY_SECRET_KEY, instance?.secretKey)
        val sessionToken = pick(KEY_SESSION_TOKEN, instance?.sessionToken)
        val bucket = pick(KEY_BUCKET, instance?.bucket)
        val region = pick(KEY_REGION, instance?.region).ifBlank { DEFAULT_REGION }
        require(endpoint.isNotBlank()) {
            "OSS endpoint missing: UploadConfig.url or extraFields[$KEY_ENDPOINT] / ApiRetrofit.ossOptions"
        }
        require(accessKey.isNotBlank() && secretKey.isNotBlank()) {
            "OSS credentials missing: extraFields or ApiRetrofit.setOssOptions"
        }
        require(bucket.isNotBlank()) {
            "OSS bucket missing: extraFields[$KEY_BUCKET] or ossOptions"
        }
        return OssOptions(endpoint, accessKey, secretKey, sessionToken, bucket, region)
    }

    private fun resolveRegion(regionName: String): Region {
        val name = regionName.trim().ifBlank { DEFAULT_REGION }
        return try {
            Region.getRegion(Regions.fromName(name))
        } catch (_: Exception) {
            try {
                Region.getRegion(name)
            } catch (_: Exception) {
                Region.getRegion(Regions.CN_NORTH_1)
            }
        }
    }

    private data class ResolvedFile(val file: File, val deleteAfter: Boolean)

    private fun resolveLocalFile(config: UploadConfig): ResolvedFile {
        val path = config.filePath
        if (!path.isNullOrBlank()) {
            val f = File(path)
            require(f.exists() && f.isFile) { "oss upload file not found: $path" }
            return ResolvedFile(f, deleteAfter = false)
        }
        val uri = config.uri
            ?: throw IllegalArgumentException("UploadConfig requires filePath or uri for OSS")
        val name = config.fileName?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "oss_${System.currentTimeMillis()}"
        val cache = File(config.appContext.cacheDir, "oss_upload_${config.taskId}_$name")
        config.appContext.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "cannot open uri: $uri" }
            cache.outputStream().use { output -> input.copyTo(output) }
        }
        return ResolvedFile(cache, deleteAfter = true)
    }

    data class OssPutSuccess(
        val objectKey: String,
        val fileName: String,
        val endpoint: String,
        val bucket: String,
        val size: Long
    ) {
        fun toSyntheticJson(): String {
            val abs = endpoint.trimEnd('/') + "/" + bucket.trim('/') + "/" + objectKey.trimStart('/')
            return """{"title":${jsonStr(fileName)},"size":$size,"pathName":${jsonStr(objectKey)},"absPath":${jsonStr(abs)}}"""
        }

        private fun jsonStr(s: String): String {
            val escaped = s.replace("\\", "\\\\").replace("\"", "\\\"")
            return "\"$escaped\""
        }
    }

    data class OssOptions(
        val endpoint: String,
        val accessKey: String,
        val secretKey: String,
        val sessionToken: String,
        val bucket: String,
        val region: String = DEFAULT_REGION
    )

    companion object {
        private const val TAG = "UploadOss"
        const val DEFAULT_REGION = "cn-north-1"
        const val KEY_ENDPOINT = "oss.endpoint"
        const val KEY_ACCESS_KEY = "oss.accessKey"
        const val KEY_SECRET_KEY = "oss.secretKey"
        const val KEY_SESSION_TOKEN = "oss.sessionToken"
        const val KEY_BUCKET = "oss.bucket"
        const val KEY_OBJECT_KEY = "oss.objectKey"
        const val KEY_REGION = "oss.region"
    }
}
