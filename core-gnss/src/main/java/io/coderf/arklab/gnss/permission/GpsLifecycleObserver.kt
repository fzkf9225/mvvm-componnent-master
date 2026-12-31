package io.coderf.arklab.gnss.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import io.coderf.arklab.gnss.R
import io.coderf.arklab.gnss.api.GpsSettingConfig
import io.coderf.arklab.gnss.ui.GPSConfirmDialog

/**
 * gps权限、隐私流程一键检测的lifecycle
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/5/12 17:05
 */
class GpsLifecycleObserver constructor(
    private val fragment: Fragment? = null,
    private val activity: ComponentActivity? = null,
    private var checkBackPermission: Boolean = true,
    private val callback: ((Boolean, String) -> Unit)?,
    private val configProvider: () -> GpsSettingConfig = { GpsSettingConfig.getInstance() },
) : DefaultLifecycleObserver {

    // 主构造器（通过Fragment）
    constructor(
        fragment: Fragment,
        checkBackPermission: Boolean = true,
        callback: ((Boolean, String) -> Unit)?
    )
            : this(fragment = fragment, activity = null, checkBackPermission, callback = callback)

    // 次构造器（通过Activity）
    constructor(
        activity: ComponentActivity,
        checkBackPermission: Boolean = true,
        callback: ((Boolean, String) -> Unit)?
    )
            : this(fragment = null, activity = activity, checkBackPermission, callback = callback)

    // 主构造器（通过Fragment）
    constructor(
        fragment: Fragment,
        callback: ((Boolean, String) -> Unit)?
    )
            : this(fragment = fragment, activity = null, true, callback = callback)

    // 次构造器（通过Activity）
    constructor(
        activity: ComponentActivity,
        callback: ((Boolean, String) -> Unit)?
    )
            : this(fragment = null, activity = activity, true, callback = callback)


    private var context: Context? = null

    init {
        context = fragment?.requireContext() ?: activity
    }

    private companion object {
        const val TAG = "GpsLifecycleObserver"
        const val HOST_CONTEXT_MISSING =
            "定位宿主无效，请使用 ComponentActivity 或 Fragment 作为 LifecycleOwner"
    }

    private var gpsLauncher: ActivityResultLauncher<Intent>? = null
    private var locationPermissionLauncher: ActivityResultLauncher<Array<String>>? = null
    private var backPermissionLauncher: ActivityResultLauncher<String>? = null
    private var appSettingsLauncher: ActivityResultLauncher<Intent>? = null

    /** 当前由本 Observer 展示的确认框，用于避免连续 [startCheck] 叠两层弹窗 */
    private var activeGpsConfirmDialog: GPSConfirmDialog? = null

    /** 最近一次 [startCheck] 传入的回调，ActivityResult 等异步路径统一走这里 */
    private var activeCheckCallback: ((Boolean, String) -> Unit)? = null

    override fun onCreate(owner: LifecycleOwner) {
        super.onCreate(owner)

        gpsLauncher = fragment?.registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
            gpsCallback
        )
            ?: activity?.registerForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
                gpsCallback
            )

        locationPermissionLauncher = fragment?.registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
            locationPermissionCallback
        ) ?: activity?.registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
            locationPermissionCallback
        )

        backPermissionLauncher = fragment?.registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
            backgroundPermissionCallback
        ) ?: activity?.registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
            backgroundPermissionCallback
        )

        appSettingsLauncher = fragment?.registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
            appSettingsCallback
        ) ?: activity?.registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
            appSettingsCallback
        )
    }

    public fun startCheck(
        callback: (Boolean, String) -> Unit
    ) {
        startCheck(checkBackPermission, callback)
    }

    /**
     * 开始检测定位各种权限，先检测gps是否打开，未打开则前往设置打开，打开则检测前台定位权限，未打开则前往设置打开，打开则检测后台定位权限，未打开则前往设置打开，打开则返回true，否则返回false
     */
    public fun startCheck(
        checkBackPermission: Boolean = true,
        callback: (Boolean, String) -> Unit
    ) {
        this.checkBackPermission = checkBackPermission
        activeCheckCallback = callback
        val ctx = requireHostContext { callback(false, HOST_CONTEXT_MISSING) } ?: return
        //检查gps 是否打开
        val isOpenGps: Boolean = isOpen(ctx)
        if (!isOpenGps) {
            //未打开GPS
            val dialog = configuredDialog(ctx)
                .setMessage(
                    configOrDefault(
                        configProvider().gpsEnableDialogMessage,
                        "GPS未打开，是否前往设置打开"
                    )
                )
                .setPositiveText(
                    configOrDefault(
                        configProvider().gpsEnablePositiveText,
                        "前往打开"
                    )
                )
                .setNegativeText(
                    configOrDefault(
                        configProvider().gpsEnableNegativeText,
                        "取消"
                    )
                )
                .setCanOutSide(false)
                .setOnNegativeClickListener {
                    callback(false, "请先打开GPS")
                }
                .setOnPositiveClickListener { _ -> gpsLauncher?.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                .builder()
            if (!showGpsConfirmDialogIfIdle(dialog)) {
                return
            }
            return
        }
        checkForegroundPermission(checkBackPermission, callback)
    }

    /**
     * gps获取回调
     */
    private var gpsCallback: ActivityResultCallback<ActivityResult> =
        ActivityResultCallback { result: ActivityResult ->
            val ctx = requireHostContext {
                notifyCheckResult(false, HOST_CONTEXT_MISSING)
            } ?: return@ActivityResultCallback
            val isOpenGps: Boolean = isOpen(ctx)
            if (!isOpenGps) {
                notifyCheckResult(false, "请先打开GPS")
                return@ActivityResultCallback
            }
            dismissActiveGpsConfirmIfShowing()
            activeCheckCallback?.let { checkForegroundPermission(checkBackPermission, it) }
        }

    /**
     * 检测前台定位权限
     */
    private fun checkForegroundPermission(
        checkBackPermission: Boolean = true,
        callback: (Boolean, String) -> Unit
    ) {
        val ctx = requireHostContext { callback(false, HOST_CONTEXT_MISSING) } ?: return
        val checker = PermissionsChecker.getInstance()
        if (checker.lacksPermissions(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)) {
            val dialog = configuredDialog(ctx)
                .setMessage(
                    configOrDefault(
                        configProvider().foregroundPermissionDialogMessage,
                        "使用该功能需要您同意授权定位权限,并建议到系统设置中将“位置信息”修改为“始终允许”,若定位失败可以前往设置中手动开启"
                    )
                )
                .setPositiveText(
                    configOrDefault(
                        configProvider().foregroundPermissionPositiveText,
                        "授权"
                    )
                )
                .setNegativeText(
                    configOrDefault(
                        configProvider().foregroundPermissionNegativeText,
                        "取消"
                    )
                )
                .setCanOutSide(false)
                .setOnNegativeClickListener {
                    callback(false, "请同意定位权限，否则无法获取经纬度信息")
                }
                .setOnPositiveClickListener { _ ->
                    locationPermissionLauncher?.launch(GpsSettingConfig.PERMISSIONS_LOCATION)
                }
                .builder()
            if (!showGpsConfirmDialogIfIdle(dialog)) {
                return
            }
            return
        }
        if (checker.lacksPermissions(ctx, Manifest.permission.ACCESS_FINE_LOCATION)) {
            showPreciseLocationUpgradeDialog(ctx)
            return
        }
        if (!checkBackPermission) {
            callback(true, "不请求后台定位权限")
            return
        }
        checkBackgroundPermission(true, callback)
    }

    /**
     * 用户只授予大致位置时，引导升级到精确位置。
     * 取消则按「需要精确位置」失败，不把大致位置当成完全未授权。
     */
    private fun showPreciseLocationUpgradeDialog(ctx: Context) {
        val dialog = configuredDialog(ctx)
            .setMessage(ctx.getString(R.string.gps_precise_permission_message))
            .setPositiveText(ctx.getString(R.string.gps_precise_permission_positive))
            .setNegativeText(ctx.getString(R.string.gps_precise_permission_negative))
            .setCanOutSide(false)
            .setOnNegativeClickListener {
                notifyCheckResult(false, ctx.getString(R.string.gps_precise_permission_denied))
            }
            .setOnPositiveClickListener { _ ->
                locationPermissionLauncher?.launch(GpsSettingConfig.PERMISSIONS_LOCATION)
            }
            .builder()
        showGpsConfirmDialogIfIdle(dialog)
    }

    /**
     * 动态权限获取回调。
     * Android 12+ 用户可选大致位置：此时 COARSE 已授予、FINE 未授予，应引导升级而不是整段判失败。
     */
    private var locationPermissionCallback: ActivityResultCallback<Map<String, @JvmSuppressWildcards Boolean>> =
        ActivityResultCallback<Map<String, @JvmSuppressWildcards Boolean>> {
            val ctx = requireHostContext {
                notifyCheckResult(false, HOST_CONTEXT_MISSING)
            } ?: return@ActivityResultCallback
            val checker = PermissionsChecker.getInstance()
            val hasCoarse = !checker.lacksPermissions(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
            val hasFine = !checker.lacksPermissions(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
            when {
                hasFine -> activeCheckCallback?.let { checkBackgroundPermission(checkBackPermission, it) }
                hasCoarse -> showPreciseLocationUpgradeDialog(ctx)
                else -> notifyCheckResult(false, "请先同意定位权限")
            }
        }

    /**
     * 检测后台定位权限
     */
    private fun checkBackgroundPermission(
        checkBackPermission: Boolean = true,
        callback: (Boolean, String) -> Unit
    ) {
        if (!checkBackPermission) {
            callback(true, "不请求后台定位权限")
            return
        }
        val ctx = requireHostContext { callback(false, HOST_CONTEXT_MISSING) } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (PermissionsChecker.getInstance()
                    .lacksPermissions(
                        ctx,
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                    )
            ) {
                val config = configProvider()
                val dialog = configuredDialog(ctx)
                    .setThreeButtonMode(true)
                    .setMessage(
                        configOrDefault(
                            config.backgroundPermissionDialogMessage,
                            ctx.getString(R.string.gps_background_permission_message)
                        )
                    )
                    .setPositiveText(
                        configOrDefault(
                            config.backgroundPermissionPositiveText,
                            ctx.getString(R.string.gps_background_permission_go_settings)
                        )
                    )
                    .setNeutralText(
                        configOrDefault(
                            config.backgroundPermissionNeutralText,
                            ctx.getString(R.string.gps_background_permission_app_details)
                        )
                    )
                    .setNegativeText(
                        configOrDefault(
                            config.backgroundPermissionNegativeText,
                            ctx.getString(R.string.gps_background_permission_later)
                        )
                    )
                    .setCanOutSide(false)
                    .setOnNegativeClickListener {
                        notifyCheckResult(true, "后台定位权限被拒绝")
                    }
                    .setOnNeutralClickListener { _ ->
                        openAppPermissionSettings()
                    }
                    .setOnPositiveClickListener { _ ->
                        backPermissionLauncher?.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    }
                    .builder()
                if (!showGpsConfirmDialogIfIdle(dialog)) {
                    return
                }
                return
            }
            callback(true, "已授权")
            return
        }
        callback(true, "已授权")
    }

    /**
     * 后台定位授权回调。
     * 优先走系统「始终允许」选择页；用户拒绝后再次点击会改走应用详情。
     */
    private val backgroundPermissionCallback = ActivityResultCallback<Boolean> { granted ->
        if (granted) {
            notifyCheckResult(true, "已授权后台定位权限")
            return@ActivityResultCallback
        }
        notifyCheckResult(true, "后台定位权限被拒绝")
    }

    /** 从应用详情返回后重新检测后台定位权限 */
    private val appSettingsCallback = ActivityResultCallback<ActivityResult> {
        dismissActiveGpsConfirmIfShowing()
        val ctx = context ?: return@ActivityResultCallback
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            PermissionsChecker.getInstance()
                .lacksPermissions(ctx, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        ) {
            notifyCheckResult(true, "后台定位权限被拒绝")
        } else {
            notifyCheckResult(true, "已授权后台定位权限")
        }
    }

    private fun notifyCheckResult(isGranted: Boolean, message: String) {
        activeCheckCallback?.invoke(isGranted, message)
    }

    private fun openAppPermissionSettings() {
        val ctx = context ?: return
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", ctx.packageName, null)
        }
        appSettingsLauncher?.launch(intent)
    }

    /**
     * 业务上定位流程必须挂在 Activity/Fragment 上；无宿主时走回调失败，禁止 !! 崩溃。
     */
    private fun requireHostContext(onMissing: (() -> Unit)? = null): Context? {
        val ctx = context
        if (ctx == null) {
            onMissing?.invoke()
            return null
        }
        return ctx
    }

    private fun configuredDialog(ctx: Context): GPSConfirmDialog {
        return GPSConfirmDialog(ctx).applySettingConfig(configProvider())
    }

    /**
     * 若本 Observer 已有确认框在显示，则不再调用 [GPSConfirmDialog.show]，避免连续 [startCheck] 叠两层。
     *
     * @return 本次是否成功执行了 show
     */
    private fun showGpsConfirmDialogIfIdle(dialog: GPSConfirmDialog): Boolean {
        if (activeGpsConfirmDialog?.isShowing == true) {
            activeGpsConfirmDialog?.dismiss()
        }
        activeGpsConfirmDialog = dialog
        dialog.setOnDismissListener {
            if (activeGpsConfirmDialog === dialog) {
                activeGpsConfirmDialog = null
            }
        }
        dialog.show()
        return true
    }

    /** GPS 已打开并继续后续流程时，关掉可能仍挂在窗口上的确认框，避免挡住下一步权限提示 */
    private fun dismissActiveGpsConfirmIfShowing() {
        activeGpsConfirmDialog?.takeIf { it.isShowing }?.dismiss()
    }

    private fun configOrDefault(value: String?, defaultValue: String): String {
        return if (value.isNullOrBlank()) defaultValue else value
    }


    /**
     * 判断GPS是否开启，GPS或者AGPS开启一个就认为是开启的
     *
     * @param context
     * @return true 表示开启
     */
    private fun isOpen(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        // 通过GPS卫星定位，定位级别可以精确到街（通过24颗卫星定位，在室外和空旷的地方定位准确、速度快）
        val gps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        // 通过WLAN或移动网络(3G/2G)确定的位置（也称作AGPS，辅助GPS定位。主要用于在室内或遮盖物（建筑群或茂密的深林等）密集的地方定位）
        val network = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        return gps || network
    }

    override fun onDestroy(owner: LifecycleOwner) {
        super.onDestroy(owner)
        activeGpsConfirmDialog?.dismiss()
        activeGpsConfirmDialog = null
        activeCheckCallback = null
        gpsLauncher?.unregister()
        locationPermissionLauncher?.unregister()
        backPermissionLauncher?.unregister()
        appSettingsLauncher?.unregister()
    }
}