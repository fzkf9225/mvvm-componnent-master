package io.coderf.arklab.core.autosize.lifecycle

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import io.coderf.arklab.core.autosize.AutoSizeConfig
import io.coderf.arklab.core.autosize.strategy.AutoAdaptStrategy

/**
 * 用 Activity 生命周期统一触发适配，侵入性低，并支持三方库 Activity。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/8 14:32
 */
class ActivityLifecycleCallbacksImpl(
    autoAdaptStrategy: AutoAdaptStrategy?,
) : Application.ActivityLifecycleCallbacks {

    private var mAutoAdaptStrategy: AutoAdaptStrategy? = autoAdaptStrategy
    private var mFragmentLifecycleCallbacks: FragmentLifecycleCallbacksImpl? =
        if (AutoSizeConfig.DEPENDENCY_ANDROIDX) {
            FragmentLifecycleCallbacksImpl(autoAdaptStrategy)
        } else {
            null
        }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (AutoSizeConfig.getInstance().isCustomFragment()) {
            val fragmentCallbacks = mFragmentLifecycleCallbacks
            if (fragmentCallbacks != null && activity is FragmentActivity) {
                activity.supportFragmentManager
                    .registerFragmentLifecycleCallbacks(fragmentCallbacks, true)
            }
        }
        mAutoAdaptStrategy?.applyAdapt(activity, activity)
    }

    override fun onActivityStarted(activity: Activity) {
        mAutoAdaptStrategy?.applyAdapt(activity, activity)
    }

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit

    fun setAutoAdaptStrategy(autoAdaptStrategy: AutoAdaptStrategy?) {
        mAutoAdaptStrategy = autoAdaptStrategy
        mFragmentLifecycleCallbacks?.setAutoAdaptStrategy(autoAdaptStrategy)
    }
}
