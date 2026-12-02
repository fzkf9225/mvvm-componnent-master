package io.coderf.arklab.media

import kotlin.jvm.JvmField

import android.app.Dialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.HandlerThread
import android.os.Looper
import android.os.Message
import android.view.View

import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.core.content.ContextCompat


import io.coderf.arklab.media.bean.MediaBean
import io.coderf.arklab.media.bean.MediaResult
import io.coderf.arklab.media.bean.SelectorOptions
import io.coderf.arklab.media.dialog.ActionSheetDismissTracker
import io.coderf.arklab.media.dialog.OpenFileDialog
import io.coderf.arklab.media.R
import io.coderf.arklab.media.dialog.OpenImageDialog
import io.coderf.arklab.media.dialog.OpenMediaDialog
import io.coderf.arklab.media.dialog.OpenShootDialog
import io.coderf.arklab.media.dialog.PermissionReminderDialog
import io.coderf.arklab.media.dialog.TipDialog
import io.coderf.arklab.media.enums.MediaPickerTypeEnum
import io.coderf.arklab.media.enums.MediaTypeEnum
import io.coderf.arklab.media.compress.common.CompressScheduler
import io.coderf.arklab.media.compress.image.ImageCompressOptions
import io.coderf.arklab.media.compress.video.VideoCompressOptions
import io.coderf.arklab.media.handler.WaterMarkHandler
import io.coderf.arklab.media.listener.OnDialogInterfaceClickListener
import io.coderf.arklab.media.helper.ConstantsHelper
import io.coderf.arklab.media.helper.MediaLifecycleObserver
import io.coderf.arklab.media.helper.MediaResultPublisher
import io.coderf.arklab.media.helper.UIController
import io.coderf.arklab.media.utils.LogUtil

/**
 * 拍照、拍摄视频、图片视频压缩工具类
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2021/2/5 14:19
 * @updated 2026/12/1
 */
class MediaHelper :
    OpenImageDialog.OnOpenImageClickListener,
    OpenShootDialog.OnOpenVideoClickListener,
    OpenFileDialog.OnOpenFileClickListener,
    OpenMediaDialog.OnOpenMediaClickListener {
    companion object {
        @JvmField
        val TAG: String = MediaHelper::class.java.simpleName
        const val DEFAULT_ALBUM_MAX_COUNT: Int = 9
        const val DEFAULT_VIDEO_MAX_COUNT: Int = 9
        const val DEFAULT_AUDIO_MAX_COUNT: Int = 9
        const val DEFAULT_FILE_MAX_COUNT: Int = 9
        const val DEFAULT_MEDIA_MAX_COUNT: Int = 9
    }

    /**
     * 媒体结果统一分发（Pick / Compress / WaterMark）。
     */
    private val mediaResultPublisher: MediaResultPublisher = MediaResultPublisher()


    /** 配置与输出路径等，可在注入后继续 setter 修改 */
    internal lateinit var mediaBuilder: MediaBuilder

    /** 媒体流程专用 Loading / Toast（与页面请求 UI 分离） */
    internal lateinit var uiController: UIController

    /** 注册权限与选择器 Launcher，随 Lifecycle 释放 */
    private val mediaLifecycleObserver: MediaLifecycleObserver = MediaLifecycleObserver(this)

    /** 压缩/水印后台队列（单线程，避免多任务交错写 Loading） */
    private val handlerThread: HandlerThread = HandlerThread("mediaHelperThread", 10)

    /** ON_DESTROY 后为 true，压缩回调应跳过 */
    @Volatile
    private var releasedFlag: Boolean = false

    /** 拍照 EXIF 定位权限申请完成后继续打开相机的动作 */
    private var pendingCaptureExifPermissionAction: Runnable? = null

    /** 权限弹窗授权后继续执行的动作（如 openImg / camera） */
    private var pendingPermissionContinuation: Runnable? = null

    internal constructor(mediaBuilder: MediaBuilder) {
        this.mediaBuilder = mediaBuilder
        val lifecycleOwner = mediaBuilder.getLifecycleOwner()
            ?: throw IllegalArgumentException("MediaBuilder.bindLifeCycle(LifecycleOwner) is required before build()")
        uiController = UIController(mediaBuilder.getContext(), lifecycleOwner.lifecycle)
        lifecycleOwner.lifecycle.addObserver(mediaLifecycleObserver)
    }

    fun getUIController(): UIController {
        return uiController
    }

    fun getMediaBuilder(): MediaBuilder {
        return mediaBuilder
    }

    /**
     * 统一媒体结果 LiveData（Pick / Compress / WaterMark）。
     */
    fun getMediaResultLiveData(): androidx.lifecycle.LiveData<MediaResult> {
        return mediaResultPublisher.getMediaResultLiveData()
    }

    /**
     * 统一媒体结果 Flow（Kotlin 协程友好）。
     */
    fun getMediaResultFlow(): kotlinx.coroutines.flow.SharedFlow<MediaResult> {
        return mediaResultPublisher.getMediaResultFlow()
    }

    fun getMediaResultPublisher(): MediaResultPublisher {
        return mediaResultPublisher
    }

    fun postPickResult(mediaBean: MediaBean?) {
        if (mediaBean == null) return
        mediaResultPublisher.postPick(mediaBean)
    }

    fun postCompressResult(mediaBean: MediaBean?) {
        if (mediaBean == null) return
        mediaResultPublisher.postCompress(mediaBean)
    }

    fun postWaterMarkResult(mediaBean: MediaBean?) {
        if (mediaBean == null) return
        mediaResultPublisher.postWaterMark(mediaBean)
    }

    /**
     * 取出并清空权限申请通过后需要继续执行的动作（供 {@link io.coderf.arklab.media.helper.MediaLifecycleObserver} 回调）。
     */
    fun drainPendingPermissionContinuation(): Runnable? {
        val continuation = pendingPermissionContinuation
        pendingPermissionContinuation = null
        return continuation
    }

    /**
     * WebView 等：ActionSheet 未选业务项即关闭时回调（释放 file chooser）。
     * 经 {@link #setActionSheetDismissWithoutPicker} 设置。
     */
    private var actionSheetDismissWithoutPicker: Runnable? = null

    /**
     * WebView 等场景：用户关闭底部 ActionSheet 且未点「相册/拍照」时回调，用于释放 file chooser。
     */
    fun setActionSheetDismissWithoutPicker(runnable: Runnable?): MediaHelper {
        actionSheetDismissWithoutPicker = runnable
        return this
    }

    fun openImageDialog(v: View?, mediaType: Int) {
        val context = v?.context ?: return
        val dialog = OpenImageDialog(context)
            .setMediaType(mediaType)
            .setOnOpenImageClickListener(this)
            .builder()
        bindActionSheetDismiss(dialog)
        dialog.show()
    }

    fun openFileDialog(v: View?, buttonMessage: String?, chooseType: Int) {
        val context = v?.context ?: return
        val dialog = OpenFileDialog(context)
            .setChooseType(chooseType)
            .setButtonMessage(buttonMessage)
            .setOnOpenFileClickListener(this)
            .builder()
        bindActionSheetDismiss(dialog)
        dialog.show()
    }

    fun openShootDialog(v: View?, mediaType: Int) {
        val context = v?.context ?: return
        val dialog = OpenShootDialog(context)
            .setMediaType(mediaType)
            .setOnOpenVideoClickListener(this)
            .builder()
        bindActionSheetDismiss(dialog)
        dialog.show()
    }

    fun openMediaDialog(v: View?, mediaType: Int) {
        val context = v?.context ?: return
        val dialog = OpenMediaDialog(context)
            .setMediaType(mediaType)
            .setOnOpenMediaClickListener(this)
            .builder()
        bindActionSheetDismiss(dialog)
        dialog.show()
    }

    private fun bindActionSheetDismiss(dialog: Dialog) {
        if (actionSheetDismissWithoutPicker != null) {
            ActionSheetDismissTracker.attach(
                dialog,
                actionSheetDismissWithoutPicker
            )
        }
    }

    /**
     * 判断权限集合
     */
    fun lacksPermissions(mContext: Context?, vararg permissions: String?): Boolean {
        if (mContext == null || permissions.isEmpty()) {
            return true
        }
        for (permission in permissions) {
            if (permission == null) {
                continue
            }
            if (lacksPermission(mContext, permission)) {
                return true
            }
        }
        return false
    }

    /**
     * 判断是否缺少权限
     */
    private fun lacksPermission(mContext: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(mContext, permission) ==
                PackageManager.PERMISSION_DENIED
    }

    private fun hasImageReadAccess(): Boolean {
        val context = mediaBuilder.getContext()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return !lacksPermission(context, android.Manifest.permission.READ_MEDIA_IMAGES)
                    || !lacksPermission(
                context,
                android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return !lacksPermission(context, android.Manifest.permission.READ_MEDIA_IMAGES)
        }
        return !lacksPermission(context, android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private fun hasVideoReadAccess(): Boolean {
        val context = mediaBuilder.getContext()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return !lacksPermission(context, android.Manifest.permission.READ_MEDIA_VIDEO)
                    || !lacksPermission(
                context,
                android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return !lacksPermission(context, android.Manifest.permission.READ_MEDIA_VIDEO)
        }
        return !lacksPermission(context, android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    /**
     * 按当前 API 解析图片读取权限数组。
     */
    private fun resolveImageReadPermissions(): Array<String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return ConstantsHelper.PERMISSIONS_IMAGE_READ_UPSIDE_DOWN_CAKE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ConstantsHelper.PERMISSIONS_IMAGE_READ_TIRAMISU
        }
        return ConstantsHelper.PERMISSIONS_READ
    }

    /**
     * 按当前 API 解析视频读取权限数组。
     */
    private fun resolveVideoReadPermissions(): Array<String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return ConstantsHelper.PERMISSIONS_VIDEO_READ_UPSIDE_DOWN_CAKE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ConstantsHelper.PERMISSIONS_VIDEO_READ_TIRAMISU
        }
        return ConstantsHelper.PERMISSIONS_READ
    }

    /**
     * 按当前 API 解析图片+视频混合读取权限数组。
     */
    private fun resolveMediaReadPermissions(): Array<String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return ConstantsHelper.PERMISSIONS_MEDIA_READ_UPSIDE_DOWN_CAKE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ConstantsHelper.PERMISSIONS_MEDIA_READ_TIRAMISU
        }
        return ConstantsHelper.PERMISSIONS_READ
    }

    /**
     * 权限检测；授权通过后执行 continuation（如重新 openImg）。
     * <p>
     * 自定义 {@link MediaBuilder#setOnPermissionPositiveClickListener} 若已设置，
     * 会在默认「去授权」逻辑之前回调，随后仍会 {@code launch(permissions)}，
     * 避免业务只改文案/埋点时漏掉系统授权框。
     */
    /**
     * 选图/拍照依赖 Lifecycle ON_CREATE 注册的 Launcher；过早调用直接中止并打日志。
     */
    private fun ensureLaunchersReady(): Boolean {
        if (mediaLifecycleObserver.areLaunchersReady()) {
            return true
        }
        LogUtil.e(
            TAG,
            "MediaHelper launchers not ready: call after LifecycleOwner ON_CREATE",
        )
        return false
    }

    private fun checkPermission(permissions: Array<String>, continuation: Runnable?) {
        if (!ensureLaunchersReady()) {
            return
        }
        pendingPermissionContinuation = continuation
        if (!mediaBuilder.isShowPermissionDialog()) {
            mediaLifecycleObserver.permissionLauncher.launch(permissions)
            return
        }
        val dialog = PermissionReminderDialog(mediaBuilder.getContext())
            .setMessage(mediaBuilder.getPermissionMessage())
            .setSpannableContent(mediaBuilder.getPermissionSpannableContent())
            .setNegativeText(mediaBuilder.getPermissionNegativeText())
            .setPositiveText(mediaBuilder.getPermissionPositiveText())
        if (mediaBuilder.hasPermissionPositiveTextColor()) {
            dialog.setPositiveTextColor(mediaBuilder.getPermissionPositiveTextColor())
        }
        if (mediaBuilder.hasPermissionNegativeTextColor()) {
            dialog.setNegativeTextColor(mediaBuilder.getPermissionNegativeTextColor())
        }
        dialog.setOnPositiveClickListener { d ->
            mediaBuilder.getOnPermissionPositiveClickListener()?.onDialogClick(d)
            mediaLifecycleObserver.permissionLauncher.launch(permissions)
        }.setOnNegativeClickListener(
            mediaBuilder.getOnPermissionNegativeClickListener()
                ?: OnDialogInterfaceClickListener { dialog -> dialog?.dismiss() }
        )
            .builder()
            .show()
    }

    /**
     * 是否已具备拍照 EXIF 所需的定位权限（精确或粗略任一即可）
     */
    fun hasCaptureExifLocationPermission(): Boolean {
        val context = mediaBuilder.getContext()
        return !lacksPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
                || !lacksPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    /**
     * 打开相机前确保拍照 EXIF 定位权限已处理：无权限则弹窗/系统授权，授权与否均会继续 {@code onReady}。
     */
    fun ensureCaptureExifLocationPermission(onReady: Runnable?) {
        if (onReady == null) {
            return
        }
        if (!mediaBuilder.isWriteCaptureExifMetadata()
            || !mediaBuilder.isRequestCaptureExifLocationPermission()
            || hasCaptureExifLocationPermission()
        ) {
            onReady.run()
            return
        }
        pendingCaptureExifPermissionAction = onReady
        requestCaptureExifLocationPermission()
    }

    private fun requestCaptureExifLocationPermission() {
        if (!ensureLaunchersReady()) {
            pendingCaptureExifPermissionAction?.run()
            pendingCaptureExifPermissionAction = null
            return
        }
        val permissions = ConstantsHelper.PERMISSIONS_CAPTURE_EXIF_LOCATION
        if (!mediaBuilder.isShowCaptureExifPermissionDialog()) {
            mediaLifecycleObserver.captureExifPermissionLauncher.launch(permissions)
            return
        }
        val dialog = PermissionReminderDialog(mediaBuilder.getContext())
            .setMessage(mediaBuilder.getCaptureExifPermissionMessage())
            .setSpannableContent(mediaBuilder.getCaptureExifPermissionSpannableContent())
            .setNegativeText(mediaBuilder.getCaptureExifPermissionNegativeText())
            .setPositiveText(mediaBuilder.getCaptureExifPermissionPositiveText())
        if (mediaBuilder.hasCaptureExifPermissionPositiveTextColor()) {
            dialog.setPositiveTextColor(mediaBuilder.getCaptureExifPermissionPositiveTextColor())
        }
        if (mediaBuilder.hasCaptureExifPermissionNegativeTextColor()) {
            dialog.setNegativeTextColor(mediaBuilder.getCaptureExifPermissionNegativeTextColor())
        }
        dialog.setOnPositiveClickListener { d ->
            mediaBuilder.getOnCaptureExifPermissionPositiveClickListener()?.onDialogClick(d)
            mediaLifecycleObserver.captureExifPermissionLauncher.launch(permissions)
        }.setOnNegativeClickListener(
            mediaBuilder.getOnCaptureExifPermissionNegativeClickListener()
                ?: OnDialogInterfaceClickListener {
                    continueAfterCaptureExifPermissionResult(false)
                }
        )
            .builder()
            .show()
    }

    /**
     * 拍照 EXIF 定位权限申请结束（含用户点「暂不授权」），继续挂起的打开相机流程。
     */
    fun continueAfterCaptureExifPermissionResult(allGranted: Boolean) {
        val action = pendingCaptureExifPermissionAction
        pendingCaptureExifPermissionAction = null
        if (!allGranted && mediaBuilder.isShowCaptureExifPermissionDeniedTip()) {
            TipDialog(mediaBuilder.getContext())
                .setMessage(mediaBuilder.getCaptureExifPermissionDeniedMessage())
                .setNegativeText(mediaBuilder.getCaptureExifPermissionNegativeText())
                .setPositiveText(mediaBuilder.getContext().getString(R.string.media_got_it))
                .setOnPositiveClickListener { it?.dismiss() }
                .setOnNegativeClickListener { it?.dismiss() }
                .builder()
                .show()
        }
        if (action != null) {
            action.run()
        }
    }

    private fun ensureCameraPermission(onReady: Runnable): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ConstantsHelper.PERMISSIONS_CAMERA_R
        } else {
            ConstantsHelper.PERMISSIONS_CAMERA
        }
        if (lacksPermissions(mediaBuilder.getContext(), *permissions)) {
            checkPermission(permissions) {
                // 二次进入时若仍缺权限则停止，避免拒绝后死循环弹窗
                if (!lacksPermissions(mediaBuilder.getContext(), *permissions)) {
                    onReady.run()
                }
            }
            return false
        }
        return true
    }

    /**
     * 开始压缩图片（使用 MediaBuilder 上的图片 Options）。
     */
    fun startCompressImage(images: List<Uri>?) {
        startCompressImage(images, null)
    }

    /**
     * 开始压缩图片。
     *
     * @param images  源图 Uri
     * @param options 非 null 时覆盖 Builder 配置
     */
    fun startCompressImage(images: List<Uri>?, options: ImageCompressOptions?) {
        if (releasedFlag || images.isNullOrEmpty()) {
            return
        }
        CompressScheduler(this, handlerLooper()).startImages(images, options)
    }

    override
    fun fileClick(chooseType: Int) {
        if (OpenFileDialog.AUDIO == chooseType) {
            openAudio()
        } else if (OpenFileDialog.FILE == chooseType) {
            openFile()
        }
    }

    fun openAudio() {
        openAudio(null)
    }

    /**
     * 打开音频选择页面
     */
    fun openAudio(customAudioType: Array<String>? = null) {
        if (isMoreThanMaxAudio()) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (lacksPermissions(
                    mediaBuilder.getContext(),
                    *ConstantsHelper.PERMISSIONS_AUDIT_READ_TIRAMISU
                )
            ) {
                checkPermission(ConstantsHelper.PERMISSIONS_AUDIT_READ_TIRAMISU) {
                    if (!lacksPermissions(
                            mediaBuilder.getContext(),
                            *ConstantsHelper.PERMISSIONS_AUDIT_READ_TIRAMISU,
                        )
                    ) {
                        openAudio(customAudioType)
                    }
                }
                return
            }
        } else {
            if (lacksPermissions(mediaBuilder.getContext(), *ConstantsHelper.PERMISSIONS_READ)) {
                checkPermission(ConstantsHelper.PERMISSIONS_READ) {
                    if (!lacksPermissions(
                            mediaBuilder.getContext(),
                            *ConstantsHelper.PERMISSIONS_READ
                        )
                    ) {
                        openAudio(customAudioType)
                    }
                }
                return
            }
        }
        if (!ensureLaunchersReady()) {
            return
        }
        val audioType =
            resolveMimeTypes(customAudioType, mediaBuilder.getAudioType(), arrayOf("audio/*"))
        if (mediaBuilder.getAudioMaxSelectedCount() == 1) {
            mediaLifecycleObserver.singleLauncher
                .launch(SelectorOptions(audioType, MediaTypeEnum.AUDIO))
        } else {
            mediaLifecycleObserver.multiLauncher
                .launch(SelectorOptions(audioType, MediaTypeEnum.AUDIO))
        }
    }

    fun openFile() {
        openFile(null)
    }

    /**
     * 打开文件管理器
     */
    fun openFile(customFileType: Array<String>? = null) {
        if (isMoreThanMaxFile()) {
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            if (lacksPermissions(mediaBuilder.getContext(), *ConstantsHelper.PERMISSIONS_READ)) {
                checkPermission(ConstantsHelper.PERMISSIONS_READ) {
                    if (!lacksPermissions(
                            mediaBuilder.getContext(),
                            *ConstantsHelper.PERMISSIONS_READ
                        )
                    ) {
                        openFile(customFileType)
                    }
                }
                return
            }
        }
        if (!ensureLaunchersReady()) {
            return
        }
        val fileType = resolveMimeTypes(customFileType, mediaBuilder.getFileType(), arrayOf("*/*"))
        if (mediaBuilder.getFileMaxSelectedCount() == 1) {
            mediaLifecycleObserver.singleLauncher
                .launch(SelectorOptions(fileType, MediaTypeEnum.FILE))
        } else {
            mediaLifecycleObserver.multiLauncher
                .launch(SelectorOptions(fileType, MediaTypeEnum.FILE))
        }
    }

    private fun handlerLooper(): Looper {
        if (!handlerThread.isAlive) {
            handlerThread.start()
        }
        return handlerThread.getLooper()
    }

    /**
     * 生命周期结束时释放后台线程，避免 HandlerThread 泄漏。
     */
    fun release() {
        releasedFlag = true
        uiController.hideLoading()
        if (handlerThread.isAlive) {
            handlerThread.quitSafely()
        }
    }

    /**
     * 是否已随 Lifecycle ON_DESTROY 释放。压缩/水印回调应跳过已释放实例。
     */
    fun isReleased(): Boolean {
        return releasedFlag
    }

    /**
     * 开始添加水印
     */
    fun startWaterMark(bitmap: Bitmap?) {
        startWaterMark(bitmap, 100)
    }

    /**
     * 开始添加水印
     */
    fun startWaterMark(bitmap: Bitmap?, alpha: Int) {
        if (releasedFlag || bitmap == null) {
            return
        }
        val message = Message()
        message.obj = bitmap
        message.arg1 = alpha
        if (mediaBuilder.isShowLoading()) {
            uiController.showLoading(
                mediaBuilder.getContext().getString(R.string.media_adding_watermark)
            )
        }
        WaterMarkHandler(this, handlerLooper()).sendMessage(message)
    }

    private fun isMoreThanMaxMedia(): Boolean {
        val listener = mediaBuilder.getImageAndVideoSelectedListener()
        if (listener != null) {
            if (mediaBuilder.getMediaMaxSelectedCount() <= listener.onSelectedCount()) {
                uiController.showToast(
                    mediaBuilder.getContext().getString(
                        R.string.media_max_media_selected, mediaBuilder.getMediaMaxSelectedCount()
                    )
                )
                return true
            }
        }
        return false
    }

    private fun isMoreThanMaxImage(): Boolean {
        val listener = mediaBuilder.getImageSelectedListener()
        if (listener != null) {
            if (mediaBuilder.getImageMaxSelectedCount() <= listener.onSelectedCount()) {
                uiController.showToast(
                    mediaBuilder.getContext().getString(
                        R.string.media_max_image_selected, mediaBuilder.getImageMaxSelectedCount()
                    )
                )
                return true
            }
        }
        return false
    }

    private fun isMoreThanMaxVideo(): Boolean {
        val listener = mediaBuilder.getVideoSelectedListener()
        if (listener != null) {
            if (mediaBuilder.getVideoMaxSelectedCount() <= listener.onSelectedCount()) {
                uiController.showToast(
                    mediaBuilder.getContext().getString(
                        R.string.media_max_video_selected, mediaBuilder.getVideoMaxSelectedCount()
                    )
                )
                return true
            }
        }
        return false
    }

    private fun isMoreThanMaxAudio(): Boolean {
        val listener = mediaBuilder.getAudioSelectedListener()
        if (listener != null) {
            if (mediaBuilder.getAudioMaxSelectedCount() <= listener.onSelectedCount()) {
                uiController.showToast(
                    mediaBuilder.getContext().getString(
                        R.string.media_max_audio_selected, mediaBuilder.getAudioMaxSelectedCount()
                    )
                )
                return true
            }
        }
        return false
    }

    private fun isMoreThanMaxFile(): Boolean {
        val listener = mediaBuilder.getFileSelectedListener()
        if (listener != null) {
            if (mediaBuilder.getFileMaxSelectedCount() <= listener.onSelectedCount()) {
                uiController.showToast(
                    mediaBuilder.getContext().getString(
                        R.string.media_max_file_selected, mediaBuilder.getFileMaxSelectedCount()
                    )
                )
                return true
            }
        }
        return false
    }

    fun openImg() {
        openImg(null)
    }

    /**
     * 打开相册选择页面
     */
    fun openImg(customImageType: Array<String>? = null) {
        if (!ensureLaunchersReady()) {
            return
        }
        if (mediaBuilder.getChooseType() == MediaPickerTypeEnum.PICK) {
            if (mediaBuilder.getImageMaxSelectedCount() == 1) {
                mediaLifecycleObserver.pickImageSelectorLauncher.launch(
                    PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        .build()
                )
            } else {
                mediaLifecycleObserver.pickMuLtiImageSelectorLauncher.launch(
                    PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        .build()
                )
            }
        } else {
            if (!hasImageReadAccess()) {
                checkPermission(resolveImageReadPermissions()) {
                    if (hasImageReadAccess()) {
                        openImg(customImageType)
                    }
                }
                return
            }
            launchImagePicker(customImageType)
        }
    }

    private fun launchImagePicker(customImageType: Array<String>?) {
        val imageType =
            resolveMimeTypes(customImageType, mediaBuilder.getImageType(), arrayOf("image/*"))
        if (mediaBuilder.getImageMaxSelectedCount() == 1) {
            mediaLifecycleObserver.singleLauncher
                .launch(SelectorOptions(imageType, MediaTypeEnum.IMAGE))
        } else {
            mediaLifecycleObserver.multiLauncher
                .launch(SelectorOptions(imageType, MediaTypeEnum.IMAGE))
        }
    }

    fun openMedia() {
        openMedia(null)
    }

    /**
     * 打开相册选择页面，包含视频、图片一起
     */
    fun openMedia(customMediaType: Array<String>? = null) {
        if (!ensureLaunchersReady()) {
            return
        }
        if (mediaBuilder.getChooseType() == MediaPickerTypeEnum.PICK) {
            if (mediaBuilder.getMediaMaxSelectedCount() == 1) {
                mediaLifecycleObserver.pickMediaSelectorLauncher.launch(
                    PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        .build()
                )
            } else {
                mediaLifecycleObserver.pickMuLtiMediaSelectorLauncher.launch(
                    PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        .build()
                )
            }
        } else {
            // 图片或视频任一侧缺少读权限都要申请（原先用「与」会漏掉只缺一侧的场景）
            if (!hasImageReadAccess() || !hasVideoReadAccess()) {
                checkPermission(resolveMediaReadPermissions()) {
                    // 至少一侧可读则打开；两侧皆无则停止，避免死循环
                    if (hasImageReadAccess() || hasVideoReadAccess()) {
                        launchMediaPicker(customMediaType)
                    }
                }
                return
            }
            launchMediaPicker(customMediaType)
        }
    }

    private fun launchMediaPicker(customMediaType: Array<String>?) {
        val mediaType = resolveMimeTypes(
            customMediaType,
            mediaBuilder.getMediaType(),
            arrayOf("image/*", "video/*"),
        )
        if (mediaBuilder.getMediaMaxSelectedCount() == 1) {
            mediaLifecycleObserver.singleLauncher.launch(
                SelectorOptions(mediaType, MediaTypeEnum.IMAGE_AND_VIDEO)
            )
        } else {
            mediaLifecycleObserver.multiLauncher.launch(
                SelectorOptions(mediaType, MediaTypeEnum.IMAGE_AND_VIDEO)
            )
        }
    }

    /**
     * 打开摄像机
     */
    fun camera() {
        if (!ensureLaunchersReady()) {
            return
        }
        if (!ensureCameraPermission(Runnable { camera() })) {
            return
        }
        ensureCaptureExifLocationPermission(Runnable {
            mediaLifecycleObserver.cameraLauncher.launch(MediaTypeEnum.IMAGE)
        })
    }

    /**
     * 打开摄像机
     */
    fun mediaCamera() {
        if (!ensureLaunchersReady()) {
            return
        }
        if (!ensureCameraPermission(Runnable { mediaCamera() })) {
            return
        }
        ensureCaptureExifLocationPermission(Runnable {
            mediaLifecycleObserver.cameraLauncher.launch(MediaTypeEnum.IMAGE_AND_VIDEO)
        })
    }

    /**
     * 开始压缩视频（使用 MediaBuilder 上的视频 Options / Preset）。
     */
    fun startCompressVideo(videos: List<Uri>?) {
        startCompressVideo(videos, null)
    }

    /**
     * 开始压缩视频。
     *
     * @param videos  源视频 Uri
     * @param options 非 null 时覆盖 Builder 配置
     */
    fun startCompressVideo(videos: List<Uri>?, options: VideoCompressOptions?) {
        if (releasedFlag || videos.isNullOrEmpty()) {
            return
        }
        CompressScheduler(this, handlerLooper()).startVideos(videos, options)
    }

    /**
     * 开始压缩（按 MIME 分流图片/视频，串行）。
     */
    fun startCompressMedia(mediaList: List<Uri>?) {
        if (releasedFlag || mediaList.isNullOrEmpty()) {
            return
        }
        CompressScheduler(this, handlerLooper()).startMixed(mediaList)
    }

    override fun shootClick(mediaType: Int) {
        if (isMoreThanMaxVideo()) {
            return
        }
        if (OpenShootDialog.ALBUM == mediaType) {
            openShoot()
        } else if (OpenShootDialog.CAMERA == mediaType) {
            shoot()
        }
    }

    /**
     * 打开拍摄
     */
    fun shoot() {
        if (!ensureLaunchersReady()) {
            return
        }
        if (!ensureCameraPermission(this::shoot)) {
            return
        }
        mediaLifecycleObserver.shootLauncher.launch(MediaTypeEnum.VIDEO)
    }

    /**
     * 打开拍摄
     */
    fun mediaShoot() {
        if (!ensureLaunchersReady()) {
            return
        }
        if (!ensureCameraPermission(this::mediaShoot)) {
            return
        }
        mediaLifecycleObserver.shootLauncher.launch(MediaTypeEnum.IMAGE_AND_VIDEO)
    }

    fun openShoot() {
        openShoot(null)
    }

    /**
     * 打开视频资源选择库
     */
    fun openShoot(customVideoType: Array<String>? = null) {
        if (!ensureLaunchersReady()) {
            return
        }
        if (mediaBuilder.getChooseType() == MediaPickerTypeEnum.PICK) {
            if (mediaBuilder.getVideoMaxSelectedCount() == 1) {
                mediaLifecycleObserver.pickVideoSelectorLauncher.launch(
                    PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        .build()
                )
            } else {
                mediaLifecycleObserver.pickMuLtiVideoSelectorLauncher.launch(
                    PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        .build()
                )
            }
        } else {
            if (!hasVideoReadAccess()) {
                checkPermission(resolveVideoReadPermissions()) {
                    if (hasVideoReadAccess()) {
                        openShoot(customVideoType)
                    }
                }
                return
            }
            launchVideoPicker(customVideoType)
        }
    }

    private fun launchVideoPicker(customVideoType: Array<String>?) {
        val videoType =
            resolveMimeTypes(customVideoType, mediaBuilder.getVideoType(), arrayOf("video/*"))
        if (mediaBuilder.getVideoMaxSelectedCount() == 1) {
            mediaLifecycleObserver.singleLauncher
                .launch(SelectorOptions(videoType, MediaTypeEnum.VIDEO))
        } else {
            mediaLifecycleObserver.multiLauncher
                .launch(SelectorOptions(videoType, MediaTypeEnum.VIDEO))
        }
    }

    /**
     * 解析选择器 MIME：自定义优先，其次 Builder，最后默认值。
     */
    private fun resolveMimeTypes(
        custom: Array<String>?,
        fromBuilder: Array<String>?,
        defaults: Array<String>,
    ): Array<String> {
        return when {
            !custom.isNullOrEmpty() -> custom
            !fromBuilder.isNullOrEmpty() -> fromBuilder
            else -> defaults
        }
    }

    override
    fun mediaClick(mediaType: Int) {
        if (isMoreThanMaxMedia()) {
            return
        }
        if (OpenMediaDialog.ALBUM == mediaType) {
            openMedia()
        } else if (OpenMediaDialog.CAMERA == mediaType) {
            mediaCamera()
        } else if (OpenMediaDialog.SHOOT == mediaType) {
            mediaShoot()
        }
    }

    override
    fun imageClick(mediaType: Int) {
        if (isMoreThanMaxImage()) {
            return
        }
        if (OpenImageDialog.ALBUM == mediaType) {
            openImg()
        } else if (OpenImageDialog.CAMERA == mediaType) {
            camera()
        }
    }
}
