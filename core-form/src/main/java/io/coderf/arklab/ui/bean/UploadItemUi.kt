package io.coderf.arklab.ui.bean

import io.coderf.arklab.common.enums.UploadStatusEnum

/**
 * 表单媒体单条上传状态（供 Form 观察后刷 adapter）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 11:08
 */
data class UploadItemUi(
    val mobileId: String?,
    val status: UploadStatusEnum,
    val message: String,
)
