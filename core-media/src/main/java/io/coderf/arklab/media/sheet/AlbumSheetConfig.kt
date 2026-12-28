package io.coderf.arklab.media.sheet

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes

/**
 * 半屏相册展示配置。只放业务里常改的文案 / 颜色 / 字号 / 间距；
 * 未设置（颜色 0、字号 ≤0、间距 &lt;0、文案 null）时用布局与主题默认值。
 *
 * 原图相关：[showOriginal] 控制开关是否出现；[originalChecked] 为默认勾选
 *（`null` 表示未指定，半屏按 false）；[originalEditable] 为显示时能否改。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2026/12/7 16:55
 * @updated 2026/12/28 16:53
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

    // —— 原图默认 / 锁定（放末尾，避免打乱既有 Java 构造参数顺序） ——
    /**
     * 打开半屏时「原图」默认是否勾选。
     * `null` 表示未指定：半屏按 `false`；Form 在未显式配置时按 `compress` 推导
     *（开启压缩则默认不勾选，关闭压缩则默认勾选）。
     * 隐藏原图开关时，发送结果也按 [resolveOriginalChecked]。
     */
    val originalChecked: Boolean? = null,
    /**
     * 显示原图开关时是否允许用户修改。
     * `false` 时冻结 [resolveOriginalChecked] 的勾选态：可锁成原图，也可锁成非原图。
     */
    val originalEditable: Boolean = true,
) {
    /** 半屏打开或隐藏开关时实际采用的原图默认勾选；未指定视为 `false`。 */
    fun resolveOriginalChecked(): Boolean = originalChecked ?: false

    /**
     * 覆盖半屏行为开关，文案 / 颜色 / 间距等样式字段保持不变。
     *
     * @param showMerge 是否允许出现「合并展示」
     * @param showOriginal 是否显示原图开关
     * @param originalChecked 原图默认勾选；`null` 表示未指定
     * @param originalEditable 显示原图开关时是否允许修改
     */
    fun withBehavior(
        showMerge: Boolean = this.showMerge,
        showOriginal: Boolean = this.showOriginal,
        originalChecked: Boolean? = this.originalChecked,
        originalEditable: Boolean = this.originalEditable,
    ): AlbumSheetConfig = copy(
        showMerge = showMerge,
        showOriginal = showOriginal,
        originalChecked = originalChecked,
        originalEditable = originalEditable,
    )
}
