package io.coderf.arklab.common.toolbar;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.core.graphics.drawable.DrawableCompat;

import com.google.android.material.appbar.MaterialToolbar;

import io.coderf.arklab.common.bean.base.ToolbarConfig;

/**
 * 将 {@link ToolbarConfig} 命令式应用到 {@link MaterialToolbar}。
 * <p>
 * 替代 {@code base_activity_constraint} 上的 DataBinding {@code @{} }；
 * 内部复用 {@link ToolbarConfig} 已有的 BindingAdapter 静态方法，避免两套外观逻辑。
 * </p>
 *
 * @author fz
 * @since 1.8
 */
public final class ToolbarConfigApplier {

    private ToolbarConfigApplier() {
    }

    /**
     * 按 config 刷新 Toolbar 外观（标题、颜色、导航图标、字号、菜单图标着色等）。
     * 高度 / contentUnderToolbar / Edge-to-Edge inset 仍由 Host Activity 处理。
     */
    public static void apply(@NonNull MaterialToolbar toolbar,
                             @NonNull Context context,
                             @NonNull ToolbarConfig config) {
        int bg = config.resolveBgColor(context);
        int text = config.resolveTextColor(context);
        int back = config.resolveBackIconColor(context);

        toolbar.setBackgroundColor(bg);
        toolbar.setTitle(config.getTitle());
        toolbar.setTitleCentered(config.isTitleCentered());
        toolbar.setTitleTextColor(text);

        ToolbarConfig.bindNavigationIcon(
                toolbar,
                config.isShowBackButton(),
                config.getBackIconRes(),
                back);
        ToolbarConfig.bindToolbarElevationDp(toolbar, config.getElevationDp());
        ToolbarConfig.bindTitleTextSizeSp(toolbar, config.getTitleTextSizeSp());
        ToolbarConfig.bindTitleTypeface(
                toolbar,
                config.isTitleBold(),
                config.getTitleFontFamily(),
                config.getTitleFontRes());
        ToolbarConfig.bindTitleMaxLines(toolbar, config.getTitleMaxLines());
        ToolbarConfig.bindTitleGravity(toolbar, config.getTitleGravity());
        ToolbarConfig.bindTitleLetterSpacing(toolbar, config.getTitleLetterSpacing());
        ToolbarConfig.bindTitleAllCaps(toolbar, config.isTitleAllCaps());

        // 与标题色对齐：always 菜单项（如 WebView more）与 overflow 一并着色
        applyMenuIconTint(toolbar, text);
    }

    /**
     * 着色 Toolbar 菜单图标（含 showAsAction=always 与 overflow），兼容浅/深底。
     */
    public static void applyMenuIconTint(@NonNull MaterialToolbar toolbar, @ColorInt int color) {
        Menu menu = toolbar.getMenu();
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            Drawable icon = item.getIcon();
            if (icon == null) {
                continue;
            }
            Drawable wrapped = DrawableCompat.wrap(icon.mutate());
            DrawableCompat.setTint(wrapped, color);
            item.setIcon(wrapped);
        }
        Drawable overflow = toolbar.getOverflowIcon();
        if (overflow != null) {
            Drawable wrapped = DrawableCompat.wrap(overflow.mutate());
            DrawableCompat.setTint(wrapped, color);
            toolbar.setOverflowIcon(wrapped);
        }
    }
}
