package io.coderf.arklab.core.network.upload

import io.coderf.arklab.core.network.api.ApiRetrofit
import java.lang.reflect.Type

/**
 * 可插拔上传执行器。
 *
 * 在 [ApiRetrofit.Builder.setUploader] 上绑定：内置 [MultipartUploader] / [OssUploader]，
 * 也可自行实现后注入。未设置时默认 [MultipartUploader]。
 *
 * 响应解析复用绑定的 [ApiRetrofit] Converter。
 * Kotlin 推荐 [upload] / [uploadMulti] reified 扩展，不必手传 Class。
 *
 * @author fz
 * @version 2.1
 * @since 1.0
 * @updated 2026/12/18
 */
interface Uploader {

    /**
     * 执行单次上传。
     *
     * @param config 任务配置
     * @param dataType 成功 data 类型（交给 ApiRetrofit Converter）
     * @param onProgress bytesWritten / contentLength（未知时 contentLength 可为 -1）
     */
    suspend fun <T> upload(
        config: UploadConfig,
        dataType: Type,
        onProgress: (bytesWritten: Long, contentLength: Long) -> Unit = { _, _ -> }
    ): T

    /**
     * 批量上传：`index/total` 由框架统一维护，业务无需逐个处理。
     *
     * - [UploadMode.SEQUENTIAL]：逐个上传，失败即抛出、后续不再执行；
     *   进度 `index` 为当前文件下标（从 0），`total` 为 [configs] 大小。
     * - [UploadMode.PARALLEL]：并发上传，任一失败取消其余任务；
     *   进度按各任务已写/总字节分别累计后聚合上报，无单文件下标，`index/total` 固定 `0/1`。
     *
     * 各实现可覆写以适配自有批量策略（如 OSS 直传）。
     *
     * @param configs 待上传配置列表；空列表直接返回空结果
     * @param dataType 成功 data 类型（交给 ApiRetrofit Converter）
     * @param mode 调度方式，默认依次上传
     * @param onProgress bytesWritten / contentLength / index / total（contentLength 未知时可为 -1）
     */
    suspend fun <T> uploadMulti(
        configs: List<UploadConfig>,
        dataType: Type,
        mode: UploadMode = UploadMode.SEQUENTIAL,
        onProgress: (bytesWritten: Long, contentLength: Long, index: Int, total: Int) -> Unit = { _, _, _, _ -> }
    ): List<T>
}

/**
 * 按返回类型 [T] 推断反序列化类型（具体类；泛型集合请用带 [Type] 的重载）。
 */
suspend inline fun <reified T> Uploader.upload(
    config: UploadConfig,
    noinline onProgress: (bytesWritten: Long, contentLength: Long) -> Unit = { _, _ -> }
): T = upload(config, T::class.java, onProgress)

/**
 * 按返回类型 [T] 推断反序列化类型的 [Uploader.uploadMulti] 重载。
 */
suspend inline fun <reified T> Uploader.uploadMulti(
    configs: List<UploadConfig>,
    mode: UploadMode = UploadMode.SEQUENTIAL,
    noinline onProgress: (bytesWritten: Long, contentLength: Long, index: Int, total: Int) -> Unit = { _, _, _, _ -> }
): List<T> = uploadMulti(configs, T::class.java, mode, onProgress)

/**
 * 多文件上传调度方式。
 */
enum class UploadMode {
    /** 逐个依次上传；失败即抛出，后续不再执行。 */
    SEQUENTIAL,

    /** 并发上传；任一失败取消其余任务。 */
    PARALLEL
}

/**
 * [ApiRetrofit] 构建完成后创建 [Uploader]。
 *
 * 内置实现可直接传构造：`::MultipartUploader` / `::OssUploader`；
 * 自定义实现若需要绑定本客户端，同样在此拿到 [ApiRetrofit]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/18 11:40
 */
fun interface UploaderFactory {
    /**
     * @param apiRetrofit 已构建完成的客户端
     * @return 绑定该客户端的上传执行器，非空
     */
    fun create(apiRetrofit: ApiRetrofit): Uploader
}
