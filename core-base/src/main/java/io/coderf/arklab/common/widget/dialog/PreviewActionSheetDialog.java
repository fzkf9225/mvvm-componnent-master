package io.coderf.arklab.common.widget.dialog;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

import io.coderf.arklab.common.R;
import io.coderf.arklab.common.databinding.PreviewActionSheetDialogBinding;
import io.coderf.arklab.common.utils.common.DrawableUtil;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;
import io.coderf.arklab.core.utils.DensityUtil;

/**
 * 大图预览等场景的通用底部操作栏：选项合并为一块圆角容器（内部分割线）+ 独立取消按钮。
 * <p>
 * 视觉接近 {@link BottomSheetDialog} 的「整块菜单 + 下方取消」；颜色走 M3 token，
 * 选项底 {@link ThemeAttrs#surface}，取消底 {@link ThemeAttrs#surfaceContainerLow}。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 9:38
 */
public class PreviewActionSheetDialog extends BaseDialog {

    private PreviewActionSheetDialogBinding binding;
    @Nullable
    private PreviewActionSheetConfig config;
    @NonNull
    private final List<PreviewActionSheetAction> actions = new ArrayList<>();

    public PreviewActionSheetDialog(@NonNull Context context) {
        super(context, R.style.ActionSheetDialogStyle_No_Bg);
    }

    public PreviewActionSheetDialog(@NonNull Context context, int themeResId) {
        super(context, themeResId);
    }

    public PreviewActionSheetDialog setConfig(@Nullable PreviewActionSheetConfig config) {
        this.config = config;
        return this;
    }

    public PreviewActionSheetDialog setActions(@Nullable List<PreviewActionSheetAction> actions) {
        this.actions.clear();
        if (actions != null) {
            this.actions.addAll(actions);
        }
        return this;
    }

    public PreviewActionSheetDialog addAction(@NonNull PreviewActionSheetAction action) {
        this.actions.add(action);
        return this;
    }

    public PreviewActionSheetDialogBinding getBinding() {
        return binding;
    }

    public PreviewActionSheetDialog build() {
        binding = inflateWithHostAdapt(
                () -> PreviewActionSheetDialogBinding.inflate(getLayoutInflater(), null, false));
        PreviewActionSheetConfig cfg = getEffectiveConfig();
        binding.buttonCancel.setOnClickListener(v -> dismiss());
        inflateActions(cfg);
        applyBottomSheetStyle(cfg);
        setContentView(binding.getRoot());
        applyBottomWindowLayout();
        Window dialogWindow = getWindow();
        if (dialogWindow == null) {
            return this;
        }
        WindowManager.LayoutParams lp = dialogWindow.getAttributes();
        lp.y = 0;
        if (isDimBehindEnabled(cfg)) {
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(resolveDimAmount(cfg));
        } else {
            dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        dialogWindow.setAttributes(lp);
        return this;
    }

    private void inflateActions(PreviewActionSheetConfig cfg) {
        Context ctx = getContext();
        LinearLayout container = binding.actionContainer;
        container.removeAllViews();

        float cornerRadius = cfg.getCornerRadiusPx() != null
                ? cfg.getCornerRadiusPx() : DensityUtil.dp2px(ctx, 12f);
        int actionBg = cfg.getButtonBackgroundColor() != null
                ? cfg.getButtonBackgroundColor() : ThemeAttrs.surface(ctx);
        int dividerColor = ThemeAttrs.outlineVariant(ctx);
        int rippleMask = cfg.getRippleColor() != null
                ? cfg.getRippleColor() : ThemeAttrs.outlineVariant(ctx);
        int defaultActionColor = cfg.getActionTextColor() != null
                ? cfg.getActionTextColor() : ThemeAttrs.onSurface(ctx);
        float defaultActionSize = cfg.getActionTextSizePx() != null
                ? cfg.getActionTextSizePx() : DensityUtil.sp2px(ctx, 17f);
        boolean defaultBold = cfg.getActionTextBold() != null && cfg.getActionTextBold();
        int buttonHeight = cfg.getButtonHeightPx() != null
                ? cfg.getButtonHeightPx() : DensityUtil.dp2px(ctx, 52f);
        int dividerHeight = DensityUtil.dp2px(ctx, 1f);

        // 整块圆角底 + 裁剪，选项之间无外边距，仅分割线
        ViewCompat.setBackground(container, DrawableUtil.createRectDrawable(actionBg, cornerRadius));
        clipToRoundedOutline(container, cornerRadius);

        for (int i = 0; i < actions.size(); i++) {
            if (i > 0) {
                View divider = new View(ctx);
                divider.setBackgroundColor(dividerColor);
                container.addView(divider, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dividerHeight));
            }
            PreviewActionSheetAction action = actions.get(i);
            MaterialButton button = createTextStyleButton(ctx);
            button.setText(action.getText());
            button.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, buttonHeight));

            int textColor = action.getTextColor() != null ? action.getTextColor() : defaultActionColor;
            float textSize = action.getTextSizePx() != null ? action.getTextSizePx() : defaultActionSize;
            boolean bold = action.getBold() != null ? action.getBold() : defaultBold;
            // 条目本身透明，只留 ripple；底色由外层容器提供
            styleActionButton(button,
                    createItemRipple(rippleMask),
                    textColor, textSize, bold, buttonHeight, rippleMask);
            button.setOnClickListener(v -> action.getClickListener().onClick(this));
            container.addView(button);
        }
        container.setVisibility(actions.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private PreviewActionSheetConfig getEffectiveConfig() {
        return config != null ? config : PreviewActionSheetConfig.empty();
    }

    private float resolveDimAmount(PreviewActionSheetConfig cfg) {
        return cfg.getDimAmount() != null ? cfg.getDimAmount() : 0.45f;
    }

    private boolean isDimBehindEnabled(PreviewActionSheetConfig cfg) {
        return cfg.getDimBehindEnabled() != null && cfg.getDimBehindEnabled();
    }

    private void applyBottomSheetStyle(PreviewActionSheetConfig cfg) {
        Context ctx = getContext();
        int horizontalMargin = cfg.getHorizontalMarginPx() != null
                ? cfg.getHorizontalMarginPx() : DensityUtil.dp2px(ctx, 8f);
        int bottomMargin = cfg.getBottomMarginPx() != null
                ? cfg.getBottomMarginPx() : DensityUtil.dp2px(ctx, 12f);
        // 取消与上方整块菜单的间距（类似 BottomSheetDialog）
        int cancelTopGap = cfg.getButtonGapPx() != null
                ? cfg.getButtonGapPx() : DensityUtil.dp2px(ctx, 10f);
        float cornerRadius = cfg.getCornerRadiusPx() != null
                ? cfg.getCornerRadiusPx() : DensityUtil.dp2px(ctx, 12f);
        int cancelBg = cfg.getCancelBackgroundColor() != null
                ? cfg.getCancelBackgroundColor() : ThemeAttrs.surfaceContainerLow(ctx);
        int cancelTextColor = cfg.getCancelTextColor() != null
                ? cfg.getCancelTextColor() : ThemeAttrs.onSurfaceVariant(ctx);
        int rippleMask = cfg.getRippleColor() != null
                ? cfg.getRippleColor() : ThemeAttrs.outlineVariant(ctx);
        float cancelTextSizePx = cfg.getCancelTextSizePx() != null
                ? cfg.getCancelTextSizePx() : DensityUtil.sp2px(ctx, 16f);
        int buttonHeight = cfg.getButtonHeightPx() != null
                ? cfg.getButtonHeightPx() : DensityUtil.dp2px(ctx, 52f);
        String cancelText = cfg.getCancelText() != null
                ? cfg.getCancelText() : ctx.getString(R.string.cancel);

        binding.buttonCancel.setText(cancelText);

        LinearLayout root = (LinearLayout) binding.getRoot();
        root.setPadding(horizontalMargin, 0, horizontalMargin, bottomMargin);
        root.setBackgroundColor(ContextCompat.getColor(ctx, R.color.transparent));

        styleActionButton(binding.buttonCancel,
                createRoundedRippleBackground(cancelBg, cornerRadius, rippleMask),
                cancelTextColor, cancelTextSizePx, false, buttonHeight, rippleMask);

        ViewGroup.MarginLayoutParams cancelLp =
                (ViewGroup.MarginLayoutParams) binding.buttonCancel.getLayoutParams();
        if (cancelLp != null) {
            cancelLp.topMargin = cancelTopGap;
            cancelLp.height = buttonHeight;
            binding.buttonCancel.setLayoutParams(cancelLp);
        }
    }

    @NonNull
    private MaterialButton createTextStyleButton(@NonNull Context ctx) {
        return new MaterialButton(
                new ContextThemeWrapper(ctx, R.style.Widget_App_Button_TextButton),
                null,
                0);
    }

    private void styleActionButton(MaterialButton button, Drawable background,
                                   int textColor, float textSizePx, boolean emphasize,
                                   int buttonHeight, int rippleColor) {
        button.setBackgroundTintList(null);
        button.setSupportBackgroundTintList(null);
        ViewCompat.setBackground(button, background);
        button.setRippleColor(ColorStateList.valueOf(rippleColor));
        button.setTextColor(textColor);
        button.setAllCaps(false);
        button.setTypeface(emphasize ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        button.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx);
        button.setElevation(0f);
        button.setStateListAnimator(null);
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setInsetLeft(0);
        button.setInsetRight(0);
        int verticalPadding = DensityUtil.dp2px(button.getContext(), 4f);
        button.setPadding(button.getPaddingLeft(), verticalPadding,
                button.getPaddingRight(), verticalPadding);
        ViewGroup.LayoutParams lp = button.getLayoutParams();
        if (lp != null) {
            lp.height = buttonHeight;
            button.setLayoutParams(lp);
        }
    }

    private Drawable createItemRipple(int rippleColor) {
        return DrawableUtil.createRippleDrawableCompat(new ColorDrawable(Color.TRANSPARENT), rippleColor);
    }

    private Drawable createRoundedRippleBackground(int fillColor, float cornerRadius, int rippleColor) {
        return DrawableUtil.createRippleDrawableCompat(
                DrawableUtil.createRectDrawable(fillColor, cornerRadius), rippleColor);
    }

    private void clipToRoundedOutline(@NonNull View view, float cornerRadius) {
        view.setClipToOutline(true);
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), cornerRadius);
            }
        });
    }
}
