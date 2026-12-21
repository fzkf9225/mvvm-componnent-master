package io.coderf.arklab.gallery;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.widget.LinearLayout;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.coderf.arklab.gallery.R;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.gallery.helper.PreviewInfoMetaBinder;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.common.utils.common.DrawableUtil;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;
import io.coderf.arklab.common.utils.theme.ThemeUtils;
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetConfig;
import io.coderf.arklab.gallery.adapter.PreviewInfoViewPagerAdapter;
import io.coderf.arklab.gallery.bean.PreviewInfoBean;
import io.coderf.arklab.gallery.bean.PreviewItemMapper;
import io.coderf.arklab.gallery.config.PreviewGalleryConfig;
import io.coderf.arklab.gallery.config.PreviewGalleryZoomConfig;
import io.coderf.arklab.gallery.config.PreviewInfoConfig;
import io.coderf.arklab.gallery.inter.PreviewInfoMetaHost;
import io.coderf.arklab.gallery.inter.PreviewItemActionHost;
import io.coderf.arklab.scan.action.OnQrCodeActionListener;
import io.coderf.arklab.scan.action.OnQrCodeRiskListener;
import io.coderf.arklab.scan.model.QrCodeConfig;
import io.coderf.arklab.scan.decode.QrCodeDetector;

/**
 * created by fz 2026/9/11
 * 信息大图预览：右上角定位、左右翻页、底部三行信息（名称/时间/定位）、右下角仿微信「查看全部」。
 * <p>定位与底部三行属于 ViewPager item 内容，由 {@link PreviewInfoMetaBinder} 绑定；
 * Dialog 外壳只负责翻页按钮与系统 inset 分发。不替代 {@link PreviewPhotoDialog}。</p>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/9/11
 * @updated 2026/12/4 11:29
 */
public class PreviewInfoPhotoDialog extends Dialog
        implements PreviewItemActionHost, PreviewInfoMetaHost {

    public final static String TAG = PreviewInfoPhotoDialog.class.getSimpleName();

    /**
     * 预览条目
     */
    private List<PreviewInfoBean> imageInfos = new ArrayList<>();
    /**
     * 大图翻页
     */
    private ViewPager2 viewPager;
    /**
     * 上一张
     */
    private ShapeableImageView ivPrev;
    /**
     * 下一张
     */
    private ShapeableImageView ivNext;
    /**
     * 大图适配器
     */
    private PreviewInfoViewPagerAdapter pageAdapter;
    /**
     * 当前下标
     */
    private int position = 0;
    /**
     * 是否允许长按保存
     */
    private boolean canSaveImage = true;
    /** 系统导航栏等底部 inset，传给 item 操作区 / 底部信息区 */
    private int actionBottomInsetPx = 0;
    /** 状态栏等顶部 inset，传给 item 定位图标 */
    private int metaTopInsetPx = 0;
    /**
     * 加载占位图
     */
    @Nullable
    protected Drawable placeholderImage;
    /**
     * 加载失败图
     */
    @Nullable
    protected Drawable errorImage;
    /**
     * 单次缩放配置，为空时使用全局配置
     */
    @Nullable
    private PreviewGalleryZoomConfig zoomConfig;
    /**
     * 单次底部操作栏配置，为空时使用全局或内置默认
     */
    @Nullable
    private PreviewActionSheetConfig actionSheetConfig;
    /**
     * 单次视频自动播放；null 时用 {@link PreviewGalleryConfig#isGlobalVideoAutoPlayEnabled()}
     */
    @Nullable
    private Boolean videoAutoPlayEnabled;
    /**
     * 单次识码配置；null 时用全局（默认开启）
     */
    @Nullable
    private QrCodeConfig qrCodeConfig;
    /**
     * Dialog 级识码器，dismiss 时取消任务
     */
    @NonNull
    private final QrCodeDetector qrCodeDetector = new QrCodeDetector();
    /**
     * 识码点击自定义处理；未消费则走默认
     */
    @Nullable
    private OnQrCodeActionListener onQrCodeActionListener;
    /**
     * 黑名单命中时的单独处理；未消费则弹默认风险说明
     */
    @Nullable
    private OnQrCodeRiskListener onQrCodeRiskListener;
    /**
     * 图标、文字和间距样式
     */
    @NonNull
    private PreviewInfoConfig config = PreviewInfoConfig.defaults();
    /**
     * 定位图标点击回调
     */
    @Nullable
    private OnLocationClickListener onLocationClickListener;
    /**
     * 「查看全部」点击回调，为空时打开内置相册
     */
    @Nullable
    private OnViewAllClickListener onViewAllClickListener;

    public PreviewInfoPhotoDialog(@NonNull Context context) {
        this(context, R.style.PreviewPhotoDialog);
    }

    public PreviewInfoPhotoDialog(@NonNull Context context, int themeResId) {
        super(context, themeResId);
    }

    public PreviewInfoPhotoDialog(@NonNull Context context, boolean canSaveImage) {
        this(context);
        this.canSaveImage = canSaveImage;
    }

    public PreviewInfoPhotoDialog(@NonNull Context context, List<PreviewInfoBean> imageInfos, int position) {
        this(context);
        setInfoImages(imageInfos);
        this.position = position;
    }

    public PreviewInfoPhotoDialog(@NonNull Context context, List<PreviewInfoBean> imageInfos,
                                  boolean canSaveImage, int position) {
        this(context, imageInfos, position);
        this.canSaveImage = canSaveImage;
    }

    /**
     * @param position 打开时显示的下标
     */
    public PreviewInfoPhotoDialog currentPosition(int position) {
        this.position = position;
        return this;
    }

    /**
     * @param imageInfoList 带标题、时间和定位的预览条目
     */
    public PreviewInfoPhotoDialog setInfoImages(@Nullable List<PreviewInfoBean> imageInfoList) {
        this.imageInfos = imageInfoList == null ? new ArrayList<>() : imageInfoList;
        return this;
    }

    /**
     * 用附件列表创建预览条目，标题和时间会从附件里解析
     *
     * @param imageInfoList 附件列表
     */
    public PreviewInfoPhotoDialog setImages(@Nullable List<io.coderf.arklab.gallery.bean.PreviewItem> imageInfoList) {
        return setInfoImages(PreviewInfoBean.fromItems(imageInfoList));
    }

    public boolean isCanSaveImage() {
        return canSaveImage;
    }

    public PreviewInfoPhotoDialog setCanSaveImage(boolean canSaveImage) {
        this.canSaveImage = canSaveImage;
        return this;
    }

    @Nullable
    public Drawable getErrorImage() {
        return errorImage;
    }

    @Nullable
    public Drawable getPlaceholderImage() {
        return placeholderImage;
    }

    public PreviewInfoPhotoDialog createImageInfo(String image) {
        return createImageInfo(List.of(image));
    }

    public PreviewInfoPhotoDialog createImageResInfo(@DrawableRes int imageRes) {
        return createImageResInfo(List.of(imageRes));
    }

    public PreviewInfoPhotoDialog createImageResInfo(@DrawableRes List<Integer> imageResList) {
        return setImages(PreviewItemMapper.from(AttachmentUtil.drawableResToAttachmentList(getContext(), imageResList)));
    }

    public PreviewInfoPhotoDialog createImageInfo(String... image) {
        if (image == null) {
            return this;
        }
        return createImageInfo(Arrays.asList(image));
    }

    public PreviewInfoPhotoDialog createUriImageInfo(Uri... uri) {
        if (uri == null) {
            return this;
        }
        return createUriImageInfo(Arrays.asList(uri));
    }

    public PreviewInfoPhotoDialog createImageInfo(@Nullable List<String> images) {
        return setInfoImages(PreviewInfoBean.fromPaths(images));
    }

    public PreviewInfoPhotoDialog createUriImageInfo(@Nullable List<Uri> images) {
        if (images == null) {
            return this;
        }
        return setImages(PreviewItemMapper.from(AttachmentUtil.uriListToAttachmentList(images)));
    }

    public PreviewInfoPhotoDialog setPlaceholderImage(@Nullable Drawable placeholderImage) {
        this.placeholderImage = placeholderImage;
        return this;
    }

    public PreviewInfoPhotoDialog setErrorImage(@Nullable Drawable errorImage) {
        this.errorImage = errorImage;
        return this;
    }

    /**
     * 设置本次预览的缩放配置，仅当前 Dialog 生效；未设置时使用全局配置。
     */
    public PreviewInfoPhotoDialog setZoomConfig(@Nullable PreviewGalleryZoomConfig zoomConfig) {
        this.zoomConfig = zoomConfig;
        return this;
    }

    public PreviewGalleryZoomConfig getEffectiveZoomConfig() {
        return zoomConfig != null ? zoomConfig : PreviewGalleryConfig.getGlobalZoomConfig();
    }

    /**
     * 设置本次预览视频是否自动播放；未设置时使用全局配置（默认 true）。
     * 关闭后进入视频页不自动起播，可点击播放器中心/底部按钮手动播放。
     */
    public PreviewInfoPhotoDialog setVideoAutoPlayEnabled(boolean enabled) {
        this.videoAutoPlayEnabled = enabled;
        return this;
    }

    /**
     * 本次预览视频是否自动播放（单次优先，否则全局）。
     */
    public boolean isVideoAutoPlayEnabled() {
        return videoAutoPlayEnabled != null
                ? videoAutoPlayEnabled
                : PreviewGalleryConfig.isGlobalVideoAutoPlayEnabled();
    }

    /**
     * 设置本次预览底部操作栏样式，仅当前 Dialog 生效。
     */
    public PreviewInfoPhotoDialog setActionSheetConfig(@Nullable PreviewActionSheetConfig actionSheetConfig) {
        this.actionSheetConfig = actionSheetConfig;
        return this;
    }

    @NonNull
    public PreviewActionSheetConfig getEffectiveActionSheetConfig() {
        if (actionSheetConfig != null) {
            return actionSheetConfig;
        }
        PreviewActionSheetConfig global = PreviewGalleryConfig.getGlobalActionSheetConfig();
        return global != null ? global : PreviewActionSheetConfig.empty();
    }

    /**
     * 设置本次识码配置；null 表示使用全局配置。
     */
    public PreviewInfoPhotoDialog setQrCodeConfig(@Nullable QrCodeConfig qrCodeConfig) {
        this.qrCodeConfig = qrCodeConfig;
        return this;
    }

    @NonNull
    public QrCodeConfig getEffectiveQrCodeConfig() {
        return qrCodeConfig != null ? qrCodeConfig : QrCodeConfig.getGlobal();
    }

    @NonNull
    public QrCodeDetector getQrCodeDetector() {
        return qrCodeDetector;
    }

    /**
     * 自定义识码结果处理。return true 已消费；false 回落默认（若未关闭）。
     */
    public PreviewInfoPhotoDialog setOnQrCodeActionListener(
            @Nullable OnQrCodeActionListener onQrCodeActionListener) {
        this.onQrCodeActionListener = onQrCodeActionListener;
        return this;
    }

    @Nullable
    public OnQrCodeActionListener getOnQrCodeActionListener() {
        return onQrCodeActionListener;
    }

    /**
     * 只定制黑名单命中后的处理。return true 已处理，不再弹默认风险说明；
     * false 仍阻止打开并使用默认说明。未命中黑名单的链接不会进入此回调。
     */
    public PreviewInfoPhotoDialog setOnQrCodeRiskListener(
            @Nullable OnQrCodeRiskListener onQrCodeRiskListener) {
        this.onQrCodeRiskListener = onQrCodeRiskListener;
        return this;
    }

    @Nullable
    public OnQrCodeRiskListener getOnQrCodeRiskListener() {
        return onQrCodeRiskListener;
    }

    /**
     * @param config 样式配置，null 时恢复默认
     */
    public PreviewInfoPhotoDialog setConfig(@Nullable PreviewInfoConfig config) {
        this.config = config == null ? PreviewInfoConfig.defaults() : config;
        return this;
    }

    @NonNull
    public PreviewInfoConfig getConfig() {
        return config;
    }

    public PreviewInfoPhotoDialog setLocationEnabled(boolean enabled) {
        config.setLocationEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setViewAllEnabled(boolean enabled) {
        config.setViewAllEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setNavEnabled(boolean enabled) {
        config.setNavEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setTitleEnabled(boolean enabled) {
        config.setTitleEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setTimeEnabled(boolean enabled) {
        config.setTimeEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setLocationTextEnabled(boolean enabled) {
        config.setLocationTextEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setPrevCircleBackgroundEnabled(boolean enabled) {
        config.setPrevCircleBackgroundEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setNextCircleBackgroundEnabled(boolean enabled) {
        config.setNextCircleBackgroundEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setViewAllCircleBackgroundEnabled(boolean enabled) {
        config.setViewAllCircleBackgroundEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setNavCircleBackgroundEnabled(boolean enabled) {
        config.setNavCircleBackgroundEnabled(enabled);
        return this;
    }

    public PreviewInfoPhotoDialog setLocationIcon(@Nullable Drawable locationIcon) {
        config.setLocationIcon(locationIcon);
        return this;
    }

    public PreviewInfoPhotoDialog setLocationIcon(@DrawableRes int locationIconRes) {
        return setLocationIcon(ContextCompat.getDrawable(getContext(), locationIconRes));
    }

    public PreviewInfoPhotoDialog setLocationCanSelected(boolean locationCanSelected) {
        config.setLocationCanSelected(locationCanSelected);
        return this;
    }

    public PreviewInfoPhotoDialog setLocationSelectedIcon(@Nullable Drawable locationSelectedIcon) {
        config.setLocationSelectedIcon(locationSelectedIcon);
        return this;
    }

    public PreviewInfoPhotoDialog setLocationSelectedIcon(@DrawableRes int locationSelectedIconRes) {
        return setLocationSelectedIcon(ContextCompat.getDrawable(getContext(), locationSelectedIconRes));
    }

    public PreviewInfoPhotoDialog setPrevIcon(@Nullable Drawable prevIcon) {
        config.setPrevIcon(prevIcon);
        return this;
    }

    public PreviewInfoPhotoDialog setPrevIcon(@DrawableRes int prevIconRes) {
        return setPrevIcon(ContextCompat.getDrawable(getContext(), prevIconRes));
    }

    public PreviewInfoPhotoDialog setNextIcon(@Nullable Drawable nextIcon) {
        config.setNextIcon(nextIcon);
        return this;
    }

    public PreviewInfoPhotoDialog setNextIcon(@DrawableRes int nextIconRes) {
        return setNextIcon(ContextCompat.getDrawable(getContext(), nextIconRes));
    }

    public PreviewInfoPhotoDialog setViewAllIcon(@Nullable Drawable viewAllIcon) {
        config.setViewAllIcon(viewAllIcon);
        return this;
    }

    public PreviewInfoPhotoDialog setViewAllIcon(@DrawableRes int viewAllIconRes) {
        return setViewAllIcon(ContextCompat.getDrawable(getContext(), viewAllIconRes));
    }

    public PreviewInfoPhotoDialog setNavBackground(@Nullable Drawable navBackground) {
        config.setNavBackground(navBackground);
        return this;
    }

    public PreviewInfoPhotoDialog setTitleTextSizeSp(float titleTextSizeSp) {
        config.setTitleTextSizePx((float) DensityUtil.sp2px(getContext(), titleTextSizeSp));
        return this;
    }

    public PreviewInfoPhotoDialog setTitleTextColor(@ColorInt int titleTextColor) {
        config.setTitleTextColor(titleTextColor);
        return this;
    }

    public PreviewInfoPhotoDialog setTimeTextSizeSp(float timeTextSizeSp) {
        config.setTimeTextSizePx((float) DensityUtil.sp2px(getContext(), timeTextSizeSp));
        return this;
    }

    public PreviewInfoPhotoDialog setTimeTextColor(@ColorInt int timeTextColor) {
        config.setTimeTextColor(timeTextColor);
        return this;
    }

    public PreviewInfoPhotoDialog setLocationTextSizeSp(float locationTextSizeSp) {
        config.setLocationTextSizePx((float) DensityUtil.sp2px(getContext(), locationTextSizeSp));
        return this;
    }

    public PreviewInfoPhotoDialog setLocationTextColor(@ColorInt int locationTextColor) {
        config.setLocationTextColor(locationTextColor);
        return this;
    }

    public PreviewInfoPhotoDialog setTitleTimeSpacingDp(float spacingDp) {
        config.setTitleTimeSpacingPx(DensityUtil.dp2px(getContext(), spacingDp));
        return this;
    }

    public PreviewInfoPhotoDialog setTimeLocationSpacingDp(float spacingDp) {
        config.setTimeLocationSpacingPx(DensityUtil.dp2px(getContext(), spacingDp));
        return this;
    }

    public PreviewInfoPhotoDialog setLocationIconSizeDp(float sizeDp) {
        config.setLocationIconSizePx(DensityUtil.dp2px(getContext(), sizeDp));
        return this;
    }

    public PreviewInfoPhotoDialog setNavIconSizeDp(float sizeDp) {
        config.setNavIconSizePx(DensityUtil.dp2px(getContext(), sizeDp));
        return this;
    }

    public PreviewInfoPhotoDialog setViewAllIconSizeDp(float sizeDp) {
        config.setViewAllIconSizePx(DensityUtil.dp2px(getContext(), sizeDp));
        return this;
    }

    public PreviewInfoPhotoDialog setAlbumTitle(@Nullable String albumTitle) {
        config.setAlbumTitle(albumTitle);
        return this;
    }

    /**
     * @param listener 定位图标点击回调
     */
    public PreviewInfoPhotoDialog setOnLocationClickListener(@Nullable OnLocationClickListener listener) {
        this.onLocationClickListener = listener;
        return this;
    }

    /**
     * @param listener 「查看全部」回调，不设置时打开内置相册
     */
    public PreviewInfoPhotoDialog setOnViewAllClickListener(@Nullable OnViewAllClickListener listener) {
        this.onViewAllClickListener = listener;
        return this;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.act_dialog_preview_info);
        Window window = getWindow();
        if (window != null) {
            window.setLayout(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT);
            WindowCompat.setDecorFitsSystemWindows(window, false);
        }
        View root = findViewById(R.id.cl_preview_info);
        viewPager = findViewById(R.id.preview_info_viewPager);
        ivPrev = findViewById(R.id.iv_preview_prev);
        ivNext = findViewById(R.id.iv_preview_next);
        applyStyle(root);
        if (window != null) {
            int bgColor = config.getBackgroundColor() != null
                    ? config.getBackgroundColor()
                    : PreviewInfoConfig.DEFAULT_BACKGROUND_COLOR;
            applyImmersiveSystemBarIcons(window, bgColor);
        }
        setCanceledOnTouchOutside(false);
        bindClicks();
        initPageAdapter();
        if (position < 0 || position >= imageInfos.size()) {
            position = 0;
        }
        if (!imageInfos.isEmpty()) {
            viewPager.setCurrentItem(position, false);
        }
        updateNavVisibility();
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int pos) {
                position = pos;
                updateNavVisibility();
                if (pageAdapter != null) {
                    pageAdapter.onPreviewPageSelected(pos);
                }
            }
        });
        applyWindowInsets(root);
    }

    /**
     * 按 {@link PreviewInfoConfig} 应用 Dialog 外壳样式（背景、左右翻页）。
     * 定位图标与底部三行由 {@link PreviewInfoMetaBinder} 在 item 内应用。
     */
    private void applyStyle(@Nullable View root) {
        int bgColor = config.getBackgroundColor() != null
                ? config.getBackgroundColor()
                : PreviewInfoConfig.DEFAULT_BACKGROUND_COLOR;
        if (root != null) {
            root.setBackgroundColor(bgColor);
        }
        if (config.getPrevIcon() != null) {
            ivPrev.setImageDrawable(config.getPrevIcon());
        }
        if (config.getNextIcon() != null) {
            ivNext.setImageDrawable(config.getNextIcon());
        }
        applyCircleIconBackground(ivPrev, config.isPrevCircleBackgroundEnabled());
        applyCircleIconBackground(ivNext, config.isNextCircleBackgroundEnabled());
        applyIconSize(ivPrev, config.getNavIconSizePx());
        applyIconSize(ivNext, config.getNavIconSizePx());
    }

    private void applyCircleIconBackground(ShapeableImageView view, boolean enabled) {
        if (!enabled) {
            view.setBackground(null);
            view.setClipToOutline(false);
            return;
        }
        Drawable background = config.getNavBackground();
        if (background != null && background.getConstantState() != null) {
            view.setBackground(background.getConstantState().newDrawable().mutate());
        } else if (background != null) {
            view.setBackground(background.mutate());
        } else {
            view.setBackgroundResource(R.drawable.bg_preview_nav_circle);
        }
        view.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        view.setClipToOutline(true);
    }

    /**
     * @param view   图标
     * @param sizePx 宽高，单位 px；为空或小于等于 0 时不改
     */
    private void applyIconSize(View view, @Nullable Integer sizePx) {
        if (sizePx == null || sizePx <= 0) {
            return;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp != null) {
            lp.width = sizePx;
            lp.height = sizePx;
            view.setLayoutParams(lp);
        }
    }

    /**
     * 绑定左右翻页点击。定位 / 下载 / 查看全部在 ViewPager item 内绑定。
     */
    private void bindClicks() {
        ivPrev.setOnClickListener(v -> {
            if (position > 0) {
                viewPager.setCurrentItem(position - 1, true);
            }
        });
        ivNext.setOnClickListener(v -> {
            if (position < imageInfos.size() - 1) {
                viewPager.setCurrentItem(position + 1, true);
            }
        });
    }

    /**
     * 未自定义「查看全部」时，打开内置宫格相册
     */
    private void openDefaultAlbum() {
        new PreviewAlbumDialog(getContext())
                .setImages(imageInfos)
                .setCurrentPosition(position)
                .setAlbumTitle(config.getAlbumTitle())
                .setPlaceholderImage(placeholderImage)
                .setErrorImage(errorImage)
                .setOnItemClickListener((dialog, item, pos) -> {
                    dialog.dismiss();
                    if (pos >= 0 && pos < imageInfos.size()) {
                        viewPager.setCurrentItem(pos, false);
                    }
                })
                .show();
    }

    @SuppressLint("NotifyDataSetChanged")
    /**
     * 创建或刷新大图适配器
     */
    private void initPageAdapter() {
        if (pageAdapter == null) {
            pageAdapter = new PreviewInfoViewPagerAdapter(this);
            pageAdapter.setList(imageInfos);
            pageAdapter.setCurrentPage(position);
            viewPager.setAdapter(pageAdapter);
        } else {
            pageAdapter.setList(imageInfos);
            pageAdapter.setCurrentPage(position);
            pageAdapter.notifyDataSetChanged();
        }
        // 限制离屏页，降低多视频同时占用
        viewPager.setOffscreenPageLimit(1);
    }

    /**
     * 第一张隐藏上一张，最后一张隐藏下一张，只有一张时两个都隐藏
     */
    private void updateNavVisibility() {
        boolean showNav = config.isNavEnabled() && imageInfos.size() > 1;
        ivPrev.setVisibility(showNav && position > 0 ? View.VISIBLE : View.GONE);
        ivNext.setVisibility(showNav && position < imageInfos.size() - 1 ? View.VISIBLE : View.GONE);
    }

    /**
     * 将系统栏 inset 分发给 item（定位 top / 信息与操作区 bottom）。
     */
    private void applyWindowInsets(@NonNull View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            metaTopInsetPx = bars.top;
            actionBottomInsetPx = bars.bottom;
            if (pageAdapter != null && position >= 0 && position < imageInfos.size()) {
                pageAdapter.notifyItemChanged(position);
            }
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    /**
     * 右上角定位图标点击。
     * <p>{@code selected}：开启 {@link PreviewInfoConfig#isLocationCanSelected()} 时为切换后的选中态；
     * 未开启时为条目当前选中态（默认 false）。</p>
     */
    public interface OnLocationClickListener {
        /**
         * @param dialog   当前预览弹窗
         * @param item     当前条目
         * @param position 当前下标
         * @param selected 点击后的选中态
         */
        void onLocationClick(@NonNull PreviewInfoPhotoDialog dialog,
                             @Nullable PreviewInfoBean item,
                             int position,
                             boolean selected);
    }

    /**
     * 右下角「查看全部」点击。未设置时打开内置仿微信相册。
     */
    public interface OnViewAllClickListener {
        /**
         * @param dialog   当前预览弹窗
         * @param items    全部预览条目
         * @param position 当前下标
         */
        void onViewAllClick(@NonNull PreviewInfoPhotoDialog dialog,
                            @NonNull List<PreviewInfoBean> items,
                            int position);
    }

    // region PreviewInfoMetaHost

    @NonNull
    @Override
    public PreviewInfoConfig getPreviewInfoConfig() {
        return config;
    }

    @Nullable
    @Override
    public Drawable getLocationNormalIcon() {
        if (config.getLocationIcon() != null) {
            return config.getLocationIcon();
        }
        return ContextCompat.getDrawable(getContext(), R.drawable.ic_preview_location);
    }

    /**
     * 选中态定位图标：优先自定义；未配置时用未选中图标（或默认图）染色为主题色。
     */
    @Nullable
    @Override
    public Drawable getLocationSelectedIcon() {
        if (config.getLocationSelectedIcon() != null) {
            return config.getLocationSelectedIcon();
        }
        int primary = ThemeAttrs.primary(getContext());
        Drawable tinted;
        if (config.getLocationIcon() != null) {
            Drawable base = config.getLocationIcon();
            Drawable src = base.getConstantState() != null
                    ? base.getConstantState().newDrawable()
                    : base;
            tinted = DrawableUtil.withTint(src, primary);
        } else {
            tinted = DrawableUtil.withTint(getContext(), R.drawable.ic_preview_location, primary);
        }
        config.setLocationSelectedIcon(tinted);
        return tinted;
    }

    @Override
    public int getMetaTopInsetPx() {
        return metaTopInsetPx;
    }

    @Override
    public int getMetaBottomInsetPx() {
        return actionBottomInsetPx;
    }

    @Override
    public void onLocationIconClick(@Nullable PreviewInfoBean item, int position, boolean selected) {
        this.position = position;
        if (onLocationClickListener != null) {
            onLocationClickListener.onLocationClick(this, item, position, selected);
        }
    }

    // endregion

    // region PreviewItemActionHost

    @Override
    public boolean isDownloadActionVisible() {
        return config == null || config.isDownloadEnabled();
    }

    @Override
    public boolean isDownloadConfirmEnabled() {
        return config != null && config.isDownloadConfirmEnabled();
    }

    @Override
    public boolean canSaveCurrentMedia() {
        return canSaveImage;
    }

    @Override
    public void onDownloadAction(int adapterPosition) {
        if (!canSaveImage || pageAdapter == null) {
            return;
        }
        pageAdapter.saveCurrentItem(adapterPosition, isDownloadConfirmEnabled());
    }

    @Override
    public boolean isViewAllActionVisible() {
        return config == null || config.isViewAllEnabled();
    }

    @Override
    public void onViewAllAction(int adapterPosition) {
        if (imageInfos.isEmpty()) {
            return;
        }
        position = adapterPosition;
        if (onViewAllClickListener != null) {
            onViewAllClickListener.onViewAllClick(this, imageInfos, adapterPosition);
            return;
        }
        openDefaultAlbum();
    }

    @Override
    public Drawable getViewAllActionIcon() {
        return config != null ? config.getViewAllIcon() : null;
    }

    @Override
    public Integer getActionIconSizePx() {
        return config != null ? config.getViewAllIconSizePx() : null;
    }

    @Override
    public boolean isActionCircleBackgroundEnabled() {
        return config == null || config.isViewAllCircleBackgroundEnabled();
    }

    @Override
    public Drawable getActionCircleBackground() {
        return config != null ? config.getNavBackground() : null;
    }

    @Override
    public int getActionBottomInsetPx() {
        return actionBottomInsetPx;
    }

    public void requestSaveCurrent() {
        onDownloadAction(position);
    }

    // endregion

    @Override
    public void dismiss() {
        qrCodeDetector.cancelAll();
        if (pageAdapter != null) {
            pageAdapter.releaseAllPlayers();
        }
        super.dismiss();
    }

    /**
     * 按预览背景亮度切换系统栏图标，保证亮色主题下黑底预览仍用浅色图标。
     *
     * @param window          Dialog 窗口
     * @param backgroundColor 预览背景色
     */
    private static void applyImmersiveSystemBarIcons(@NonNull Window window, int backgroundColor) {
        boolean darkIcons = ThemeUtils.isColorLight(backgroundColor);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(darkIcons);
        controller.setAppearanceLightNavigationBars(darkIcons);
    }
}
