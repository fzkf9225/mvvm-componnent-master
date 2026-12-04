package io.coderf.arklab.common.widget.gallery;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import com.google.android.material.imageview.ShapeableImageView;
import android.widget.LinearLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.viewpager2.widget.ViewPager2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import io.coderf.arklab.common.R;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.enums.AttachmentTypeEnum;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.common.utils.common.DrawableUtil;
import io.coderf.arklab.core.utils.FileUtil;
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetConfig;
import io.coderf.arklab.common.widget.gallery.adapter.PreviewViewPagerAdapter;
import io.coderf.arklab.common.widget.gallery.config.PreviewGalleryConfig;
import io.coderf.arklab.common.widget.gallery.config.PreviewGalleryZoomConfig;
import io.coderf.arklab.common.qrcode.action.OnQrCodeActionListener;
import io.coderf.arklab.common.qrcode.action.OnQrCodeRiskListener;
import io.coderf.arklab.common.qrcode.model.QrCodeConfig;
import io.coderf.arklab.common.qrcode.decode.QrCodeDetector;

/**
 * created by fz 2024/12/20
 * 大图预览dialog，支持视频预览，但是默认为图片，如果希望是视频的话必须提前指定AttachmentBean的type
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/4 11:29
 */
public class PreviewPhotoDialog extends Dialog implements io.coderf.arklab.common.widget.gallery.inter.PreviewItemActionHost {
    public final static String TAG = PreviewPhotoDialog.class.getSimpleName();
    /**
     * 图片集合
     */
    private List<AttachmentBean> imageInfos = new ArrayList<>();
    /**
     * 大图预览控件
     */
    private ViewPager2 viewPager;
    /**
     * 下面的点
     */
    private LinearLayout llPoint;
    /**
     * 适配器
     */
    private PreviewViewPagerAdapter pageAdapter;
    /**
     * 当前位置
     */
    private int position = 0;
    /**
     * 是否可以保存图片，默认为true
     */
    private boolean canSaveImage = true;
    /** 右下角下载按钮是否显示，默认 true */
    private boolean showDownloadButton = true;
    /** 点击下载是否先弹出确认 Dialog，默认 false（直接下载） */
    private boolean downloadConfirmEnabled = false;
    /**
     * 选中原点样式
     */
    private Drawable drawableResCurrent = null;
    /**
     * 未选原点样式
     */
    private Drawable drawableResNormal = null;
    /**
     * 触摸事件
     */
    private float startX, startY;
    /**
     * 触摸时间
     */
    private long downTime;
    /**
     * 占位图
     */
    protected Drawable placeholderImage;
    /**
     * 错误图
     */
    protected Drawable errorImage;
    /**
     * 单次预览缩放配置，为 null 时使用 {@link PreviewGalleryConfig} 全局配置
     */
    private PreviewGalleryZoomConfig zoomConfig;
    /**
     * 单次底部操作栏配置，为 null 时使用全局或内置默认
     */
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
     * 使用默认预览主题创建
     *
     * @param context 上下文
     */
    public PreviewPhotoDialog(Context context) {
        this(context, R.style.PreviewPhotoDialog);
    }

    /**
     * @param context    上下文
     * @param themeResId 对话框主题
     */
    public PreviewPhotoDialog(Context context, int themeResId) {
        super(context, themeResId);
        drawableResCurrent = DrawableUtil.createCircleDrawable(ContextCompat.getColor(context, R.color.white),
                DensityUtil.dp2px(context, 6));
        drawableResNormal = DrawableUtil.createCircleDrawable(ContextCompat.getColor(context, R.color.gray),
                DensityUtil.dp2px(context, 6));
    }

    /**
     * @param context      上下文
     * @param canSaveImage 是否允许长按保存
     */
    public PreviewPhotoDialog(Context context, boolean canSaveImage) {
        this(context, R.style.PreviewPhotoDialog);
        this.canSaveImage = canSaveImage;
    }

    /**
     * @param context    上下文
     * @param imageInfos 预览列表，视频需要提前指定附件类型
     * @param position   初始下标
     */
    public PreviewPhotoDialog(Context context, List<AttachmentBean> imageInfos, int position) {
        this(context, R.style.PreviewPhotoDialog);
        this.imageInfos = imageInfos;
        if (this.imageInfos == null) {
            this.imageInfos = new ArrayList<>();
        }
        this.position = position;
    }

    /**
     * @param context      上下文
     * @param imageInfos   预览列表
     * @param canSaveImage 是否允许长按保存
     * @param position     初始下标
     */
    public PreviewPhotoDialog(Context context, List<AttachmentBean> imageInfos, boolean canSaveImage, int position) {
        this(context, R.style.PreviewPhotoDialog);
        this.imageInfos = imageInfos;
        if (this.imageInfos == null) {
            this.imageInfos = new ArrayList<>();
        }
        this.canSaveImage = canSaveImage;
        this.position = position;
    }

    /**
     * 设置打开时显示的下标
     *
     * @param position 从 0 开始
     */
    public PreviewPhotoDialog currentPosition(int position) {
        this.position = position;
        return this;
    }

    /**
     * 设置预览列表
     *
     * @param imageInfoList 附件列表，null 会当成空列表
     */
    public PreviewPhotoDialog setImages(List<AttachmentBean> imageInfoList) {
        this.imageInfos = imageInfoList;
        if (this.imageInfos == null) {
            this.imageInfos = new ArrayList<>();
        }
        return this;
    }

    public boolean isCanSaveImage() {
        return canSaveImage;
    }

    /**
     * @param canSaveImage 是否允许长按保存
     */
    public PreviewPhotoDialog setCanSaveImage(boolean canSaveImage) {
        this.canSaveImage = canSaveImage;
        return this;
    }

    public boolean isShowDownloadButton() {
        return showDownloadButton;
    }

    /**
     * 是否显示右下角下载按钮（仿微信）。与 {@link #setCanSaveImage(boolean)} 独立。
     */
    public PreviewPhotoDialog setShowDownloadButton(boolean showDownloadButton) {
        this.showDownloadButton = showDownloadButton;
        return this;
    }

    public boolean isDownloadConfirmEnabled() {
        return downloadConfirmEnabled;
    }

    /**
     * 点击右下角下载时是否先弹出保存确认弹窗。
     * 默认 {@code false}：直接下载；{@code true}：先弹出底部操作栏确认。
     */
    public PreviewPhotoDialog setDownloadConfirmEnabled(boolean downloadConfirmEnabled) {
        this.downloadConfirmEnabled = downloadConfirmEnabled;
        return this;
    }

    /**
     * 在 {@link #show()} 之前调整本次预览。占位图、错误图、缩放、保存弹窗、指示点都在这里设置。
     */
    public interface OnConfigureListener {
        /**
         * @param dialog 即将显示的预览弹窗
         */
        void onConfigure(@NonNull PreviewPhotoDialog dialog);
    }

    public Drawable getErrorImage() {
        return errorImage;
    }

    public Drawable getPlaceholderImage() {
        return placeholderImage;
    }

    /**
     * 用单个图片路径创建预览列表
     *
     * @param image 图片路径或地址
     */
    public PreviewPhotoDialog createImageInfo(String image) {
        AttachmentBean attachmentBean = new AttachmentBean();
        attachmentBean.setFileType(AttachmentTypeEnum.IMAGE.typeValue);
        attachmentBean.setPath(image);
        attachmentBean.setRelativePath(image);
        attachmentBean.setFileName(FileUtil.getFileName(image));
        imageInfos = List.of(attachmentBean);
        return this;
    }

    /**
     * @param imageRes 单张本地图片资源
     */
    public PreviewPhotoDialog createImageResInfo(@DrawableRes int imageRes) {
        return createImageResInfo(List.of(imageRes));
    }

    /**
     * @param imageResList 本地图片资源列表
     */
    public PreviewPhotoDialog createImageResInfo(@DrawableRes List<Integer> imageResList) {
        imageInfos = AttachmentUtil.drawableResToAttachmentList(getContext(), imageResList);
        return this;
    }

    /**
     * @param image 多张图片路径
     */
    public PreviewPhotoDialog createImageInfo(String... image) {
        if (image == null) {
            return null;
        }
        return createImageInfo(Arrays.asList(image));
    }

    /**
     * @param uri 多个图片 Uri
     */
    public PreviewPhotoDialog createUriImageInfo(Uri... uri) {
        if (uri == null) {
            return null;
        }
        return createUriImageInfo(Arrays.asList(uri));
    }

    /**
     * @param images 图片路径列表
     */
    public PreviewPhotoDialog createImageInfo(List<String> images) {
        if (images == null) {
            return null;
        }
        imageInfos = images.stream().map(item -> {
            AttachmentBean attachmentBean = new AttachmentBean();
            attachmentBean.setFileType(AttachmentTypeEnum.IMAGE.typeValue);
            attachmentBean.setPath(item);
            attachmentBean.setRelativePath(item);
            attachmentBean.setFileName(FileUtil.getFileName(item));
            return attachmentBean;
        }).collect(Collectors.toList());
        return this;
    }

    /**
     * @param images 图片 Uri 列表
     */
    public PreviewPhotoDialog createUriImageInfo(List<Uri> images) {
        if (images == null) {
            return null;
        }
        imageInfos = AttachmentUtil.uriListToAttachmentList(images);
        return this;
    }

    /**
     * @param drawableResCurrent 当前页指示点样式
     */
    public PreviewPhotoDialog setDrawableResCurrent(Drawable drawableResCurrent) {
        this.drawableResCurrent = drawableResCurrent;
        return this;
    }

    /**
     * @param drawableResNormal 非当前页指示点样式
     */
    public PreviewPhotoDialog setDrawableResNormal(Drawable drawableResNormal) {
        this.drawableResNormal = drawableResNormal;
        return this;
    }

    /**
     * @param placeholderImage 加载中的占位图
     */
    public PreviewPhotoDialog setPlaceholderImage(Drawable placeholderImage) {
        this.placeholderImage = placeholderImage;
        return this;
    }

    /**
     * @param errorImage 加载失败图
     */
    public PreviewPhotoDialog setErrorImage(Drawable errorImage) {
        this.errorImage = errorImage;
        return this;
    }

    /**
     * 设置本次预览的缩放配置，仅当前 Dialog 生效；未设置时使用全局配置。
     */
    public PreviewPhotoDialog setZoomConfig(PreviewGalleryZoomConfig zoomConfig) {
        this.zoomConfig = zoomConfig;
        return this;
    }

    /**
     * 返回本次预览实际使用的缩放配置（单次优先，否则全局）。
     */
    public PreviewGalleryZoomConfig getEffectiveZoomConfig() {
        return zoomConfig != null ? zoomConfig : PreviewGalleryConfig.getGlobalZoomConfig();
    }

    /**
     * 设置本次预览视频是否自动播放；未设置时使用全局配置（默认 true）。
     * 关闭后进入视频页不自动起播，可点击播放器中心/底部按钮手动播放。
     */
    public PreviewPhotoDialog setVideoAutoPlayEnabled(boolean enabled) {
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
    public PreviewPhotoDialog setActionSheetConfig(@Nullable PreviewActionSheetConfig actionSheetConfig) {
        this.actionSheetConfig = actionSheetConfig;
        return this;
    }

    /**
     * 返回本次预览实际使用的底部操作栏配置（单次优先，其次全局，最后内置默认）。
     */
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
    public PreviewPhotoDialog setQrCodeConfig(@Nullable QrCodeConfig qrCodeConfig) {
        this.qrCodeConfig = qrCodeConfig;
        return this;
    }

    @NonNull
    public QrCodeConfig getEffectiveQrCodeConfig() {
        return qrCodeConfig != null ? qrCodeConfig : PreviewGalleryConfig.getGlobalQrCodeConfig();
    }

    @NonNull
    public QrCodeDetector getQrCodeDetector() {
        return qrCodeDetector;
    }

    /**
     * 自定义识码结果处理。return true 已消费；false 回落默认（若未关闭）。
     */
    public PreviewPhotoDialog setOnQrCodeActionListener(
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
    public PreviewPhotoDialog setOnQrCodeRiskListener(
            @Nullable OnQrCodeRiskListener onQrCodeRiskListener) {
        this.onQrCodeRiskListener = onQrCodeRiskListener;
        return this;
    }

    @Nullable
    public OnQrCodeRiskListener getOnQrCodeRiskListener() {
        return onQrCodeRiskListener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.act_dialog_pic);
        if (getWindow() != null) {
            getWindow().setLayout(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT);
        }
        View root = findViewById(R.id.fl_pic);
        if (root != null) {
            root.setBackgroundColor(Color.BLACK);
        }
        viewPager = findViewById(R.id.preview_viewPager);
        llPoint = findViewById(R.id.ll_point);
        initPageAdapter();
        viewPager.setCurrentItem(position);
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int pos) {
                super.onPageSelected(pos);
                if (llPoint.getChildCount() > 0) {
                    llPoint.getChildAt(pos).setBackground(drawableResCurrent);
                    if (position >= 0 && position < llPoint.getChildCount() && position != pos) {
                        llPoint.getChildAt(position).setBackground(drawableResNormal);
                    }
                }
                position = pos;
                if (pageAdapter != null) {
                    pageAdapter.onPreviewPageSelected(pos);
                }
            }
        });
        //用于拦截ViewPager2的触摸事件，但是无效
//        viewPager.setOnTouchListener(onViewPagerTouchListener);
    }

    /**
     * 这个方法用来判断是否拦截ViewPager的触摸时间，但是不知道为什么无效不执行
     */
    private final View.OnTouchListener onViewPagerTouchListener = new View.OnTouchListener() {
        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouch(View v, MotionEvent event) {
            int pointerCount = event.getPointerCount();  // 获取当前触摸点的数量
            switch (event.getAction() & MotionEvent.ACTION_MASK) {
                case MotionEvent.ACTION_DOWN:
                    // 记录按下的时间和位置
                    downTime = System.currentTimeMillis();
                    startX = event.getX();
                    startY = event.getY();
                    return false;
                case MotionEvent.ACTION_MOVE:
                    // 如果是单指且滑动距离超过100，允许ViewPager2处理事件
                    if (pointerCount == 1) {
                        float deltaX = Math.abs(event.getX() - startX);
                        float deltaY = Math.abs(event.getY() - startY);
                        long duration = System.currentTimeMillis() - downTime;

                        // 满足单指且横向滑动超过100，且时间超过300毫秒
                        if (duration > 300 && deltaX > 100 && deltaY < 50) {
                            return false;  // ViewPager2可以处理事件
                        }
                    }
                    // 如果是双指触摸，或者超过双指触摸，拦截事件交给子View
                    return pointerCount < 2;  // 拦截事件交给子View

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    // 单击且时间小于300毫秒，拦截事件交给子View
                    long upTime = System.currentTimeMillis();
                    return upTime - downTime > 300;  // 拦截事件交给子View
            }
            return false;
        }
    };

    /***
     * 初始化viewpager适配器
     */
    @SuppressLint("NotifyDataSetChanged")
    private void initPageAdapter() {
        initPoint();
        if (pageAdapter == null) {
            pageAdapter = new PreviewViewPagerAdapter(this);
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
     * 按图片数量创建底部指示点，只有一张时隐藏
     */
    private void initPoint() {
        llPoint.removeAllViews();
        if (imageInfos.size() > 1) {
            llPoint.setVisibility(View.VISIBLE);
        } else {
            llPoint.setVisibility(View.INVISIBLE);
        }
        IntStream.range(0, imageInfos.size()).forEach(i -> {
            ShapeableImageView round = new ShapeableImageView(getContext());
            if (i == position) {
                round.setBackground(drawableResCurrent);
            } else {
                round.setBackground(drawableResNormal);
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, -2);
            params.leftMargin = DensityUtil.dp2px(getContext(), 8f);
            llPoint.addView(round, params);
        });
    }

    // region PreviewItemActionHost

    @Override
    public boolean isDownloadActionVisible() {
        return showDownloadButton;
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
        pageAdapter.saveCurrentItem(adapterPosition, downloadConfirmEnabled);
    }

    @Override
    public boolean isViewAllActionVisible() {
        return false;
    }

    @Override
    public void onViewAllAction(int adapterPosition) {
        // 普通预览无「查看全部」
    }

    /**
     * @deprecated 请走 {@link #onDownloadAction(int)}；保留给外部若有直接调用
     */
    @Deprecated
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
}


