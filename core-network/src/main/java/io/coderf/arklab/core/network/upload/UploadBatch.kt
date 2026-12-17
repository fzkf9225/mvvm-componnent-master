package io.coderf.arklab.core.network.upload

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.concurrent.atomic.AtomicLongArray

/**
 * [Uploader.uploadMulti] 的通用批量调度实现，供各 Uploader 实现复用。
 *
 * - [UploadMode.SEQUENTIAL]：逐个执行 [uploadOne]，进度回调 `index` 为当前项下标（从 0），`total` 为 [configs] 大小；
 *   全部完成后补发一次 `index == total`、100% 的终态进度（如 0/2 → 2/2）。
 * - [UploadMode.PARALLEL]：并发执行 [uploadOne]，任一失败取消其余任务；进度按各任务已写/总字节聚合上报，`index/total` 固定 `0/1`。
 *
 * @param configs 待上传配置列表；空列表直接返回空结果
 * @param mode 调度方式
 * @param onProgress bytesWritten / contentLength / index / total
 * @param uploadOne 单个 config 的上传实现，需把底层字节进度回调给第二个参数
 */
internal suspend fun <T> executeUploadMulti(
    configs: List<UploadConfig>,
    mode: UploadMode,
    onProgress: (bytesWritten: Long, contentLength: Long, index: Int, total: Int) -> Unit,
    uploadOne: suspend (config: UploadConfig, onProgress: (Long, Long) -> Unit) -> T
): List<T> = when (mode) {
    UploadMode.SEQUENTIAL -> uploadSequential(configs, onProgress, uploadOne)
    UploadMode.PARALLEL -> uploadParallel(configs, onProgress, uploadOne)
}

private suspend fun <T> uploadSequential(
    configs: List<UploadConfig>,
    onProgress: (Long, Long, Int, Int) -> Unit,
    uploadOne: suspend (UploadConfig, (Long, Long) -> Unit) -> T
): List<T> {
    val total = configs.size
    val out = ArrayList<T>(total)
    var lastWritten = 0L
    var lastContentLength = 0L
    configs.forEachIndexed { index, config ->
        out.add(
            uploadOne(config) { written, contentLength ->
                lastWritten = written
                lastContentLength = contentLength
                onProgress(written, contentLength, index, total)
            }
        )
    }
    if (total > 0) {
        val done = lastContentLength.takeIf { it > 0L } ?: lastWritten.coerceAtLeast(1L)
        // 全部完成：补发终态进度，index 推进到 total（UI 从 1/2 变为 2/2、100%）
        onProgress(done, done, total, total)
    }
    return out
}

private suspend fun <T> uploadParallel(
    configs: List<UploadConfig>,
    onProgress: (Long, Long, Int, Int) -> Unit,
    uploadOne: suspend (UploadConfig, (Long, Long) -> Unit) -> T
): List<T> = coroutineScope {
    val written = AtomicLongArray(configs.size)
    val total = AtomicLongArray(configs.size)
    configs.mapIndexed { index, config ->
        async {
            uploadOne(config) { w, t ->
                written.set(index, w)
                total.set(index, t)
                var sumWritten = 0L
                var sumTotal = 0L
                for (i in configs.indices) {
                    sumWritten += written.get(i)
                    sumTotal += total.get(i)
                }
                onProgress(sumWritten, sumTotal, 0, 1)
            }
        }
    }.awaitAll()
}
