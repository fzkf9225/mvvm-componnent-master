package io.coderf.arklab.core.network.upload

import android.webkit.MimeTypeMap
import io.coderf.arklab.core.network.api.ApiRetrofit
import io.coderf.arklab.common.base.BaseException
import io.coderf.arklab.core.network.impl.DefaultExceptionConverter
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.core.network.UploadProgressListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.File
import java.io.FileOutputStream
import java.io.InterruptedIOException
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit

/**
 * multipart 上传：共用 [ApiRetrofit] 的 OkHttpClient 与 Converter。
 *
 * 进度：Request.tag([UploadProgressListener])，由链上 [io.coderf.arklab.core.network.processor.ProgressRequestProcessor]
 * 包装 body（Builder 须 `addRequestProcessor(ProgressRequestProcessor())`）。
 *
 * @author fz
 * @version 3.1
 * @since 1.0
 * @updated 2026/12/18
 */
class MultipartUploader(
    private val apiRetrofit: ApiRetrofit
) : Uploader {

    override suspend fun <T> upload(
        config: UploadConfig,
        dataType: Type,
        onProgress: (bytesWritten: Long, contentLength: Long) -> Unit
    ): T = withContext(Dispatchers.IO) {
        coroutineContext.ensureActive()
        val resolved = resolveFile(config)
        val file = resolved.file
        try {
            val fileName = config.fileName?.takeIf { it.isNotBlank() } ?: file.name
            val mime = resolveMime(config.mimeType, fileName)
            val fileLen = file.length()
            val fileBody = file.asRequestBody(mime.toMediaTypeOrNull())

            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(config.partName, fileName, fileBody)
            config.extraFields?.forEach { (k, v) ->
                multipart.addFormDataPart(k, v)
            }

            val url = resolveUrl(config.url)
            val progressListener = UploadProgressListener { written, total ->
                onProgress(written, total)
            }
            val requestBuilder = Request.Builder()
                .url(url)
                .post(multipart.build())
                .tag(UploadProgressListener::class.java, progressListener)
            config.headers?.forEach { (k, v) ->
                requestBuilder.header(k, v)
            }

            LogUtil.logger(
                TAG,
                "upload start taskId=${config.taskId} url=$url part=${config.partName} " +
                        "file=$fileName size=$fileLen mime=$mime dataType=$dataType"
            )

            val client = apiRetrofit.okHttpClient.newBuilder()
                .connectTimeout(normalizeSec(config.connectTimeoutSec), TimeUnit.SECONDS)
                .readTimeout(normalizeSec(config.readTimeoutSec), TimeUnit.SECONDS)
                .writeTimeout(normalizeSec(config.writeTimeoutSec), TimeUnit.SECONDS)
                .build()

            val call = client.newCall(requestBuilder.build())
            val cancelHandle = coroutineContext[Job]?.invokeOnCompletion { cause ->
                if (cause != null) call.cancel()
            }
            coroutineContext.ensureActive()
            val startedAt = System.currentTimeMillis()
            val response = try {
                call.execute()
            } catch (e: Exception) {
                LogUtil.loggerE(TAG, "upload network error taskId=${config.taskId} url=$url", e)
                if (e is InterruptedIOException &&
                    coroutineContext[Job]?.isCancelled == true
                ) {
                    throw CancellationException("upload canceled", e)
                }
                throw e
            } finally {
                cancelHandle?.dispose()
            }

            response.use { resp ->
                val cost = System.currentTimeMillis() - startedAt
                val responseBody = resp.body
                val raw = responseBody.string().orEmpty()
                LogUtil.logger(
                    TAG,
                    "upload response taskId=${config.taskId} http=${resp.code} costMs=$cost " +
                            "bodyLen=${raw.length}"
                )
                if (raw.isNotEmpty()) {
                    LogUtil.json(TAG, raw)
                }
                if (!resp.isSuccessful) {
                    LogUtil.loggerE(
                        TAG,
                        "upload http failed taskId=${config.taskId} code=${resp.code} body=$raw"
                    )
                    throw DefaultExceptionConverter().convertHttpFailure(resp.code, raw)
                }
                try {
                    val replay = raw.toResponseBody(responseBody?.contentType())
                    // Java 泛型方法在此若不写类型，Kotlin 易推断为 Nothing → KotlinNothingValueException
                    @Suppress("UNCHECKED_CAST")
                    return@withContext apiRetrofit.convertResponseBody(replay, dataType) as T
                } catch (e: Exception) {
                    LogUtil.loggerE(
                        TAG,
                        "upload convert failed taskId=${config.taskId} type=$dataType body=$raw",
                        e
                    )
                    if (e is BaseException) throw e
                    throw BaseException.asParseError(e)
                }
            }
        } finally {
            if (resolved.deleteAfter) {
                runCatching { file.delete() }
            }
        }
    }

    /**
     * 批量上传：复用通用调度 [executeUploadMulti]，逐个调用本类 [upload]。
     */
    override suspend fun <T> uploadMulti(
        configs: List<UploadConfig>,
        dataType: Type,
        mode: UploadMode,
        onProgress: (bytesWritten: Long, contentLength: Long, index: Int, total: Int) -> Unit
    ): List<T> = executeUploadMulti(configs, mode, onProgress) { config, onProgress ->
        upload(config, dataType, onProgress)
    }

    private fun normalizeSec(sec: Int): Long = if (sec <= 0) 0L else sec.toLong()

    private fun resolveUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.toHttpUrlOrNull() != null) return trimmed
        val base = apiRetrofit.baseUrl.trim().ifBlank {
            throw IllegalStateException(
                "相对上传地址需要 ApiRetrofit.setBaseUrl，或传入绝对 URL: $trimmed"
            )
        }
        return if (trimmed.startsWith("/")) {
            base.trimEnd('/') + trimmed
        } else {
            base.trimEnd('/') + "/" + trimmed
        }
    }

    private data class ResolvedFile(val file: File, val deleteAfter: Boolean)

    private fun resolveFile(config: UploadConfig): ResolvedFile {
        val path = config.filePath
        if (!path.isNullOrBlank()) {
            val f = File(path)
            require(f.exists() && f.isFile) { "upload file not found: $path" }
            return ResolvedFile(f, deleteAfter = false)
        }
        val uri = config.uri
            ?: throw IllegalArgumentException("UploadConfig requires filePath or uri")
        val name = config.fileName?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "upload_${System.currentTimeMillis()}"
        val cache = File(config.appContext.cacheDir, "upload_tmp_${config.taskId}_$name")
        config.appContext.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "cannot open uri: $uri" }
            FileOutputStream(cache).use { output -> input.copyTo(output) }
        }
        return ResolvedFile(cache, deleteAfter = true)
    }

    private fun resolveMime(explicit: String?, fileName: String): String {
        if (!explicit.isNullOrBlank()) return explicit
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isNotEmpty()) {
            val mapped = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            if (!mapped.isNullOrBlank()) return mapped
        }
        return "application/octet-stream"
    }

    companion object {
        const val TAG = "UploadMultipart"
    }
}
