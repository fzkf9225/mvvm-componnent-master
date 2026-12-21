package io.coderf.arklab.common.inter

import android.graphics.drawable.Drawable

/**
 * 大图预览弹出前可调整的宿主能力，避免 core-base 直接依赖预览 Dialog 类型。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
interface AttachmentPreviewHost {

    /** 设置占位图 */
    fun setPlaceholderImage(placeholderImage: Drawable?)

    /** 设置失败图 */
    fun setErrorImage(errorImage: Drawable?)
}
