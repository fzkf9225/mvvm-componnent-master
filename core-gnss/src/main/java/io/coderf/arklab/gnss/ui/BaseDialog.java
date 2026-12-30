package io.coderf.arklab.gnss.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StyleRes;

import io.coderf.arklab.gnss.R;

/**
 * core-gnss 极简 Dialog 基类：统一 Window 尺寸、居中、圆角背景与外部点击取消。
 * <p>
 * 只服务本模块确认类弹窗，不复制 core-base {@code BaseDialog} 的横屏 / cutout / Sheet 全套逻辑。
 * 默认背景对齐 core-base 约定：{@link GnssThemeAttrs#surfaceContainerHigh} +
 * {@link #DEFAULT_DIALOG_CORNER_DP}（16dp）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29
 */
public abstract class BaseDialog extends Dialog {

    /** 竖屏居中弹窗默认宽度占屏比：4/5（与 core-base 一致）。 */
    protected static final int DEFAULT_WIDTH_NUMERATOR = 4;
    protected static final int DEFAULT_WIDTH_DENOMINATOR = 5;

    /**
     * 居中弹窗默认圆角（dp）。
     * 与 core-base {@code BaseDialog.DEFAULT_DIALOG_CORNER_DP} 对齐为 16dp（工程约定，非官方 28dp）。
     */
    protected static final float DEFAULT_DIALOG_CORNER_DP = 16f;

    protected final LayoutInflater layoutInflater;
    protected boolean outSide = true;
    @Nullable
    protected Drawable bgDrawable;

    protected int widthNumerator = DEFAULT_WIDTH_NUMERATOR;
    protected int widthDenominator = DEFAULT_WIDTH_DENOMINATOR;

    public BaseDialog(@NonNull Context context) {
        this(context, R.style.ActionSheetDialogStyle);
    }

    public BaseDialog(@NonNull Context context, @StyleRes int themeResId) {
        super(context, themeResId);
        layoutInflater = LayoutInflater.from(context);
    }

    /**
     * 当前 Context 对应的 Activity 是否仍可用于展示 Dialog。
     */
    public static boolean canShow(@Nullable Context context) {
        if (context == null) {
            return false;
        }
        if (context instanceof Activity activity) {
            return !activity.isFinishing() && !activity.isDestroyed();
        }
        return true;
    }

    /**
     * 自定义居中弹窗宽度占屏比。
     */
    public BaseDialog setWidthRatio(int widthNumerator, int widthDenominator) {
        if (widthNumerator > 0 && widthDenominator > 0) {
            this.widthNumerator = widthNumerator;
            this.widthDenominator = widthDenominator;
        }
        return this;
    }

    /**
     * 应用居中弹窗 Window：宽 = 屏宽 * numerator / denominator，高 WRAP_CONTENT。
     */
    protected void applyCenterWindow() {
        int width = ViewGroup.LayoutParams.MATCH_PARENT;
        if (widthNumerator > 0 && widthDenominator > 0) {
            int screenW = getContext().getApplicationContext()
                    .getResources().getDisplayMetrics().widthPixels;
            width = screenW * widthNumerator / widthDenominator;
        }
        applyWindow(Gravity.CENTER, width, ViewGroup.LayoutParams.WRAP_CONTENT,
                resolveBackgroundDrawable());
    }

    /**
     * 设置 Window layout、gravity 与背景。
     */
    protected void applyWindow(int gravity, int width, int height, @NonNull Drawable background) {
        Window dialogWindow = getWindow();
        if (dialogWindow == null) {
            return;
        }
        WindowManager.LayoutParams lp = dialogWindow.getAttributes();
        lp.gravity = gravity;
        lp.x = 0;
        lp.y = 0;
        lp.width = width;
        lp.height = height;
        dialogWindow.setAttributes(lp);
        dialogWindow.setBackgroundDrawable(background);
    }

    /**
     * 居中弹窗默认背景：surfaceContainerHigh + 16dp 圆角。
     * 子类可 {@link #setBgDrawable} 覆盖。
     */
    @NonNull
    protected Drawable resolveBackgroundDrawable() {
        if (bgDrawable != null) {
            return bgDrawable;
        }
        float r = UiUtil.dp2px(getContext(), DEFAULT_DIALOG_CORNER_DP);
        return UiUtil.createRectDrawable(
                GnssThemeAttrs.surfaceContainerHigh(getContext()),
                r, r, r, r
        );
    }

    public BaseDialog setBgDrawable(@Nullable Drawable bgDrawable) {
        this.bgDrawable = bgDrawable;
        return this;
    }

    public BaseDialog setCanOutSide(boolean outSide) {
        this.outSide = outSide;
        return this;
    }

    /** 在 setContentView 之后调用：应用 cancelable 与默认居中 Window。 */
    protected void applyDefaultWindowAfterContent() {
        setCancelable(outSide);
        setCanceledOnTouchOutside(outSide);
        applyCenterWindow();
    }

    @Override
    public void show() {
        if (!canShow(getContext())) {
            return;
        }
        super.show();
    }
}
