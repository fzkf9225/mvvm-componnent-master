package io.coderf.arklab.common.inter

import androidx.activity.ComponentActivity

/**
 * WebView Bridge 扫码启动器。由 scan 模块注册。
 *
 * [create] 须在 Activity STARTED 之前调用，以便注册 Activity Result。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 10:40
 */
interface QrScanBridgeLauncher {

    /** 为指定 Activity 创建一次扫码会话 */
    fun create(activity: ComponentActivity): Session

    /** 扫码会话 */
    interface Session {
        fun launch(callback: Callback)
    }

    /** 扫码结果 */
    interface Callback {
        fun onSuccess(content: String)
        fun onCancel()
        fun onError(message: String)
    }
}
