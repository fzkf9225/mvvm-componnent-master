package io.coderf.arklab.ui.state

import io.coderf.arklab.core.ui.state.ScreenChrome
import io.coderf.arklab.core.ui.state.ScreenUiState
import io.coderf.arklab.ui.bean.UploadItemUi

/**
 * 表单媒体上传屏幕状态。
 *
 * [lastUpload] 表示最近一次发生变化的附件状态，供示例控件增量回调使用；它不保存全部附件状态，
 * 也不承诺页面重建后恢复每个附件的上传进度。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
data class FormMediaUploadUiState(
    override val chrome: ScreenChrome = ScreenChrome(),
    val lastUpload: UploadItemUi? = null,
) : ScreenUiState {
    override fun withChrome(chrome: ScreenChrome): FormMediaUploadUiState = copy(chrome = chrome)
}
