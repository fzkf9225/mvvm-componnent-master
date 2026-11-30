package io.coderf.arklab.common.toolbar;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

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
     * 按 config 刷新 Toolbar 外观（标题、颜色、导航图标、字号等）。
     * 高度 / contentUnderToolbar / Edge-to-Edge inset 仍由 Host Activity 处理。
     */
    public static void apply(@NonNull MaterialToolbar toolbar,
                             @NonNull Context context,
                             @NonNull ToolbarConfig config) {
        toolbar.setBackgroundColor(ContextCompat.getColor(context, config.getBgColor()));
        toolbar.setTitle(config.getTitle());
        toolbar.setTitleCentered(config.isTitleCentered());
        toolbar.setTitleTextColor(ContextCompat.getColor(context, config.getTextColor()));

        ToolbarConfig.bindNavigationIcon(
                toolbar,
                config.isShowBackButton(),
                config.getBackIconRes(),
                ContextCompat.getColor(context, config.getBackIconColor()));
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
    }
}
