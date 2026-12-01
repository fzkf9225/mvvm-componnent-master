package io.coderf.arklab.media.helper

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import io.coderf.arklab.media.bean.SelectorOptions
import io.coderf.arklab.media.enums.MediaTypeEnum

/**
 * 传统单选（OPEN_DOCUMENT）合约。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2025/8/7 15:12
 * @updated 2026/12/1
 */
class OpenSingleSelector : ActivityResultContract<SelectorOptions, Uri>() {

    private var selectorOptions: SelectorOptions? = null

    fun getSelectorOptions(): SelectorOptions? = selectorOptions

    fun getMediaType(): MediaTypeEnum? = selectorOptions?.mediaTypeEnum

    override fun createIntent(context: Context, input: SelectorOptions): Intent {
        selectorOptions = input
        val types = input.type ?: emptyArray()
        return Intent(Intent.ACTION_OPEN_DOCUMENT)
            .putExtra(Intent.EXTRA_MIME_TYPES, types)
            .setType("*/*")
    }

    override fun getSynchronousResult(
        context: Context,
        input: SelectorOptions,
    ): SynchronousResult<Uri>? = null

    override fun parseResult(resultCode: Int, intent: Intent?): Uri {
        if (resultCode == Activity.RESULT_OK && intent != null) {
            val data = intent.data
            if (data != null) {
                return data
            }
        }
        return Uri.EMPTY
    }
}