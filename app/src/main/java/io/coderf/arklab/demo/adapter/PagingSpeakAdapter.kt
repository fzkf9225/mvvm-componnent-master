package io.coderf.arklab.demo.adapter

import android.annotation.SuppressLint
import androidx.recyclerview.widget.DiffUtil
import io.coderf.arklab.common.base.BaseViewHolder
import io.coderf.arklab.common.base.viewbinding.BaseVbPagingAdapter
import io.coderf.arklab.core.utils.FileUtil
import io.coderf.arklab.demo.databinding.ItemSpeakDemoBinding
import io.coderf.arklab.speak.db.VoiceMessage
import io.coderf.arklab.speak.widget.SpeakerView

/**
 * 语音消息 Paging Adapter（ViewBinding）。
 */
class PagingSpeakAdapter : BaseVbPagingAdapter<VoiceMessage, ItemSpeakDemoBinding>(DIFF) {

    @SuppressLint("SetTextI18n")
    override fun onBindHolder(
        holder: BaseViewHolder<ItemSpeakDemoBinding>,
        item: VoiceMessage?,
        pos: Int
    ) {
        if (item == null) return
        val binding = holder.binding
        val sec = (item.durationMs / 1000L).coerceAtLeast(1L)
        binding.speakerView.setType(SpeakerView.TYPE_MINE)
        binding.speakerView.setText("${sec}″")
        binding.tvMeta.text = "${item.filePath}\n${FileUtil.formatFileSize(item.sizeBytes)}"
    }

companion object {
        private val DIFF = object : DiffUtil.ItemCallback<VoiceMessage>() {
            override fun areItemsTheSame(oldItem: VoiceMessage, newItem: VoiceMessage): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: VoiceMessage, newItem: VoiceMessage): Boolean {
                return oldItem.filePath == newItem.filePath
                        && oldItem.durationMs == newItem.durationMs
                        && oldItem.sizeBytes == newItem.sizeBytes
                        && oldItem.createdAt == newItem.createdAt
            }
        }
    }
}
