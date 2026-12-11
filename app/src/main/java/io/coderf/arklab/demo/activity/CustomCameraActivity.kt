package io.coderf.arklab.demo.activity

import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import com.bumptech.glide.Glide
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.common.helper.CameraHelper
import io.coderf.arklab.common.helper.CornerShapeHelper
import io.coderf.arklab.common.helper.bean.CameraConfig
import io.coderf.arklab.core.utils.DensityUtil
import io.coderf.arklab.common.utils.permission.PermissionManager
import io.coderf.arklab.common.viewmodel.EmptyViewModel
import io.coderf.arklab.common.widget.camera.CameraView
import io.coderf.arklab.demo.R
import io.coderf.arklab.demo.databinding.ActivityCustomCameraBinding
import io.coderf.arklab.media.helper.ConstantsHelper

/**
 * 自定义相机 Demo：经 [CameraHelper] + [CameraConfig] 启动拍摄页。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/11 16:34
 */
@AndroidEntryPoint
class CustomCameraActivity : BaseVbActivity<EmptyViewModel, ActivityCustomCameraBinding>() {
private var cameraHelper: CameraHelper? = null

    private var permissionManager: PermissionManager? = null
    override fun getLayoutId() = R.layout.activity_custom_camera

    override fun setTitleBar(): String? = "自定义相机"

    override fun initView(savedInstanceState: Bundle?) {
        cameraHelper = CameraHelper(this, object : CameraHelper.Callback {
            override fun onSuccess(uri: Uri, mediaType: String) {
                when (mediaType) {
                    CameraView.Companion.Result.IMAGE -> Glide.with(this@CustomCameraActivity).load(uri).into(binding.image)
                    CameraView.Companion.Result.VIDEO -> Glide.with(this@CustomCameraActivity).load(uri).into(binding.layoutVideo.imageVideo)
                }
            }

            override fun onCancel() {
            }
        })
        CornerShapeHelper.apply(
            binding.layoutVideo.imageVideo,
            DensityUtil.dp2px(this, 12f).toFloat(),
            Color.WHITE
        )
        binding.buttonCamera.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (permissionManager?.lacksPermissions(
                        *ConstantsHelper.PERMISSIONS_CAMERA_R
                    ) == true
                ) {
                    permissionManager?.request(*ConstantsHelper.PERMISSIONS_CAMERA_R)
                    return@setOnClickListener
                }
            } else {
                if (permissionManager?.lacksPermissions(
                        *ConstantsHelper.PERMISSIONS_CAMERA
                    ) == true
                ) {
                    permissionManager?.request(*ConstantsHelper.PERMISSIONS_CAMERA)
                    return@setOnClickListener
                }
            }
            cameraHelper?.launch(
                CameraConfig.defaults()
                    .captureAndRecord()
                    .setMaxDuration(45)
                    .setMinRecordDuration(1)
                    .facingBack()
                    .setShowSwitchCamera(true)
                    .setShowFlash(true),
            )
        }
    }

    override fun initData(bundle: Bundle?) {
        permissionManager = PermissionManager(this)
    }
}
