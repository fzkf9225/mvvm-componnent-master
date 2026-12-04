package io.coderf.arklab.common.widget.gallery;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.shuyu.gsyvideoplayer.GSYVideoManager;

import io.coderf.arklab.common.enums.AttachmentTypeEnum;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.common.utils.common.LivePhotoInfo;
import io.coderf.arklab.common.widget.customview.LivePhotoView;
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetConfig;
import io.coderf.arklab.common.widget.gallery.attacher.PhotoViewAttacher;
import io.coderf.arklab.common.widget.gallery.config.PreviewGalleryZoomConfig;
import io.coderf.arklab.common.widget.gallery.impl.PhotoView;
import io.coderf.arklab.common.qrcode.action.OnQrCodeActionListener;
import io.coderf.arklab.common.qrcode.action.OnQrCodeRiskListener;
import io.coderf.arklab.common.widget.gallery.helper.PreviewLongPressHelper;
import io.coderf.arklab.common.qrcode.model.QrCodeConfig;
import io.coderf.arklab.common.qrcode.decode.QrCodeDetector;
import io.coderf.arklab.common.widget.video.ArkVideoPlayerView;
import io.coderf.arklab.common.widget.video.VideoPlayerConfig;
import io.coderf.arklab.common.widget.video.VideoPlayerViewHelper;
import io.coderf.arklab.core.utils.FileUtil;

/**
 * 大图预览中图片 / 实况 / 视频的绑定与释放公共逻辑。
 * <p>
 * {@link io.coderf.arklab.common.widget.gallery.adapter.PreviewViewPagerAdapter} 与
 * {@link io.coderf.arklab.common.widget.gallery.adapter.PreviewInfoViewPagerAdapter} 共用，避免双份拷贝。
 * 预览策略：实况关按住播、仅胶囊点击；视频用 {@link VideoPlayerConfig#previewDefaults()} 页内播放。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/11/25
 * @updated 2026/12/4 8:54
 */
public final class PreviewMediaBinder {

    /** ViewPager item：图片 / 实况 */
    public static final int VIEW_TYPE_IMAGE = 10;
    /** ViewPager item：视频 */
    public static final int VIEW_TYPE_VIDEO = 11;

    private PreviewMediaBinder() {
    }

    /**
     * 根据附件类型判断是否视频（与历史 Adapter 判定一致）。
     */
    public static boolean isVideo(@NonNull Context context,
                                  @Nullable String fileType,
                                  @Nullable String path) {
        return AttachmentTypeEnum.VIDEO == AttachmentUtil.getMediaType(context, fileType, path);
    }

    /**
     * 大图预览实况 / 静图绑定：关闭整页按住播放，保留左下角胶囊点击；长按保存 / 识码。
     */
    public static void bindImageOrLive(@NonNull LivePhotoView livePhoto,
                                       @Nullable String path,
                                       @Nullable LivePhotoInfo liveInfo,
                                       @Nullable Drawable placeholder,
                                       @Nullable Drawable error,
                                       @Nullable PreviewGalleryZoomConfig zoomConfig,
                                       boolean canSave,
                                       @Nullable PreviewActionSheetConfig saveConfig,
                                       @Nullable Runnable onSaveConfirm,
                                       @Nullable PhotoViewAttacher.OnPhotoTapListener onPhotoTap) {
        bindImageOrLive(livePhoto, path, liveInfo, placeholder, error, zoomConfig,
                canSave, saveConfig, onSaveConfirm, onPhotoTap,
                QrCodeConfig.disabled(), null, null, null);
    }

    /**
     * @param qrConfig          识码配置（默认开启见 {@link QrCodeConfig#defaults()}）
     * @param qrDetector        识码器；Dialog 级实例，dismiss 时 cancelAll
     * @param qrActionListener  可选自定义处理；未消费且 defaultActionEnabled 时走默认
     * @param qrRiskListener    黑名单命中时的单独处理；未消费则弹默认风险说明
     */
    public static void bindImageOrLive(@NonNull LivePhotoView livePhoto,
                                       @Nullable String path,
                                       @Nullable LivePhotoInfo liveInfo,
                                       @Nullable Drawable placeholder,
                                       @Nullable Drawable error,
                                       @Nullable PreviewGalleryZoomConfig zoomConfig,
                                       boolean canSave,
                                       @Nullable PreviewActionSheetConfig saveConfig,
                                       @Nullable Runnable onSaveConfirm,
                                       @Nullable PhotoViewAttacher.OnPhotoTapListener onPhotoTap,
                                       @NonNull QrCodeConfig qrConfig,
                                       @Nullable QrCodeDetector qrDetector,
                                       @Nullable OnQrCodeActionListener qrActionListener,
                                       @Nullable OnQrCodeRiskListener qrRiskListener) {
        livePhoto.setAllowParentInterceptOnEdge(true);
        livePhoto.applyZoomConfig(zoomConfig);
        livePhoto.setHoldToPlayEnabled(false);
        livePhoto.setOnMotionAvailabilityListener(null);
        livePhoto.bind(path, liveInfo, placeholder, error, true);

        PhotoView photoView = livePhoto.getPhotoView();
        if (onPhotoTap != null) {
            photoView.setOnPhotoTapListener(onPhotoTap);
        }
        photoView.setOnLongClickListener(v -> PreviewLongPressHelper.handle(
                v,
                photoView,
                path,
                canSave,
                saveConfig,
                onSaveConfirm,
                qrConfig,
                qrDetector,
                qrActionListener,
                qrRiskListener
        ));
    }

    /**
     * 绑定预览内嵌视频：GSY 自带封面，单击画面暂停/播放，无旋转全屏。
     *
     * @param player   播放器
     * @param path     视频地址
     * @param title    标题（预览默认不展示，仅 setUp 需要）
     * @param autoPlay 是否立即起播（仅当前页建议 true）
     */
    public static void bindVideoPlayer(@NonNull ArkVideoPlayerView player,
                                       @Nullable String path,
                                       @Nullable String title,
                                       boolean autoPlay) {
        if (TextUtils.isEmpty(path)) {
            releaseVideoPlayer(player);
            return;
        }
        boolean local = isLocalPath(path);
        VideoPlayerConfig config = VideoPlayerConfig.previewDefaults()
                .setCacheEnable(!local);
        String safeTitle = TextUtils.isEmpty(title) ? FileUtil.getFileName(path) : title;
        VideoPlayerViewHelper.setupPlayer(player, path, !local, safeTitle, path, config);
        if (autoPlay) {
            VideoPlayerViewHelper.startPlay(player);
        }
    }

    /**
     * 暂停播放（翻页离开当前视频页时调用）。
     */
    public static void pauseVideoPlayer(@Nullable ArkVideoPlayerView player) {
        if (player == null) {
            return;
        }
        try {
            player.onVideoPause();
        } catch (Exception ignore) {
        }
    }

    /**
     * 释放单个播放器资源（recycle / dismiss）。
     */
    public static void releaseVideoPlayer(@Nullable ArkVideoPlayerView player) {
        if (player == null) {
            return;
        }
        try {
            player.onVideoPause();
        } catch (Exception ignore) {
        }
        try {
            player.release();
        } catch (Exception ignore) {
        }
    }

    /**
     * Dialog 关闭时释放全部 GSY 视频（多页预览兜底）。
     */
    public static void releaseAllGsyVideos() {
        try {
            GSYVideoManager.releaseAllVideos();
        } catch (Exception ignore) {
        }
    }

    /**
     * 绑定视频页左上角关闭按钮（仅视频 layout 有）。
     */
    public static void bindVideoCloseButton(@Nullable View closeButton, @Nullable Runnable onClose) {
        if (closeButton == null) {
            return;
        }
        if (onClose == null) {
            closeButton.setOnClickListener(null);
            return;
        }
        closeButton.setOnClickListener(v -> onClose.run());
    }

    private static boolean isLocalPath(@NonNull String path) {
        return path.startsWith("/")
                || path.startsWith("file://")
                || path.startsWith("content://")
                || path.startsWith("android.resource://");
    }
}
