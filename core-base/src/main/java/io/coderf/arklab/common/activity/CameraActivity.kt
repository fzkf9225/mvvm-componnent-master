package io.coderf.arklab.common.activity

import android.net.Uri
import android.os.Bundle
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.BaseActivity
import io.coderf.arklab.common.databinding.ActivityShootBinding
import io.coderf.arklab.common.helper.bean.CameraConfig
import io.coderf.arklab.common.listener.CameraResultListener
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.common.viewmodel.EmptyViewModel
import io.coderf.arklab.common.widget.camera.CameraView

/**
 * 拍摄页：启动参数经 [CameraConfig] 配置后应用到 [CameraView]。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2024/10/22 17:21
 * @updated 2026/12/11 16:34
 */
@AndroidEntryPoint
class CameraActivity : BaseActivity<EmptyViewModel, ActivityShootBinding>() {

    override fun getLayoutId() = R.layout.activity_shoot

    override fun setTitleBar() = "拍摄"

    override fun hasToolBar() = false

    override fun shouldHideStatusBar(): Boolean = true

    override fun enableImmersionBar(): Boolean = true

    override fun initView(savedInstanceState: Bundle?) {
        binding.cameraFaceView.setCameraResultListener(object : CameraResultListener {
            override fun captureSuccess(uri: Uri, mediaType: String?) {
                onFinish(uri, mediaType)
            }

            override fun onError(videoCaptureError: Int, message: String, cause: Throwable?) {
                showToast(message)
            }
        })
        binding.cameraFaceView.setLeftClickListener {
            finish()
        }
    }

    override fun initData(bundle: Bundle?) {
        val config = CameraConfig.fromBundle(bundle)
        applyConfig(config)
        // 配置完成后再绑定生命周期，确保初始 facing / 模式生效
        lifecycle.addObserver(binding.cameraFaceView)
    }

    private fun applyConfig(config: CameraConfig) {
        val camera = binding.cameraFaceView
        camera.setVideoMaxDuration(config.maxDuration)
        camera.setMinRecordDurationSeconds(config.minRecordDuration)
        camera.imageOutPutPath = config.imageOutputPath
        camera.imageOutPutFileName = config.imageOutputFileName
        camera.imageOutPutFileMineType = config.imageOutputFileMimeType
        camera.videoOutPutPath = config.videoOutputPath
        camera.videoOutPutFileName = config.videoOutputFileName
        camera.videoOutPutFileMineType = config.videoOutputFileMimeType
        camera.setMode(config.buttonFeatures)
        camera.setFacing(config.facing)
        camera.setShowSwitchCamera(config.isShowSwitchCamera)
        camera.setShowFlash(config.isShowFlash)
    }

    private fun onFinish(uri: Uri?, mediaType: String?) {
        LogUtil.logger(CameraView.TAG, "uri:${uri.toString()}, mediaType:$mediaType")
        val returnBundle = intent.extras ?: Bundle()
        returnBundle.putParcelable(CameraConfig.RESULT_PATH, uri)
        returnBundle.putString(CameraConfig.RESULT_MEDIA_TYPE, mediaType)
        setResult(RESULT_OK, intent.putExtras(returnBundle))
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycle.removeObserver(binding.cameraFaceView)
    }
}
