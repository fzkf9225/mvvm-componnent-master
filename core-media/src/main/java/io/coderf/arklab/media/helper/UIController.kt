package io.coderf.arklab.media.helper

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.widget.Toast
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import io.coderf.arklab.media.dialog.MediaProgressDialog

/**
 * 媒体模块专用 UI 辅助：Loading（[MediaProgressDialog]）、Toast。
 *
 * 页面级请求 Loading / Toast 请使用 `io.coderf.arklab.common.helper.LoadingDelegate`，
 * 本类仅服务 core-media 水印等媒体流程，避免与页面请求态混用。
 *
 * 绑定 Lifecycle：ON_DESTROY 时清空主线程排队任务并关闭 Loading，避免 Window 泄漏。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2025/6/4 9:56
 * @updated 2026/12/1
 */
class UIController(
    private val context: Context?,
    lifecycle: Lifecycle?,
) : DefaultLifecycleObserver {

    private var loadingDialog: MediaProgressDialog? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    init {
        lifecycle?.addObserver(this)
    }

    override fun onDestroy(owner: LifecycleOwner) {
        mainHandler.removeCallbacksAndMessages(null)
        hideLoadingImmediate()
    }

    fun cancelPendingUi() {
        mainHandler.removeCallbacksAndMessages(null)
        hideLoadingImmediate()
    }

    private fun runOnMain(action: Runnable) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run()
        } else {
            mainHandler.post(action)
        }
    }

    fun showLoading(message: String?) {
        showLoading(context, message, false)
    }

    fun showLoading(message: String?, isCancelable: Boolean) {
        showLoading(context, message, isCancelable)
    }

    fun showLoading(dialogContext: Context?, message: String?, isCancelable: Boolean) {
        if (!canShowUi(dialogContext)) {
            return
        }
        runOnMain {
            if (!canShowUi(dialogContext)) {
                return@runOnMain
            }
            showLoadingImmediate(dialogContext, message, isCancelable)
        }
    }

    fun refreshLoading(message: String?) {
        if (!canShowUi()) {
            return
        }
        runOnMain {
            if (isLoadingShowing()) {
                loadingDialog?.refreshMessage(message)
            }
        }
    }

    fun hideLoading() {
        runOnMain { hideLoadingImmediate() }
    }

    private fun showLoadingImmediate(
        dialogContext: Context?,
        message: String?,
        isCancelable: Boolean
    ) {
        val dialogContextNonNull = dialogContext ?: return
        if (isLoadingShowing()) {
            loadingDialog?.refreshMessage(message)
            return
        }
        hideLoadingImmediate()
        loadingDialog = MediaProgressDialog.getInstance(dialogContextNonNull)
            .setCanCancel(isCancelable)
            .setMessage(message)
            .builder()
        loadingDialog?.show()
    }

    private fun hideLoadingImmediate() {
        if (isLoadingShowing()) {
            loadingDialog?.dismiss()
        }
        loadingDialog = null
    }

    fun isLoadingShowing(): Boolean {
        val dialog = loadingDialog
        return dialog != null && dialog.isShowing
    }

    fun showToast(message: String?) {
        val ctx = context ?: return
        if (TextUtils.isEmpty(message) || !canShowToast()) {
            return
        }
        runOnMain { Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show() }
    }

    private fun canShowUi(): Boolean = canShowUi(context)

    private fun canShowUi(target: Context?): Boolean {
        val activity = findActivity(target) ?: return false
        return !activity.isFinishing && !activity.isDestroyed
    }

    private fun canShowToast(): Boolean {
        val ctx = context ?: return false
        val activity = findActivity(ctx)
        if (activity != null) {
            return !activity.isFinishing && !activity.isDestroyed
        }
        return true
    }

    private companion object {
        fun findActivity(target: Context?): Activity? {
            if (target == null) {
                return null
            }
            if (target is Activity) {
                return target
            }
            var base: Context = target
            while (base is ContextWrapper) {
                if (base is Activity) {
                    return base
                }
                base = base.baseContext
            }
            return null
        }
    }
}