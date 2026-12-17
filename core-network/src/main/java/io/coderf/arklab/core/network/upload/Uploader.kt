package io.coderf.arklab.core.network.upload

import java.lang.reflect.Type

/**
 * 可插拔上传执行器。
 *
 * - [UploaderKeys.MULTIPART]：业务服务器 multipart（默认）
 * - [UploaderKeys.OSS]：对象存储直传
 *
 * 响应解析复用绑定的 [io.coderf.arklab.common.api.ApiRetrofit] Converter。
 * Kotlin 推荐 [upload] reified 扩展，不必手传 Class。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/17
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
}

/**
 * 按返回类型 [T] 推断反序列化类型（具体类；泛型集合请用带 [Type] 的重载）。
 */
suspend inline fun <reified T> Uploader.upload(
    config: UploadConfig,
    noinline onProgress: (bytesWritten: Long, contentLength: Long) -> Unit = { _, _ -> }
): T = upload(config, T::class.java, onProgress)
