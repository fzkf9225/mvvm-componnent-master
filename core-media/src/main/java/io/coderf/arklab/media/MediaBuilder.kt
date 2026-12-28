package io.coderf.arklab.media

import kotlin.jvm.JvmField

import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Environment
import android.text.SpannableString
import android.text.TextUtils

import androidx.annotation.ColorInt
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.core.content.FileProvider
import androidx.lifecycle.LifecycleOwner

import java.io.File
import io.coderf.arklab.media.R

import io.coderf.arklab.media.enums.MediaPickerTypeEnum
import io.coderf.arklab.media.sheet.AlbumSheetConfig
import io.coderf.arklab.media.utils.MediaUtil
import io.coderf.arklab.media.compress.image.ImageCompressOptions
import io.coderf.arklab.media.compress.image.ImageOutputFormat
import io.coderf.arklab.media.compress.video.VideoCompressOptions
import io.coderf.arklab.media.compress.video.VideoExportPreset
import io.coderf.arklab.media.listener.MediaListener
import io.coderf.arklab.media.listener.OnDialogInterfaceClickListener

/**
 * mediaUtil配置类
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2021/2/7 9:10
 * @updated 2026/12/1
 */
class MediaBuilder {
    companion object {
        const val DEFAULT_CAPTURE_IMAGE_MIME_TYPE: String = "image/jpeg"
        const val DEFAULT_CAPTURE_IMAGE_EXTENSION: String = ".jpg"
        const val DEFAULT_CAPTURE_VIDEO_MIME_TYPE: String = "video/mp4"
        const val DEFAULT_CAPTURE_VIDEO_EXTENSION: String = ".mp4"
        const val FILE_PROVIDER_SUFFIX: String = ".FileProvider"
        const val DEFAULT_IMAGE_MAX_LONG_SIDE: Int = 1920
        const val DEFAULT_IMAGE_TARGET_SIZE_KB: Int = 200
        const val DEFAULT_IMAGE_SKIP_UNDER_KB: Int = 200
    }


    /**
     * 设置视频拍摄时长，单位：秒
     */
    @JvmField
    var maxVideoTime: Int = 30

    /**
     * 视频导出档位（4.0）
     */
    private var videoPreset: VideoExportPreset = VideoExportPreset.MEDIUM

    /**
     * 视频压缩完整 Options；preset / timeout / skip 仍可被分项 setter 覆盖
     */
    private var videoCompressOptions: VideoCompressOptions? = null

    /**
     * lifecycle绑定
     */
    private var lifecycleOwner: LifecycleOwner? = null

    /**
     * Activity Result registry key 前缀。
     * 同一 LifecycleOwner 上存在多个 MediaHelper（如页面注入 + 多个 Form）时，
     * 请设置互不相同的稳定前缀，避免 key 冲突并利于进程恢复。
     */
    private var activityResultKeyPrefix: String? = null
    private var mediaSessionKey: String = "media.default"

    /**
     * 最大相册选择数量
     */
    @JvmField
    var imageMaxSelectedCount: Int = MediaHelper.DEFAULT_ALBUM_MAX_COUNT

    /**
     * 最大视频选择数量
     */
    @JvmField
    var videoMaxSelectedCount: Int = MediaHelper.DEFAULT_VIDEO_MAX_COUNT

    /**
     * 最大音频选择数量
     */
    @JvmField
    var audioMaxSelectedCount: Int = MediaHelper.DEFAULT_AUDIO_MAX_COUNT

    /**
     * 最大文件选择数量
     */
    @JvmField
    var fileMaxSelectedCount: Int = MediaHelper.DEFAULT_FILE_MAX_COUNT

    /**
     * 最大文图片和视频选择数量，同时选择图片和视频
     */
    @JvmField
    var mediaMaxSelectedCount: Int = MediaHelper.DEFAULT_MEDIA_MAX_COUNT

    /** 图片目标体积 kb */
    private var imageTargetSizeKb: Int = DEFAULT_IMAGE_TARGET_SIZE_KB

    /** 图片小于该 kb 跳过压缩 */
    private var imageSkipUnderKb: Int = DEFAULT_IMAGE_SKIP_UNDER_KB

    /** 图片长边上限 px；0 表示不强行限制 */
    private var imageMaxLongSide: Int = DEFAULT_IMAGE_MAX_LONG_SIDE

    /**
     * 完整图片 Options；非 null 时优先。
     */
    private var imageCompressOptions: ImageCompressOptions? = null

    /**
     * 视频小于该大小则跳过压缩，单位 kb。默认 0 表示不跳过（保持现有「始终压缩」行为）
     */
    private var videoSkipCompressUnderKb: Int = 0

    /**
     * 单次视频压缩超时时间，单位毫秒。
     * 默认 120秒 表示启用超时；大于 0 时超时后回调失败。
     */
    private var videoCompressTimeoutMs: Long = 120_000L

    /**
     * FileProvider authority；为空时使用 {@code packageName + .FileProvider}
     */
    private var fileProviderAuthority: String? = null

    private lateinit var mContext: Context

    /**
     * 水印文字
     */
    private var waterMark: String? = null

    /**
     * 水印文字大小，单位 px，默认 32
     */
    private var waterMarkTextSize: Float = 32f

    /**
     * 水印文字颜色，默认浅灰色
     */
    private var waterMarkTextColor: Int = Color.rgb(169, 169, 169)

    /**
     * 文件格式，默认所有，只在file类型选择时才有效
     */
    private var fileType: Array<String>? = null

    /**
     * 图片格式，默认所有，只在image类型选择时才有效
     */
    private var imageType: Array<String>? = null

    /**
     * 图片格式和视频，默认所有，只在image/video两种类型选择时才有效
     */
    private var mediaType: Array<String>? = null

    /**
     * 音频格式，默认所有，只在音频类型选择时才有效
     */
    private var audioType: Array<String>? = null

    /**
     * 视频格式，默认所有，只在video类型选择时才有效
     */
    private var videoType: Array<String>? = null

    /**
     * 是否将拍摄的图片和视频保存到公共目录。默认取 [MediaGlobalConfig.isSavePublicPath]。
     */
    private var savePublicPath: Boolean = MediaGlobalConfig.isSavePublicPath()

    /**
     * 是否显示加载 dialog。默认取 [MediaGlobalConfig.isShowLoading]。
     */
    private var showLoading: Boolean = MediaGlobalConfig.isShowLoading()

    /**
     * 图片子目录
     */
    private var imageSubPath: String? = null

    /**
     * 视频子目录
     */
    private var videoSubPath: String? = null

    /**
     * 图片选择数量监听
     */
    private var imageSelectedListener: MediaListener? = null

    /**
     * 视频选择数量监听
     */
    private var videoSelectedListener: MediaListener? = null

    /**
     * 图片+视频选择数量监听
     */
    private var imageAndVideoSelectedListener: MediaListener? = null

    /**
     * 多媒体音频选择数量监听
     */
    private var audioSelectedListener: MediaListener? = null

    /**
     * 文件选择数量监听
     */
    private var fileSelectedListener: MediaListener? = null

    /**
     * 是否展示请求权限前的 dialog。默认取 [MediaGlobalConfig.isShowPermissionDialog]。
     */
    private var isShowPermissionDialog: Boolean = MediaGlobalConfig.isShowPermissionDialog()

    /**
     * 请求权限前的dialog确认按钮文字颜色
     */
    private var permissionPositiveText: String? = null

    /**
     * 请求权限前的dialog取消按钮文字
     */
    private var permissionNegativeText: String? = null

    /**
     * 请求权限前的dialog提示文字，优先级高于permissionMessage
     */
    private var permissionSpannableContent: SpannableString? = null

    /**
     * 请求权限前的dialog提示文字
     */
    private var permissionMessage: String? = null

    /**
     * 请求权限前的dialog确认按钮点击事件
     */
    private var onPermissionPositiveClickListener: OnDialogInterfaceClickListener? = null

    /**
     * 请求权限前的dialog取消按钮点击事件
     */
    private var onPermissionNegativeClickListener: OnDialogInterfaceClickListener? = null

    /**
     * 请求权限前的dialog确认按钮文字颜色；未通过 setter 设置时跟随布局/主题语义色
     */
    private var permissionPositiveTextColor: Int = 0
    private var hasPermissionPositiveTextColor: Boolean = false

    /**
     * 请求权限前的dialog取消按钮文字颜色；未通过 setter 设置时跟随布局/主题语义色
     */
    private var permissionNegativeTextColor: Int = 0
    private var hasPermissionNegativeTextColor: Boolean = false

    /**
     * 选择器类型。默认取 [MediaGlobalConfig.getChooseType]（与 Form / Hilt 一致）。
     */
    private var chooseType: MediaPickerTypeEnum = MediaGlobalConfig.getChooseType()

    /** 半屏相册的列数、原图、合并、发送按钮等展示配置。默认取 [MediaGlobalConfig.getAlbumSheetConfig]。 */
    private var albumSheetConfig: AlbumSheetConfig = MediaGlobalConfig.getAlbumSheetConfig()

    /**
     * 半屏未勾选原图时是否走压缩。
     * 默认 true；Form 在 `compress=false` 时会关掉，避免取消勾选原图后仍被压。
     */
    private var sheetCompressEnabled: Boolean = true

    /**
     * 系统相机拍照完成后是否写入姿态/GPS 等到 EXIF（失败则跳过，不影响回调）。
     * 默认取 [MediaGlobalConfig.isWriteCaptureExifMetadata]。
     */
    private var writeCaptureExifMetadata: Boolean = MediaGlobalConfig.isWriteCaptureExifMetadata()

    /**
     * 开启拍照 EXIF 时，是否在打开相机前申请定位权限（用于写入经纬度/海拔）
     */
    private var requestCaptureExifLocationPermission: Boolean = true

    /**
     * 拍照 EXIF 定位权限：是否展示授权前说明弹窗（与 {@link #isShowPermissionDialog} 独立）
     */
    private var showCaptureExifPermissionDialog: Boolean = true
    private var captureExifPermissionPositiveText: String? = null
    private var captureExifPermissionNegativeText: String? = null
    private var captureExifPermissionSpannableContent: SpannableString? = null
    private var captureExifPermissionMessage: String? = null
    private var captureExifPermissionDeniedMessage: String? = null

    /**
     * 系统相机拍照输出 MIME 类型，默认 {@link #DEFAULT_CAPTURE_IMAGE_MIME_TYPE}
     */
    private var captureImageMimeType: String = DEFAULT_CAPTURE_IMAGE_MIME_TYPE

    /**
     * 系统相机拍照输出文件扩展名（含点号），默认 {@link #DEFAULT_CAPTURE_IMAGE_EXTENSION}
     */
    private var captureImageExtension: String = DEFAULT_CAPTURE_IMAGE_EXTENSION

    /**
     * 系统相机录像输出 MIME 类型，默认 {@link #DEFAULT_CAPTURE_VIDEO_MIME_TYPE}
     */
    private var captureVideoMimeType: String = DEFAULT_CAPTURE_VIDEO_MIME_TYPE

    /**
     * 系统相机录像输出文件扩展名（含点号），默认 {@link #DEFAULT_CAPTURE_VIDEO_EXTENSION}
     */
    private var captureVideoExtension: String = DEFAULT_CAPTURE_VIDEO_EXTENSION
    private var showCaptureExifPermissionDeniedTip: Boolean = true
    private var onCaptureExifPermissionPositiveClickListener: OnDialogInterfaceClickListener? = null
    private var onCaptureExifPermissionNegativeClickListener: OnDialogInterfaceClickListener? = null
    private var captureExifPermissionPositiveTextColor: Int = 0
    private var hasCaptureExifPermissionPositiveTextColor: Boolean = false
    private var captureExifPermissionNegativeTextColor: Int = 0
    private var hasCaptureExifPermissionNegativeTextColor: Boolean = false

    constructor(context: Context) {
        // Context 业务必填：Java 传入 null 时明确失败，不改为可空后静默。
        requireNotNull(context) { "MediaBuilder context must not be null" }
        this.mContext = context
        initDefaultStrings(context)
    }

    /**
     * 从字符串资源加载 dialog 默认文案，跟随系统语言（values / values-zh）。
     */
    private fun initDefaultStrings(context: Context) {
        permissionPositiveText = context.getString(R.string.media_go_to_authorization)
        permissionNegativeText = context.getString(R.string.media_cancel)
        permissionMessage = context.getString(R.string.media_permission_message)
        captureExifPermissionPositiveText = context.getString(R.string.media_go_to_authorization)
        captureExifPermissionNegativeText =
            context.getString(R.string.media_capture_exif_permission_negative_text)
        captureExifPermissionMessage =
            context.getString(R.string.media_capture_exif_permission_message)
        captureExifPermissionDeniedMessage =
            context.getString(R.string.media_capture_exif_permission_denied_message)
    }

    fun getAudioMaxSelectedCount(): Int {
        return audioMaxSelectedCount
    }

    fun setAudioMaxSelectedCount(audioMaxSelectedCount: Int): MediaBuilder {
        this.audioMaxSelectedCount = audioMaxSelectedCount
        return this
    }

    fun getContext(): Context {
        return mContext
    }

    fun setContext(mContext: Context) {
        requireNotNull(mContext) { "MediaBuilder context must not be null" }
        this.mContext = mContext
    }

    /**
     * 是否展示请求权限前的dialog
     * @return true展示，默认展示
     */
    fun isShowPermissionDialog(): Boolean {
        return isShowPermissionDialog
    }

    /**
     * 设置是否展示请求权限前的dialog
     * @param showPermissionDialog true展示，默认展示
     * @return MediaBuilder
     */
    fun setShowPermissionDialog(showPermissionDialog: Boolean): MediaBuilder {
        isShowPermissionDialog = showPermissionDialog
        return this
    }

    /**
     * 获取请求权限前的dialog取消按钮文字内容
     * @return 确认按钮文字内容
     */
    fun getPermissionNegativeText(): String? {
        return permissionNegativeText
    }

    /**
     * 设置请求权限前的dialog确认按钮文字内容
     * @param permissionNegativeText 确认按钮文字内容
     * @return MediaBuilder
     */
    fun setPermissionNegativeText(permissionNegativeText: String?): MediaBuilder {
        this.permissionNegativeText = permissionNegativeText
        return this
    }

    /**
     * 获取请求权限前的dialog确认按钮文字内容
     * @return 确认按钮文字内容
     */
    fun getPermissionPositiveText(): String? {
        return permissionPositiveText
    }

    /**
     * 获取请求权限前的dialog确认按钮文字内容
     * @param permissionPositiveText 确认按钮文字内容
     * @return MediaBuilder
     */
    fun setPermissionPositiveText(permissionPositiveText: String?): MediaBuilder {
        this.permissionPositiveText = permissionPositiveText
        return this
    }

    /**
     * 获取请求权限前的dialog提示内容，优先级高于permissionMessage
     * @return 确认按钮文字颜色
     */
    fun getPermissionSpannableContent(): SpannableString? {
        return permissionSpannableContent
    }

    /**
     * 设置请求权限前的dialog提示内容，优先级高于permissionMessage
     * @param permissionSpannableContent 确认按钮文字颜色
     * @return MediaBuilder
     */
    fun setPermissionSpannableContent(permissionSpannableContent: SpannableString?): MediaBuilder {
        this.permissionSpannableContent = permissionSpannableContent
        return this
    }

    /**
     * 获取请求权限前的dialog提示文字，优先级低于permissionSpannableContent
     * @return 确认按钮文字颜色
     */
    fun getPermissionMessage(): String? {
        return permissionMessage
    }

    /**
     * 设置请求权限前的dialog提示文字，优先级低于permissionSpannableContent
     * @param permissionMessage 确认按钮文字颜色
     * @return MediaBuilder
     */
    fun setPermissionMessage(permissionMessage: String?): MediaBuilder {
        this.permissionMessage = permissionMessage
        return this
    }

    /**
     * 获取请求权限前的dialog确认按钮点击事件
     * @return 确认按钮点击事件
     */
    fun getOnPermissionPositiveClickListener(): OnDialogInterfaceClickListener? {
        return onPermissionPositiveClickListener
    }

    /**
     * 设置请求权限前的dialog确认按钮点击事件
     * @param onPermissionPositiveClickListener 点击事件
     * @return this
     */
    fun setOnPermissionPositiveClickListener(onPermissionPositiveClickListener: OnDialogInterfaceClickListener): MediaBuilder {
        this.onPermissionPositiveClickListener = onPermissionPositiveClickListener
        return this
    }

    /**
     * 获取请求权限前的dialog取消按钮点击事件
     * @return 取消按钮点击事件
     */
    fun getOnPermissionNegativeClickListener(): OnDialogInterfaceClickListener? {
        return onPermissionNegativeClickListener
    }

    /**
     * 设置请求权限前的dialog取消按钮点击事件
     * @param onPermissionNegativeClickListener 点击事件
     * @return this
     */
    fun setOnPermissionNegativeClickListener(onPermissionNegativeClickListener: OnDialogInterfaceClickListener): MediaBuilder {
        this.onPermissionNegativeClickListener = onPermissionNegativeClickListener
        return this
    }

    /**
     * 是否自定义了权限确认按钮文字颜色（未设置则走主题语义色）
     */
    fun hasPermissionPositiveTextColor(): Boolean {
        return hasPermissionPositiveTextColor
    }

    /**
     * 获取请求权限前的dialog确认按钮文字颜色
     * @return 确认按钮文字颜色
     */
    fun getPermissionPositiveTextColor(): Int {
        return permissionPositiveTextColor
    }

    /**
     * 设置请求权限前的dialog确认按钮文字颜色
     */
    fun setPermissionPositiveTextColor(permissionPositiveTextColor: Int): MediaBuilder {
        this.permissionPositiveTextColor = permissionPositiveTextColor
        this.hasPermissionPositiveTextColor = true
        return this
    }

    /**
     * 是否自定义了权限取消按钮文字颜色（未设置则走主题语义色）
     */
    fun hasPermissionNegativeTextColor(): Boolean {
        return hasPermissionNegativeTextColor
    }

    /**
     * 获取请求权限前的dialog取消按钮文字颜色
     * @return 取消按钮文字颜色
     */
    fun getPermissionNegativeTextColor(): Int {
        return permissionNegativeTextColor
    }

    /**
     * 设置请求权限前的dialog取消按钮文字颜色
     * @param permissionNegativeTextColor 取消按钮文字颜色
     * @return this
     */
    fun setPermissionNegativeTextColor(permissionNegativeTextColor: Int): MediaBuilder {
        this.permissionNegativeTextColor = permissionNegativeTextColor
        this.hasPermissionNegativeTextColor = true
        return this
    }

    /**
     * 最大可选文件数量
     * @return 最大可选文件数量
     */
    fun getFileMaxSelectedCount(): Int {
        return fileMaxSelectedCount
    }

    /**
     * 设置最大可选文件数量
     * @param fileMaxSelectedCount 最大可选文件数量
     * @return this
     */
    fun setFileMaxSelectedCount(fileMaxSelectedCount: Int): MediaBuilder {
        this.fileMaxSelectedCount = fileMaxSelectedCount
        return this
    }

    /**
     * 最大可选图片、视频数量
     * @return 最大可选图片、视频数量
     */
    fun getMediaMaxSelectedCount(): Int {
        return mediaMaxSelectedCount
    }

    /**
     * 设置最大可选图片、视频数量
     * @param mediaMaxSelectedCount 最大可选图片、视频数量
     * @return this
     */
    fun setMediaMaxSelectedCount(mediaMaxSelectedCount: Int): MediaBuilder {
        this.mediaMaxSelectedCount = mediaMaxSelectedCount
        return this
    }

    /**
     * 设置图片子目录。非空时优先于全局 folderName 和包名默认目录。
     * @param subPath 子目录地址
     * @return 新的父路径
     */
    fun setDefaultImageSubPath(subPath: String?): MediaBuilder {
        imageSubPath = subPath
        return this
    }

    /**
     * 文件选择器的文件类型
     * @return 数组
     */
    fun getFileType(): Array<String>? {
        return fileType
    }

    /**
     * 设置文件类型，file选择时有效
     * @param fileType 默认为所有
     * @return this
     */
    fun setFileType(fileType: Array<String>?): MediaBuilder {
        this.fileType = fileType
        return this
    }

    /**
     * 音频选择器的文件类型
     * @return 数组
     */
    fun getAudioType(): Array<String>? {
        return audioType
    }

    /**
     * 设置音频类型，audio选择时有效
     * @param audioType 默认为所有
     * @return this
     */
    fun setAudioType(audioType: Array<String>?): MediaBuilder {
        this.audioType = audioType
        return this
    }

    /**
     * 视频选择器的文件类型
     * @return 数组
     */
    fun getVideoType(): Array<String>? {
        return videoType
    }

    /**
     * 设置视频类型，video选择时有效
     * @param videoType 默认为所有
     * @return this
     */
    fun setVideoType(videoType: Array<String>?): MediaBuilder {
        this.videoType = videoType
        return this
    }

    /**
     * 图片选择器的文件类型
     * @return 数组
     */
    fun getImageType(): Array<String>? {
        return imageType
    }

    /**
     * 设置图片类型，image选择时有效
     * @param imageType 默认为所有
     * @return this
     */
    fun setImageType(imageType: Array<String>?): MediaBuilder {
        this.imageType = imageType
        return this
    }

    /**
     * 图片和视频选择器的文件类型
     * @return 数组
     */
    fun getMediaType(): Array<String>? {
        return mediaType
    }

    /**
     * 媒体选择器的文件类型。图片和视频的类型
     * @param mediaType 默认为所有
     * @return this
     */
    fun setMediaType(mediaType: Array<String>?): MediaBuilder {
        this.mediaType = mediaType
        return this
    }

    /**
     * 绑定生命周期
     * @param lifecycleOwner LifeCycle对象
     * @return this
     */
    fun bindLifeCycle(lifecycleOwner: LifecycleOwner): MediaBuilder {
        requireNotNull(lifecycleOwner) { "MediaBuilder LifecycleOwner must not be null" }
        this.lifecycleOwner = lifecycleOwner
        return this
    }

    /**
     * 设置 Activity Result registry key 前缀（可选）。
     * 不设置时由框架按 LifecycleOwner 自动分配序号前缀。
     */
    fun setActivityResultKeyPrefix(prefix: String?): MediaBuilder {
        this.activityResultKeyPrefix = prefix?.trim()?.takeIf { it.isNotEmpty() }
        this.activityResultKeyPrefix?.let { mediaSessionKey = "media:$it" }
        return this
    }

    fun getActivityResultKeyPrefix(): String? = activityResultKeyPrefix

    /**
     * 设置媒体会话状态的稳定隔离键。
     * 同一宿主创建多个独立 MediaHelper 时应为它们指定不同的键。
     * @param key 非空会话键
     * @return 当前 Builder
     */
    fun setMediaSessionKey(key: String): MediaBuilder {
        require(key.isNotBlank()) { "Media session key must not be blank" }
        mediaSessionKey = key.trim()
        return this
    }

    /** 获取当前媒体会话的隔离键。 */
    fun getMediaSessionKey(): String = mediaSessionKey

    /**
     * 设置视频子目录地址。非空时优先于全局 folderName 和包名默认目录。
     * @param subPath 子目录地址
     * @return 新的父路径
     */
    fun setDefaultVideoSubPath(subPath: String?): MediaBuilder {
        if (TextUtils.isEmpty(subPath)) {
            return this
        }
        videoSubPath = subPath
        return this
    }

    /**
     * 是否保存到公共目录
     * true代表保存到公共目录
     */
    fun setSavePublic(isPublic: Boolean): MediaBuilder {
        this.savePublicPath = isPublic
        return this
    }

    /**
     * 获取视频选择数量监听
     * @return 返回视频已选择的数量
     */
    fun getVideoSelectedListener(): MediaListener? {
        return videoSelectedListener
    }

    /**
     * 设置图片选择数量监听
     * @param videoSelectedListener 监听
     * @return this
     */
    fun setVideoSelectedListener(videoSelectedListener: MediaListener): MediaBuilder {
        this.videoSelectedListener = videoSelectedListener
        return this
    }

    /**
     * 获取图片选择数量监听
     * @return 获取图片已选择的数量
     */
    fun getImageSelectedListener(): MediaListener? {
        return imageSelectedListener
    }

    /**
     * 获取图片选择数量监听
     * @param imageListener 监听
     * @return this
     */
    fun setImageSelectedListener(imageSelectedListener: MediaListener): MediaBuilder {
        this.imageSelectedListener = imageSelectedListener
        return this
    }

    /**
     * 获取图片和视频选择数量监听
     * @return 获取图片和视频已选择的数量
     */
    fun getImageAndVideoSelectedListener(): MediaListener? {
        return imageAndVideoSelectedListener
    }

    /**
     * 设置图片和视频选择数量监听
     * @param imageAndVideoSelectedListener 监听
     * @return this
     */
    fun setImageAndVideoSelectedListener(imageAndVideoSelectedListener: MediaListener): MediaBuilder {
        this.imageAndVideoSelectedListener = imageAndVideoSelectedListener
        return this
    }

    /**
     * 获取音频选择数量监听
     * @return 获取音频已选择的数量
     */
    fun getAudioSelectedListener(): MediaListener? {
        return audioSelectedListener
    }

    /**
     * 获取音频选择数量监听
     * @param audioSelectedListener 监听
     * @return this
     */
    fun setAudioSelectedListener(audioSelectedListener: MediaListener): MediaBuilder {
        this.audioSelectedListener = audioSelectedListener
        return this
    }

    /**
     * 获取文件选择数量监听
     * @return 获取文件已选择的数量
     */
    fun getFileSelectedListener(): MediaListener? {
        return fileSelectedListener
    }

    /**
     * 获取文件选择数量监听
     * @param fileSelectedListener 监听
     * @return this
     */
    fun setFileSelectedListener(fileSelectedListener: MediaListener): MediaBuilder {
        this.fileSelectedListener = fileSelectedListener
        return this
    }

    /**
     * 选择类型，枚举 [MediaPickerTypeEnum]。
     * 默认 [MediaPickerTypeEnum.PICK]（Photo Picker）；[MediaPickerTypeEnum.DOCUMENT] 为 OPEN_DOCUMENT / 经典选图。
     */
    fun setChooseType(chooseType: MediaPickerTypeEnum): MediaBuilder {
        this.chooseType = chooseType
        return this
    }

    /**
     * 半屏相册展示配置。只影响 [MediaPickerTypeEnum.SHEET] 和 openSheet*，不改变默认选图方式。
     */
    fun setAlbumSheetConfig(config: AlbumSheetConfig?): MediaBuilder {
        this.albumSheetConfig = config ?: MediaGlobalConfig.getAlbumSheetConfig()
        return this
    }

    fun getAlbumSheetConfig(): AlbumSheetConfig = albumSheetConfig

    /**
     * 半屏未勾选「原图」时是否压缩。
     * 默认 true，与历史半屏行为一致；Form 关闭压缩时应设为 false。
     */
    fun setSheetCompressEnabled(enabled: Boolean): MediaBuilder {
        this.sheetCompressEnabled = enabled
        return this
    }

    /** 半屏未勾选原图时是否压缩。 */
    fun isSheetCompressEnabled(): Boolean = sheetCompressEnabled

    /**
     * 设置水印文字
     * @param waterMark 水印文字
     * @return this
     */
    fun setWaterMark(waterMark: String?): MediaBuilder {
        this.waterMark = waterMark
        return this
    }

    /**
     * 水印文字
     * @return 水印文字
     */
    fun getWaterMark(): String? {
        return waterMark
    }

    /**
     * 设置水印文字大小
     *
     * @param waterMarkTextSize 文字大小，单位 px
     * @return this
     */
    fun setWaterMarkTextSize(waterMarkTextSize: Float): MediaBuilder {
        if (waterMarkTextSize > 0) {
            this.waterMarkTextSize = waterMarkTextSize
        }
        return this
    }

    /**
     * 水印文字大小
     *
     * @return 文字大小，单位 px
     */
    fun getWaterMarkTextSize(): Float {
        return waterMarkTextSize
    }

    /**
     * 设置水印文字颜色
     *
     * @param waterMarkTextColor 文字颜色
     * @return this
     */
    fun setWaterMarkTextColor(waterMarkTextColor: Int): MediaBuilder {
        this.waterMarkTextColor = waterMarkTextColor
        return this
    }

    /**
     * 水印文字颜色
     *
     * @return 文字颜色
     */
    fun getWaterMarkTextColor(): Int {
        return waterMarkTextColor
    }

    /**
     * 图片子目录，示例：/coderf/image
     * @return 子目录
     */
    fun getImageSubPath(): String? {
        return imageSubPath
    }

    /**
     * 视频子目录，示例：/coderf/video
     * @return 子目录
     */
    fun getVideoSubPath(): String? {
        return videoSubPath
    }

    /**
     * 是否保存到公共目录
     * @return true代表保存到公共目录
     */
    fun isSavePublicPath(): Boolean {
        return savePublicPath
    }

    /**
     * 图片输出目录，根据设置的savePublicPath和imageSubPath等拼接输出付目录
     * @return 图片输出目录
     */
    fun getImageOutPutPath(): String {
        val publicRoot =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                ?.absolutePath
        return if (savePublicPath && !publicRoot.isNullOrEmpty()) {
            if (imageSubPath.isNullOrEmpty()) {
                publicRoot + File.separator + MediaUtil.getDefaultBasePath(mContext) + File.separator + "image"
            } else {
                publicRoot + File.separator + imageSubPath
            }
        } else {
            val appRoot = appExternalFilesDirPath(Environment.DIRECTORY_PICTURES)
            if (imageSubPath.isNullOrEmpty()) {
                appRoot + File.separator + "image"
            } else {
                appRoot + File.separator + imageSubPath
            }
        }
    }

    /**
     * 视频输出目录，根据设置的savePublicPath和videoSubPath等拼接输出付目录
     * @return 视频输出目录
     */
    fun getVideoOutPutPath(): String {
        val publicRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            ?.absolutePath
        return if (savePublicPath && !publicRoot.isNullOrEmpty()) {
            if (videoSubPath.isNullOrEmpty()) {
                publicRoot + File.separator + MediaUtil.getDefaultBasePath(mContext) + File.separator + "video"
            } else {
                publicRoot + File.separator + videoSubPath
            }
        } else {
            val appRoot = appExternalFilesDirPath(Environment.DIRECTORY_MOVIES)
            if (videoSubPath.isNullOrEmpty()) {
                appRoot + File.separator + "video"
            } else {
                appRoot + File.separator + videoSubPath
            }
        }
    }

    /**
     * 应用私有外部目录；[Context.getExternalFilesDir] 为 null 时回退 [Context.getFilesDir]。
     */
    private fun appExternalFilesDirPath(type: String): String {
        return mContext.getExternalFilesDir(type)?.absolutePath
            ?: mContext.filesDir.absolutePath
    }

    /**
     * 图片目标体积（kb）。默认 200。
     */
    fun setImageTargetSizeKb(targetSizeKb: Int): MediaBuilder {
        this.imageTargetSizeKb = 1.coerceAtLeast(targetSizeKb)
        this.imageCompressOptions = null
        return this
    }

    /**
     * 小于该 kb 则跳过图片压缩。默认 200。
     */
    fun setImageSkipUnderKb(skipUnderKb: Int): MediaBuilder {
        this.imageSkipUnderKb = 0.coerceAtLeast(skipUnderKb)
        this.imageCompressOptions = null
        return this
    }

    /**
     * 图片长边上限（px）。0 表示不强行限制长边。默认 1920。
     */
    fun setImageMaxLongSide(maxLongSide: Int): MediaBuilder {
        this.imageMaxLongSide = 0.coerceAtLeast(maxLongSide)
        this.imageCompressOptions = null
        return this
    }

    /**
     * 一次性设置图片压缩 Options。
     */
    fun setImageCompressOptions(options: ImageCompressOptions?): MediaBuilder {
        this.imageCompressOptions = options
        if (options != null) {
            this.imageTargetSizeKb = 1.coerceAtLeast(options.targetSizeKb)
            this.imageSkipUnderKb = 0.coerceAtLeast(options.skipUnderKb)
            this.imageMaxLongSide = 0.coerceAtLeast(options.maxLongSide)
        }
        return this
    }

    /**
     * 视频小于该大小则跳过压缩（单位 kb）。0 表示不跳过，与历史行为一致。
     *
     * @param videoSkipCompressUnderKb 阈值 kb，小于 0 按 0 处理
     * @return this
     */
    fun setVideoSkipCompressUnderKb(videoSkipCompressUnderKb: Int): MediaBuilder {
        this.videoSkipCompressUnderKb = 0.coerceAtLeast(videoSkipCompressUnderKb)
        return this
    }

    /**
     * 单次视频压缩超时（毫秒）。0 表示不超时；大于 0 时超时后回调压缩失败。
     * 建议相册高分辨率/HEVC 场景设置 60_000～180_000。
     *
     * @param videoCompressTimeoutMs 超时毫秒，小于 0 按 0 处理
     * @return this
     */
    fun setVideoCompressTimeoutMs(videoCompressTimeoutMs: Long): MediaBuilder {
        this.videoCompressTimeoutMs = 0L.coerceAtLeast(videoCompressTimeoutMs)
        return this
    }

    /**
     * 自定义 FileProvider authority。空则使用 {@code packageName.FileProvider}。
     * 宿主 App 的 authority 不是默认值时需要设置，否则拍照/压缩 Uri 会失败。
     *
     * @param fileProviderAuthority 完整 authority
     * @return this
     */
    fun setFileProviderAuthority(fileProviderAuthority: String?): MediaBuilder {
        this.fileProviderAuthority = fileProviderAuthority
        return this
    }

    /**
     * 相册最大选择数量
     *
     * @param imageMaxSelectedCount 最大选择的图片数量。PICK 模式下每次打开按「上限 − 已选」限制系统可选数
     * @return this
     */
    fun setImageMaxSelectedCount(imageMaxSelectedCount: Int): MediaBuilder {
        this.imageMaxSelectedCount = imageMaxSelectedCount
        return this
    }

    /**
     * 相册最大选择数量
     *
     * @param videoMaxSelectedCount 最大选择的图片数量，最多9张
     * @return this
     */
    fun setVideoMaxSelectedCount(videoMaxSelectedCount: Int): MediaBuilder {
        this.videoMaxSelectedCount = videoMaxSelectedCount
        return this
    }

    /**
     * 视频最大时长
     * @param maxVideoTime 单位秒
     * @return  this
     */
    fun setMaxVideoTime(maxVideoTime: Int): MediaBuilder {
        this.maxVideoTime = maxVideoTime
        return this
    }

    /**
     * 视频导出档位（替代旧 VideoQualityEnum）。
     *
     * @param videoPreset LOW / MEDIUM / HIGH
     * @return this
     */
    fun setVideoPreset(videoPreset: VideoExportPreset?): MediaBuilder {
        this.videoPreset = videoPreset ?: VideoExportPreset.MEDIUM
        this.videoCompressOptions = null
        return this
    }

    /**
     * 一次性设置视频压缩 Options（优先于分项 setter 中的 preset）。
     */
    fun setVideoCompressOptions(options: VideoCompressOptions?): MediaBuilder {
        this.videoCompressOptions = options
        if (options != null) {
            this.videoPreset = options.preset
            this.videoSkipCompressUnderKb = 0.coerceAtLeast(options.skipUnderKb)
            this.videoCompressTimeoutMs = 0L.coerceAtLeast(options.timeoutMs)
        }
        return this
    }

    /**
     * 是否显示加载框
     * @return this
     */
    fun isShowLoading(): Boolean {
        return showLoading
    }

    /**
     * 是否显示加载框
     * @param showLoading true-显示
     * @return this
     */
    fun setShowLoading(showLoading: Boolean): MediaBuilder {
        this.showLoading = showLoading
        return this
    }

    /**
     * 获取LifeCycle
     * @return LifecycleOwner
     */
    fun getLifecycleOwner(): LifecycleOwner? {
        return lifecycleOwner
    }

    /**
     * 获取视频最大时长
     * @return 单位描
     */
    fun getMaxVideoTime(): Int {
        return maxVideoTime
    }

    /**
     * 获取视频导出档位。
     */
    fun getVideoPreset(): VideoExportPreset {
        return videoPreset ?: VideoExportPreset.MEDIUM
    }

    fun getVideoCompressOptions(): VideoCompressOptions? {
        return videoCompressOptions
    }

    /**
     * 解析最终视频压缩参数（Options 对象优先，否则由分项字段组装）。
     */
    fun resolvedVideoCompressOptions(): VideoCompressOptions {
        videoCompressOptions?.let { return it }
        return VideoCompressOptions(
            getVideoPreset(),
            null,
            null,
            true,
            videoSkipCompressUnderKb,
            videoCompressTimeoutMs
        )
    }

    /**
     * 获取图片最大选择数量
     * @return 图片最大选择数量
     */
    fun getImageMaxSelectedCount(): Int {
        return imageMaxSelectedCount
    }

    fun getImageTargetSizeKb(): Int {
        return imageTargetSizeKb
    }

    fun getImageSkipUnderKb(): Int {
        return imageSkipUnderKb
    }

    fun getImageMaxLongSide(): Int {
        return imageMaxLongSide
    }

    fun getImageCompressOptions(): ImageCompressOptions? {
        return imageCompressOptions
    }

    /**
     * 解析最终图片压缩参数。
     */
    fun resolvedImageCompressOptions(): ImageCompressOptions {
        imageCompressOptions?.let { return it }
        return ImageCompressOptions(
            imageMaxLongSide,
            1.coerceAtLeast(imageTargetSizeKb),
            0.coerceAtLeast(imageSkipUnderKb),
            ImageOutputFormat.WEBP,
            80
        )
    }

    /**
     * 视频跳过压缩的大小阈值（kb）。0 表示始终压缩
     */
    fun getVideoSkipCompressUnderKb(): Int {
        return videoSkipCompressUnderKb
    }

    /**
     * 单次视频压缩超时毫秒。0 表示不启用超时。
     */
    fun getVideoCompressTimeoutMs(): Long {
        return videoCompressTimeoutMs
    }

    /**
     * 解析 FileProvider authority：自定义值优先，否则 {@code packageName.FileProvider}
     */
    fun getFileProviderAuthority(): String {
        val custom = fileProviderAuthority
        return if (custom.isNullOrEmpty()) {
            mContext.packageName + FILE_PROVIDER_SUFFIX
        } else {
            custom
        }
    }

    /**
     * 将本地文件转为 FileProvider Uri（authority 跟随 {@link #getFileProviderAuthority()}）
     */
    fun fileProviderUri(file: File): Uri {
        requireNotNull(file) { "fileProviderUri file must not be null" }
        return FileProvider.getUriForFile(mContext, getFileProviderAuthority(), file)
    }


    /**
     * 获取选择的类型
     * @return 选择类型
     */
    fun getChooseType(): MediaPickerTypeEnum {
        return chooseType
    }

    /**
     * 是否在系统相机拍照成功后写入俯仰/偏航/翻滚角及经纬度海拔到 EXIF。
     * 默认 false，需显式开启；写入失败不阻断原有流程。
     */
    fun isWriteCaptureExifMetadata(): Boolean {
        return writeCaptureExifMetadata
    }

    fun setWriteCaptureExifMetadata(writeCaptureExifMetadata: Boolean): MediaBuilder {
        this.writeCaptureExifMetadata = writeCaptureExifMetadata
        return this
    }

    fun isRequestCaptureExifLocationPermission(): Boolean {
        return requestCaptureExifLocationPermission
    }

    fun setRequestCaptureExifLocationPermission(requestCaptureExifLocationPermission: Boolean): MediaBuilder {
        this.requestCaptureExifLocationPermission = requestCaptureExifLocationPermission
        return this
    }

    fun isShowCaptureExifPermissionDialog(): Boolean {
        return showCaptureExifPermissionDialog
    }

    fun setShowCaptureExifPermissionDialog(showCaptureExifPermissionDialog: Boolean): MediaBuilder {
        this.showCaptureExifPermissionDialog = showCaptureExifPermissionDialog
        return this
    }

    fun getCaptureExifPermissionPositiveText(): String? {
        return captureExifPermissionPositiveText
    }

    fun setCaptureExifPermissionPositiveText(captureExifPermissionPositiveText: String?): MediaBuilder {
        this.captureExifPermissionPositiveText = captureExifPermissionPositiveText
        return this
    }

    fun getCaptureExifPermissionNegativeText(): String? {
        return captureExifPermissionNegativeText
    }

    fun setCaptureExifPermissionNegativeText(captureExifPermissionNegativeText: String?): MediaBuilder {
        this.captureExifPermissionNegativeText = captureExifPermissionNegativeText
        return this
    }

    fun getCaptureExifPermissionSpannableContent(): SpannableString? {
        return captureExifPermissionSpannableContent
    }

    fun setCaptureExifPermissionSpannableContent(captureExifPermissionSpannableContent: SpannableString?): MediaBuilder {
        this.captureExifPermissionSpannableContent = captureExifPermissionSpannableContent
        return this
    }

    fun getCaptureExifPermissionMessage(): String? {
        return captureExifPermissionMessage
    }

    fun setCaptureExifPermissionMessage(captureExifPermissionMessage: String?): MediaBuilder {
        this.captureExifPermissionMessage = captureExifPermissionMessage
        return this
    }

    fun getCaptureExifPermissionDeniedMessage(): String? {
        return captureExifPermissionDeniedMessage
    }

    fun setCaptureExifPermissionDeniedMessage(captureExifPermissionDeniedMessage: String?): MediaBuilder {
        this.captureExifPermissionDeniedMessage = captureExifPermissionDeniedMessage
        return this
    }

    fun isShowCaptureExifPermissionDeniedTip(): Boolean {
        return showCaptureExifPermissionDeniedTip
    }

    fun setShowCaptureExifPermissionDeniedTip(showCaptureExifPermissionDeniedTip: Boolean): MediaBuilder {
        this.showCaptureExifPermissionDeniedTip = showCaptureExifPermissionDeniedTip
        return this
    }

    fun getOnCaptureExifPermissionPositiveClickListener(): OnDialogInterfaceClickListener? {
        return onCaptureExifPermissionPositiveClickListener
    }

    fun setOnCaptureExifPermissionPositiveClickListener(
        onCaptureExifPermissionPositiveClickListener: OnDialogInterfaceClickListener,
    ): MediaBuilder {
        this.onCaptureExifPermissionPositiveClickListener =
            onCaptureExifPermissionPositiveClickListener
        return this
    }

    fun getOnCaptureExifPermissionNegativeClickListener(): OnDialogInterfaceClickListener? {
        return onCaptureExifPermissionNegativeClickListener
    }

    fun setOnCaptureExifPermissionNegativeClickListener(
        onCaptureExifPermissionNegativeClickListener: OnDialogInterfaceClickListener,
    ): MediaBuilder {
        this.onCaptureExifPermissionNegativeClickListener =
            onCaptureExifPermissionNegativeClickListener
        return this
    }

    fun hasCaptureExifPermissionPositiveTextColor(): Boolean {
        return hasCaptureExifPermissionPositiveTextColor
    }

    fun getCaptureExifPermissionPositiveTextColor(): Int {
        return captureExifPermissionPositiveTextColor
    }

    fun setCaptureExifPermissionPositiveTextColor(captureExifPermissionPositiveTextColor: Int): MediaBuilder {
        this.captureExifPermissionPositiveTextColor = captureExifPermissionPositiveTextColor
        this.hasCaptureExifPermissionPositiveTextColor = true
        return this
    }

    fun hasCaptureExifPermissionNegativeTextColor(): Boolean {
        return hasCaptureExifPermissionNegativeTextColor
    }

    fun getCaptureExifPermissionNegativeTextColor(): Int {
        return captureExifPermissionNegativeTextColor
    }

    fun setCaptureExifPermissionNegativeTextColor(captureExifPermissionNegativeTextColor: Int): MediaBuilder {
        this.captureExifPermissionNegativeTextColor = captureExifPermissionNegativeTextColor
        this.hasCaptureExifPermissionNegativeTextColor = true
        return this
    }

    /**
     * 获取系统相机拍照输出 MIME 类型
     *
     * @return MIME 类型，默认 image/jpeg
     */
    fun getCaptureImageMimeType(): String {
        return captureImageMimeType
    }

    /**
     * 设置系统相机拍照输出 MIME 类型
     *
     * @param captureImageMimeType MIME 类型，如 image/jpeg；传 null 或空则恢复默认
     * @return this
     */
    fun setCaptureImageMimeType(captureImageMimeType: String?): MediaBuilder {
        this.captureImageMimeType = captureImageMimeType?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_CAPTURE_IMAGE_MIME_TYPE
        return this
    }

    /**
     * 获取系统相机拍照输出文件扩展名
     *
     * @return 扩展名（含点号），默认 .jpg
     */
    fun getCaptureImageExtension(): String {
        return captureImageExtension
    }

    /**
     * 设置系统相机拍照输出文件扩展名；同时作用于压缩、水印等图片输出的文件名。
     * 压缩/水印写入时会根据扩展名选择 JPEG、PNG 或 WEBP 编码。
     *
     * @param captureImageExtension 扩展名，如 .jpg 或 jpg；传 null 或空则恢复默认
     * @return this
     */
    fun setCaptureImageExtension(captureImageExtension: String?): MediaBuilder {
        this.captureImageExtension =
            normalizeExtension(captureImageExtension, DEFAULT_CAPTURE_IMAGE_EXTENSION)
        return this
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
    fun setCaptureImageFormat(mimeType: String?, fileExtension: String?): MediaBuilder {
        return setCaptureImageMimeType(mimeType).setCaptureImageExtension(fileExtension)
    }

    /**
     * 获取系统相机录像输出 MIME 类型
     *
     * @return MIME 类型，默认 video/mp4
     */
    fun getCaptureVideoMimeType(): String {
        return captureVideoMimeType
    }

    /**
     * 设置系统相机录像输出 MIME 类型
     *
     * @param captureVideoMimeType MIME 类型，如 video/mp4；传 null 或空则恢复默认
     * @return this
     */
    fun setCaptureVideoMimeType(captureVideoMimeType: String?): MediaBuilder {
        this.captureVideoMimeType = captureVideoMimeType?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_CAPTURE_VIDEO_MIME_TYPE
        return this
    }

    /**
     * 获取系统相机录像输出文件扩展名
     *
     * @return 扩展名（含点号），默认 .mp4
     */
    fun getCaptureVideoExtension(): String {
        return captureVideoExtension
    }

    /**
     * 设置系统相机录像输出文件扩展名；同时作用于视频压缩输出的文件名。
     * 视频压缩底层仍输出 MP4 容器，扩展名仅影响最终文件名。
     *
     * @param captureVideoExtension 扩展名，如 .mp4 或 mp4；传 null 或空则恢复默认
     * @return this
     */
    fun setCaptureVideoExtension(captureVideoExtension: String?): MediaBuilder {
        this.captureVideoExtension =
            normalizeExtension(captureVideoExtension, DEFAULT_CAPTURE_VIDEO_EXTENSION)
        return this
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
    fun setCaptureVideoFormat(mimeType: String?, fileExtension: String?): MediaBuilder {
        return setCaptureVideoMimeType(mimeType).setCaptureVideoExtension(fileExtension)
    }

    /**
     * 生成系统相机拍照输出文件名（不含路径）
     *
     * @return 如 IMAGE_20250702120000.jpg
     */
    fun buildCaptureImageFileName(): String {
        return "IMAGE_" + MediaUtil.getCurrentTime() + captureImageExtension
    }

    /**
     * 生成系统相机录像输出文件名（不含路径）
     *
     * @return 如 VIDEO_20250702120000.mp4
     */
    fun buildCaptureVideoFileName(): String {
        return "VIDEO_" + MediaUtil.getCurrentTime() + captureVideoExtension
    }

    /**
     * 生成图片类输出（压缩、水印等）不重名基础文件名，不含路径
     *
     * @param prefix 文件名前缀，如 IMG_、IMAGE_WM_
     * @return 不含扩展名的基础文件名
     */
    fun buildImageOutputBaseName(prefix: String): String {
        return MediaUtil.getNoRepeatFileName(getImageOutPutPath(), prefix, captureImageExtension)
            ?: (prefix + MediaUtil.getCurrentTime())
    }

    /**
     * 生成图片类输出（压缩、水印等）完整 File，扩展名跟随 {@link #captureImageExtension}
     *
     * @param prefix 文件名前缀，如 IMG_、IMAGE_WM_
     * @return 输出文件对象
     */
    fun buildImageOutputFile(prefix: String): File {
        return File(getImageOutPutPath(), buildImageOutputBaseName(prefix) + captureImageExtension)
    }

    /**
     * 生成视频类输出（压缩等）不重名基础文件名，不含路径
     *
     * @param prefix 文件名前缀，如 VIDEO_
     * @return 不含扩展名的基础文件名
     */
    fun buildVideoOutputBaseName(prefix: String): String {
        return MediaUtil.getNoRepeatFileName(getVideoOutPutPath(), prefix, captureVideoExtension)
            ?: (prefix + MediaUtil.getCurrentTime())
    }

    /**
     * 生成视频类输出（压缩等）完整 File，扩展名跟随 {@link #captureVideoExtension}
     *
     * @param prefix 文件名前缀，如 VIDEO_
     * @return 输出文件对象
     */
    fun buildVideoOutputFile(prefix: String): File {
        return File(getVideoOutPutPath(), buildVideoOutputBaseName(prefix) + captureVideoExtension)
    }

    private fun normalizeExtension(extension: String?, defaultExtension: String): String {
        val ext = extension?.takeIf { it.isNotEmpty() } ?: return defaultExtension
        return if (ext.startsWith(".")) ext else ".$ext"
    }

    /**
     * 获取视频最大选择数量
     * @return 视频最大选择数量
     */
    fun getVideoMaxSelectedCount(): Int {
        return videoMaxSelectedCount
    }

    /**
     * 创建MediaHelper对象
     */
    fun builder(): MediaHelper {
        if (lifecycleOwner == null) {
            throw RuntimeException("please bind lifecycle")
        }
        return MediaHelper(this)
    }

}
