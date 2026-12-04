package io.coderf.arklab.common.widget.gallery.config;

import android.app.Application;

import androidx.annotation.Nullable;

import io.coderf.arklab.common.widget.dialog.PreviewActionSheetConfig;
import io.coderf.arklab.common.qrcode.model.QrCodeConfig;

/**
 * 大图预览全局配置，在 {@link Application#onCreate()} 中初始化。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/4 8:54
 */
public final class PreviewGalleryConfig {

    /**
     * 全局缩放配置
     */
    private static volatile PreviewGalleryZoomConfig sGlobalZoomConfig = PreviewGalleryZoomConfig.defaults();
    /**
     * 全局预览底部操作栏样式，为空时使用内置默认
     */
    @Nullable
    private static volatile PreviewActionSheetConfig sGlobalActionSheetConfig;
    /**
     * 预览视频是否自动播放，默认 true；关闭后需点击播放器手动起播
     */
    private static volatile boolean sGlobalVideoAutoPlayEnabled = true;
    /**
     * 全局识码配置；默认开启，长按当前图触发
     */
    private static volatile QrCodeConfig sGlobalQrCodeConfig = QrCodeConfig.defaults();

    private PreviewGalleryConfig() {
    }

    /**
     * 在 Application 中设置全局缩放配置，只需调用一次。
     *
     * @param zoomConfig 全局缩放配置，不能为空
     */
    public static void init(PreviewGalleryZoomConfig zoomConfig) {
        if (zoomConfig == null) {
            throw new IllegalArgumentException("zoomConfig cannot be null");
        }
        sGlobalZoomConfig = zoomConfig;
    }

    /**
     * @param application 保留 Application 参数，便于与项目其他 Config 初始化方式一致
     * @param zoomConfig  全局缩放配置，不能为空
     */
    public static void init(Application application, PreviewGalleryZoomConfig zoomConfig) {
        init(zoomConfig);
    }

    /**
     * 当前全局缩放配置
     */
    public static PreviewGalleryZoomConfig getGlobalZoomConfig() {
        return sGlobalZoomConfig;
    }

    /**
     * 设置全局预览底部操作栏样式；未设置时使用 {@link PreviewActionSheetConfig} 内置默认。
     *
     * @param config 全局操作栏配置，null 表示恢复内置默认
     */
    public static void setGlobalActionSheetConfig(@Nullable PreviewActionSheetConfig config) {
        sGlobalActionSheetConfig = config;
    }

    @Nullable
    public static PreviewActionSheetConfig getGlobalActionSheetConfig() {
        return sGlobalActionSheetConfig;
    }

    /**
     * 设置全局「预览视频自动播放」。默认 true。
     * 单次 Dialog 可用 {@code setVideoAutoPlayEnabled} 覆盖。
     */
    public static void setGlobalVideoAutoPlayEnabled(boolean enabled) {
        sGlobalVideoAutoPlayEnabled = enabled;
    }

    /**
     * 全局预览视频是否自动播放。
     */
    public static boolean isGlobalVideoAutoPlayEnabled() {
        return sGlobalVideoAutoPlayEnabled;
    }

    /**
     * 设置全局识码配置。null 时恢复 {@link QrCodeConfig#defaults()}。
     */
    public static void setGlobalQrCodeConfig(@Nullable QrCodeConfig config) {
        sGlobalQrCodeConfig = config != null ? config : QrCodeConfig.defaults();
    }

    /**
     * 全局识码配置（默认开启）。
     */
    public static QrCodeConfig getGlobalQrCodeConfig() {
        QrCodeConfig cfg = sGlobalQrCodeConfig;
        return cfg != null ? cfg : QrCodeConfig.defaults();
    }
}
