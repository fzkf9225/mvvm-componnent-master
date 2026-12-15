package io.coderf.arklab.common.bean.base;


import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.DimenRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.FontRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.appbar.MaterialToolbar;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.databinding.BaseObservable;
import androidx.databinding.Bindable;
import androidx.databinding.BindingAdapter;

import java.util.Objects;

import io.coderf.arklab.common.R;
import io.coderf.arklab.common.utils.theme.ThemeUtils;
import io.coderf.arklab.common.widget.customview.ActionToolbar;
import io.coderf.arklab.core.utils.DensityUtil;

/**
 * MaterialToolbar 配置（DataBinding 可观察）。
 * <p>
 * 链式 setter 返回 {@code this}；未显式设置的字段保持历史默认值，兼容已有项目。
 * 状态栏请在链式末尾调用 {@link #applyStatusBar()}。
 * </p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/8/27 15:42
 */
public class ToolbarConfig extends BaseObservable {
    private static final String TAG = "ToolbarConfig";

    /** 默认标题字号（sp），与历史布局 18sp / font_size_xxl 一致。 */
    public static final float DEFAULT_TITLE_TEXT_SIZE_SP = 17f;

    /** 标题水平居中（历史默认）。 */
    public static final int TITLE_GRAVITY_CENTER = Gravity.CENTER;
    /** 标题靠起始方向（LTR 下为左）。 */
    public static final int TITLE_GRAVITY_START = Gravity.START | Gravity.CENTER_VERTICAL;
    /** 标题靠结束方向（LTR 下为右）。 */
    public static final int TITLE_GRAVITY_END = Gravity.END | Gravity.CENTER_VERTICAL;

    private ComponentActivity activity;
    private String title;
    private String titleHint = "请输入...";
    private @DrawableRes int backIconRes = R.drawable.icon_fh;
    /**
     * toolbar 的 menu 主题,默认主题为黑色
     */
    private boolean defaultTheme = true;
    /**
     * 标题字体颜色（默认语义色，暗色模式自动适配）
     */
    private @ColorRes int textColor = R.color.cardOnSurface;
    /**
     * 返回图标着色；0 表示跟随 {@link #textColor}。
     */
    private @ColorRes int backIconColor = 0;
    /**
     * 标题背景色（默认语义色，暗色模式自动适配）
     */
    private @ColorRes int bgColor = R.color.cardSurface;
    /**
     * 运行时背景色（如 H5 hex）；非 null 时优先于 {@link #bgColor}。
     */
    @Nullable
    @ColorInt
    private Integer bgColorInt = null;
    /**
     * 运行时标题色；非 null 时优先于 {@link #textColor}。
     */
    @Nullable
    @ColorInt
    private Integer textColorInt = null;
    /**
     * 运行时返回图标色；非 null 时优先；未设则跟随标题色。
     */
    @Nullable
    @ColorInt
    private Integer backIconColorInt = null;
    /**
     * toolbar 高度（px）；0 表示使用 actionBarSize
     */
    private int height = 0;

    /**
     * 状态栏背景色资源；null 时 applyStatusBar 回退到 bgColor
     */
    private @ColorRes Integer statusBarColor = null;
    /**
     * 运行时状态栏参考色；非 null 时优先于 {@link #statusBarColor} / bg。
     */
    @Nullable
    @ColorInt
    private Integer statusBarColorInt = null;
    /**
     * 强制状态栏图标深浅；{@code null} 表示按背景亮度自动计算。
     */
    @Nullable
    private Boolean statusBarIconsLightOverride = null;

    /**
     * 是否启用沉浸式（Edge-to-Edge 下与透明状态栏等价，保留字段兼容业务）
     */
    private boolean enableImmersionBar = false;

    /**
     * 正文是否延伸到 Toolbar 下方（透明 Toolbar 可透出内容）。
     * 为 true 时去掉 {@code appbar_scrolling_view_behavior}，AppBar 浮在内容之上。
     */
    private boolean contentUnderToolbar = false;

    /**
     * 状态栏内容被隐藏后，是否仍按状态栏高度给 Toolbar 留白。
     * 默认 false：隐藏后高度收掉，标题栏贴到屏幕顶。
     * true：高度保留。普通模式这块区域是标题栏背景；正文已铺到状态下则透出正文。
     */
    private boolean keepStatusBarHeight = false;

    /**
     * 是否显示返回按钮
     */
    private boolean isShowBackButton = true;

    /**
     * 标题字号（单位 sp）；默认 {@link #DEFAULT_TITLE_TEXT_SIZE_SP}
     */
    private float titleTextSizeSp = DEFAULT_TITLE_TEXT_SIZE_SP;

    /**
     * 标题是否加粗（与 {@link #titleFontFamily} / {@link #titleFontRes} 组合时作为 style）
     */
    private boolean titleBold = false;

    /**
     * 标题最大行数；默认 1
     */
    private int titleMaxLines = 1;

    /**
     * 标题在 MaterialToolbar 内的 layout_gravity；默认居中，兼容历史布局。
     */
    private int titleGravity = TITLE_GRAVITY_CENTER;

    /**
     * 系统字族名，如 {@code "sans-serif-medium"}；null 表示不指定。
     */
    @Nullable
    private String titleFontFamily;

    /**
     * 自定义字体资源；0 表示未设置。优先于 {@link #titleFontFamily}。
     */
    @FontRes
    private int titleFontRes = 0;

    /**
     * 字间距（em）；0 为系统默认。
     */
    private float titleLetterSpacing = 0f;

    /**
     * 标题是否全大写。
     */
    private boolean titleAllCaps = false;

    /**
     * MaterialToolbar elevation（dp）；负数表示不修改（兼容历史未设 elevation 的页面）。
     */
    private float elevationDp = -1f;

    public ToolbarConfig(ComponentActivity activity) {
        this.activity = activity;
    }


    public ToolbarConfig(String title, int backIconRes, boolean defaultTheme, int textColor, int bgColor) {
        this.title = title;
        this.backIconRes = backIconRes;
        this.defaultTheme = defaultTheme;
        this.textColor = textColor;
        this.bgColor = bgColor;
    }

    public ToolbarConfig(String title, String titleHint, int backIconRes, boolean defaultTheme, int textColor, int bgColor, boolean isShowBackButton, int viewStubLayout) {
        this.title = title;
        this.titleHint = titleHint;
        this.backIconRes = backIconRes;
        this.defaultTheme = defaultTheme;
        this.textColor = textColor;
        this.bgColor = bgColor;
        this.isShowBackButton = isShowBackButton;
    }

    @Bindable
    public String getTitle() {
        return title;
    }

    public ToolbarConfig setTitle(String title) {
        this.title = title;
        notifyChange();
        return this;
    }

    @Bindable
    public int getHeight() {
        if (height > 0) {
            return height;
        }
        TypedValue typedValue = new TypedValue();
        if (activity.getTheme().resolveAttribute(android.R.attr.actionBarSize, typedValue, true)) {
            return TypedValue.complexToDimensionPixelSize(
                    typedValue.data,
                    activity.getResources().getDisplayMetrics()
            );
        }
        return DensityUtil.dp2px(activity, 48f);
    }

    public ToolbarConfig setHeight(int height) {
        this.height = height;
        notifyChange();
        return this;
    }

    /** 是否通过 {@link #setHeight(int)} 显式指定了 MaterialToolbar 内容区高度。 */
    public boolean hasCustomHeight() {
        return height > 0;
    }

    @Bindable
    public String getTitleHint() {
        return titleHint;
    }

    public ToolbarConfig setTitleHint(String titleHint) {
        this.titleHint = titleHint;
        notifyChange();
        return this;
    }

    @Nullable
    public Boolean getStatusBarIconsLightOverride() {
        return statusBarIconsLightOverride;
    }

    /**
     * 强制状态栏图标深浅；{@code null} 表示交给 {@link ThemeUtils#setupStatusBarAuto} 按背景亮度计算。
     */
    public ToolbarConfig setStatusBarIconsLight(@Nullable Boolean iconsLight) {
        this.statusBarIconsLightOverride = iconsLight;
        return this;
    }

    @Bindable
    public boolean isEnableImmersionBar() {
        return enableImmersionBar;
    }

    public ToolbarConfig setEnableImmersionBar(boolean enableImmersionBar) {
        this.enableImmersionBar = enableImmersionBar;
        notifyChange();
        return this;
    }

    public boolean isContentUnderToolbar() {
        return contentUnderToolbar;
    }

    /**
     * 正文画到 Toolbar 下方。配合 {@link #setBgColor} 透明可透出下方内容；默认 false。
     */
    public ToolbarConfig setContentUnderToolbar(boolean contentUnderToolbar) {
        this.contentUnderToolbar = contentUnderToolbar;
        return this;
    }

    public boolean isKeepStatusBarHeight() {
        return keepStatusBarHeight;
    }

    /**
     * 隐藏状态栏内容后是否仍保留状态栏高度。
     * 默认 false。为 true 时 Toolbar 继续按状态栏高度垫高，标题和返回键不会顶上去。
     */
    public ToolbarConfig setKeepStatusBarHeight(boolean keepStatusBarHeight) {
        this.keepStatusBarHeight = keepStatusBarHeight;
        return this;
    }

    @Bindable
    public Integer getStatusBarColor() {
        return statusBarColor;
    }

    /**
     * 状态栏参考色资源（Edge-to-Edge 下不写入 Window，仅作业务记录；图标深浅仍由 lightMode 决定）。
     * 运行时状态栏参考色；传 {@code null} 清除。
     */
    public ToolbarConfig setStatusBarColorInt(@Nullable @ColorInt Integer statusBarColorInt) {
        this.statusBarColorInt = statusBarColorInt;
        notifyChange();
        return this;
    }

    public ToolbarConfig setStatusBarColor(@ColorRes Integer statusBarColor) {
        this.statusBarColor = statusBarColor;
        this.statusBarColorInt = null;
        notifyChange();
        return this;
    }

    @Bindable
    public int getBackIconRes() {
        return backIconRes;
    }

    public ToolbarConfig setBackIconRes(int backIconRes) {
        this.backIconRes = backIconRes;
        notifyChange();
        return this;
    }

    @Bindable
    public boolean isDefaultTheme() {
        return defaultTheme;
    }

    public ToolbarConfig setDefaultTheme(boolean defaultTheme) {
        this.defaultTheme = defaultTheme;
        notifyChange();
        return this;
    }

    @Bindable
    public int getTextColor() {
        return textColor;
    }

    public ToolbarConfig setTextColor(@ColorRes int textColor) {
        this.textColor = textColor;
        this.textColorInt = null;
        notifyChange();
        return this;
    }

    /**
     * 运行时标题色（H5 hex 等）；传 {@code null} 清除，回退 {@link #setTextColor}。
     */
    public ToolbarConfig setTextColorInt(@Nullable @ColorInt Integer textColorInt) {
        this.textColorInt = textColorInt;
        notifyChange();
        return this;
    }

    /**
     * 返回图标着色色值。未单独设置时跟随 {@link #getTextColor()}。
     */
    @Bindable
    public int getBackIconColor() {
        return backIconColor != 0 ? backIconColor : textColor;
    }

    /**
     * 单独设置返回图标颜色，与标题色解耦。
     *
     * @param backIconColor 颜色资源；传 0 恢复跟随 {@link #setTextColor}
     */
    public ToolbarConfig setBackIconColor(@ColorRes int backIconColor) {
        this.backIconColor = backIconColor;
        this.backIconColorInt = null;
        notifyChange();
        return this;
    }

    /**
     * 运行时返回图标色；传 {@code null} 清除。
     */
    public ToolbarConfig setBackIconColorInt(@Nullable @ColorInt Integer backIconColorInt) {
        this.backIconColorInt = backIconColorInt;
        notifyChange();
        return this;
    }

    @Bindable
    public int getBgColor() {
        return bgColor;
    }

    public ToolbarConfig setBgColor(@ColorRes int bgColor) {
        this.bgColor = bgColor;
        this.bgColorInt = null;
        notifyChange();
        return this;
    }

    /**
     * 运行时背景色（H5 hex 等）；传 {@code null} 清除，回退 {@link #setBgColor}。
     */
    public ToolbarConfig setBgColorInt(@Nullable @ColorInt Integer bgColorInt) {
        this.bgColorInt = bgColorInt;
        notifyChange();
        return this;
    }

    /**
     * 解析最终背景色（优先 ColorInt）。
     */
    @ColorInt
    public int resolveBgColor(@NonNull Context context) {
        if (bgColorInt != null) {
            return bgColorInt;
        }
        return ContextCompat.getColor(context, bgColor);
    }

    /**
     * 解析最终标题色（优先 ColorInt）。
     */
    @ColorInt
    public int resolveTextColor(@NonNull Context context) {
        if (textColorInt != null) {
            return textColorInt;
        }
        return ContextCompat.getColor(context, textColor);
    }

    /**
     * 解析最终返回图标色（优先 ColorInt，否则资源 / 跟随标题色）。
     */
    @ColorInt
    public int resolveBackIconColor(@NonNull Context context) {
        if (backIconColorInt != null) {
            return backIconColorInt;
        }
        return ContextCompat.getColor(context, getBackIconColor());
    }

    /**
     * 解析状态栏参考色（优先 ColorInt）。
     */
    @ColorInt
    public int resolveStatusBarColor(@NonNull Context context) {
        if (statusBarColorInt != null) {
            return statusBarColorInt;
        }
        int res = statusBarColor != null ? statusBarColor : bgColor;
        if (statusBarColor == null && bgColorInt != null) {
            return bgColorInt;
        }
        return ContextCompat.getColor(context, res);
    }

    @Bindable
    public boolean isShowBackButton() {
        return isShowBackButton;
    }

    public ToolbarConfig setShowBackButton(boolean showBackButton) {
        isShowBackButton = showBackButton;
        notifyChange();
        return this;
    }

    // -------------------------------------------------------------------------
    // 标题样式
    // -------------------------------------------------------------------------

    @Bindable
    public float getTitleTextSizeSp() {
        return titleTextSizeSp;
    }

    /**
     * 设置标题字号（单位 sp）。
     *
     * @param titleTextSizeSp 例如 16、18、20；≤0 时忽略（保持当前值）
     */
    public ToolbarConfig setTitleTextSizeSp(float titleTextSizeSp) {
        if (titleTextSizeSp > 0f) {
            this.titleTextSizeSp = titleTextSizeSp;
            notifyChange();
        }
        return this;
    }

    /**
     * 从 dimen 资源设置标题字号。
     */
    public ToolbarConfig setTitleTextSizeRes(@DimenRes int dimenRes) {
        if (activity != null) {
            float px = activity.getResources().getDimension(dimenRes);
            float sp = DensityUtil.px2sp(activity,px);
            return setTitleTextSizeSp(sp);
        }
        return this;
    }

    @Bindable
    public boolean isTitleBold() {
        return titleBold;
    }

    /**
     * 标题是否加粗。
     */
    public ToolbarConfig setTitleBold(boolean titleBold) {
        this.titleBold = titleBold;
        notifyChange();
        return this;
    }

    @Bindable
    public int getTitleMaxLines() {
        return titleMaxLines;
    }

    /**
     * 标题最大行数；至少为 1。
     */
    public ToolbarConfig setTitleMaxLines(int titleMaxLines) {
        this.titleMaxLines = Math.max(1, titleMaxLines);
        notifyChange();
        return this;
    }

    @Bindable
    public int getTitleGravity() {
        return titleGravity;
    }

    /**
     * 标题对齐：建议使用 {@link #TITLE_GRAVITY_CENTER} / {@link #TITLE_GRAVITY_START} / {@link #TITLE_GRAVITY_END}。
     * 默认 {@link #TITLE_GRAVITY_CENTER}。
     */
    public ToolbarConfig setTitleGravity(int titleGravity) {
        this.titleGravity = titleGravity;
        notifyChange();
        return this;
    }

    /** 标题居中（默认行为）。 */
    public ToolbarConfig setTitleGravityCenter() {
        return setTitleGravity(TITLE_GRAVITY_CENTER);
    }

    /** 标题靠起始边。 */
    public ToolbarConfig setTitleGravityStart() {
        return setTitleGravity(TITLE_GRAVITY_START);
    }

    /** 标题靠结束边。 */
    public ToolbarConfig setTitleGravityEnd() {
        return setTitleGravity(TITLE_GRAVITY_END);
    }

    /**
     * 是否使用 MaterialToolbar {@code titleCentered}（默认 true，对齐历史居中标题）。
     */
    @Bindable
    public boolean isTitleCentered() {
        int hgrav = Gravity.getAbsoluteGravity(titleGravity, View.LAYOUT_DIRECTION_LTR)
                & Gravity.HORIZONTAL_GRAVITY_MASK;
        return hgrav == Gravity.CENTER_HORIZONTAL;
    }

    @Bindable
    @Nullable
    public String getTitleFontFamily() {
        return titleFontFamily;
    }

    /**
     * 系统字族，如 {@code "sans-serif-medium"}、{@code "monospace"}。
     * {@code null} 或不调用则保持默认字体。
     */
    public ToolbarConfig setTitleFontFamily(@Nullable String titleFontFamily) {
        this.titleFontFamily = titleFontFamily;
        notifyChange();
        return this;
    }

    @Bindable
    public int getTitleFontRes() {
        return titleFontRes;
    }

    /**
     * 自定义字体资源（res/font）。优先于 {@link #setTitleFontFamily}。
     * 传 0 清除。
     */
    public ToolbarConfig setTitleFontRes(@FontRes int titleFontRes) {
        this.titleFontRes = titleFontRes;
        notifyChange();
        return this;
    }

    @Bindable
    public float getTitleLetterSpacing() {
        return titleLetterSpacing;
    }

    /**
     * 字间距（em 单位，与 MaterialTextView.setLetterSpacing 一致）。默认 0。
     */
    public ToolbarConfig setTitleLetterSpacing(float titleLetterSpacing) {
        this.titleLetterSpacing = titleLetterSpacing;
        notifyChange();
        return this;
    }

    @Bindable
    public boolean isTitleAllCaps() {
        return titleAllCaps;
    }

    /**
     * 标题是否全大写。默认 false。
     */
    public ToolbarConfig setTitleAllCaps(boolean titleAllCaps) {
        this.titleAllCaps = titleAllCaps;
        notifyChange();
        return this;
    }

    @Bindable
    public float getElevationDp() {
        return elevationDp;
    }

    /**
     * MaterialToolbar 阴影高度（dp）。默认 -1 表示不修改，避免影响已有页面。
     * 传 0 可去掉阴影。
     */
    public ToolbarConfig setElevationDp(float elevationDp) {
        this.elevationDp = elevationDp;
        notifyChange();
        return this;
    }

    /**
     * 应用状态栏：Edge-to-Edge 下状态栏透明。
     * 默认按 {@link #statusBarColor} / {@link #bgColor} 亮度自动选图标；
     * 若设置了 {@link #setStatusBarIconsLight(Boolean)} 则强制覆盖。
     */
    public ToolbarConfig applyStatusBar() {
        if (activity == null || activity.isFinishing()) {
            return this;
        }
        int color = resolveStatusBarColor(activity);
        if (statusBarIconsLightOverride != null) {
            // iconsLight=true → 浅色图标 → darkIcons=false
            ThemeUtils.setupStatusBar(activity, color, !statusBarIconsLightOverride);
        } else {
            ThemeUtils.setupStatusBarAuto(activity, color);
        }
        return this;
    }

    // -------------------------------------------------------------------------
    // DataBinding adapters（供布局 app:bindXxx 使用）
    // -------------------------------------------------------------------------

    /**
     * 在 MaterialToolbar 子 View 中查找标题 TextView。
     * <p>
     * 优先匹配文本与 {@link MaterialToolbar#getTitle()} 一致的 TextView；
     * 找不到时再回退到第一个非 {@code MaterialButton} 的 TextView。
     * 导航/菜单按钮本身也可能是 TextView，需显式排除。
     * </p>
     *
     * @param toolbar 目标 Toolbar
     * @return 标题 TextView；尚未 inflate 或无标题时返回 {@code null}
     */
    @Nullable
    public static TextView findToolbarTitleView(@NonNull MaterialToolbar toolbar) {
        CharSequence title = toolbar.getTitle();
        for (int i = 0; i < toolbar.getChildCount(); i++) {
            View child = toolbar.getChildAt(i);
            if (child instanceof TextView tv
                    && !(child instanceof com.google.android.material.button.MaterialButton)) {
                if (title == null || title.equals(tv.getText())) {
                    return tv;
                }
            }
        }
        for (int i = 0; i < toolbar.getChildCount(); i++) {
            View child = toolbar.getChildAt(i);
            if (child instanceof TextView tv
                    && !(child instanceof com.google.android.material.button.MaterialButton)) {
                return tv;
            }
        }
        return null;
    }

    /**
     * 对 Toolbar 标题 TextView 执行操作；若当前尚未创建则 {@code post} 延迟再试一次。
     * <p>
     * MaterialToolbar 的标题 View 往往在 setTitle / 首次 layout 后才出现，
     * BindingAdapter 绑定时可能尚不可用，因此需要延迟兜底。
     * </p>
     */
    private static void withTitleView(@NonNull MaterialToolbar toolbar, @NonNull TitleViewAction action) {
        TextView titleView = findToolbarTitleView(toolbar);
        if (titleView != null) {
            action.apply(titleView);
            return;
        }
        toolbar.post(() -> {
            TextView delayed = findToolbarTitleView(toolbar);
            if (delayed != null) {
                action.apply(delayed);
            }
        });
    }

    /** 标题 TextView 上的一次性操作回调。 */
    private interface TitleViewAction {
        void apply(@NonNull TextView titleView);
    }

    /**
     * 绑定标题字号（sp）。
     * <p>{@code sizeSp <= 0} 时忽略，避免覆盖系统默认。</p>
     */
    @BindingAdapter("bindTitleTextSizeSp")
    public static void bindTitleTextSizeSp(MaterialToolbar toolbar, float sizeSp) {
        if (sizeSp <= 0f) {
            return;
        }
        withTitleView(toolbar, tv -> tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp));
    }

    /**
     * 绑定标题字形：加粗、字体族、字体资源。
     * <p>
     * 优先级：{@code bindTitleFontRes} &gt; {@code bindTitleFontFamily} &gt; 当前 Typeface。
     * 三者均可选；资源加载失败时自动回退。
     * </p>
     */
    @BindingAdapter(value = {
            "bindTitleBold",
            "bindTitleFontFamily",
            "bindTitleFontRes"
    }, requireAll = false)
    public static void bindTitleTypeface(MaterialToolbar toolbar,
                                         Boolean bold,
                                         @Nullable String fontFamily,
                                         Integer fontRes) {
        withTitleView(toolbar, textView -> {
            boolean isBold = bold != null && bold;
            int style = isBold ? Typeface.BOLD : Typeface.NORMAL;
            Typeface typeface = null;
            int res = fontRes != null ? fontRes : 0;
            if (res != 0) {
                try {
                    typeface = ResourcesCompat.getFont(textView.getContext(), res);
                } catch (Exception ignored) {
                    // 资源缺失时回退
                }
            }
            if (typeface == null && fontFamily != null && !fontFamily.isEmpty()) {
                typeface = Typeface.create(fontFamily, style);
            }
            if (typeface != null) {
                textView.setTypeface(typeface, style);
            } else {
                Typeface base = textView.getTypeface();
                textView.setTypeface(Typeface.create(base, style));
            }
        });
    }

    /**
     * 绑定标题最大行数；小于 1 时按 1 处理，且仅 1 行时开启 {@code singleLine}。
     */
    @BindingAdapter("bindTitleMaxLines")
    public static void bindTitleMaxLines(MaterialToolbar toolbar, int maxLines) {
        int lines = Math.max(1, maxLines);
        withTitleView(toolbar, textView -> {
            textView.setMaxLines(lines);
            textView.setSingleLine(lines == 1);
        });
    }

    /**
     * 绑定标题水平对齐。
     * <p>
     * 居中走 {@link MaterialToolbar#setTitleCentered(boolean)}。
     * 靠起始边时改标题 TextView 的 gravity（官方非居中布局本来就贴起始边）。
     * 靠结束边时官方 {@code onLayout} 会忽略水平 gravity，改由
     * {@link ActionToolbar#setTitleAbsoluteHorizontalGravity(int)} 在布局后平移。
     * </p>
     */
    @BindingAdapter("bindTitleGravity")
    public static void bindTitleGravity(MaterialToolbar toolbar, int gravity) {
        int grave = Gravity.getAbsoluteGravity(gravity, toolbar.getLayoutDirection())
                & Gravity.HORIZONTAL_GRAVITY_MASK;
        boolean center = grave == Gravity.CENTER_HORIZONTAL;
        toolbar.setTitleCentered(center);
        if (toolbar instanceof ActionToolbar actionToolbar) {
            actionToolbar.setTitleAbsoluteHorizontalGravity(center ? Gravity.NO_GRAVITY : grave);
        }
        if (center) {
            return;
        }
        withTitleView(toolbar, textView -> {
            ViewGroup.LayoutParams lp = textView.getLayoutParams();
            if (lp instanceof Toolbar.LayoutParams tlp) {
                if (tlp.gravity != gravity) {
                    tlp.gravity = gravity;
                    textView.setLayoutParams(tlp);
                }
            }
            textView.setGravity(gravity);
        });
    }

    /** 绑定标题字间距（{@link TextView#setLetterSpacing(float)}）。 */
    @BindingAdapter("bindTitleLetterSpacing")
    public static void bindTitleLetterSpacing(MaterialToolbar toolbar, float letterSpacing) {
        withTitleView(toolbar, tv -> tv.setLetterSpacing(letterSpacing));
    }

    /** 绑定标题是否全部大写。 */
    @BindingAdapter("bindTitleAllCaps")
    public static void bindTitleAllCaps(MaterialToolbar toolbar, boolean allCaps) {
        withTitleView(toolbar, tv -> tv.setAllCaps(allCaps));
    }

    /**
     * 绑定 Toolbar 阴影高度（dp）。
     * <p>{@code elevationDp < 0} 时不修改，与 {@link #setElevationDp(float)} 默认 -1 语义一致。</p>
     */
    @BindingAdapter("bindToolbarElevationDp")
    public static void bindToolbarElevationDp(MaterialToolbar toolbar, float elevationDp) {
        if (elevationDp < 0f) {
            return;
        }
        float px = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                elevationDp,
                toolbar.getResources().getDisplayMetrics()
        );
        toolbar.setElevation(px);
    }

    /**
     * 导航图标：显示开关 + 资源 + 着色色值（int）。
     * <p>
     * 必须走 {@link MaterialToolbar#setNavigationIconTint(int)}。
     * {@code Widget.App.Toolbar} 默认 {@code navigationIconTint=?attr/colorOnSurface}，
     * {@link MaterialToolbar#setNavigationIcon} 会用该 tint 覆盖 Drawable 上已有着色。
     * </p>
     */
    @BindingAdapter(value = {
            "bindNavIconVisible",
            "bindNavIconRes",
            "bindNavIconTint"
    }, requireAll = false)
    public static void bindNavigationIcon(MaterialToolbar toolbar,
                                          Boolean visible,
                                          Integer iconRes,
                                          Integer tintColor) {
        boolean show = visible == null || visible;
        if (!show || iconRes == null || iconRes == 0) {
            toolbar.setNavigationIcon(null);
            return;
        }
        toolbar.setNavigationIcon(iconRes);
        if (tintColor != null) {
            toolbar.setNavigationIconTint(tintColor);
        }
    }
}

