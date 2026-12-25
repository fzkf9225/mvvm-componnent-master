package io.coderf.arklab.demo.activity

import android.Manifest
import android.annotation.SuppressLint
import android.app.Dialog
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.style.ClickableSpan
import android.view.View
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.webview.WebViewUrlTypeEnum
import io.coderf.arklab.common.utils.permission.PermissionManager
import io.coderf.arklab.common.utils.theme.ThemeAttrs
import io.coderf.arklab.common.viewmodel.EmptyViewModel
import io.coderf.arklab.webview.WebViewConfig
import io.coderf.arklab.webview.WebViewHelper
import io.coderf.arklab.common.widget.dialog.ProtectionGuidelinesDialog
import io.coderf.arklab.demo.R
import io.coderf.arklab.demo.databinding.ActivityLaunchBinding
import io.coderf.arklab.demo.viewmodel.SplashViewModel
import io.coderf.arklab.user.api.UserAccountHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * 启动入口（品牌展示场景）：
 *
 * 系统 SplashScreen → Glide 铺满品牌图 → 隐私协议（如需）→ 运行时权限 → 硬拖展示 → [MainActivity]。
 *
 * 默认采用「硬拖几秒」展示品牌形象（部分品牌主题页需要，虽非官方最短路径，但是合理产品选择）。
 *
 * **不要硬拖时**：在 [onLaunchStepsFinished] 中注释 [holdBrandThenNavigate]，改为直接 [navigateToMain]。
 *
 * 流水线串行执行，避免图片回调 / 协议弹窗 / 权限结果互相抢入口。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/2/25 10:35
 */
@SuppressLint("CustomSplashScreen")
@AndroidEntryPoint
class LaunchActivity : BaseVbActivity<SplashViewModel, ActivityLaunchBinding>() {

    /** 系统 Splash 盖到品牌图铺好；条件须保持轻量。 */
    private var keepOnScreen = true

    private var brandReadyHandled = false

    /** 协议步骤是否已走完（已同意，或弹窗点过同意/拒绝）。 */
    private var agreementStepDone = false

    /** 权限是否已发起过申请（防止重复 launch）。 */
    private var permissionRequested = false

    /** 后续跳转是否已开始（硬拖或直达），防止重复进入。 */
    private var finishStepStarted = false

    private var permissionManager: PermissionManager? = null

    private var holdJob: Job? = null

    /**
     * 启动页只申请通知（13+）；存储改由相册 / 下载等功能页按需申请（Photo Picker / READ_MEDIA_*）。
     * 12 及以下启动不再弹宽存储权限。
     */
    private val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        listOf(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        emptyList()
    }

    override fun enableImmersionBar(): Boolean = true

    override fun setTitleBar(): String? = null

    override fun hasToolBar(): Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { keepOnScreen }
    }

    override fun initView(savedInstanceState: Bundle?) {
        // registerForActivityResult 须在 STARTED 前完成，故在此创建。
        setupPermissionManager()
        loadBrandImage()
    }

    override fun initData(bundle: Bundle?) {
        // 流水线由品牌图就绪驱动，见 onBrandImageReady()。
    }

    private fun setupPermissionManager() {
        permissionManager = PermissionManager(this).apply {
            setNotifyDeniedToast(false)
            setOnGrantedCallback {
                onPermissionsStepFinished()
            }
            setOnDeniedCallback {
                showToast(deniedTip())
                onPermissionsStepFinished()
            }
        }
    }
    private fun deniedTip(): String =
        "通知权限未开启，消息推送和提醒将无法送达，可随时在系统设置中开启"
    /**
     * 与旧方案一致：把图设为根布局 background 以铺满拉伸；
     * 同时按屏幕宽高采样，避免原图像素撑爆内存。
     */
    private fun loadBrandImage() {
        val metrics = resources.displayMetrics
        Glide.with(this)
            .load(R.mipmap.launcher_image)
            .override(metrics.widthPixels, metrics.heightPixels)
            .into(object : CustomTarget<Drawable>() {
                override fun onResourceReady(
                    resource: Drawable,
                    transition: Transition<in Drawable>?
                ) {
                    binding.clLauncher.background = resource
                    onBrandImageReady()
                }

                override fun onLoadCleared(placeholder: Drawable?) {
                    binding.clLauncher.background = placeholder
                    onBrandImageReady()
                }

                override fun onLoadFailed(errorDrawable: Drawable?) {
                    binding.clLauncher.background = errorDrawable
                    onBrandImageReady()
                }
            })
    }

    private fun onBrandImageReady() {
        if (brandReadyHandled || isFinishing) {
            return
        }
        brandReadyHandled = true
        keepOnScreen = false
        resolveAgreementStep()
    }

    /** 步骤 1：协议门禁（串行起点）。 */
    private fun resolveAgreementStep() {
        if (UserAccountHelper.isAgree()) {
            agreementStepDone = true
            resolvePermissionStep()
            return
        }
        showUserAgreementDialog()
    }

    private fun showUserAgreementDialog() {
        ProtectionGuidelinesDialog(this)
            .setCanOutSide(false)
            .setPositiveBackgroundColor(ThemeAttrs.primary(this))
            .setSpannableContent(getSpannableContent())
            .setOnNegativeClickListener { _: Dialog? ->
                showToast("拒绝可能会导致部分功能使用异常")
                onAgreementStepFinished()
            }
            .setOnPositiveClickListener { _: Dialog? ->
                UserAccountHelper.setAgreement(true)
                onAgreementStepFinished()
            }
            .builder()
            .show()
    }

    private fun onAgreementStepFinished() {
        if (agreementStepDone || isFinishing) {
            return
        }
        agreementStepDone = true
        resolvePermissionStep()
    }

    /** 步骤 2：运行时权限（协议之后，硬拖之前；只申请一次）。 */
    private fun resolvePermissionStep() {
        if (isFinishing) {
            return
        }
        val manager = permissionManager
        if (manager == null || !manager.lacksPermissions(permissions)) {
            onPermissionsStepFinished()
            return
        }
        if (permissionRequested) {
            return
        }
        permissionRequested = true
        manager.request(permissions)
    }

    private fun onPermissionsStepFinished() {
        if (finishStepStarted || isFinishing) {
            return
        }
        finishStepStarted = true
        onLaunchStepsFinished()
    }

    /**
     * 步骤 3：协议 + 权限都走完后的收尾。
     *
     * 默认 [holdBrandThenNavigate] 硬拖展示品牌图。
     *
     * 若产品不需要硬拖，改为：
     * ```
     * // holdBrandThenNavigate()
     * navigateToMain()
     * ```
     */
    private fun onLaunchStepsFinished() {
        holdBrandThenNavigate()
        // navigateToMain()
    }

    /**
     * 硬拖入口：协程延迟 [BRAND_HOLD_MS] 后进入首页。
     * 关闭硬拖请改 [onLaunchStepsFinished]，不要删本方法（便于品牌场景随时打开）。
     */
    private fun holdBrandThenNavigate() {
        holdJob?.cancel()
        holdJob = lifecycleScope.launch {
            delay(BRAND_HOLD_MS.milliseconds)
            navigateToMain()
        }
    }

    private fun navigateToMain() {
        holdJob?.cancel()
        holdJob = null
        if (isFinishing) {
            return
        }
        startActivity(MainActivity::class.java)
        finish()
    }

    private fun getSpannableContent(): SpannableString {
        val content =
            "为了保护您的个人信息权益，我们将遵循合法、正当、必要和诚信原则，按照《用户信息保护指引》和《隐私保护政策》收集、使用您的信息。我们将收集相机权限、设备信息、位置权限、存储权限等，用于提供个性化内容推荐、本地文件存储、拍照、录音、录像、推送等功能。您可以在【系统设置】中管理、修改权限，拒绝提供仅会影响相关功能，相关功能可能会无法正常使用，但不会影响其他功能的使用。请仔细阅读相关协议内容了解详细信息，您也可以在【我的】右上角齿轮【设置】中找到相关协议详细信息。如您同意，请点击\"同意并继续\"开始使用我们的服务。"
        val spannableString = SpannableString(content)

        val userAgreementLabel = "《用户信息保护指引》"
        val privacyPolicyLabel = "《隐私保护政策》"
        val userAgreementStart = content.indexOf(userAgreementLabel)
        val privacyPolicyStart = content.indexOf(privacyPolicyLabel)

        spannableString.setSpan(
            linkSpan("用户协议.html", "用户协议"),
            userAgreementStart,
            userAgreementStart + userAgreementLabel.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannableString.setSpan(
            linkSpan("隐私保护政策.html", "隐私保护政策"),
            privacyPolicyStart,
            privacyPolicyStart + privacyPolicyLabel.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        return spannableString
    }

    private fun linkSpan(assetFile: String, title: String): ClickableSpan {
        return object : ClickableSpan() {
            override fun onClick(widget: View) {
                WebViewHelper.show(
                    widget.context,
                    WebViewConfig.create(assetFile)
                        .setTitle(title)
                        .setHasMenu(false)
                        .setDomain("io.coderf.arklab.demo")
                        .setUrlType(WebViewUrlTypeEnum.ASSETS),
                )
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.color = ThemeAttrs.primary(this@LaunchActivity)
                ds.isUnderlineText = false
            }
        }
    }

    override fun onDestroy() {
        holdJob?.cancel()
        holdJob = null
        permissionManager?.unregister()
        permissionManager = null
        super.onDestroy()
    }

    companion object {
        /** 品牌硬拖时长（毫秒），与 [holdBrandThenNavigate] 配套。 */
        private const val BRAND_HOLD_MS = 2000L
    }
}
