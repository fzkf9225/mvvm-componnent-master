package io.coderf.arklab.common.base

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel

/**
 * ViewModel 工具基类（启动页等），不含页面引用。
 *
 * @param application Application
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
open class BaseViewViewModel(application: Application) : AndroidViewModel(application) {

    /** 日志 TAG，默认取当前类简单名。 */
    protected val TAG: String = this.javaClass.simpleName

    /**
     * 启动页面。[extras] 写入 Intent extras（不是 ActivityOptions）。
     *
     * @param context 启动上下文；非 Activity 时会加 NEW_TASK
     * @param toClx 目标 Activity
     * @param extras 可选页面参数
     */
    fun startActivity(context: Context, toClx: Class<*>, extras: Bundle?) {
        val intent = Intent(context, toClx)
        if (extras != null) {
            intent.putExtras(extras)
        }
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * 启动页面，无额外参数。
     *
     * @param context 启动上下文
     * @param toClx 目标 Activity
     */
    fun startActivity(context: Context, toClx: Class<*>) {
        startActivity(context, toClx, null)
    }
}
