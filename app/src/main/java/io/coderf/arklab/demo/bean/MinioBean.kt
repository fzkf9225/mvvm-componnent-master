package io.coderf.arklab.demo.bean

/**
 * 对齐后端 Minio 上传返回体（直接返回，无 code/msg 信封）。
 *
 * ```json
 * { "title": "...", "size": 123, "pathName": "...", "absPath": "..." }
 * ```
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/17 9:35
 */
data class MinioBean(
    val title: String? = null,
    val size: Long? = null,
    val pathName: String? = null,
    val absPath: String? = null
)
