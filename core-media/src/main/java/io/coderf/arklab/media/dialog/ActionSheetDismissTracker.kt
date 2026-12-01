package io.coderf.arklab.media.dialog

import android.app.Dialog
import java.util.WeakHashMap

/**
 * 底部 ActionSheet 在未选择「相册/拍照/文件」等项即关闭时回调（点取消或点外部）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/1
 */
class ActionSheetDismissTracker private constructor() {

    /** true 表示用户点了业务项（相册/拍照等），关闭时不再触发「未选择」回调 */
    private var userChoseAction = false

    companion object {
        /** Dialog → Tracker，弱引用避免泄漏 */
        private val TRACKERS = WeakHashMap<Dialog, ActionSheetDismissTracker>()

        @JvmStatic
        fun attach(
            dialog: Dialog,
            onDismissWithoutAction: Runnable?
        ): ActionSheetDismissTracker {
            val tracker = ActionSheetDismissTracker()
            TRACKERS[dialog] = tracker
            dialog.setOnDismissListener {
                TRACKERS.remove(dialog)
                if (!tracker.userChoseAction && onDismissWithoutAction != null) {
                    onDismissWithoutAction.run()
                }
                tracker.userChoseAction = false
            }
            return tracker
        }

        /** 用户点了会拉起相册/相机/文件管理器等项时，须在 [Dialog.dismiss] 之前调用。 */
        @JvmStatic
        fun markUserChoseAction(dialog: Dialog) {
            TRACKERS[dialog]?.userChoseAction = true
        }
    }
}