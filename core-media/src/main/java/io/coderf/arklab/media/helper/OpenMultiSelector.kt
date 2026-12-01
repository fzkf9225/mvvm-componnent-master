package io.coderf.arklab.media.helper

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import io.coderf.arklab.media.bean.SelectorOptions
import io.coderf.arklab.media.enums.MediaTypeEnum

/**
 * 传统多选（GetMultipleContents / OPEN_DOCUMENT）合约。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2025/8/7 9:13
 * @updated 2026/12/1
 */
class OpenMultiSelector : ActivityResultContract<SelectorOptions, List<Uri>>() {

    private var selectorOptions: SelectorOptions? = null

    fun getSelectorOptions(): SelectorOptions? = selectorOptions

    fun getMediaType(): MediaTypeEnum? = selectorOptions?.mediaTypeEnum

    override fun createIntent(context: Context, input: SelectorOptions): Intent {
        selectorOptions = input
        val types = input.type ?: emptyArray()
        return Intent(Intent.ACTION_OPEN_DOCUMENT)
            .putExtra(Intent.EXTRA_MIME_TYPES, types)
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            .setType("*/*")
    }

    override fun getSynchronousResult(
        context: Context,
        input: SelectorOptions,
    ): SynchronousResult<List<Uri>>? = null

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode == Activity.RESULT_OK && intent != null) {
            return getClipDataUris(intent)
        }
        return ArrayList()
    }

    private fun getClipDataUris(intent: Intent): List<Uri> {
        val uris = ArrayList<Uri>()
        val clipData = intent.clipData
        if (clipData != null) {
            for (i in 0 until clipData.itemCount) {
                val uri = clipData.getItemAt(i).uri
                if (uri != null) {
                    uris.add(uri)
                }
            }
        } else {
            val data = intent.data
            if (data != null) {
                uris.add(data)
            }
        }
        return uris
    }
}