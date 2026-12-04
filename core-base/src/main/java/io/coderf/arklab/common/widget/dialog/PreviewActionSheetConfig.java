package io.coderf.arklab.common.widget.dialog;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

/**
 * {@link PreviewActionSheetDialog} 样式配置；字段为 null 表示使用内置默认。
 * <p>
 * 选项区是一整块圆角容器，取消按钮单独一块。颜色走 Material3 token，兼容亮暗色。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 10:53
 */
public class PreviewActionSheetConfig {

    /** 取消按钮文案；null 时用 {@code R.string.cancel} */
    @Nullable
    private final String cancelText;
    /** 默认操作文案，例如「保存至本地」；null 时由调用方用字符串资源 */
    @Nullable
    private final String actionText;
    /** 取消按钮文字颜色 */
    @Nullable
    @ColorInt
    private final Integer cancelTextColor;
    /** 取消按钮文字大小，单位 px */
    @Nullable
    private final Float cancelTextSizePx;
    /** 选项文字颜色；默认 {@link io.coderf.arklab.common.utils.theme.ThemeAttrs#onSurface} */
    @Nullable
    @ColorInt
    private final Integer actionTextColor;
    /** 选项文字大小，单位 px */
    @Nullable
    private final Float actionTextSizePx;
    /** 选项文字是否加粗 */
    @Nullable
    private final Boolean actionTextBold;
    /** 选项与取消按钮统一高度，单位 px */
    @Nullable
    private final Integer buttonHeightPx;
    /** 操作栏左右外边距，单位 px */
    @Nullable
    private final Integer horizontalMarginPx;
    /** 操作栏底部外边距，单位 px */
    @Nullable
    private final Integer bottomMarginPx;
    /** 选项整块与取消按钮之间的间距，单位 px */
    @Nullable
    private final Integer buttonGapPx;
    /** 选项容器与取消按钮圆角，单位 px */
    @Nullable
    private final Float cornerRadiusPx;
    /** 窗口遮罩透明度，仅 {@link #dimBehindEnabled} 为 true 时生效 */
    @Nullable
    private final Float dimAmount;
    /**
     * 是否对下层窗口加半透明遮罩。大图预览场景应为 false，避免盖住预览背景。
     */
    @Nullable
    private final Boolean dimBehindEnabled;
    /** 选项容器底色；默认 {@link io.coderf.arklab.common.utils.theme.ThemeAttrs#surface} */
    @Nullable
    @ColorInt
    private final Integer buttonBackgroundColor;
    /** 取消按钮底色；默认 {@link io.coderf.arklab.common.utils.theme.ThemeAttrs#surfaceContainerLow} */
    @Nullable
    @ColorInt
    private final Integer cancelBackgroundColor;
    /** 点击水波纹颜色；默认 {@link io.coderf.arklab.common.utils.theme.ThemeAttrs#outlineVariant} */
    @Nullable
    @ColorInt
    private final Integer rippleColor;

    private PreviewActionSheetConfig(Builder builder) {
        this.cancelText = builder.cancelText;
        this.actionText = builder.actionText;
        this.cancelTextColor = builder.cancelTextColor;
        this.cancelTextSizePx = builder.cancelTextSizePx;
        this.actionTextColor = builder.actionTextColor;
        this.actionTextSizePx = builder.actionTextSizePx;
        this.actionTextBold = builder.actionTextBold;
        this.buttonHeightPx = builder.buttonHeightPx;
        this.horizontalMarginPx = builder.horizontalMarginPx;
        this.bottomMarginPx = builder.bottomMarginPx;
        this.buttonGapPx = builder.buttonGapPx;
        this.cornerRadiusPx = builder.cornerRadiusPx;
        this.dimAmount = builder.dimAmount;
        this.dimBehindEnabled = builder.dimBehindEnabled;
        this.buttonBackgroundColor = builder.buttonBackgroundColor;
        this.cancelBackgroundColor = builder.cancelBackgroundColor;
        this.rippleColor = builder.rippleColor;
    }

    /** 全部使用 {@link PreviewActionSheetDialog} 内置默认样式 */
    public static PreviewActionSheetConfig empty() {
        return new Builder().build();
    }

    /** @return 取消按钮文案，null 表示使用默认 */
    @Nullable
    public String getCancelText() {
        return cancelText;
    }

    /** @return 默认操作文案，null 表示由调用方决定 */
    @Nullable
    public String getActionText() {
        return actionText;
    }

    /** @return 取消按钮文字颜色 */
    @Nullable
    @ColorInt
    public Integer getCancelTextColor() {
        return cancelTextColor;
    }

    /** @return 取消按钮文字大小，单位 px */
    @Nullable
    public Float getCancelTextSizePx() {
        return cancelTextSizePx;
    }

    /** @return 选项文字颜色 */
    @Nullable
    @ColorInt
    public Integer getActionTextColor() {
        return actionTextColor;
    }

    /** @return 选项文字大小，单位 px */
    @Nullable
    public Float getActionTextSizePx() {
        return actionTextSizePx;
    }

    /** @return 选项文字是否加粗 */
    @Nullable
    public Boolean getActionTextBold() {
        return actionTextBold;
    }

    /** @return 按钮高度，单位 px */
    @Nullable
    public Integer getButtonHeightPx() {
        return buttonHeightPx;
    }

    /** @return 左右外边距，单位 px */
    @Nullable
    public Integer getHorizontalMarginPx() {
        return horizontalMarginPx;
    }

    /** @return 底部外边距，单位 px */
    @Nullable
    public Integer getBottomMarginPx() {
        return bottomMarginPx;
    }

    /** @return 选项区与取消按钮的间距，单位 px */
    @Nullable
    public Integer getButtonGapPx() {
        return buttonGapPx;
    }

    /** @return 圆角半径，单位 px */
    @Nullable
    public Float getCornerRadiusPx() {
        return cornerRadiusPx;
    }

    /** @return 遮罩透明度 */
    @Nullable
    public Float getDimAmount() {
        return dimAmount;
    }

    /** @return 是否绘制窗口遮罩 */
    @Nullable
    public Boolean getDimBehindEnabled() {
        return dimBehindEnabled;
    }

    /** @return 选项容器底色 */
    @Nullable
    @ColorInt
    public Integer getButtonBackgroundColor() {
        return buttonBackgroundColor;
    }

    /** @return 取消按钮底色 */
    @Nullable
    @ColorInt
    public Integer getCancelBackgroundColor() {
        return cancelBackgroundColor;
    }

    /** @return 水波纹颜色 */
    @Nullable
    @ColorInt
    public Integer getRippleColor() {
        return rippleColor;
    }

    /**
     * {@link PreviewActionSheetConfig} 构建器。未设置的字段保持 null，由 Dialog 使用内置默认。
     */
    public static final class Builder {
        private String cancelText;
        private String actionText;
        private Integer cancelTextColor;
        private Float cancelTextSizePx;
        private Integer actionTextColor;
        private Float actionTextSizePx;
        private Boolean actionTextBold;
        private Integer buttonHeightPx;
        private Integer horizontalMarginPx;
        private Integer bottomMarginPx;
        private Integer buttonGapPx;
        private Float cornerRadiusPx;
        private Float dimAmount;
        private Boolean dimBehindEnabled = false;
        private Integer buttonBackgroundColor;
        private Integer cancelBackgroundColor;
        private Integer rippleColor;

        /** @param cancelText 取消按钮文案 */
        public Builder setCancelText(@Nullable String cancelText) {
            this.cancelText = cancelText;
            return this;
        }

        /** @param actionText 默认操作文案，例如「保存至本地」 */
        public Builder setActionText(@Nullable String actionText) {
            this.actionText = actionText;
            return this;
        }

        /** @param cancelTextColor 取消按钮文字颜色 */
        public Builder setCancelTextColor(@ColorInt @Nullable Integer cancelTextColor) {
            this.cancelTextColor = cancelTextColor;
            return this;
        }

        /** @param cancelTextSizePx 取消按钮文字大小，单位 px */
        public Builder setCancelTextSizePx(@Nullable Float cancelTextSizePx) {
            this.cancelTextSizePx = cancelTextSizePx;
            return this;
        }

        /** @param actionTextColor 选项文字颜色 */
        public Builder setActionTextColor(@ColorInt @Nullable Integer actionTextColor) {
            this.actionTextColor = actionTextColor;
            return this;
        }

        /** @param actionTextSizePx 选项文字大小，单位 px */
        public Builder setActionTextSizePx(@Nullable Float actionTextSizePx) {
            this.actionTextSizePx = actionTextSizePx;
            return this;
        }

        /** @param actionTextBold 选项文字是否加粗 */
        public Builder setActionTextBold(@Nullable Boolean actionTextBold) {
            this.actionTextBold = actionTextBold;
            return this;
        }

        /** @param buttonHeightPx 按钮高度，单位 px */
        public Builder setButtonHeightPx(@Nullable Integer buttonHeightPx) {
            this.buttonHeightPx = buttonHeightPx;
            return this;
        }

        /** @param horizontalMarginPx 左右外边距，单位 px */
        public Builder setHorizontalMarginPx(@Nullable Integer horizontalMarginPx) {
            this.horizontalMarginPx = horizontalMarginPx;
            return this;
        }

        /** @param bottomMarginPx 底部外边距，单位 px */
        public Builder setBottomMarginPx(@Nullable Integer bottomMarginPx) {
            this.bottomMarginPx = bottomMarginPx;
            return this;
        }

        /** @param buttonGapPx 选项区与取消按钮的间距，单位 px */
        public Builder setButtonGapPx(@Nullable Integer buttonGapPx) {
            this.buttonGapPx = buttonGapPx;
            return this;
        }

        /** @param cornerRadiusPx 圆角半径，单位 px */
        public Builder setCornerRadiusPx(@Nullable Float cornerRadiusPx) {
            this.cornerRadiusPx = cornerRadiusPx;
            return this;
        }

        /** @param dimAmount 遮罩透明度，0~1 */
        public Builder setDimAmount(@Nullable Float dimAmount) {
            this.dimAmount = dimAmount;
            return this;
        }

        /** @param dimBehindEnabled 是否绘制窗口遮罩；大图预览应为 false */
        public Builder setDimBehindEnabled(boolean dimBehindEnabled) {
            this.dimBehindEnabled = dimBehindEnabled;
            return this;
        }

        /** @param buttonBackgroundColor 选项容器底色 */
        public Builder setButtonBackgroundColor(@ColorInt @Nullable Integer buttonBackgroundColor) {
            this.buttonBackgroundColor = buttonBackgroundColor;
            return this;
        }

        /** @param cancelBackgroundColor 取消按钮底色 */
        public Builder setCancelBackgroundColor(@ColorInt @Nullable Integer cancelBackgroundColor) {
            this.cancelBackgroundColor = cancelBackgroundColor;
            return this;
        }

        /** @param rippleColor 点击水波纹颜色 */
        public Builder setRippleColor(@ColorInt @Nullable Integer rippleColor) {
            this.rippleColor = rippleColor;
            return this;
        }

        /** @return 不可变配置 */
        public PreviewActionSheetConfig build() {
            return new PreviewActionSheetConfig(this);
        }
    }
}
