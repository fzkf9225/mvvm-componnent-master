package io.coderf.arklab.common.widget.photostack

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import androidx.annotation.ColorInt
import androidx.annotation.Px
import io.coderf.arklab.common.R

/**
 * [PhotoStackView] 外观与展开按钮配置。
 *
 * XML `declare-styleable/PhotoStackView` 与运行时 setter / [PhotoStackView.configure]
 * 共用同一份数据，避免两套配置源不一致。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 14:40
 */
class PhotoStackAppearance {

    /** 堆叠态单卡宽度（px） */
    @Px
    var cardWidthPx: Int = 0

    /** 堆叠态单卡高度（px） */
    @Px
    var cardHeightPx: Int = 0

    /** 第一层探边露出量（px） */
    @Px
    var peekPx: Float = 0f

    /** 更深一层相对上一层额外探出量（px） */
    @Px
    var peekStepPx: Float = 0f

    /** 展开竖排时相邻图片间距（px） */
    @Px
    var expandGapPx: Int = 0

    /** 展开竖排时单图最大宽度（px）；有原图宽高时按比例缩放高度 */
    @Px
    var expandMaxWidthPx: Int = 0

    /**
     * 统一圆角（px）。
     *
     * 四角分别设置值 `< 0` 时回退使用本值。
     */
    @Px
    var cardCornerRadiusPx: Float = 0f

    /** 左上圆角（px）；`< 0` 表示使用 [cardCornerRadiusPx] */
    @Px
    var cardLeftTopRadiusPx: Float = -1f

    /** 右上圆角（px）；`< 0` 表示使用 [cardCornerRadiusPx] */
    @Px
    var cardRightTopRadiusPx: Float = -1f

    /** 右下圆角（px）；`< 0` 表示使用 [cardCornerRadiusPx] */
    @Px
    var cardRightBottomRadiusPx: Float = -1f

    /** 左下圆角（px）；`< 0` 表示使用 [cardCornerRadiusPx] */
    @Px
    var cardLeftBottomRadiusPx: Float = -1f

    /** 卡片占位底色（加载前 / 圆角填充） */
    @ColorInt
    var cardFillColor: Int = 0xFFE8E8E8.toInt()

    /** Glide 占位图；可为 null */
    var placeholder: Drawable? = null

    /** Glide 错误图；可为 null */
    var error: Drawable? = null

    /** 是否显示内置展开 / 收起按钮（仍需满足可堆叠条件） */
    var toggleVisible: Boolean = true

    /**
     * 收起态按钮文案。
     *
     * 可含 `%d` / `%s` 占位符按数量格式化；否则在 [toggleShowCount] 为 true 时追加数量。
     */
    var toggleExpandText: String = ""

    /** 展开态按钮文案，默认「收起」 */
    var toggleCollapseText: String = ""

    /**
     * 收起态是否在文案后追加数量。
     *
     * 当 [toggleExpandText] 已含格式化占位符时本开关无效。
     */
    var toggleShowCount: Boolean = true

    /** 展开按钮文字颜色 */
    @ColorInt
    var toggleTextColor: Int = 0xFF8A8A8A.toInt()

    /** 展开按钮文字大小（px） */
    @Px
    var toggleTextSizePx: Float = 0f

    /** 展开按钮背景色（胶囊填充） */
    @ColorInt
    var toggleBackgroundColor: Int = 0xFFEDEDED.toInt()

    /** 展开按钮圆角（px）；足够大即为胶囊形 */
    @Px
    var toggleCornerRadiusPx: Float = 0f

    /** 展开按钮左右内边距（px） */
    @Px
    var togglePaddingHorizontalPx: Int = 0

    /** 展开按钮上下内边距（px） */
    @Px
    var togglePaddingVerticalPx: Int = 0

    /** 展开按钮与卡片堆之间的间距（px） */
    @Px
    var toggleMarginPx: Int = 0

    /** 展开按钮相对卡片堆的方位 */
    var toggleGravity: PhotoStackToggleGravity = PhotoStackToggleGravity.START

    /** 解析后的左上圆角：分角优先，否则统一圆角 */
    fun resolvedLeftTopRadius(): Float =
        if (cardLeftTopRadiusPx >= 0f) cardLeftTopRadiusPx else cardCornerRadiusPx

    /** 解析后的右上圆角 */
    fun resolvedRightTopRadius(): Float =
        if (cardRightTopRadiusPx >= 0f) cardRightTopRadiusPx else cardCornerRadiusPx

    /** 解析后的右下圆角 */
    fun resolvedRightBottomRadius(): Float =
        if (cardRightBottomRadiusPx >= 0f) cardRightBottomRadiusPx else cardCornerRadiusPx

    /** 解析后的左下圆角 */
    fun resolvedLeftBottomRadius(): Float =
        if (cardLeftBottomRadiusPx >= 0f) cardLeftBottomRadiusPx else cardCornerRadiusPx

    /**
     * 按当前展开状态生成按钮文案。
     *
     * @param expanded 是否已展开
     * @param count 媒体数量，用于 `%d` 或追加数字
     */
    fun resolveToggleText(expanded: Boolean, count: Int): String {
        if (expanded) {
            return toggleCollapseText
        }
        // 收起态：优先格式化占位符，否则按需拼接数量
        val raw = toggleExpandText
        return when {
            raw.contains("%d") || raw.contains("%s") ->
                runCatching { String.format(raw, count) }.getOrDefault(raw)
            toggleShowCount -> "$raw $count".trim()
            else -> raw
        }
    }

    companion object {
        /**
         * 从 dimen / string 默认值与 XML AttributeSet 构建外观。
         *
         * @param context 用于读资源与 styled attributes
         * @param attrs 布局中的属性集合；为 null 时仅使用资源默认值
         */
        @JvmStatic
        fun from(context: Context, attrs: AttributeSet?): PhotoStackAppearance {
            val appearance = PhotoStackAppearance()
            val res = context.resources
            // —— 资源默认值 ——
            appearance.cardWidthPx = res.getDimensionPixelSize(R.dimen.photo_stack_card_width)
            appearance.cardHeightPx = res.getDimensionPixelSize(R.dimen.photo_stack_card_height)
            appearance.peekPx = res.getDimension(R.dimen.photo_stack_peek)
            appearance.peekStepPx = res.getDimension(R.dimen.photo_stack_peek_step)
            appearance.expandGapPx = res.getDimensionPixelSize(R.dimen.photo_stack_expand_gap)
            appearance.expandMaxWidthPx =
                res.getDimensionPixelSize(R.dimen.photo_stack_expand_max_width)
            appearance.cardCornerRadiusPx = res.getDimension(R.dimen.photo_stack_card_radius)
            appearance.toggleExpandText = context.getString(R.string.photo_stack_toggle_expand)
            appearance.toggleCollapseText = context.getString(R.string.photo_stack_toggle_collapse)
            appearance.toggleTextSizePx = res.getDimension(R.dimen.photo_stack_toggle_text)
            appearance.togglePaddingHorizontalPx =
                res.getDimensionPixelSize(R.dimen.photo_stack_toggle_padding_h)
            appearance.togglePaddingVerticalPx =
                res.getDimensionPixelSize(R.dimen.photo_stack_toggle_padding_v)
            appearance.toggleMarginPx = res.getDimensionPixelSize(R.dimen.photo_stack_toggle_margin)
            appearance.toggleCornerRadiusPx = res.getDimension(R.dimen.photo_stack_toggle_radius)

            if (attrs == null) {
                return appearance
            }
            // —— XML 覆盖 ——
            val ta = context.obtainStyledAttributes(attrs, R.styleable.PhotoStackView)
            try {
                appearance.cardWidthPx = ta.getDimensionPixelSize(
                    R.styleable.PhotoStackView_photoStackCardWidth,
                    appearance.cardWidthPx,
                )
                appearance.cardHeightPx = ta.getDimensionPixelSize(
                    R.styleable.PhotoStackView_photoStackCardHeight,
                    appearance.cardHeightPx,
                )
                appearance.peekPx = ta.getDimension(
                    R.styleable.PhotoStackView_photoStackPeek,
                    appearance.peekPx,
                )
                appearance.peekStepPx = ta.getDimension(
                    R.styleable.PhotoStackView_photoStackPeekStep,
                    appearance.peekStepPx,
                )
                appearance.expandGapPx = ta.getDimensionPixelSize(
                    R.styleable.PhotoStackView_photoStackExpandGap,
                    appearance.expandGapPx,
                )
                appearance.expandMaxWidthPx = ta.getDimensionPixelSize(
                    R.styleable.PhotoStackView_photoStackExpandMaxWidth,
                    appearance.expandMaxWidthPx,
                )
                appearance.cardCornerRadiusPx = ta.getDimension(
                    R.styleable.PhotoStackView_cornerRadius,
                    appearance.cardCornerRadiusPx,
                )
                appearance.cardLeftTopRadiusPx = ta.getDimension(
                    R.styleable.PhotoStackView_leftTopRadius,
                    appearance.cardLeftTopRadiusPx,
                )
                appearance.cardRightTopRadiusPx = ta.getDimension(
                    R.styleable.PhotoStackView_rightTopRadius,
                    appearance.cardRightTopRadiusPx,
                )
                appearance.cardRightBottomRadiusPx = ta.getDimension(
                    R.styleable.PhotoStackView_rightBottomRadius,
                    appearance.cardRightBottomRadiusPx,
                )
                appearance.cardLeftBottomRadiusPx = ta.getDimension(
                    R.styleable.PhotoStackView_leftBottomRadius,
                    appearance.cardLeftBottomRadiusPx,
                )
                appearance.cardFillColor = ta.getColor(
                    R.styleable.PhotoStackView_photoStackCardFillColor,
                    appearance.cardFillColor,
                )
                appearance.placeholder =
                    ta.getDrawable(R.styleable.PhotoStackView_photoStackPlaceholder)
                appearance.error = ta.getDrawable(R.styleable.PhotoStackView_photoStackError)
                appearance.toggleVisible = ta.getBoolean(
                    R.styleable.PhotoStackView_photoStackToggleVisible,
                    appearance.toggleVisible,
                )
                appearance.toggleExpandText = ta.getString(
                    R.styleable.PhotoStackView_photoStackToggleExpandText,
                ) ?: appearance.toggleExpandText
                appearance.toggleCollapseText = ta.getString(
                    R.styleable.PhotoStackView_photoStackToggleCollapseText,
                ) ?: appearance.toggleCollapseText
                appearance.toggleShowCount = ta.getBoolean(
                    R.styleable.PhotoStackView_photoStackToggleShowCount,
                    appearance.toggleShowCount,
                )
                appearance.toggleTextColor = ta.getColor(
                    R.styleable.PhotoStackView_photoStackToggleTextColor,
                    appearance.toggleTextColor,
                )
                appearance.toggleTextSizePx = ta.getDimension(
                    R.styleable.PhotoStackView_photoStackToggleTextSize,
                    appearance.toggleTextSizePx,
                )
                appearance.toggleBackgroundColor = ta.getColor(
                    R.styleable.PhotoStackView_photoStackToggleBackgroundColor,
                    appearance.toggleBackgroundColor,
                )
                appearance.toggleCornerRadiusPx = ta.getDimension(
                    R.styleable.PhotoStackView_photoStackToggleCornerRadius,
                    appearance.toggleCornerRadiusPx,
                )
                appearance.togglePaddingHorizontalPx = ta.getDimensionPixelSize(
                    R.styleable.PhotoStackView_photoStackTogglePaddingHorizontal,
                    appearance.togglePaddingHorizontalPx,
                )
                appearance.togglePaddingVerticalPx = ta.getDimensionPixelSize(
                    R.styleable.PhotoStackView_photoStackTogglePaddingVertical,
                    appearance.togglePaddingVerticalPx,
                )
                appearance.toggleMarginPx = ta.getDimensionPixelSize(
                    R.styleable.PhotoStackView_photoStackToggleMargin,
                    appearance.toggleMarginPx,
                )
                appearance.toggleGravity = PhotoStackToggleGravity.fromValue(
                    ta.getInt(
                        R.styleable.PhotoStackView_photoStackToggleGravity,
                        PhotoStackToggleGravity.START.value,
                    ),
                )
            } finally {
                ta.recycle()
            }
            return appearance
        }
    }
}
