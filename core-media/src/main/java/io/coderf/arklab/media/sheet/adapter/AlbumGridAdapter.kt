package io.coderf.arklab.media.sheet.adapter

import android.annotation.SuppressLint
import android.view.View
import io.coderf.arklab.common.base.BaseViewHolder
import io.coderf.arklab.common.base.viewbinding.BaseVbRecyclerViewAdapter
import io.coderf.arklab.common.utils.common.ShapeUtils
import io.coderf.arklab.common.utils.theme.ThemeAttrs
import io.coderf.arklab.core.utils.DensityUtil
import io.coderf.arklab.media.databinding.MediaAlbumGridItemBinding
import io.coderf.arklab.media.sheet.data.AlbumLiveProbe
import io.coderf.arklab.media.sheet.data.AlbumThumbnailLoader
import io.coderf.arklab.media.sheet.model.AlbumMedia
import java.util.Locale

/**
 * 半屏网格列表。
 *
 * 走 [BaseVbRecyclerViewAdapter]（ViewBinding 轨）。半屏是手动 offset 分页，
 * 不使用 Paging3 的 [io.coderf.arklab.common.base.BasePagingAdapter]。
 *
 * @param loader 缩略图加载
 * @param liveProbe 实况角标探测
 * @param thumbPx 缩略图边长
 * @param orderOf mediaId → 选择序号，0 表示未选
 * @param onPreview 点击缩略图区域：打开大图预览
 * @param onToggle 点击右上角选框：选中 / 取消
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 11:15
 */
class AlbumGridAdapter(
    private val loader: AlbumThumbnailLoader,
    private val liveProbe: AlbumLiveProbe,
    private val thumbPx: Int,
    private val orderOf: (Long) -> Int,
    private val onPreview: (AlbumMedia, Int) -> Unit,
    private val onToggle: (AlbumMedia) -> Unit,
) : BaseVbRecyclerViewAdapter<AlbumMedia, MediaAlbumGridItemBinding>() {

    /**
     * 提交一页数据。
     *
     * @param append true 追加；false 清空后替换
     */
    @SuppressLint("NotifyDataSetChanged")
    fun submit(page: List<AlbumMedia>, append: Boolean) {
        if (!append) {
            setList(page)
            notifyDataSetChanged()
            return
        }
        if (page.isEmpty()) {
            return
        }
        val start = mList.size
        mList.addAll(page)
        notifyItemRangeInserted(start, page.size)
    }

    /** 实况探测完成后局部刷新角标 */
    fun markLive(id: Long) {
        val index = mList.indexOfFirst { it.id == id }
        if (index >= 0) {
            notifyItemChanged(index, PAYLOAD_LIVE)
        }
    }

    override fun createViewHold(
        binding: MediaAlbumGridItemBinding,
    ): BaseViewHolder<MediaAlbumGridItemBinding> {
        val holder = super.createViewHold(binding)
        val radius = DensityUtil.dp2px(binding.root.context, 8f).toFloat()
        ShapeUtils.apply(binding.albumLive, radius, 0xB3666666.toInt())
        return holder
    }

    override fun onBindHolder(holder: BaseViewHolder<MediaAlbumGridItemBinding>, pos: Int) {
        bindFull(holder.binding, mList[pos])
    }

    override fun onBindViewHolder(
        holder: BaseViewHolder<MediaAlbumGridItemBinding>,
        position: Int,
        payloads: MutableList<Any>,
    ) {
        if (payloads.contains(PAYLOAD_LIVE)) {
            bindLive(holder.binding, mList[position])
            return
        }
        super.onBindViewHolder(holder, position, payloads)
    }

    /** 完整绑定：缩略图、序号、时长、实况 */
    private fun bindFull(binding: MediaAlbumGridItemBinding, media: AlbumMedia) {
        loader.load(binding.albumThumb, media, thumbPx)
        val order = orderOf(media.id)
        val context = binding.root.context
        val indexSize = binding.albumIndex.layoutParams.width / 2f
        if (order > 0) {
            binding.albumIndex.text = order.toString()
            ShapeUtils.apply(binding.albumIndex, indexSize, ThemeAttrs.primary(context))
        } else {
            binding.albumIndex.text = ""
            ShapeUtils.apply(
                binding.albumIndex,
                indexSize,
                0x66000000,
                2f,
                0xFFFFFFFF.toInt(),
            )
        }
        if (media.video && media.durationMs > 0L) {
            binding.albumDuration.visibility = View.VISIBLE
            binding.albumDuration.text = formatDuration(media.durationMs)
        } else {
            binding.albumDuration.visibility = View.GONE
        }
        bindLive(binding, media)
        if (!media.video && liveProbe.cached(media.id) == null) {
            liveProbe.probe(media) { id, _ ->
                binding.root.post { markLive(id) }
            }
        }
        binding.root.setOnClickListener {
            val index = bindingAdapterPositionOf(media)
            if (index >= 0) {
                onPreview(media, index)
            }
        }
        binding.albumIndex.setOnClickListener { onToggle(media) }
    }

    private fun bindingAdapterPositionOf(media: AlbumMedia): Int {
        return mList.indexOfFirst { it.id == media.id }
    }

    private fun bindLive(binding: MediaAlbumGridItemBinding, media: AlbumMedia) {
        val live = !media.video && liveProbe.cached(media.id) == true
        binding.albumLive.visibility = if (live) View.VISIBLE else View.GONE
    }

    private fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    companion object {
        /** Diff payload：只刷新实况角标 */
        private const val PAYLOAD_LIVE = "live"
    }
}
