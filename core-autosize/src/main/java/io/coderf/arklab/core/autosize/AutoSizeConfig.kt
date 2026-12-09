package io.coderf.arklab.core.autosize

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.util.DisplayMetrics
import io.coderf.arklab.core.autosize.external.ExternalAdaptManager
import io.coderf.arklab.core.autosize.internal.DensityCalculator
import io.coderf.arklab.core.autosize.lifecycle.ActivityLifecycleCallbacksImpl
import io.coderf.arklab.core.autosize.strategy.AutoAdaptStrategy
import io.coderf.arklab.core.autosize.strategy.DefaultAutoAdaptStrategy
import io.coderf.arklab.core.autosize.strategy.WrapperAutoAdaptStrategy
import io.coderf.arklab.core.autosize.unit.Subunits
import io.coderf.arklab.core.autosize.unit.UnitsManager
import io.coderf.arklab.core.autosize.util.AutoSizeLog
import io.coderf.arklab.core.autosize.util.ScreenUtils
import java.lang.reflect.Field

/**
 * AndroidAutoSize 参数配置。支持 Kotlin DSL：[configure]。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/8 9:58
 */
class AutoSizeConfig private constructor() {

    private var mApplication: Application? = null
    private val mExternalAdaptManager = ExternalAdaptManager()
    private val mUnitsManager = UnitsManager()

    private var mInitDensity: Float = -1f
    private var mInitDensityDpi: Int = 0
    private var mInitScaledDensity: Float = 0f
    private var mInitXdpi: Float = 0f
    private var mInitScreenWidthDp: Int = 0
    private var mInitScreenHeightDp: Int = 0

    private var mDesignWidthInDp: Int = 0
    private var mDesignHeightInDp: Int = 0
    private var mScreenWidth: Int = 0
    private var mScreenHeight: Int = 0
    private var mStatusBarHeight: Int = 0

    private var isBaseOnWidth: Boolean = true
    private var isUseDeviceSize: Boolean = true
    private var mActivityLifecycleCallbacks: ActivityLifecycleCallbacksImpl? = null
    private var isStop: Boolean = false
    private var isCustomFragment: Boolean = false
    private var isVertical: Boolean = true
    private var isExcludeFontScale: Boolean = false
    private var privateFontScale: Float = 0f
    private var isMiui: Boolean = false
    private var mTmpMetricsField: Field? = null
    private var mOnAdaptListener: OnAdaptListener? = null

    /** 尺寸/字体配置代数；变化时递增以失效 density 缓存 */
    private var metricsGeneration: Int = 0

    /**
     * 为 true 时只写 Activity/传入 Resources 的 metrics，不污染 Application 全局。
     * 默认 false，行为与 1.0.0 一致。
     */
    private var usePerActivityConfiguration: Boolean = false

    fun getApplication(): Application {
        return checkNotNull(mApplication) { "Please call the AutoSizeConfig#init() first" }
    }

    @JvmOverloads
    internal fun init(
        application: Application,
        isBaseOnWidth: Boolean = true,
        strategy: AutoAdaptStrategy? = null,
    ): AutoSizeConfig {
        check(mInitDensity == -1f) { "AutoSizeConfig#init() can only be called once" }
        mApplication = application
        this.isBaseOnWidth = isBaseOnWidth

        val displayMetrics = Resources.getSystem().displayMetrics
        val configuration = Resources.getSystem().configuration

        if (getUnitsManager().getSupportSubunits() == Subunits.NONE) {
            mDesignWidthInDp = 360
            mDesignHeightInDp = 640
        } else {
            mDesignWidthInDp = 1080
            mDesignHeightInDp = 1920
        }

        // 同步读 Manifest，避免首个 Activity 仍用默认设计尺寸
        getMetaData(application)

        isVertical =
            application.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        refreshScreenSizeInternal(application)
        AutoSizeLog.d(
            "designWidthInDp = $mDesignWidthInDp, designHeightInDp = $mDesignHeightInDp, " +
                "screenWidth = $mScreenWidth, screenHeight = $mScreenHeight",
        )

        mInitDensity = displayMetrics.density
        mInitDensityDpi = displayMetrics.densityDpi
        mInitScaledDensity = displayMetrics.scaledDensity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            configuration.fontScale > 0f &&
            mInitDensity > 0f
        ) {
            mInitScaledDensity = mInitDensity * configuration.fontScale
        }
        mInitXdpi = displayMetrics.xdpi
        mInitScreenWidthDp = configuration.screenWidthDp
        mInitScreenHeightDp = configuration.screenHeightDp

        application.registerComponentCallbacks(object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                if (newConfig.fontScale > 0) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                        mInitDensity > 0f
                    ) {
                        mInitScaledDensity = mInitDensity * newConfig.fontScale
                    } else {
                        mInitScaledDensity =
                            Resources.getSystem().displayMetrics.scaledDensity
                    }
                    AutoSizeLog.d("initScaledDensity = $mInitScaledDensity on ConfigurationChanged")
                }
                isVertical = newConfig.orientation == Configuration.ORIENTATION_PORTRAIT
                refreshScreenSizeInternal(application)
                bumpMetricsGeneration()
            }

            override fun onLowMemory() = Unit
        })

        AutoSizeLog.d("initDensity = $mInitDensity, initScaledDensity = $mInitScaledDensity")
        val wrapped = WrapperAutoAdaptStrategy(strategy ?: DefaultAutoAdaptStrategy())
        mActivityLifecycleCallbacks = ActivityLifecycleCallbacksImpl(wrapped)
        application.registerActivityLifecycleCallbacks(mActivityLifecycleCallbacks)

        val resourcesName = application.resources.javaClass.simpleName
        if (resourcesName == "MiuiResources" || resourcesName == "XResources") {
            isMiui = true
            mTmpMetricsField = try {
                Resources::class.java.getDeclaredField("mTmpMetrics").also {
                    it.isAccessible = true
                }
            } catch (_: Exception) {
                null
            }
        }
        return this
    }

    fun restart() {
        val callbacks = checkNotNull(mActivityLifecycleCallbacks) {
            "Please call the AutoSizeConfig#init() first"
        }
        synchronized(AutoSizeConfig::class.java) {
            if (isStop) {
                getApplication().registerActivityLifecycleCallbacks(callbacks)
                isStop = false
            }
        }
    }

    @JvmOverloads
    fun stop(activity: Activity? = null) {
        val callbacks = checkNotNull(mActivityLifecycleCallbacks) {
            "Please call the AutoSizeConfig#init() first"
        }
        synchronized(AutoSizeConfig::class.java) {
            if (!isStop) {
                getApplication().unregisterActivityLifecycleCallbacks(callbacks)
                if (activity != null) {
                    AutoSize.cancelAdapt(activity)
                }
                isStop = true
            }
        }
    }

    /**
     * 按当前 Context 窗口刷新宽高（旋转 / 分屏 / 多窗口）。
     */
    fun refreshScreenSize(context: Context?): AutoSizeConfig {
        if (context == null) {
            return this
        }
        val beforeW = mScreenWidth
        val beforeH = mScreenHeight
        refreshScreenSizeInternal(context)
        if (beforeW != mScreenWidth || beforeH != mScreenHeight) {
            bumpMetricsGeneration()
        }
        return this
    }

    private fun refreshScreenSizeInternal(context: Context) {
        val screenSize = ScreenUtils.getScreenSize(context)
        mScreenWidth = screenSize[0]
        mScreenHeight = screenSize[1]
        mStatusBarHeight = if (!isUseDeviceSize) {
            // 用内容区反推状态栏占用，优先 Insets
            val content = ScreenUtils.getContentHeight(context, excludeNavigationBar = false)
            if (content > 0 && mScreenHeight > content) {
                mScreenHeight - content
            } else {
                ScreenUtils.getStatusBarHeight(context)
            }
        } else {
            ScreenUtils.getStatusBarHeight(context)
        }
        isVertical =
            context.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    }

    fun bumpMetricsGeneration() {
        metricsGeneration++
        DensityCalculator.clearCache()
    }

    fun getMetricsGeneration(): Int = metricsGeneration

    fun setAutoAdaptStrategy(autoAdaptStrategy: AutoAdaptStrategy?): AutoSizeConfig {
        requireNotNull(autoAdaptStrategy) { "autoAdaptStrategy == null" }
        val callbacks = checkNotNull(mActivityLifecycleCallbacks) {
            "Please call the AutoSizeConfig#init() first"
        }
        callbacks.setAutoAdaptStrategy(WrapperAutoAdaptStrategy(autoAdaptStrategy))
        return this
    }

    fun setOnAdaptListener(onAdaptListener: OnAdaptListener?): AutoSizeConfig {
        requireNotNull(onAdaptListener) { "onAdaptListener == null" }
        mOnAdaptListener = onAdaptListener
        return this
    }

    fun setBaseOnWidth(baseOnWidth: Boolean): AutoSizeConfig {
        isBaseOnWidth = baseOnWidth
        bumpMetricsGeneration()
        return this
    }

    fun setUseDeviceSize(useDeviceSize: Boolean): AutoSizeConfig {
        isUseDeviceSize = useDeviceSize
        bumpMetricsGeneration()
        return this
    }

    fun setLog(log: Boolean): AutoSizeConfig {
        AutoSizeLog.setDebug(log)
        return this
    }

    fun setCustomFragment(customFragment: Boolean): AutoSizeConfig {
        isCustomFragment = customFragment
        return this
    }

    fun isCustomFragment(): Boolean = isCustomFragment

    fun isStop(): Boolean = isStop

    fun getExternalAdaptManager(): ExternalAdaptManager = mExternalAdaptManager

    fun getUnitsManager(): UnitsManager = mUnitsManager

    fun getOnAdaptListener(): OnAdaptListener? = mOnAdaptListener

    fun isBaseOnWidth(): Boolean = isBaseOnWidth

    fun isUseDeviceSize(): Boolean = isUseDeviceSize

    fun getScreenWidth(): Int = mScreenWidth

    fun getScreenHeight(): Int {
        return if (isUseDeviceSize()) mScreenHeight else mScreenHeight - mStatusBarHeight
    }

    fun getDesignWidthInDp(): Int {
        check(mDesignWidthInDp > 0) {
            "you must set $KEY_DESIGN_WIDTH_IN_DP  in your AndroidManifest file"
        }
        return mDesignWidthInDp
    }

    fun getDesignHeightInDp(): Int {
        check(mDesignHeightInDp > 0) {
            "you must set $KEY_DESIGN_HEIGHT_IN_DP  in your AndroidManifest file"
        }
        return mDesignHeightInDp
    }

    fun getInitDensity(): Float = mInitDensity

    fun getInitDensityDpi(): Int = mInitDensityDpi

    fun getInitScaledDensity(): Float = mInitScaledDensity

    fun getInitXdpi(): Float = mInitXdpi

    fun getInitScreenWidthDp(): Int = mInitScreenWidthDp

    fun getInitScreenHeightDp(): Int = mInitScreenHeightDp

    fun isVertical(): Boolean = isVertical

    fun isMiui(): Boolean = isMiui

    fun getTmpMetricsField(): Field? = mTmpMetricsField

    fun setVertical(vertical: Boolean): AutoSizeConfig {
        isVertical = vertical
        return this
    }

    fun isExcludeFontScale(): Boolean = isExcludeFontScale

    fun setExcludeFontScale(excludeFontScale: Boolean): AutoSizeConfig {
        isExcludeFontScale = excludeFontScale
        bumpMetricsGeneration()
        return this
    }

    fun setPrivateFontScale(fontScale: Float): AutoSizeConfig {
        privateFontScale = fontScale
        bumpMetricsGeneration()
        return this
    }

    fun getPrivateFontScale(): Float = privateFontScale

    fun setScreenWidth(screenWidth: Int): AutoSizeConfig {
        require(screenWidth > 0) { "screenWidth must be > 0" }
        mScreenWidth = screenWidth
        bumpMetricsGeneration()
        return this
    }

    fun setScreenHeight(screenHeight: Int): AutoSizeConfig {
        require(screenHeight > 0) { "screenHeight must be > 0" }
        mScreenHeight = screenHeight
        bumpMetricsGeneration()
        return this
    }

    fun setDesignWidthInDp(designWidthInDp: Int): AutoSizeConfig {
        require(designWidthInDp > 0) { "designWidthInDp must be > 0" }
        mDesignWidthInDp = designWidthInDp
        bumpMetricsGeneration()
        return this
    }

    fun setDesignHeightInDp(designHeightInDp: Int): AutoSizeConfig {
        require(designHeightInDp > 0) { "designHeightInDp must be > 0" }
        mDesignHeightInDp = designHeightInDp
        bumpMetricsGeneration()
        return this
    }

    fun setStatusBarHeight(statusBarHeight: Int): AutoSizeConfig {
        require(statusBarHeight > 0) { "statusBarHeight must be > 0" }
        mStatusBarHeight = statusBarHeight
        bumpMetricsGeneration()
        return this
    }

    /**
     * 仅改 Activity/传入 Resources，不写 Application 全局 metrics。默认 false。
     */
    fun setUsePerActivityConfiguration(enabled: Boolean): AutoSizeConfig {
        usePerActivityConfiguration = enabled
        return this
    }

    fun isUsePerActivityConfiguration(): Boolean = usePerActivityConfiguration

    private fun getMetaData(context: Context) {
        try {
            val applicationInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA,
            )
            val meta = applicationInfo.metaData ?: return
            readMetaInt(meta, KEY_DESIGN_WIDTH_IN_DP)?.let { mDesignWidthInDp = it }
            readMetaInt(meta, KEY_DESIGN_HEIGHT_IN_DP)?.let { mDesignHeightInDp = it }
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private fun readMetaInt(meta: android.os.Bundle, key: String): Int? {
        if (!meta.containsKey(key)) {
            return null
        }
        return when (val value = meta.get(key)) {
            is Int -> value
            is Number -> value.toInt()
            else -> null
        }
    }

    companion object {
        private const val KEY_DESIGN_WIDTH_IN_DP = "design_width_in_dp"
        private const val KEY_DESIGN_HEIGHT_IN_DP = "design_height_in_dp"

        @JvmField
        var DEPENDENCY_ANDROIDX: Boolean = findClassByClassName(
            "androidx.fragment.app.FragmentActivity",
        )

        @Volatile
        private var sInstance: AutoSizeConfig? = null

        @JvmStatic
        fun getInstance(): AutoSizeConfig {
            val existing = sInstance
            if (existing != null) {
                return existing
            }
            return synchronized(AutoSizeConfig::class.java) {
                sInstance ?: AutoSizeConfig().also { sInstance = it }
            }
        }

        /**
         * Kotlin DSL：在同一单例上配置，非第二套 Config。
         */
        inline fun configure(block: AutoSizeConfig.() -> Unit): AutoSizeConfig {
            return getInstance().apply(block)
        }

        private fun findClassByClassName(className: String): Boolean {
            return try {
                Class.forName(className)
                true
            } catch (_: ClassNotFoundException) {
                false
            }
        }
    }
}
