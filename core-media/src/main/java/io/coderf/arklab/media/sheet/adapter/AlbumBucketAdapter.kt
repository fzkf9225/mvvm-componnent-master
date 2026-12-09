package io.coderf.arklab.media.sheet.adapter

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.coderf.arklab.common.base.BaseViewHolder
import io.coderf.arklab.common.base.viewbinding.BaseVbRecyclerViewAdapter
import io.coderf.arklab.common.utils.common.ShapeUtils
import io.coderf.arklab.media.databinding.MediaAlbumBucketItemBinding
import io.coderf.arklab.media.sheet.data.AlbumStore
import io.coderf.arklab.media.sheet.data.AlbumThumbnailLoader
import io.coderf.arklab.media.sheet.model.AlbumBucket
import io.coderf.arklab.media.sheet.model.AlbumBucketKind
import io.coderf.arklab.media.sheet.model.AlbumMedia

/**
 * 相册下拉列表：封面、名称、数量、当前勾选。
 *
 * 走 [BaseVbRecyclerViewAdapter]。条目高度、封面圆角由构造参数控制。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 9:25
 */
class AlbumBucketAdapter(
    private val loader: AlbumThumbnailLoader,
    private val thumbPx: Int,
    private val itemHeightPx: Int,
    private val coverRadiusPx: Float,
    private val onClick: (AlbumBucket) -> Unit,
) : BaseVbRecyclerViewAdapter<AlbumBucket, MediaAlbumBucketItemBinding>() {

    /** 当前选中的相册桶 id，默认「最近项目」 */
    var selectedId: String = AlbumStore.RECENT_ID

    /** 整表替换 */
    @SuppressLint("NotifyDataSetChanged")
    fun submit(buckets: List<AlbumBucket>) {
        setList(buckets)
        notifyDataSetChanged()
    }

    override fun createViewHold(
        binding: MediaAlbumBucketItemBinding,
    ): BaseViewHolder<MediaAlbumBucketItemBinding> {
        binding.root.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            itemHeightPx,
        )
        ShapeUtils.apply(binding.bucketCover, coverRadiusPx)
        return super.createViewHold(binding)
    }

    override fun onBindHolder(holder: BaseViewHolder<MediaAlbumBucketItemBinding>, pos: Int) {
        val binding = holder.binding
        val bucket = mList[pos]
        binding.bucketName.text = bucket.name
        binding.bucketCount.text = bucket.count.toString()
        binding.bucketCheck.visibility =
            if (bucket.id == selectedId) View.VISIBLE else View.INVISIBLE
        val cover = bucket.coverUri
        if (cover == null) {
            binding.bucketCover.setImageDrawable(null)
        } else {
            loader.load(
                binding.bucketCover,
                AlbumMedia(
                    id = bucket.id.hashCode().toLong(),
                    uri = cover,
                    mime = "",
                    dateAdded = 0L,
                    durationMs = 0L,
                    video = bucket.kind == AlbumBucketKind.ALL_VIDEO,
                ),
                thumbPx,
            )
        }
        binding.root.setOnClickListener { onClick(bucket) }
    }
}
