package io.coderf.arklab.media.bean

import io.coderf.arklab.media.enums.MediaTypeEnum

/**
 * 传统选择器（GetContent / GetMultipleContents）入参：MIME 与业务媒体类型。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2025/8/7 9:20
 * @updated 2026/12/1
 */
class SelectorOptions @JvmOverloads constructor(
    /** MIME，如 image/星、video/星；可多值 */
    var type: Array<String>? = null,
    /** 业务侧类型，用于结果回调归类 */
    var mediaTypeEnum: MediaTypeEnum? = null,
)
