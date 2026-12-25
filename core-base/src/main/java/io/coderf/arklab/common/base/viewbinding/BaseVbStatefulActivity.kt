package io.coderf.arklab.common.base.viewbinding

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.core.ui.delegate.FirstCreateOnlyInitData

/**
 * ViewBinding 轨的状态感知 Activity：仅首次 initData、处理 onNewIntent。
 * 对齐 [io.coderf.arklab.common.base.BaseStatefulActivity]。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseVbStatefulActivity<VM : BaseViewModel<*>, VB : ViewBinding> :
    BaseVbActivity<VM, VB>() {

    init {
        initDataPolicy = FirstCreateOnlyInitData
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (applySecureWindow()) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        super.onCreate(savedInstanceState)
    }

    protected open fun applySecureWindow(): Boolean = false

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (reloadDataOnNewIntent()) {
            onPageIntentUpdated(intent)
        }
    }

    protected open fun reloadDataOnNewIntent(): Boolean = true

    protected open fun onPageIntentUpdated(intent: Intent) {
        initData(resolvePageArguments())
    }
}
