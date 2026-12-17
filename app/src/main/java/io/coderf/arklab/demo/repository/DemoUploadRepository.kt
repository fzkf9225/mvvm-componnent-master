package io.coderf.arklab.demo.repository

import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.network.BaseNetworkRepository
import io.coderf.arklab.core.network.upload.UploadConfig
import io.coderf.arklab.core.network.upload.upload
import io.coderf.arklab.demo.bean.MinioBean
import io.coderf.arklab.ui.api.FileApiService
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.atomic.AtomicLongArray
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
            fileApi.multipartUploader().upload<MinioBean>(config) { written, contentLength ->
                onProgress(written, contentLength, 0, 1)
            }
        }

    /**
     * 依次上传：index 为当前文件下标（从 0），total 为批次总数。
     */
    fun uploadBatchSequential(configs: List<UploadConfig>): Flow<RequestResult<List<MinioBean>>> =
        uploadRequest(allowTransientRetry = false) { onProgress ->
            val out = ArrayList<MinioBean>(configs.size)
            val total = configs.size
            configs.forEachIndexed { index, config ->
                out.add(
                    fileApi.multipartUploader().upload<MinioBean>(config) { written, contentLength ->
                        onProgress(written, contentLength, index, total)
                    }
                )
            }
            out
        }

    /**
     * 并行上传：每个 config 一个子协程并发执行，任一失败会取消其余任务。
     *
     * 进度按各任务已写/总字节分别累计后合并上报，避免多任务共用同一进度回调互相覆盖；
     * 并行进度为聚合值、无单文件下标，index/total 固定 0/1。
     */
    fun uploadBatchParallel(configs: List<UploadConfig>): Flow<RequestResult<List<MinioBean>>> =
        uploadRequest(allowTransientRetry = false) { onProgress ->
            coroutineScope {
                val written = AtomicLongArray(configs.size)
                val total = AtomicLongArray(configs.size)
                configs.mapIndexed { index, config ->
                    async {
                        fileApi.multipartUploader().upload<MinioBean>(config) { w, t ->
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
        }
}
