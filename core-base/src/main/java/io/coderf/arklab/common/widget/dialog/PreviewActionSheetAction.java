package io.coderf.arklab.common.widget.dialog;

import android.app.Dialog;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * {@link PreviewActionSheetDialog} 中的一项操作。
 * <p>
 * 多项会放进同一圆角容器，中间用分割线隔开；样式未单独指定时跟随 {@link PreviewActionSheetConfig}。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 10:53
 */
public final class PreviewActionSheetAction {

    /** 保存到本地 */
    public static final String ID_SAVE = "save";
    /** 识别图中二维码 */
    public static final String ID_RECOGNIZE_QR = "recognize_qr";

    /**
     * 菜单项点击回调。
     */
    public interface OnClickListener {
        /**
         * @param dialog 当前 ActionSheet；通常先 dismiss 再执行业务
         */
        void onClick(@NonNull Dialog dialog);
    }

    /** 业务标识，用于区分保存、识码等，见 {@link #ID_SAVE}、{@link #ID_RECOGNIZE_QR} */
    @NonNull
    private final String id;
    /** 菜单展示文案 */
    @NonNull
    private final String text;
    /** 该项文字颜色；null 时用 {@link PreviewActionSheetConfig} 的选项色 */
    @Nullable
    @ColorInt
    private final Integer textColor;
    /** 该项文字大小，单位 px；null 时用配置中的选项字号 */
    @Nullable
    private final Float textSizePx;
    /** 该项是否加粗；null 时用配置中的选项加粗 */
    @Nullable
    private final Boolean bold;
    /** 点击回调 */
    @NonNull
    private final OnClickListener clickListener;

    /**
     * @param id            业务标识
     * @param text          菜单文案
     * @param clickListener 点击回调
     */
    public PreviewActionSheetAction(
            @NonNull String id,
            @NonNull String text,
            @NonNull OnClickListener clickListener) {
        this(id, text, null, null, null, clickListener);
    }

    /**
     * @param id            业务标识
     * @param text          菜单文案
     * @param textColor     文字颜色，null 跟随配置
     * @param textSizePx    文字大小，单位 px，null 跟随配置
     * @param bold          是否加粗，null 跟随配置
     * @param clickListener 点击回调
     */
    public PreviewActionSheetAction(
            @NonNull String id,
            @NonNull String text,
            @Nullable @ColorInt Integer textColor,
            @Nullable Float textSizePx,
            @Nullable Boolean bold,
            @NonNull OnClickListener clickListener) {
        this.id = id;
        this.text = text;
        this.textColor = textColor;
        this.textSizePx = textSizePx;
        this.bold = bold;
        this.clickListener = clickListener;
    }

    /** @return 业务标识 */
    @NonNull
    public String getId() {
        return id;
    }

    /** @return 菜单文案 */
    @NonNull
    public String getText() {
        return text;
    }

    /** @return 文字颜色，null 表示跟随配置 */
    @Nullable
    @ColorInt
    public Integer getTextColor() {
        return textColor;
    }

    /** @return 文字大小，单位 px，null 表示跟随配置 */
    @Nullable
    public Float getTextSizePx() {
        return textSizePx;
    }

    /** @return 是否加粗，null 表示跟随配置 */
    @Nullable
    public Boolean getBold() {
        return bold;
    }

    /** @return 点击回调 */
    @NonNull
    public OnClickListener getClickListener() {
        return clickListener;
    }
}
