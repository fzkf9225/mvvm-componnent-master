package io.coderf.arklab.media.helper

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import io.coderf.arklab.media.MediaHelper
import io.coderf.arklab.media.R
import io.coderf.arklab.media.bean.SelectorOptions
import io.coderf.arklab.media.callback.CameraCallBack
import io.coderf.arklab.media.callback.MultiSelectorCallBack
import io.coderf.arklab.media.callback.PickSingleSelectorCallBack
import io.coderf.arklab.media.callback.SingleSelectorCallBack
import io.coderf.arklab.media.dialog.TipDialog
import io.coderf.arklab.media.enums.MediaTypeEnum
import io.coderf.arklab.media.utils.LogUtil

/**
 * 绑定 Lifecycle，注册权限 / 相机 / 相册等 [ActivityResultLauncher]。
 * ON_CREATE 注册，ON_DESTROY 注销并 [MediaHelper.release]。
 *
 * Registry key 使用稳定命名空间（可选 [io.coderf.arklab.media.MediaBuilder.setActivityResultKeyPrefix]，
 * 否则按 LifecycleOwner 自动分配序号），避免每次 UUID 导致配置变更/进程恢复后无法回放结果。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2025/7/30 9:35
 * @updated 2026/12/1
 */
class MediaLifecycleObserver(
    private val mediaHelper: MediaHelper,
) : DefaultLifecycleObserver {

    /** 本 Helper 实例的 Activity Result key 前缀，ON_CREATE 时解析并固定 */
    private var keyNamespace: String? = null

    lateinit var permissionLauncher: ActivityResultLauncher<Array<String>>
        private set
    lateinit var captureExifPermissionLauncher: ActivityResultLauncher<Array<String>>
        private set

    lateinit var cameraLauncher: ActivityResultLauncher<MediaTypeEnum>
        private set
    lateinit var shootLauncher: ActivityResultLauncher<MediaTypeEnum>
        private set

    lateinit var singleLauncher: ActivityResultLauncher<SelectorOptions>
        private set
    lateinit var multiLauncher: ActivityResultLauncher<SelectorOptions>
        private set

    lateinit var pickMuLtiImageSelectorLauncher: ActivityResultLauncher<PickVisualMediaRequest>
        private set
    lateinit var pickImageSelectorLauncher: ActivityResultLauncher<PickVisualMediaRequest>
        private set

    lateinit var pickMuLtiMediaSelectorLauncher: ActivityResultLauncher<PickVisualMediaRequest>
        private set
    lateinit var pickMediaSelectorLauncher: ActivityResultLauncher<PickVisualMediaRequest>
        private set

    lateinit var pickMuLtiVideoSelectorLauncher: ActivityResultLauncher<PickVisualMediaRequest>
        private set
    lateinit var pickVideoSelectorLauncher: ActivityResultLauncher<PickVisualMediaRequest>
        private set

    private var takeVideoUri: TakeVideoUri? = null
    private var takeCameraUri: TakeCameraUri? = null
    private var captureMetadataHelper: CaptureMetadataHelper? = null

    private var pickImageSelector: OpenPickMediaSelector? = null
    private var pickVideoSelector: OpenPickMediaSelector? = null
    private var pickMediaSelector: OpenPickMediaSelector? = null
    private var pickMuLtiVideoSelector: OpenPickMultipleMediaSelector? = null
    private var pickMuLtiImageSelector: OpenPickMultipleMediaSelector? = null
    private var pickMuLtiImageAndViewSelector: OpenPickMultipleMediaSelector? = null
    private var multiSelector: OpenMultiSelector? = null
    private var singleSelector: OpenSingleSelector? = null

    private val captureExifPermissionCallback =
        ActivityResultCallback<Map<String, Boolean>> { result ->
            for ((key, value) in result) {
                LogUtil.logger(MediaHelper.TAG, "拍照EXIF定位权限 $key:$value")
            }
            mediaHelper.continueAfterCaptureExifPermissionResult(mediaHelper.hasCaptureExifLocationPermission())
        }

    private val permissionCallback = ActivityResultCallback<Map<String, Boolean>> { result ->
        for ((key, value) in result) {
            LogUtil.logger(MediaHelper.TAG, "$key:$value")
        }
        val continuation = mediaHelper.drainPendingPermissionContinuation()
        // API 34+「选择部分照片」只授予 READ_MEDIA_VISUAL_USER_SELECTED，
        // READ_MEDIA_IMAGES / VIDEO 会是 false。这仍然可以读已选媒体，不能当成拒绝。
        val usable = isRequestedAccessUsable(result)
        if (continuation != null) {
            if (usable) {
                continuation.run()
            } else {
                showPermissionDeniedTip()
            }
            return@ActivityResultCallback
        }
        if (!usable) {
            showPermissionDeniedTip()
        }
    }

    /**
     * API 34 及以上：已申请的图片/视频权限，完整授权或「部分照片」授权都算通过。
     * 只申请了其中一侧时，该侧必须通过；两侧都申请时，至少一侧可读。
     * 其它权限（相机、定位等）仍要求全部授予。
     */
    private fun isRequestedAccessUsable(result: Map<String, Boolean>): Boolean {
        if (result.isEmpty()) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val visualKey = Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            val imageKey = Manifest.permission.READ_MEDIA_IMAGES
            val videoKey = Manifest.permission.READ_MEDIA_VIDEO
            val askedImage = result.containsKey(imageKey)
            val askedVideo = result.containsKey(videoKey)
            if (askedImage || askedVideo || result.containsKey(visualKey)) {
                val visual = result[visualKey] == true
                val imageOk = !askedImage || result[imageKey] == true || visual
                val videoOk = !askedVideo || result[videoKey] == true || visual
                return if (askedImage && askedVideo) {
                    imageOk || videoOk
                } else {
                    imageOk && videoOk
                }
            }
        }
        return result.values.all { granted -> granted }
    }

    private fun key(suffix: String): String {
        val ns = keyNamespace
            ?: error("Activity Result key namespace not initialized")
        return "$ns/$suffix"
    }

    private fun <I, O> registerLauncher(
        registry: ActivityResultRegistry,
        owner: LifecycleOwner,
        key: String,
        contract: ActivityResultContract<I, O>,
        callback: ActivityResultCallback<O>,
    ): ActivityResultLauncher<I> {
        return if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            LogUtil.w(
                MediaHelper.TAG,
                "registerLauncher($key) after STARTED; prefer MediaBuilder.bindLifeCycle before STARTED",
            )
            registry.register(key, contract, callback)
        } else {
            registry.register(key, owner, contract, callback)
        }
    }

    override fun onCreate(owner: LifecycleOwner) {
        super.onCreate(owner)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            LogUtil.w(
                MediaHelper.TAG,
                "MediaHelper LifecycleObserver onCreate while already STARTED; Activity Result restore may be limited",
            )
        }
        keyNamespace = ActivityResultKeyAllocator.obtainNamespace(
            owner,
            mediaHelper.getMediaBuilder().getActivityResultKeyPrefix(),
        )
        LogUtil.logger(MediaHelper.TAG, "Activity Result key namespace=$keyNamespace")

        val registry = when (owner) {
            is ComponentActivity -> owner.activityResultRegistry
            is Fragment -> owner.requireActivity().activityResultRegistry
            else -> {
                val ctx = mediaHelper.getMediaBuilder().getContext()
                throw RuntimeException(ctx.getString(R.string.media_lifecycle_error))
            }
        }

        // 单选：图 / 视频 / 混合各自一份合约，避免共享 request 状态
        val openPickImageSelector = OpenPickMediaSelector()
        pickImageSelector = openPickImageSelector
        val openPickVideoSelector = OpenPickMediaSelector()
        pickVideoSelector = openPickVideoSelector
        val openPickMediaSelector = OpenPickMediaSelector()
        pickMediaSelector = openPickMediaSelector

        // 多选：注册时用平台上限，createIntent 按剩余名额动态写入 EXTRA_PICK_IMAGES_MAX
        val multiImageSelector = OpenPickMultipleMediaSelector {
            mediaHelper.remainingPickSlots(MediaTypeEnum.IMAGE)
        }
        pickMuLtiImageSelector = multiImageSelector
        pickMuLtiImageSelectorLauncher = registerLauncher(
            registry,
            owner,
            key("pickMuLtiImageSelector"),
            multiImageSelector,
            MultiSelectorCallBack(mediaHelper, multiImageSelector),
        )
        pickImageSelectorLauncher = registerLauncher(
            registry,
            owner,
            key("pickImageSelector"),
            openPickImageSelector,
            PickSingleSelectorCallBack(openPickImageSelector, mediaHelper),
        )

        val multiMediaSelector = OpenPickMultipleMediaSelector {
            mediaHelper.remainingPickSlots(MediaTypeEnum.IMAGE_AND_VIDEO)
        }
        pickMuLtiImageAndViewSelector = multiMediaSelector
        pickMuLtiMediaSelectorLauncher = registerLauncher(
            registry,
            owner,
            key("pickMuLtiMediaSelector"),
            multiMediaSelector,
            MultiSelectorCallBack(mediaHelper, multiMediaSelector),
        )
        pickMediaSelectorLauncher = registerLauncher(
            registry,
            owner,
            key("pickMediaSelector"),
            openPickMediaSelector,
            PickSingleSelectorCallBack(openPickMediaSelector, mediaHelper),
        )

        val multiVideoSelector = OpenPickMultipleMediaSelector {
            mediaHelper.remainingPickSlots(MediaTypeEnum.VIDEO)
        }
        pickMuLtiVideoSelector = multiVideoSelector
        pickMuLtiVideoSelectorLauncher = registerLauncher(
            registry,
            owner,
            key("pickMuLtiVideoSelector"),
            multiVideoSelector,
            MultiSelectorCallBack(mediaHelper, multiVideoSelector),
        )
        pickVideoSelectorLauncher = registerLauncher(
            registry,
            owner,
            key("pickVideoSelector"),
            openPickVideoSelector,
            PickSingleSelectorCallBack(openPickVideoSelector, mediaHelper),
        )

        val openSingleSelector = OpenSingleSelector()
        singleSelector = openSingleSelector
        val singleSelectorCallback = SingleSelectorCallBack(openSingleSelector, mediaHelper)
        singleLauncher = registerLauncher(
            registry,
            owner,
            key("singleSelector"),
            openSingleSelector,
            ActivityResultCallback { uri -> singleSelectorCallback.onActivityResult(uri) },
        )

        val openMultiSelector = OpenMultiSelector()
        multiSelector = openMultiSelector
        multiLauncher = registerLauncher(
            registry,
            owner,
            key("multiSelector"),
            openMultiSelector,
            MultiSelectorCallBack(mediaHelper, openMultiSelector),
        )

        permissionLauncher = registerLauncher(
            registry,
            owner,
            key("permission"),
            ActivityResultContracts.RequestMultiplePermissions(),
            permissionCallback,
        )
        captureExifPermissionLauncher = registerLauncher(
            registry,
            owner,
            key("captureExifPermission"),
            ActivityResultContracts.RequestMultiplePermissions(),
            captureExifPermissionCallback,
        )

        captureMetadataHelper = CaptureMetadataHelper(mediaHelper.getMediaBuilder().getContext())
        if (mediaHelper.getMediaBuilder().isWriteCaptureExifMetadata()) {
            captureMetadataHelper?.start()
        }

        val cameraUriContract = TakeCameraUri(mediaHelper.getMediaBuilder())
        takeCameraUri = cameraUriContract
        cameraLauncher = registerLauncher(
            registry,
            owner,
            key("camera"),
            cameraUriContract,
            CameraCallBack(
                mediaHelper.getMediaBuilder(),
                cameraUriContract,
                captureMetadataHelper,
                mediaHelper,
            ),
        )

        val videoUriContract = TakeVideoUri(
            mediaHelper.getMediaBuilder(),
            mediaHelper.getMediaBuilder().getMaxVideoTime(),
        )
        takeVideoUri = videoUriContract
        shootLauncher = registerLauncher(
            registry,
            owner,
            key("shoot"),
            videoUriContract,
            CameraCallBack(mediaHelper.getMediaBuilder(), videoUriContract, mediaHelper),
        )
    }

    private fun showPermissionDeniedTip() {
        val context: Context = mediaHelper.getMediaBuilder().getContext()
        TipDialog(context)
            .setMessage(context.getString(R.string.media_permission_denied_message))
            .setNegativeText(context.getString(R.string.media_cancel))
            .setPositiveText(context.getString(R.string.media_go_to_settings))
            .setOnPositiveClickListener {
                val intent = Intent()
                intent.action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                val uri = Uri.fromParts(
                    "package",
                    mediaHelper.getMediaBuilder().getContext().packageName,
                    null,
                )
                intent.data = uri
                mediaHelper.getMediaBuilder().getContext().startActivity(intent)
            }
            .builder()
            .show()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        captureMetadataHelper?.stop()
        captureMetadataHelper = null
        mediaHelper.release()
        super.onDestroy(owner)

        if (::pickMuLtiImageSelectorLauncher.isInitialized) {
            pickMuLtiImageSelectorLauncher.unregister()
        }
        if (::pickMuLtiMediaSelectorLauncher.isInitialized) {
            pickMuLtiMediaSelectorLauncher.unregister()
        }
        if (::pickMediaSelectorLauncher.isInitialized) {
            pickMediaSelectorLauncher.unregister()
        }
        if (::pickImageSelectorLauncher.isInitialized) {
            pickImageSelectorLauncher.unregister()
        }
        if (::pickMuLtiVideoSelectorLauncher.isInitialized) {
            pickMuLtiVideoSelectorLauncher.unregister()
        }
        if (::pickVideoSelectorLauncher.isInitialized) {
            pickVideoSelectorLauncher.unregister()
        }
        if (::cameraLauncher.isInitialized) {
            cameraLauncher.unregister()
        }
        if (::shootLauncher.isInitialized) {
            shootLauncher.unregister()
        }
        if (::permissionLauncher.isInitialized) {
            permissionLauncher.unregister()
        }
        if (::captureExifPermissionLauncher.isInitialized) {
            captureExifPermissionLauncher.unregister()
        }
        if (::singleLauncher.isInitialized) {
            singleLauncher.unregister()
        }
        if (::multiLauncher.isInitialized) {
            multiLauncher.unregister()
        }

        mediaHelper.getMediaBuilder().getLifecycleOwner()?.lifecycle?.removeObserver(this)
        takeCameraUri = null
        takeVideoUri = null
    }

    /**
     * Launcher 在 [onCreate] 注册；业务调用选图/拍照前应先确认已就绪。
     * 未就绪时返回 false，由调用方 log + 中止，避免 UninitializedPropertyAccessException。
     */
    fun areLaunchersReady(): Boolean = ::permissionLauncher.isInitialized

    fun getTakeCameraUri(): TakeCameraUri? = takeCameraUri

    fun getTakeVideoUri(): TakeVideoUri? = takeVideoUri

    fun getPickMuLtiImageAndViewSelector(): OpenPickMultipleMediaSelector? =
        pickMuLtiImageAndViewSelector

    fun getPickMuLtiImageSelector(): OpenPickMultipleMediaSelector? = pickMuLtiImageSelector

    fun getPickMuLtiVideoSelector(): OpenPickMultipleMediaSelector? = pickMuLtiVideoSelector

    fun getPickMediaSelector(): OpenPickMediaSelector? = pickMediaSelector

    fun getMultiSelector(): OpenMultiSelector? = multiSelector

    fun getSingleSelector(): OpenSingleSelector? = singleSelector
}