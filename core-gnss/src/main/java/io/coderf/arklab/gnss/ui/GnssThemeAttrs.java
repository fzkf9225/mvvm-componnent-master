package io.coderf.arklab.gnss.ui;

import android.content.Context;
import android.util.TypedValue;

import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import io.coderf.arklab.gnss.R;

/**
 * core-gnss 本地轻量 M3 Token 解析。
 * <p>
 * 只覆盖弹窗需要的几个颜色语义，对齐 core-base {@code ThemeAttrs} 的用法，
 * 但不依赖 core-base。宿主已套 Material3 Theme 时走 attr；否则用模块内 fallback。
 * <p>
 * 圆角数值见 {@link BaseDialog#DEFAULT_DIALOG_CORNER_DP}（与 core-base 一致为 16dp）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29
 */
public final class GnssThemeAttrs {

    private GnssThemeAttrs() {
    }

    /**
     * 从当前主题解析颜色 attr；失败时返回 fallback 资源色。
     */
    @ColorInt
    public static int color(@NonNull Context context, @AttrRes int attr, int fallbackRes) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(attr, value, true)) {
            if (value.resourceId != 0) {
                return ContextCompat.getColor(context, value.resourceId);
            }
            if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return value.data;
            }
        }
        return ContextCompat.getColor(context, fallbackRes);
    }

    /** 弹窗表面：略高于 surface 的容器色（对应 M3 surfaceContainerHigh）。 */
    @ColorInt
    public static int surfaceContainerHigh(@NonNull Context context) {
        return color(context,
                com.google.android.material.R.attr.colorSurfaceContainerHigh,
                R.color.gps_dialog_surface);
    }

    /** 表面上的正文/标题。 */
    @ColorInt
    public static int onSurface(@NonNull Context context) {
        return color(context,
                com.google.android.material.R.attr.colorOnSurface,
                R.color.gps_dialog_on_surface);
    }

    /** 次要文字、hint、取消按钮等。 */
    @ColorInt
    public static int onSurfaceVariant(@NonNull Context context) {
        return color(context,
                com.google.android.material.R.attr.colorOnSurfaceVariant,
                R.color.gps_dialog_on_surface_variant);
    }

    /** 分割线等弱描边。 */
    @ColorInt
    public static int outlineVariant(@NonNull Context context) {
        return color(context,
                com.google.android.material.R.attr.colorOutlineVariant,
                R.color.gps_dialog_on_surface_variant);
    }

    /** 主色：强调按钮文字等。 */
    @ColorInt
    public static int primary(@NonNull Context context) {
        return color(context,
                androidx.appcompat.R.attr.colorPrimary,
                R.color.gps_dialog_primary);
    }
}
