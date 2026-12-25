package io.coderf.arklab.common.base

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.databinding.ViewDataBinding
import io.coderf.arklab.core.ui.delegate.FirstCreateOnlyInitData

/**
 * 可选的状态感知 Activity 基类：在 [BaseActivity] 之上提供常见增强。
 *
 * 相对 [BaseActivity] 的默认差异：
 * - 仅在首次创建时调用 [initData]（[FirstCreateOnlyInitData]）
 * - 处理 [onNewIntent]，便于 singleTop/singleTask 更新页面参数
 * - 可选 [applySecureWindow] 防截屏（默认关闭）
 *
 * @author fz
 * @since 1.0
 */
abstract class BaseStatefulActivity<VM : BaseViewModel<*>, VDB : ViewDataBinding> :
    BaseActivity<VM, VDB>() {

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

    /** 是否在窗口上启用 FLAG_SECURE（验证码、支付等敏感页可返回 true）。 */
    protected open fun applySecureWindow(): Boolean = false

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (reloadDataOnNewIntent()) {
            onPageIntentUpdated(intent)
        }
    }

    /** 收到新 Intent 时是否重新执行 [initData]。 */
    protected open fun reloadDataOnNewIntent(): Boolean = true

    /** singleTop / singleTask 再次进入时，用最新 Intent 刷新页面数据。 */
    protected open fun onPageIntentUpdated(intent: Intent) {
        initData(resolvePageArguments())
    }
}
