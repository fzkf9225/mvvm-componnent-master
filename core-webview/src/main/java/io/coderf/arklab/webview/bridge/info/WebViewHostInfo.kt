package io.coderf.arklab.webview.bridge.info

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import io.coderf.arklab.common.api.AppManager
import io.coderf.arklab.common.api.Config
import io.coderf.arklab.common.inter.ErrorService
import io.coderf.arklab.webview.bridge.spi.WebViewHostInfoProvider
import org.json.JSONObject
import java.util.Locale

/**
 * Bridge 宿主信息 JSON 组装（无 UI 副作用），由内置插件调用。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
object WebViewHostInfo {

    @Volatile
    private var hostInfoProvider: WebViewHostInfoProvider? = null

    /**
     * 注册 Bridge 用户画像 / 环境 SPI。通常在 Application 中调用。
     */
    @JvmStatic
    fun install(provider: WebViewHostInfoProvider?) {
        hostInfoProvider = provider
    }

    /** 当前已注册的宿主信息提供者 */
    @JvmStatic
    fun hostInfoProvider(): WebViewHostInfoProvider? = hostInfoProvider

    /**
     * App / 框架摘要：包名、版本、暗色、语言、edgeToEdge 等。
     */
    @JvmStatic
    fun buildAppInfo(context: Context): JSONObject {
        val app = context.applicationContext
        val mgr = AppManager.getAppManager()
        val config = Config.getInstance()
        return JSONObject().apply {
            put("packageName", app.packageName)
            put("appName", mgr.getAppName(app).orEmpty())
            put("versionName", mgr.getVersion(app).orEmpty())
            put("versionCode", mgr.getVersionCode(app))
            put("debuggable", isDebuggable(app))
            put("folderName", config.folderName.orEmpty())
            put("edgeToEdge", config.isEdgeToEdgeEnabled)
            put("nightMode", nightModeLabel(config.nightMode))
            put("darkMode", isDarkMode(app))
            val locale = localeOf(app)
            put("language", locale.language)
            put("country", locale.country)
            put("locale", locale.toLanguageTag())
        }
    }

    /**
     * 设备信息：sdk / 厂商 / 型号 / 屏幕像素与密度。
     */
    @JvmStatic
    fun buildDeviceInfo(context: Context): JSONObject {
        val dm = context.resources.displayMetrics
        return JSONObject().apply {
            put("sdkInt", Build.VERSION.SDK_INT)
            put("manufacturer", Build.MANUFACTURER.orEmpty())
            put("model", Build.MODEL.orEmpty())
            put("brand", Build.BRAND.orEmpty())
            put("device", Build.DEVICE.orEmpty())
            put("widthPx", dm.widthPixels)
            put("heightPx", dm.heightPixels)
            put("density", dm.density.toDouble())
            put("scaledDensity", dm.scaledDensity.toDouble())
        }
    }

    /**
     * 网络状态：{@code available} / {@code type} / {@code validated}。
     */
    @JvmStatic
    fun buildNetworkInfo(context: Context): JSONObject {
        val json = JSONObject()
        val cm = context.applicationContext
            .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            return json.putNoneNetwork()
        }
        val network = cm.activeNetwork ?: return json.putNoneNetwork()
        val caps = cm.getNetworkCapabilities(network) ?: return json.putNoneNetwork()
        return json.apply {
            put("available", caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            put("validated", caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
            put("type", networkTypeLabel(caps))
        }
    }

    /**
     * 安全区与屏幕度量（px / dp / density）。
     */
    @JvmStatic
    fun buildSafeArea(context: Context): JSONObject {
        val dm = context.resources.displayMetrics
        return JSONObject().apply {
            put("statusBarHeight", dimenPx(context, "status_bar_height"))
            put("navigationBarHeight", dimenPx(context, "navigation_bar_height"))
            put("widthPx", dm.widthPixels)
            put("heightPx", dm.heightPixels)
            put("density", dm.density.toDouble())
            put("scaledDensity", dm.scaledDensity.toDouble())
            put("widthDp", (dm.widthPixels / dm.density).toDouble())
            put("heightDp", (dm.heightPixels / dm.density).toDouble())
        }
    }

    /**
     * 业务环境：优先 SPI [WebViewHostInfoProvider.getEnvInfoJson]，否则仅 folderName。
     */
    @JvmStatic
    fun buildEnvInfo(): JSONObject {
        val provider = hostInfoProvider
        val raw = provider?.getEnvInfoJson()
        if (!raw.isNullOrEmpty()) {
            runCatching { return JSONObject(raw) }
        }
        return JSONObject().put("folderName", Config.getInstance().folderName.orEmpty())
    }

    /**
     * 用户信息：优先 SPI；未注册时仅登录态摘要。
     */
    @JvmStatic
    fun buildUserInfo(): JSONObject {
        val provider = hostInfoProvider
        val raw = provider?.getUserInfoJson()
        if (!raw.isNullOrEmpty()) {
            runCatching { return JSONObject(raw) }
        }
        return buildMinimalUserInfo(Config.getInstance().errorService)
    }

    /**
     * 最小用户摘要（无 SPI 时）。
     */
    @JvmStatic
    fun buildMinimalUserInfo(errorService: ErrorService?): JSONObject {
        val loggedIn = errorService?.isLogin == true
        val token = errorService?.token
        return JSONObject().apply {
            put("loggedIn", loggedIn)
            put("hasToken", loggedIn && !token.isNullOrEmpty())
        }
    }

    /**
     * 解析 refreshToken：SPI 优先，否则 ErrorService。
     */
    @JvmStatic
    fun resolveRefreshToken(): String? {
        val fromProvider = hostInfoProvider?.getRefreshToken()
        if (!fromProvider.isNullOrEmpty()) {
            return fromProvider
        }
        return Config.getInstance().errorService?.refreshToken
    }

    /**
     * 定位结果 JSON。
     */
    @JvmStatic
    fun buildLocation(latitude: Double, longitude: Double, accuracy: Float): JSONObject {
        return JSONObject().apply {
            put("latitude", latitude)
            put("longitude", longitude)
            put("accuracy", accuracy.toDouble())
        }
    }

    private fun JSONObject.putNoneNetwork(): JSONObject = apply {
        put("available", false)
        put("type", "none")
        put("validated", false)
    }

    private fun isDebuggable(context: Context): Boolean {
        return context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    }

    private fun isDarkMode(context: Context): Boolean {
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return night == Configuration.UI_MODE_NIGHT_YES
    }

    private fun localeOf(context: Context): Locale {
        val configuration = context.resources.configuration
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.locales[0]
        } else {
            @Suppress("DEPRECATION")
            configuration.locale
        }
    }

    private fun nightModeLabel(nightMode: Int): String = when (nightMode) {
        AppCompatDelegate.MODE_NIGHT_YES -> "yes"
        AppCompatDelegate.MODE_NIGHT_NO -> "no"
        AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY -> "auto_battery"
        else -> "follow_system"
    }

    private fun networkTypeLabel(caps: NetworkCapabilities): String = when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "bluetooth"
        else -> "other"
    }

    private fun dimenPx(context: Context, name: String): Int {
        val id = context.resources.getIdentifier(name, "dimen", "android")
        if (id <= 0) {
            return 0
        }
        return context.resources.getDimensionPixelSize(id)
    }
}
