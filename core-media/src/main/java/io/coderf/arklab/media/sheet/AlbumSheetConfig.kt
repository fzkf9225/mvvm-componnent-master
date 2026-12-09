package io.coderf.arklab.media.sheet

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes

/**
 * 半屏相册展示配置。只放业务里常改的文案 / 颜色 / 字号 / 间距；
 * 未设置（颜色 0、字号 ≤0、间距 &lt;0、文案 null）时用布局与主题默认值。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/7 16:55
 * @updated 2026/12/8 13:45
 */
data class AlbumSheetConfig @JvmOverloads constructor(
    // —— 能力开关 ——
    /** 网格列数，默认 4 */
    val spanCount: Int = 4,
    /** 是否允许出现「合并展示」。出现仍要求已选不少于 3 个 */
    val showMerge: Boolean = false,
    /** 是否显示原图开关 */
    val showOriginal: Boolean = true,
    /** 是否可以点击外部取消 */
    val cancelOnTouchOutside: Boolean = true,

    // —— 标题 ——
    /** 标题文字颜色。0 用主题 colorOnSurface */
    @ColorInt val titleTextColor: Int = 0,
    /** 标题文字大小（sp）。≤0 用布局 textAppearance */
    val titleTextSizeSp: Float = 0f,

    // —— 完成按钮 ——
    /** 完成按钮文案；null/空用字符串资源「完成」；有选中时自动拼 `(n)` */
    val sendButtonText: String? = null,
    /** 完成按钮文字颜色（可用态）。0 用主题 colorOnPrimary */
    @ColorInt val sendButtonTextColor: Int = 0,
    /** 完成按钮文字大小（sp）。≤0 用布局 13sp */
    val sendButtonTextSizeSp: Float = 0f,
    /** 完成按钮宽度，≤0 按文字包宽 */
    val sendButtonWidthPx: Int = 0,
    /** 完成按钮高度，≤0 用 30dp */
    val sendButtonHeightPx: Int = 0,
    /** 完成按钮背景（可用态）。0 用主题 colorPrimary */
    @ColorInt val sendButtonColor: Int = 0,
    /** 完成按钮圆角（px）。&lt;0 用高度一半（胶囊） */
    val sendButtonCornerRadiusPx: Float = -1f,

    // —— 合并展示 ——
    /** 「合并展示」文案；null/空用字符串资源 */
    val mergeText: String? = null,
    /** 「合并展示」文字颜色。0 用主题 colorOnSurface */
    @ColorInt val mergeTextColor: Int = 0,
    /** 「合并展示」文字大小（sp）。≤0 用布局默认 */
    val mergeTextSizeSp: Float = 0f,
    /** 「合并展示」相对左边间距。&lt;0 用 16dp */
    val mergeStartMarginPx: Int = -1,

    // —— 原图 ——
    /** 「原图」文案；null/空用字符串资源 */
    val originalText: String? = null,
    /** 「原图」文字颜色。0 用主题 colorOnSurface */
    @ColorInt val originalTextColor: Int = 0,
    /** 「原图」文字大小（sp）。≤0 用布局默认 */
    val originalTextSizeSp: Float = 0f,
    /** 原图大小提示文字颜色。0 用主题 colorOnSurfaceVariant */
    @ColorInt val originalSizeTextColor: Int = 0,
    /** 原图大小提示文字大小（sp）。≤0 用布局 11sp */
    val originalSizeTextSizeSp: Float = 0f,
    /** 原图组相对完成按钮左侧间距。&lt;0 用 10dp */
    val originalEndMarginPx: Int = -1,

    // —— 空态 ——
    /** 空列表提示文案；null/空用字符串资源 */
    val emptyText: String? = null,
    /** 空列表提示颜色。0 用主题 colorOnSurfaceVariant */
    @ColorInt val emptyTextColor: Int = 0,

    // —— 相册列表 / 外形 ——
    /** 相册列表每一行高度，≤0 用 52dp */
    val bucketItemHeightPx: Int = 0,
    /** 相册封面圆角，&lt;0 用 8dp */
    val bucketCoverRadiusPx: Float = -1f,
    /** 半屏左上 / 右上圆角，&lt;0 用 16dp */
    val sheetTopRadiusPx: Float = -1f,
    /** 相册列表面板左下 / 右下圆角，&lt;0 用 12dp */
    val bucketBottomRadiusPx: Float = -1f,
    /** 相册列表面板高度占内容区比例 */
    val bucketListHeightFraction: Float = 0.7f,
    /** 相册列表收起态图标，0 用默认 */
    @DrawableRes val albumsIconRes: Int = 0,
    /** 相册列表展开态图标，0 用默认 */
    @DrawableRes val albumsOpenIconRes: Int = 0,
    /** 切到全屏的图标，0 用默认 */
    @DrawableRes val expandIconRes: Int = 0,
    /** 收回半屏的图标，0 用默认 */
    @DrawableRes val collapseIconRes: Int = 0,
)
