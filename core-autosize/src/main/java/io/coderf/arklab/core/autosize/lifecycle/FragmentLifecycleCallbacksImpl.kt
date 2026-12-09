package io.coderf.arklab.core.autosize.lifecycle

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import io.coderf.arklab.core.autosize.strategy.AutoAdaptStrategy

/**
 * Fragment 自定义适配参数支持（AndroidX）。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/25 13:52
 */
class FragmentLifecycleCallbacksImpl(
    private var mAutoAdaptStrategy: AutoAdaptStrategy?,
) : FragmentManager.FragmentLifecycleCallbacks() {

    override fun onFragmentCreated(
        fm: FragmentManager,
        f: Fragment,
        savedInstanceState: Bundle?,
    ) {
        mAutoAdaptStrategy?.applyAdapt(f, f.activity)
    }

    fun setAutoAdaptStrategy(autoAdaptStrategy: AutoAdaptStrategy?) {
        mAutoAdaptStrategy = autoAdaptStrategy
    }
}
