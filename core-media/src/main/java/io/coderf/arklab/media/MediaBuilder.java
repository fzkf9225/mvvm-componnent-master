package io.coderf.arklab.media;

import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.os.Environment;
import android.text.SpannableString;
import android.text.TextUtils;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.lifecycle.LifecycleOwner;

import org.jetbrains.annotations.NotNull;

import java.io.File;

import io.coderf.arklab.media.enums.MediaPickerTypeEnum;
import io.coderf.arklab.media.utils.MediaUtil;
import io.coderf.arklab.media.compress.image.ImageCompressOptions;
import io.coderf.arklab.media.compress.image.ImageOutputFormat;
import io.coderf.arklab.media.compress.video.VideoCompressOptions;
import io.coderf.arklab.media.compress.video.VideoExportPreset;
import io.coderf.arklab.media.listener.MediaListener;
import io.coderf.arklab.media.listener.OnDialogInterfaceClickListener;

/**
 * mediaUtil配置类
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2021/2/7 9:10
 */
public class MediaBuilder {
    /**
     * 系统相机拍照默认 MIME 类型
     */
    public static final String DEFAULT_CAPTURE_IMAGE_MIME_TYPE = "image/jpeg";
    /**
     * 系统相机拍照默认文件扩展名（含点号）
     */
    public static final String DEFAULT_CAPTURE_IMAGE_EXTENSION = ".jpg";
    /**
     * 系统相机录像默认 MIME 类型
     */
    public static final String DEFAULT_CAPTURE_VIDEO_MIME_TYPE = "video/mp4";
    /**
     * 系统相机录像默认文件扩展名（含点号）
     */
    public static final String DEFAULT_CAPTURE_VIDEO_EXTENSION = ".mp4";
    /**
     * FileProvider authority 默认后缀，完整值为 {@code packageName + FILE_PROVIDER_SUFFIX}
     */
    public static final String FILE_PROVIDER_SUFFIX = ".FileProvider";
    /** 图片默认长边上限（px） */
    public static final int DEFAULT_IMAGE_MAX_LONG_SIDE = 1920;
    /** 图片默认目标体积（kb） */
    public static final int DEFAULT_IMAGE_TARGET_SIZE_KB = 200;
    /** 图片默认跳过压缩阈值（kb） */
    public static final int DEFAULT_IMAGE_SKIP_UNDER_KB = 200;

    /**
     * 设置视频拍摄时长，单位：秒
     */
    public int maxVideoTime = 30;
    /**
     * 视频导出档位（4.0）
     */
    private VideoExportPreset videoPreset = VideoExportPreset.MEDIUM;
    /**
     * 视频压缩完整 Options；preset / timeout / skip 仍可被分项 setter 覆盖
     */
    @Nullable
    private VideoCompressOptions videoCompressOptions;
    /**
     * lifecycle绑定
     */
    private LifecycleOwner lifecycleOwner;
    /**
     * 最大相册选择数量
     */
    public int imageMaxSelectedCount = MediaHelper.DEFAULT_ALBUM_MAX_COUNT;
    /**
     * 最大视频选择数量
     */
    public int videoMaxSelectedCount = MediaHelper.DEFAULT_VIDEO_MAX_COUNT;
    /**
     * 最大音频选择数量
     */
    public int audioMaxSelectedCount = MediaHelper.DEFAULT_AUDIO_MAX_COUNT;
    /**
     * 最大文件选择数量
     */
    public int fileMaxSelectedCount = MediaHelper.DEFAULT_FILE_MAX_COUNT;
    /**
     * 最大文图片和视频选择数量，同时选择图片和视频
     */
    public int mediaMaxSelectedCount = MediaHelper.DEFAULT_MEDIA_MAX_COUNT;
    /** 图片目标体积 kb */
    private int imageTargetSizeKb = DEFAULT_IMAGE_TARGET_SIZE_KB;
    /** 图片小于该 kb 跳过压缩 */
    private int imageSkipUnderKb = DEFAULT_IMAGE_SKIP_UNDER_KB;
    /** 图片长边上限 px；0 表示不强行限制 */
    private int imageMaxLongSide = DEFAULT_IMAGE_MAX_LONG_SIDE;
    /**
     * 完整图片 Options；非 null 时优先。
     */
    @Nullable
    private ImageCompressOptions imageCompressOptions;
    /**
     * 视频小于该大小则跳过压缩，单位 kb。默认 0 表示不跳过（保持现有「始终压缩」行为）
     */
    private int videoSkipCompressUnderKb = 0;
    /**
     * 单次视频压缩超时时间，单位毫秒。
     * 默认 120秒 表示启用超时；大于 0 时超时后回调失败。
     */
    private long videoCompressTimeoutMs = 120_000L;
    /**
     * FileProvider authority；为空时使用 {@code packageName + .FileProvider}
     */
    @Nullable
    private String fileProviderAuthority;

    private Context mContext;
    /**
     * 水印文字
     */
    private String waterMark;
    /**
     * 水印文字大小，单位 px，默认 32
     */
    private float waterMarkTextSize = 32f;
    /**
     * 水印文字颜色，默认浅灰色
     */
    private @ColorInt int waterMarkTextColor = Color.rgb(169, 169, 169);
    /**
     * 文件格式，默认所有，只在file类型选择时才有效
     */
    private String[] fileType;
    /**
     * 图片格式，默认所有，只在image类型选择时才有效
     */
    private String[] imageType;
    /**
     * 图片格式和视频，默认所有，只在image/video两种类型选择时才有效
     */
    private String[] mediaType;
    /**
     * 音频格式，默认所有，只在音频类型选择时才有效
     */
    private String[] audioType;
    /**
     * 视频格式，默认所有，只在video类型选择时才有效
     */
    private String[] videoType;
    /**
     * 是否将拍摄的图片和视频保存到公共目录，默认false
     */
    private boolean savePublicPath = true;
    /**
     * 是否显示加载dialog
     */
    private boolean showLoading = true;
    /**
     * 图片子目录
     */
    private String imageSubPath;
    /**
     * 视频子目录
     */
    private String videoSubPath;
    /**
     * 图片选择数量监听
     */
    private MediaListener imageSelectedListener;
    /**
     * 视频选择数量监听
     */
    private MediaListener videoSelectedListener;
    /**
     * 图片+视频选择数量监听
     */
    private MediaListener imageAndVideoSelectedListener;
    /**
     * 多媒体音频选择数量监听
     */
    private MediaListener audioSelectedListener;
    /**
     * 文件选择数量监听
     */
    private MediaListener fileSelectedListener;
    /**
     * 是否展示请求权限前的dialog
     */
    private boolean isShowPermissionDialog = true;
    /**
     * 请求权限前的dialog确认按钮文字颜色
     */
    private String permissionPositiveText;
    /**
     * 请求权限前的dialog取消按钮文字
     */
    private String permissionNegativeText;
    /**
     * 请求权限前的dialog提示文字，优先级高于permissionMessage
     */
    private SpannableString permissionSpannableContent;
    /**
     * 请求权限前的dialog提示文字
     */
    private String permissionMessage;
    /**
     * 请求权限前的dialog确认按钮点击事件
     */
    private OnDialogInterfaceClickListener onPermissionPositiveClickListener;
    /**
     * 请求权限前的dialog取消按钮点击事件
     */
    private OnDialogInterfaceClickListener onPermissionNegativeClickListener;
    /**
     * 请求权限前的dialog确认按钮文字颜色；未通过 setter 设置时跟随布局/主题语义色
     */
    private @ColorInt int permissionPositiveTextColor;
    private boolean hasPermissionPositiveTextColor;
    /**
     * 请求权限前的dialog取消按钮文字颜色；未通过 setter 设置时跟随布局/主题语义色
     */
    private @ColorInt int permissionNegativeTextColor;
    private boolean hasPermissionNegativeTextColor;
    /**
     * 选择器类型，默认为DEFAULT，枚举MediaPickerTypeEnum
     */
    private MediaPickerTypeEnum chooseType = MediaPickerTypeEnum.DEFAULT;
    /**
     * 系统相机拍照完成后是否写入姿态/GPS 等到 EXIF（失败则跳过，不影响回调）
     */
    private boolean writeCaptureExifMetadata = false;
    /**
     * 开启拍照 EXIF 时，是否在打开相机前申请定位权限（用于写入经纬度/海拔）
     */
    private boolean requestCaptureExifLocationPermission = true;
    /**
     * 拍照 EXIF 定位权限：是否展示授权前说明弹窗（与 {@link #isShowPermissionDialog} 独立）
     */
    private boolean showCaptureExifPermissionDialog = true;
    private String captureExifPermissionPositiveText;
    private String captureExifPermissionNegativeText;
    private SpannableString captureExifPermissionSpannableContent;
    private String captureExifPermissionMessage;
    private String captureExifPermissionDeniedMessage;
    /**
     * 系统相机拍照输出 MIME 类型，默认 {@link #DEFAULT_CAPTURE_IMAGE_MIME_TYPE}
     */
    private String captureImageMimeType = DEFAULT_CAPTURE_IMAGE_MIME_TYPE;
    /**
     * 系统相机拍照输出文件扩展名（含点号），默认 {@link #DEFAULT_CAPTURE_IMAGE_EXTENSION}
     */
    private String captureImageExtension = DEFAULT_CAPTURE_IMAGE_EXTENSION;
    /**
     * 系统相机录像输出 MIME 类型，默认 {@link #DEFAULT_CAPTURE_VIDEO_MIME_TYPE}
     */
    private String captureVideoMimeType = DEFAULT_CAPTURE_VIDEO_MIME_TYPE;
    /**
     * 系统相机录像输出文件扩展名（含点号），默认 {@link #DEFAULT_CAPTURE_VIDEO_EXTENSION}
     */
    private String captureVideoExtension = DEFAULT_CAPTURE_VIDEO_EXTENSION;
    private boolean showCaptureExifPermissionDeniedTip = true;
    private OnDialogInterfaceClickListener onCaptureExifPermissionPositiveClickListener;
    private OnDialogInterfaceClickListener onCaptureExifPermissionNegativeClickListener;
    private @ColorInt int captureExifPermissionPositiveTextColor;
    private boolean hasCaptureExifPermissionPositiveTextColor;
    private @ColorInt int captureExifPermissionNegativeTextColor;
    private boolean hasCaptureExifPermissionNegativeTextColor;

    public MediaBuilder(@NotNull Context context) {
        this.mContext = context;
        initDefaultStrings(context);
    }

    /**
     * 从字符串资源加载 dialog 默认文案，跟随系统语言（values / values-zh）。
     */
    private void initDefaultStrings(@NonNull Context context) {
        permissionPositiveText = context.getString(R.string.media_go_to_authorization);
        permissionNegativeText = context.getString(R.string.media_cancel);
        permissionMessage = context.getString(R.string.media_permission_message);
        captureExifPermissionPositiveText = context.getString(R.string.media_go_to_authorization);
        captureExifPermissionNegativeText = context.getString(R.string.media_capture_exif_permission_negative_text);
        captureExifPermissionMessage = context.getString(R.string.media_capture_exif_permission_message);
        captureExifPermissionDeniedMessage = context.getString(R.string.media_capture_exif_permission_denied_message);
    }

    public int getAudioMaxSelectedCount() {
        return audioMaxSelectedCount;
    }

    public MediaBuilder setAudioMaxSelectedCount(int audioMaxSelectedCount) {
        this.audioMaxSelectedCount = audioMaxSelectedCount;
        return this;
    }

    public Context getContext() {
        return mContext;
    }

    public void setContext(Context mContext) {
        this.mContext = mContext;
    }

    /**
     * 是否展示请求权限前的dialog
     * @return true展示，默认展示
     */
    public boolean isShowPermissionDialog() {
        return isShowPermissionDialog;
    }

    /**
     * 设置是否展示请求权限前的dialog
     * @param showPermissionDialog true展示，默认展示
     * @return MediaBuilder
     */
    public MediaBuilder setShowPermissionDialog(boolean showPermissionDialog) {
        isShowPermissionDialog = showPermissionDialog;
        return this;
    }

    /**
     * 获取请求权限前的dialog取消按钮文字内容
     * @return 确认按钮文字内容
     */
    public String getPermissionNegativeText() {
        return permissionNegativeText;
    }

    /**
     * 设置请求权限前的dialog确认按钮文字内容
     * @param permissionNegativeText 确认按钮文字内容
     * @return MediaBuilder
     */
    public MediaBuilder setPermissionNegativeText(String permissionNegativeText) {
        this.permissionNegativeText = permissionNegativeText;
        return this;
    }

    /**
     * 获取请求权限前的dialog确认按钮文字内容
     * @return 确认按钮文字内容
     */
    public String getPermissionPositiveText() {
        return permissionPositiveText;
    }

    /**
     * 获取请求权限前的dialog确认按钮文字内容
     * @param permissionPositiveText 确认按钮文字内容
     * @return MediaBuilder
     */
    public MediaBuilder setPermissionPositiveText(String permissionPositiveText) {
        this.permissionPositiveText = permissionPositiveText;
        return this;
    }

    /**
     * 获取请求权限前的dialog提示内容，优先级高于permissionMessage
     * @return 确认按钮文字颜色
     */
    public SpannableString getPermissionSpannableContent() {
        return permissionSpannableContent;
    }

    /**
     * 设置请求权限前的dialog提示内容，优先级高于permissionMessage
     * @param permissionSpannableContent 确认按钮文字颜色
     * @return MediaBuilder
     */
    public MediaBuilder setPermissionSpannableContent(SpannableString permissionSpannableContent) {
        this.permissionSpannableContent = permissionSpannableContent;
        return this;
    }

    /**
     * 获取请求权限前的dialog提示文字，优先级低于permissionSpannableContent
     * @return 确认按钮文字颜色
     */
    public String getPermissionMessage() {
        return permissionMessage;
    }

    /**
     * 设置请求权限前的dialog提示文字，优先级低于permissionSpannableContent
     * @param permissionMessage 确认按钮文字颜色
     * @return MediaBuilder
     */
    public MediaBuilder setPermissionMessage(String permissionMessage) {
        this.permissionMessage = permissionMessage;
        return this;
    }

    /**
     * 获取请求权限前的dialog确认按钮点击事件
     * @return 确认按钮点击事件
     */
    public OnDialogInterfaceClickListener getOnPermissionPositiveClickListener() {
        return onPermissionPositiveClickListener;
    }

    /**
     * 设置请求权限前的dialog确认按钮点击事件
     * @param onPermissionPositiveClickListener 点击事件
     * @return this
     */
    public MediaBuilder setOnPermissionPositiveClickListener(OnDialogInterfaceClickListener onPermissionPositiveClickListener) {
        this.onPermissionPositiveClickListener = onPermissionPositiveClickListener;
        return this;
    }

    /**
     * 获取请求权限前的dialog取消按钮点击事件
     * @return 取消按钮点击事件
     */
    public OnDialogInterfaceClickListener getOnPermissionNegativeClickListener() {
        return onPermissionNegativeClickListener;
    }

    /**
     * 设置请求权限前的dialog取消按钮点击事件
     * @param onPermissionNegativeClickListener 点击事件
     * @return this
     */
    public MediaBuilder setOnPermissionNegativeClickListener(OnDialogInterfaceClickListener onPermissionNegativeClickListener) {
        this.onPermissionNegativeClickListener = onPermissionNegativeClickListener;
        return this;
    }

    /**
     * 是否自定义了权限确认按钮文字颜色（未设置则走主题语义色）
     */
    public boolean hasPermissionPositiveTextColor() {
        return hasPermissionPositiveTextColor;
    }

    /**
     * 获取请求权限前的dialog确认按钮文字颜色
     * @return 确认按钮文字颜色
     */
    public @ColorInt int getPermissionPositiveTextColor() {
        return permissionPositiveTextColor;
    }

    /**
     * 设置请求权限前的dialog确认按钮文字颜色
     */
    public MediaBuilder setPermissionPositiveTextColor(@ColorInt int permissionPositiveTextColor) {
        this.permissionPositiveTextColor = permissionPositiveTextColor;
        this.hasPermissionPositiveTextColor = true;
        return this;
    }

    /**
     * 是否自定义了权限取消按钮文字颜色（未设置则走主题语义色）
     */
    public boolean hasPermissionNegativeTextColor() {
        return hasPermissionNegativeTextColor;
    }

    /**
     * 获取请求权限前的dialog取消按钮文字颜色
     * @return 取消按钮文字颜色
     */
    public @ColorInt int getPermissionNegativeTextColor() {
        return permissionNegativeTextColor;
    }

    /**
     * 设置请求权限前的dialog取消按钮文字颜色
     * @param permissionNegativeTextColor 取消按钮文字颜色
     * @return this
     */
    public MediaBuilder setPermissionNegativeTextColor(@ColorInt int permissionNegativeTextColor) {
        this.permissionNegativeTextColor = permissionNegativeTextColor;
        this.hasPermissionNegativeTextColor = true;
        return this;
    }

    /**
     * 最大可选文件数量
     * @return 最大可选文件数量
     */
    public int getFileMaxSelectedCount() {
        return fileMaxSelectedCount;
    }

    /**
     * 设置最大可选文件数量
     * @param fileMaxSelectedCount 最大可选文件数量
     * @return this
     */
    public MediaBuilder setFileMaxSelectedCount(int fileMaxSelectedCount) {
        this.fileMaxSelectedCount = fileMaxSelectedCount;
        return this;
    }

    /**
     * 最大可选图片、视频数量
     * @return 最大可选图片、视频数量
     */
    public int getMediaMaxSelectedCount() {
        return mediaMaxSelectedCount;
    }

    /**
     * 设置最大可选图片、视频数量
     * @param mediaMaxSelectedCount 最大可选图片、视频数量
     * @return this
     */
    public MediaBuilder setMediaMaxSelectedCount(int mediaMaxSelectedCount) {
        this.mediaMaxSelectedCount = mediaMaxSelectedCount;
        return this;
    }

    /**
     * 设置图片子目录
     * @param subPath 子目录地址
     * @return 新的父路径
     */
    public MediaBuilder setDefaultImageSubPath(String subPath) {
        imageSubPath = subPath;
        return this;
    }

    /**
     * 文件选择器的文件类型
     * @return 数组
     */
    public String[] getFileType() {
        return fileType;
    }

    /**
     * 设置文件类型，file选择时有效
     * @param fileType 默认为所有
     * @return this
     */
    public MediaBuilder setFileType(String[] fileType) {
        this.fileType = fileType;
        return this;
    }

    /**
     * 音频选择器的文件类型
     * @return 数组
     */
    public String[] getAudioType() {
        return audioType;
    }

    /**
     * 设置音频类型，audio选择时有效
     * @param audioType 默认为所有
     * @return this
     */
    public MediaBuilder setAudioType(String[] audioType) {
        this.audioType = audioType;
        return this;
    }

    /**
     * 视频选择器的文件类型
     * @return 数组
     */
    public String[] getVideoType() {
        return videoType;
    }

    /**
     * 设置视频类型，video选择时有效
     * @param videoType 默认为所有
     * @return this
     */
    public MediaBuilder setVideoType(String[] videoType) {
        this.videoType = videoType;
        return this;
    }

    /**
     * 图片选择器的文件类型
     * @return 数组
     */
    public String[] getImageType() {
        return imageType;
    }

    /**
     * 设置图片类型，image选择时有效
     * @param imageType 默认为所有
     * @return this
     */
    public MediaBuilder setImageType(String[] imageType) {
        this.imageType = imageType;
        return this;
    }

    /**
     * 图片和视频选择器的文件类型
     * @return 数组
     */
    public String[] getMediaType() {
        return mediaType;
    }

    /**
     * 媒体选择器的文件类型。图片和视频的类型
     * @param mediaType 默认为所有
     * @return this
     */
    public MediaBuilder setMediaType(String[] mediaType) {
        this.mediaType = mediaType;
        return this;
    }

    /**
     * 绑定生命周期
     * @param lifecycleOwner LifeCycle对象
     * @return this
     */
    public MediaBuilder bindLifeCycle(LifecycleOwner lifecycleOwner) {
        this.lifecycleOwner = lifecycleOwner;
        return this;
    }

    /**
     * 设置视频子目录地址
     * @param subPath 子目录地址
     * @return 新的父路径
     */
    public MediaBuilder setDefaultVideoSubPath(String subPath) {
        if (TextUtils.isEmpty(subPath)) {
            return this;
        }
        videoSubPath = subPath;
        return this;
    }

    /**
     * 是否保存到公共目录
     * true代表保存到公共目录
     */
    public MediaBuilder setSavePublic(boolean isPublic) {
        this.savePublicPath = isPublic;
        return this;
    }

    /**
     * 获取视频选择数量监听
     * @return 返回视频已选择的数量
     */
    public MediaListener getVideoSelectedListener() {
        return videoSelectedListener;
    }
    /**
     * 设置图片选择数量监听
     * @param videoSelectedListener 监听
     * @return this
     */
    public MediaBuilder setVideoSelectedListener(MediaListener videoSelectedListener) {
        this.videoSelectedListener = videoSelectedListener;
        return this;
    }

    /**
     * 获取图片选择数量监听
     * @return 获取图片已选择的数量
     */
    public MediaListener getImageSelectedListener() {
        return imageSelectedListener;
    }

    /**
     * 获取图片选择数量监听
     * @param imageListener 监听
     * @return this
     */
    public MediaBuilder setImageSelectedListener(MediaListener imageSelectedListener) {
        this.imageSelectedListener = imageSelectedListener;
        return this;
    }

    /**
     * 获取图片和视频选择数量监听
     * @return 获取图片和视频已选择的数量
     */
    public MediaListener getImageAndVideoSelectedListener() {
        return imageAndVideoSelectedListener;
    }

    /**
     * 设置图片和视频选择数量监听
     * @param imageAndVideoSelectedListener 监听
     * @return this
     */
    public MediaBuilder setImageAndVideoSelectedListener(MediaListener imageAndVideoSelectedListener) {
        this.imageAndVideoSelectedListener = imageAndVideoSelectedListener;
        return this;
    }

    /**
     * 获取音频选择数量监听
     * @return 获取音频已选择的数量
     */
    public MediaListener getAudioSelectedListener() {
        return audioSelectedListener;
    }

    /**
     * 获取音频选择数量监听
     * @param audioSelectedListener 监听
     * @return this
     */
    public MediaBuilder setAudioSelectedListener(MediaListener audioSelectedListener) {
        this.audioSelectedListener = audioSelectedListener;
        return this;
    }

    /**
     * 获取文件选择数量监听
     * @return 获取文件已选择的数量
     */
    public MediaListener getFileSelectedListener() {
        return fileSelectedListener;
    }

    /**
     * 获取文件选择数量监听
     * @param fileSelectedListener 监听
     * @return this
     */
    public MediaBuilder setFileSelectedListener(MediaListener fileSelectedListener) {
        this.fileSelectedListener = fileSelectedListener;
        return this;
    }

    /**
     * 选择类型，枚举MediaPickerTypeEnum
     * @param chooseType 默认为0，PICK_TYPE-1 DEFAULT_TYPE-0(默认的选择传统选择器)
     * @return this
     */
    public MediaBuilder setChooseType(MediaPickerTypeEnum chooseType) {
        this.chooseType = chooseType;
        return this;
    }

    /**
     * 设置水印文字
     * @param waterMark 水印文字
     * @return this
     */
    public MediaBuilder setWaterMark(String waterMark) {
        this.waterMark = waterMark;
        return this;
    }

    /**
     * 水印文字
     * @return 水印文字
     */
    public String getWaterMark() {
        return waterMark;
    }

    /**
     * 设置水印文字大小
     *
     * @param waterMarkTextSize 文字大小，单位 px
     * @return this
     */
    public MediaBuilder setWaterMarkTextSize(float waterMarkTextSize) {
        if (waterMarkTextSize > 0) {
            this.waterMarkTextSize = waterMarkTextSize;
        }
        return this;
    }

    /**
     * 水印文字大小
     *
     * @return 文字大小，单位 px
     */
    public float getWaterMarkTextSize() {
        return waterMarkTextSize;
    }

    /**
     * 设置水印文字颜色
     *
     * @param waterMarkTextColor 文字颜色
     * @return this
     */
    public MediaBuilder setWaterMarkTextColor(@ColorInt int waterMarkTextColor) {
        this.waterMarkTextColor = waterMarkTextColor;
        return this;
    }

    /**
     * 水印文字颜色
     *
     * @return 文字颜色
     */
    public @ColorInt int getWaterMarkTextColor() {
        return waterMarkTextColor;
    }

    /**
     * 图片子目录，示例：/coderf/image
     * @return 子目录
     */
    public String getImageSubPath() {
        return imageSubPath;
    }

    /**
     * 视频子目录，示例：/coderf/video
     * @return 子目录
     */
    public String getVideoSubPath() {
        return videoSubPath;
    }

    /**
     * 是否保存到公共目录
     * @return true代表保存到公共目录
     */
    public boolean isSavePublicPath() {
        return savePublicPath;
    }

    /**
     * 图片输出目录，根据设置的savePublicPath和imageSubPath等拼接输出付目录
     * @return 图片输出目录
     */
    public String getImageOutPutPath() {
        if (savePublicPath) {
            if (TextUtils.isEmpty(imageSubPath)) {
                return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).getAbsolutePath() + File.separator + MediaUtil.getDefaultBasePath(mContext) + File.separator + "image";
            } else {
                return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).getAbsolutePath() + File.separator + imageSubPath;
            }
        } else {
            if (TextUtils.isEmpty(imageSubPath)) {
                return mContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES) + File.separator + "image";
            } else {
                return mContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES) + File.separator + imageSubPath;
            }
        }
    }

    /**
     * 视频输出目录，根据设置的savePublicPath和videoSubPath等拼接输出付目录
     * @return 视频输出目录
     */
    public String getVideoOutPutPath() {
        if (savePublicPath) {
            if (TextUtils.isEmpty(videoSubPath)) {
                return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).getAbsolutePath() + File.separator + MediaUtil.getDefaultBasePath(mContext) + File.separator + "video";
            } else {
                return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).getAbsolutePath() + File.separator + videoSubPath;
            }
        } else {
            if (TextUtils.isEmpty(videoSubPath)) {
                return mContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES) + File.separator + "video";
            } else {
                return mContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES) + File.separator + videoSubPath;
            }
        }
    }

    /**
     * 图片目标体积（kb）。默认 200。
     */
    public MediaBuilder setImageTargetSizeKb(int targetSizeKb) {
        this.imageTargetSizeKb = Math.max(1, targetSizeKb);
        this.imageCompressOptions = null;
        return this;
    }

    /**
     * 小于该 kb 则跳过图片压缩。默认 200。
     */
    public MediaBuilder setImageSkipUnderKb(int skipUnderKb) {
        this.imageSkipUnderKb = Math.max(0, skipUnderKb);
        this.imageCompressOptions = null;
        return this;
    }

    /**
     * 图片长边上限（px）。0 表示不强行限制长边。默认 1920。
     */
    public MediaBuilder setImageMaxLongSide(int maxLongSide) {
        this.imageMaxLongSide = Math.max(0, maxLongSide);
        this.imageCompressOptions = null;
        return this;
    }

    /**
     * 一次性设置图片压缩 Options。
     */
    public MediaBuilder setImageCompressOptions(@Nullable ImageCompressOptions options) {
        this.imageCompressOptions = options;
        if (options != null) {
            this.imageTargetSizeKb = Math.max(1, options.getTargetSizeKb());
            this.imageSkipUnderKb = Math.max(0, options.getSkipUnderKb());
            this.imageMaxLongSide = Math.max(0, options.getMaxLongSide());
        }
        return this;
    }

    /**
     * 视频小于该大小则跳过压缩（单位 kb）。0 表示不跳过，与历史行为一致。
     *
     * @param videoSkipCompressUnderKb 阈值 kb，小于 0 按 0 处理
     * @return this
     */
    public MediaBuilder setVideoSkipCompressUnderKb(int videoSkipCompressUnderKb) {
        this.videoSkipCompressUnderKb = Math.max(0, videoSkipCompressUnderKb);
        return this;
    }

    /**
     * 单次视频压缩超时（毫秒）。0 表示不超时；大于 0 时超时后回调压缩失败。
     * 建议相册高分辨率/HEVC 场景设置 60_000～180_000。
     *
     * @param videoCompressTimeoutMs 超时毫秒，小于 0 按 0 处理
     * @return this
     */
    public MediaBuilder setVideoCompressTimeoutMs(long videoCompressTimeoutMs) {
        this.videoCompressTimeoutMs = Math.max(0L, videoCompressTimeoutMs);
        return this;
    }

    /**
     * 自定义 FileProvider authority。空则使用 {@code packageName.FileProvider}。
     * 宿主 App 的 authority 不是默认值时需要设置，否则拍照/压缩 Uri 会失败。
     *
     * @param fileProviderAuthority 完整 authority
     * @return this
     */
    public MediaBuilder setFileProviderAuthority(@Nullable String fileProviderAuthority) {
        this.fileProviderAuthority = TextUtils.isEmpty(fileProviderAuthority) ? null : fileProviderAuthority;
        return this;
    }

    /**
     * 相册最大选择数量
     *
     * @param imageMaxSelectedCount 最大选择的图片数量，最多9张
     * @return this
     */
    public MediaBuilder setImageMaxSelectedCount(int imageMaxSelectedCount) {
        this.imageMaxSelectedCount = imageMaxSelectedCount;
        return this;
    }

    /**
     * 相册最大选择数量
     *
     * @param videoMaxSelectedCount 最大选择的图片数量，最多9张
     * @return this
     */
    public MediaBuilder setVideoMaxSelectedCount(int videoMaxSelectedCount) {
        this.videoMaxSelectedCount = videoMaxSelectedCount;
        return this;
    }

    /**
     * 视频最大时长
     * @param maxVideoTime 单位秒
     * @return  this
     */
    public MediaBuilder setMaxVideoTime(int maxVideoTime) {
        this.maxVideoTime = maxVideoTime;
        return this;
    }

    /**
     * 视频导出档位（替代旧 VideoQualityEnum）。
     *
     * @param videoPreset LOW / MEDIUM / HIGH
     * @return this
     */
    public MediaBuilder setVideoPreset(VideoExportPreset videoPreset) {
        this.videoPreset = videoPreset == null ? VideoExportPreset.MEDIUM : videoPreset;
        this.videoCompressOptions = null;
        return this;
    }

    /**
     * 一次性设置视频压缩 Options（优先于分项 setter 中的 preset）。
     */
    public MediaBuilder setVideoCompressOptions(@Nullable VideoCompressOptions options) {
        this.videoCompressOptions = options;
        if (options != null) {
            this.videoPreset = options.getPreset();
            this.videoSkipCompressUnderKb = Math.max(0, options.getSkipUnderKb());
            this.videoCompressTimeoutMs = Math.max(0L, options.getTimeoutMs());
        }
        return this;
    }

    /**
     * 是否显示加载框
     * @return this
     */
    public boolean isShowLoading() {
        return showLoading;
    }

    /**
     * 是否显示加载框
     * @param showLoading true-显示
     * @return this
     */
    public MediaBuilder setShowLoading(boolean showLoading) {
        this.showLoading = showLoading;
        return this;
    }

    /**
     * 获取LifeCycle
     * @return LifecycleOwner
     */
    public LifecycleOwner getLifecycleOwner() {
        return lifecycleOwner;
    }

    /**
     * 获取视频最大时长
     * @return 单位描
     */
    public int getMaxVideoTime() {
        return maxVideoTime;
    }

    /**
     * 获取视频导出档位。
     */
    public VideoExportPreset getVideoPreset() {
        return videoPreset == null ? VideoExportPreset.MEDIUM : videoPreset;
    }

    @Nullable
    public VideoCompressOptions getVideoCompressOptions() {
        return videoCompressOptions;
    }

    /**
     * 解析最终视频压缩参数（Options 对象优先，否则由分项字段组装）。
     */
    @NonNull
    public VideoCompressOptions resolvedVideoCompressOptions() {
        if (videoCompressOptions != null) {
            return videoCompressOptions;
        }
        return new VideoCompressOptions(
                getVideoPreset(),
                null,
                null,
                true,
                videoSkipCompressUnderKb,
                videoCompressTimeoutMs
        );
    }

    /**
     * 获取图片最大选择数量
     * @return 图片最大选择数量
     */
    public int getImageMaxSelectedCount() {
        return imageMaxSelectedCount;
    }

    public int getImageTargetSizeKb() {
        return imageTargetSizeKb;
    }

    public int getImageSkipUnderKb() {
        return imageSkipUnderKb;
    }

    public int getImageMaxLongSide() {
        return imageMaxLongSide;
    }

    @Nullable
    public ImageCompressOptions getImageCompressOptions() {
        return imageCompressOptions;
    }

    /**
     * 解析最终图片压缩参数。
     */
    @NonNull
    public ImageCompressOptions resolvedImageCompressOptions() {
        if (imageCompressOptions != null) {
            return imageCompressOptions;
        }
        return new ImageCompressOptions(
                imageMaxLongSide,
                Math.max(1, imageTargetSizeKb),
                Math.max(0, imageSkipUnderKb),
                ImageOutputFormat.WEBP,
                80
        );
    }

    /**
     * 视频跳过压缩的大小阈值（kb）。0 表示始终压缩
     */
    public int getVideoSkipCompressUnderKb() {
        return videoSkipCompressUnderKb;
    }

    /**
     * 单次视频压缩超时毫秒。0 表示不启用超时。
     */
    public long getVideoCompressTimeoutMs() {
        return videoCompressTimeoutMs;
    }

    /**
     * 解析 FileProvider authority：自定义值优先，否则 {@code packageName.FileProvider}
     */
    @NonNull
    public String getFileProviderAuthority() {
        if (TextUtils.isEmpty(fileProviderAuthority)) {
            return mContext.getPackageName() + FILE_PROVIDER_SUFFIX;
        }
        return fileProviderAuthority;
    }

    /**
     * 将本地文件转为 FileProvider Uri（authority 跟随 {@link #getFileProviderAuthority()}）
     */
    @NonNull
    public Uri fileProviderUri(@NonNull File file) {
        return FileProvider.getUriForFile(mContext, getFileProviderAuthority(), file);
    }


    /**
     * 获取选择的类型
     * @return 选择类型
     */
    public MediaPickerTypeEnum getChooseType() {
        return chooseType;
    }

    /**
     * 是否在系统相机拍照成功后写入俯仰/偏航/翻滚角及经纬度海拔到 EXIF。
     * 默认 false，需显式开启；写入失败不阻断原有流程。
     */
    public boolean isWriteCaptureExifMetadata() {
        return writeCaptureExifMetadata;
    }

    public MediaBuilder setWriteCaptureExifMetadata(boolean writeCaptureExifMetadata) {
        this.writeCaptureExifMetadata = writeCaptureExifMetadata;
        return this;
    }

    public boolean isRequestCaptureExifLocationPermission() {
        return requestCaptureExifLocationPermission;
    }

    public MediaBuilder setRequestCaptureExifLocationPermission(boolean requestCaptureExifLocationPermission) {
        this.requestCaptureExifLocationPermission = requestCaptureExifLocationPermission;
        return this;
    }

    public boolean isShowCaptureExifPermissionDialog() {
        return showCaptureExifPermissionDialog;
    }

    public MediaBuilder setShowCaptureExifPermissionDialog(boolean showCaptureExifPermissionDialog) {
        this.showCaptureExifPermissionDialog = showCaptureExifPermissionDialog;
        return this;
    }

    public String getCaptureExifPermissionPositiveText() {
        return captureExifPermissionPositiveText;
    }

    public MediaBuilder setCaptureExifPermissionPositiveText(String captureExifPermissionPositiveText) {
        this.captureExifPermissionPositiveText = captureExifPermissionPositiveText;
        return this;
    }

    public String getCaptureExifPermissionNegativeText() {
        return captureExifPermissionNegativeText;
    }

    public MediaBuilder setCaptureExifPermissionNegativeText(String captureExifPermissionNegativeText) {
        this.captureExifPermissionNegativeText = captureExifPermissionNegativeText;
        return this;
    }

    public SpannableString getCaptureExifPermissionSpannableContent() {
        return captureExifPermissionSpannableContent;
    }

    public MediaBuilder setCaptureExifPermissionSpannableContent(SpannableString captureExifPermissionSpannableContent) {
        this.captureExifPermissionSpannableContent = captureExifPermissionSpannableContent;
        return this;
    }

    public String getCaptureExifPermissionMessage() {
        return captureExifPermissionMessage;
    }

    public MediaBuilder setCaptureExifPermissionMessage(String captureExifPermissionMessage) {
        this.captureExifPermissionMessage = captureExifPermissionMessage;
        return this;
    }

    public String getCaptureExifPermissionDeniedMessage() {
        return captureExifPermissionDeniedMessage;
    }

    public MediaBuilder setCaptureExifPermissionDeniedMessage(String captureExifPermissionDeniedMessage) {
        this.captureExifPermissionDeniedMessage = captureExifPermissionDeniedMessage;
        return this;
    }

    public boolean isShowCaptureExifPermissionDeniedTip() {
        return showCaptureExifPermissionDeniedTip;
    }

    public MediaBuilder setShowCaptureExifPermissionDeniedTip(boolean showCaptureExifPermissionDeniedTip) {
        this.showCaptureExifPermissionDeniedTip = showCaptureExifPermissionDeniedTip;
        return this;
    }

    public OnDialogInterfaceClickListener getOnCaptureExifPermissionPositiveClickListener() {
        return onCaptureExifPermissionPositiveClickListener;
    }

    public MediaBuilder setOnCaptureExifPermissionPositiveClickListener(
            OnDialogInterfaceClickListener onCaptureExifPermissionPositiveClickListener) {
        this.onCaptureExifPermissionPositiveClickListener = onCaptureExifPermissionPositiveClickListener;
        return this;
    }

    public OnDialogInterfaceClickListener getOnCaptureExifPermissionNegativeClickListener() {
        return onCaptureExifPermissionNegativeClickListener;
    }

    public MediaBuilder setOnCaptureExifPermissionNegativeClickListener(
            OnDialogInterfaceClickListener onCaptureExifPermissionNegativeClickListener) {
        this.onCaptureExifPermissionNegativeClickListener = onCaptureExifPermissionNegativeClickListener;
        return this;
    }

    public boolean hasCaptureExifPermissionPositiveTextColor() {
        return hasCaptureExifPermissionPositiveTextColor;
    }

    public @ColorInt int getCaptureExifPermissionPositiveTextColor() {
        return captureExifPermissionPositiveTextColor;
    }

    public MediaBuilder setCaptureExifPermissionPositiveTextColor(@ColorInt int captureExifPermissionPositiveTextColor) {
        this.captureExifPermissionPositiveTextColor = captureExifPermissionPositiveTextColor;
        this.hasCaptureExifPermissionPositiveTextColor = true;
        return this;
    }

    public boolean hasCaptureExifPermissionNegativeTextColor() {
        return hasCaptureExifPermissionNegativeTextColor;
    }

    public @ColorInt int getCaptureExifPermissionNegativeTextColor() {
        return captureExifPermissionNegativeTextColor;
    }

    public MediaBuilder setCaptureExifPermissionNegativeTextColor(@ColorInt int captureExifPermissionNegativeTextColor) {
        this.captureExifPermissionNegativeTextColor = captureExifPermissionNegativeTextColor;
        this.hasCaptureExifPermissionNegativeTextColor = true;
        return this;
    }

    /**
     * 获取系统相机拍照输出 MIME 类型
     *
     * @return MIME 类型，默认 image/jpeg
     */
    public String getCaptureImageMimeType() {
        return captureImageMimeType;
    }

    /**
     * 设置系统相机拍照输出 MIME 类型
     *
     * @param captureImageMimeType MIME 类型，如 image/jpeg；传 null 或空则恢复默认
     * @return this
     */
    public MediaBuilder setCaptureImageMimeType(@Nullable String captureImageMimeType) {
        this.captureImageMimeType = TextUtils.isEmpty(captureImageMimeType)
                ? DEFAULT_CAPTURE_IMAGE_MIME_TYPE : captureImageMimeType;
        return this;
    }

    /**
     * 获取系统相机拍照输出文件扩展名
     *
     * @return 扩展名（含点号），默认 .jpg
     */
    public String getCaptureImageExtension() {
        return captureImageExtension;
    }

    /**
     * 设置系统相机拍照输出文件扩展名；同时作用于压缩、水印等图片输出的文件名。
     * 压缩/水印写入时会根据扩展名选择 JPEG、PNG 或 WEBP 编码。
     *
     * @param captureImageExtension 扩展名，如 .jpg 或 jpg；传 null 或空则恢复默认
     * @return this
     */
    public MediaBuilder setCaptureImageExtension(@Nullable String captureImageExtension) {
        this.captureImageExtension = normalizeExtension(captureImageExtension, DEFAULT_CAPTURE_IMAGE_EXTENSION);
        return this;
    }

    /**
     * 同时设置系统相机拍照输出的 MIME 类型与扩展名。
     * 应用通过 {@link android.provider.MediaStore#EXTRA_OUTPUT} 预创建输出 Uri 并指定 MIME/文件名；
     * 实际编码由系统相机完成，多数设备会按扩展名写入对应格式。
     *
     * @param mimeType MIME 类型，如 image/jpeg；传 null 或空则使用默认
     * @param fileExtension 文件扩展名，如 .jpg；传 null 或空则使用默认
     * @return this
     */
    public MediaBuilder setCaptureImageFormat(@Nullable String mimeType, @Nullable String fileExtension) {
        return setCaptureImageMimeType(mimeType).setCaptureImageExtension(fileExtension);
    }

    /**
     * 获取系统相机录像输出 MIME 类型
     *
     * @return MIME 类型，默认 video/mp4
     */
    public String getCaptureVideoMimeType() {
        return captureVideoMimeType;
    }

    /**
     * 设置系统相机录像输出 MIME 类型
     *
     * @param captureVideoMimeType MIME 类型，如 video/mp4；传 null 或空则恢复默认
     * @return this
     */
    public MediaBuilder setCaptureVideoMimeType(@Nullable String captureVideoMimeType) {
        this.captureVideoMimeType = TextUtils.isEmpty(captureVideoMimeType)
                ? DEFAULT_CAPTURE_VIDEO_MIME_TYPE : captureVideoMimeType;
        return this;
    }

    /**
     * 获取系统相机录像输出文件扩展名
     *
     * @return 扩展名（含点号），默认 .mp4
     */
    public String getCaptureVideoExtension() {
        return captureVideoExtension;
    }

    /**
     * 设置系统相机录像输出文件扩展名；同时作用于视频压缩输出的文件名。
     * 视频压缩底层仍输出 MP4 容器，扩展名仅影响最终文件名。
     *
     * @param captureVideoExtension 扩展名，如 .mp4 或 mp4；传 null 或空则恢复默认
     * @return this
     */
    public MediaBuilder setCaptureVideoExtension(@Nullable String captureVideoExtension) {
        this.captureVideoExtension = normalizeExtension(captureVideoExtension, DEFAULT_CAPTURE_VIDEO_EXTENSION);
        return this;
    }

    /**
     * 同时设置系统相机录像输出的 MIME 类型与扩展名。
     * 应用通过 {@link android.provider.MediaStore#EXTRA_OUTPUT} 预创建输出 Uri 并指定 MIME/文件名；
     * 实际编码由系统相机完成，多数设备会按扩展名写入对应格式。
     *
     * @param mimeType MIME 类型，如 video/mp4；传 null 或空则使用默认
     * @param fileExtension 文件扩展名，如 .mp4；传 null 或空则使用默认
     * @return this
     */
    public MediaBuilder setCaptureVideoFormat(@Nullable String mimeType, @Nullable String fileExtension) {
        return setCaptureVideoMimeType(mimeType).setCaptureVideoExtension(fileExtension);
    }

    /**
     * 生成系统相机拍照输出文件名（不含路径）
     *
     * @return 如 IMAGE_20250702120000.jpg
     */
    public String buildCaptureImageFileName() {
        return "IMAGE_" + MediaUtil.getCurrentTime() + captureImageExtension;
    }

    /**
     * 生成系统相机录像输出文件名（不含路径）
     *
     * @return 如 VIDEO_20250702120000.mp4
     */
    public String buildCaptureVideoFileName() {
        return "VIDEO_" + MediaUtil.getCurrentTime() + captureVideoExtension;
    }

    /**
     * 生成图片类输出（压缩、水印等）不重名基础文件名，不含路径
     *
     * @param prefix 文件名前缀，如 IMG_、IMAGE_WM_
     * @return 不含扩展名的基础文件名
     */
    public String buildImageOutputBaseName(String prefix) {
        return MediaUtil.getNoRepeatFileName(getImageOutPutPath(), prefix, captureImageExtension);
    }

    /**
     * 生成图片类输出（压缩、水印等）完整 File，扩展名跟随 {@link #captureImageExtension}
     *
     * @param prefix 文件名前缀，如 IMG_、IMAGE_WM_
     * @return 输出文件对象
     */
    public File buildImageOutputFile(String prefix) {
        return new File(getImageOutPutPath(), buildImageOutputBaseName(prefix) + captureImageExtension);
    }

    /**
     * 生成视频类输出（压缩等）不重名基础文件名，不含路径
     *
     * @param prefix 文件名前缀，如 VIDEO_
     * @return 不含扩展名的基础文件名
     */
    public String buildVideoOutputBaseName(String prefix) {
        return MediaUtil.getNoRepeatFileName(getVideoOutPutPath(), prefix, captureVideoExtension);
    }

    /**
     * 生成视频类输出（压缩等）完整 File，扩展名跟随 {@link #captureVideoExtension}
     *
     * @param prefix 文件名前缀，如 VIDEO_
     * @return 输出文件对象
     */
    public File buildVideoOutputFile(String prefix) {
        return new File(getVideoOutPutPath(), buildVideoOutputBaseName(prefix) + captureVideoExtension);
    }

    private static String normalizeExtension(@Nullable String extension, String defaultExtension) {
        if (TextUtils.isEmpty(extension)) {
            return defaultExtension;
        }
        return extension.startsWith(".") ? extension : "." + extension;
    }

    /**
     * 获取视频最大选择数量
     * @return 视频最大选择数量
     */
    public int getVideoMaxSelectedCount() {
        return videoMaxSelectedCount;
    }

    /**
     * 创建MediaHelper对象
     */
    public MediaHelper builder() {
        if (lifecycleOwner == null) {
            throw new RuntimeException("please bind lifecycle");
        }
        return new MediaHelper(this);
    }

}

