package io.coderf.arklab.ui.form

import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.coderf.arklab.common.base.host.ScreenChromeBinder
import io.coderf.arklab.common.base.host.ScreenChromeHost
import io.coderf.arklab.ui.bean.UploadItemUi
import io.coderf.arklab.ui.viewmodel.FormMediaUploadViewModel
import kotlinx.coroutines.launch

/**
 * FormMedia 绑定独立上传 ViewModel：collect [FormMediaUploadViewModel.uiState]，
 * chrome 交给宿主渲染，上传条目回调给控件刷 adapter。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
object FormMediaUploadBinder {

    /**
     * 订阅上传状态。
     *
     * @param onUpload 最近一次上传条目变化
     */
    @JvmStatic
    fun bind(
        owner: LifecycleOwner,
        viewModel: FormMediaUploadViewModel,
        context: Context,
        onUpload: UploadStatusCallback,
    ) {
        resolveChromeHost(owner, context)?.let { host ->
            ScreenChromeBinder.bindChromeOnly(owner, viewModel, host)
        }
        owner.lifecycleScope.launch {
            owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    state.lastUpload?.let(onUpload::onUpload)
                }
            }
        }
    }

    private fun resolveChromeHost(owner: LifecycleOwner, context: Context): ScreenChromeHost? {
        if (owner is ScreenChromeHost) {
            return owner
        }
        var ctx: Context? = context
        while (ctx is ContextWrapper) {
            if (ctx is ScreenChromeHost) {
                return ctx
            }
            ctx = ctx.baseContext
        }
        return null
    }

    /** Java 友好的上传状态回调。 */
    fun interface UploadStatusCallback {
        fun onUpload(ui: UploadItemUi)
    }
}
