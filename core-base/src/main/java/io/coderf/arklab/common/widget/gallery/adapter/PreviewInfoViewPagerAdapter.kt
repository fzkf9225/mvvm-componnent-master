package io.coderf.arklab.common.widget.gallery.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.databinding.DataBindingUtil
import androidx.databinding.ViewDataBinding
import androidx.recyclerview.widget.RecyclerView
import io.coderf.arklab.common.R
import io.coderf.arklab.common.api.Config
import io.coderf.arklab.common.base.BaseRecyclerViewAdapter
import io.coderf.arklab.common.base.BaseViewHolder
import io.coderf.arklab.common.databinding.ItemPicShowBinding
import io.coderf.arklab.common.databinding.ItemPreviewVideoBinding
import io.coderf.arklab.common.utils.common.LivePhotoInfo
import io.coderf.arklab.common.utils.download.GalleryMediaSaver
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetAction
import io.coderf.arklab.common.widget.dialog.PreviewActionSheetDialog
import io.coderf.arklab.common.widget.gallery.helper.PreviewInfoMetaBinder
import io.coderf.arklab.common.widget.gallery.PreviewInfoPhotoDialog
import io.coderf.arklab.common.widget.gallery.helper.PreviewItemActionBinder
import io.coderf.arklab.common.widget.gallery.PreviewMediaBinder
import io.coderf.arklab.common.widget.gallery.bean.PreviewInfoBean
import io.coderf.arklab.common.widget.video.ArkVideoPlayerView
import kotlin.math.max

/**
 * 信息大图预览 ViewPager 适配器。
 *
 * 与 [PreviewViewPagerAdapter] 对称：图片/实况与视频分 layout；
 * 预览中实况仅胶囊播放，视频页内播且左上角关闭。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/9/11
 * @updated 2026/12/2 Kotlin + GalleryMediaSaver
 */
class PreviewInfoViewPagerAdapter(
    private val previewInfoPhotoDialog: PreviewInfoPhotoDialog,
) : BaseRecyclerViewAdapter<PreviewInfoBean, ViewDataBinding>() {

    private var currentPage = 0
    private var recyclerView: RecyclerView? = null

    fun setCurrentPage(currentPage: Int) {
        this.currentPage = max(0, currentPage)
    }

    fun onPreviewPageSelected(position: Int) {
        val old = currentPage
        currentPage = position
        if (recyclerView == null) {
            return
        }
        if (old in 0 until itemCount && old != position) {
            pausePlayerAt(old)
        }
        if (position in 0 until itemCount) {
            startPlayerAt(position)
        }
    }

    fun releaseAllPlayers() {
        if (recyclerView != null) {
            for (i in 0 until itemCount) {
                releasePlayerAt(i)
            }
        }
        PreviewMediaBinder.releaseAllGsyVideos()
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        this.recyclerView = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        this.recyclerView = null
    }

    override fun getItemViewType(position: Int): Int {
        if (hasHeaderView() && position == 0) {
            return TYPE_HEAD
        }
        val dataPos = if (hasHeaderView()) position - 1 else position
        if (dataPos < 0 || dataPos >= mList.size) {
            return PreviewMediaBinder.VIEW_TYPE_IMAGE
        }
        val item = mList[dataPos]
        val ctx = recyclerView?.context ?: previewInfoPhotoDialog.context
        return if (PreviewMediaBinder.isVideo(ctx, item.fileType, item.path)) {
            PreviewMediaBinder.VIEW_TYPE_VIDEO
        } else {
            PreviewMediaBinder.VIEW_TYPE_IMAGE
        }
    }

    override fun getLayoutId(): Int = R.layout.item_pic_show

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): BaseViewHolder<ViewDataBinding> {
        if (viewType == TYPE_HEAD) {
            @Suppress("UNCHECKED_CAST")
            return super.onCreateViewHolder(parent, viewType) as BaseViewHolder<ViewDataBinding>
        }
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == PreviewMediaBinder.VIEW_TYPE_VIDEO) {
            val binding = DataBindingUtil.inflate<ItemPreviewVideoBinding>(
                inflater,
                R.layout.item_preview_video,
                parent,
                false,
            )
            VideoViewHolder(binding, this)
        } else {
            val binding = DataBindingUtil.inflate<ItemPicShowBinding>(
                inflater,
                R.layout.item_pic_show,
                parent,
                false,
            )
            ImageViewHolder(binding, this)
        }
    }

    override fun createViewHold(binding: ViewDataBinding): BaseViewHolder<ViewDataBinding> {
        return BaseViewHolder(binding, this)
    }

    override fun onBindHolder(holder: BaseViewHolder<ViewDataBinding>, pos: Int) {
        val item = mList[pos]
        when (holder) {
            is VideoViewHolder -> bindVideo(holder, item, pos)
            is ImageViewHolder -> bindImage(holder, item, pos)
        }
    }

    private fun bindImage(holder: ImageViewHolder, item: PreviewInfoBean, pos: Int) {
        val binding = holder.imageBinding
        binding.clPic.setBackgroundColor(Color.TRANSPARENT)
        val placeholder = previewInfoPhotoDialog.placeholderImage
            ?: Config.getInstance().getDefaultPlaceholderDrawable(holder.itemView.context)
        val error = previewInfoPhotoDialog.errorImage
            ?: Config.getInstance().getDefaultErrorImageDrawable(holder.itemView.context)

        PreviewMediaBinder.bindImageOrLive(
            binding.livePhoto,
            item.path,
            LivePhotoInfo.from(item),
            placeholder,
            error,
            previewInfoPhotoDialog.effectiveZoomConfig,
            previewInfoPhotoDialog.isCanSaveImage,
            previewInfoPhotoDialog.effectiveActionSheetConfig,
            {
                val adapterPos = holder.absoluteAdapterPosition
                if (adapterPos < 0 || adapterPos >= mList.size) {
                    return@bindImageOrLive
                }
                val current = mList[adapterPos]
                saveMedia(holder.itemView.context, current.path, current.fileType)
            },
            { _, _, _ -> previewInfoPhotoDialog.dismiss() },
            previewInfoPhotoDialog.effectiveQrCodeConfig,
            previewInfoPhotoDialog.qrCodeDetector,
            previewInfoPhotoDialog.onQrCodeActionListener,
            previewInfoPhotoDialog.onQrCodeRiskListener,
        )
        PreviewInfoMetaBinder.bind(holder.itemView, previewInfoPhotoDialog, item, pos)
        PreviewItemActionBinder.bind(holder.itemView, previewInfoPhotoDialog, pos)
    }

    private fun bindVideo(holder: VideoViewHolder, item: PreviewInfoBean, pos: Int) {
        val binding = holder.videoBinding
        binding.clPreviewVideo.setBackgroundColor(Color.BLACK)
        val autoPlay = pos == currentPage && previewInfoPhotoDialog.isVideoAutoPlayEnabled
        PreviewMediaBinder.bindVideoPlayer(
            binding.previewVideoPlayer,
            item.path,
            item.fileName,
            autoPlay,
        )
        PreviewMediaBinder.bindVideoCloseButton(
            binding.btnPreviewVideoClose,
        ) { previewInfoPhotoDialog.dismiss() }
        PreviewInfoMetaBinder.bind(holder.itemView, previewInfoPhotoDialog, item, pos)
        PreviewItemActionBinder.bind(holder.itemView, previewInfoPhotoDialog, pos)
    }

    override fun onViewRecycled(holder: BaseViewHolder<ViewDataBinding>) {
        when (holder) {
            is ImageViewHolder -> {
                holder.imageBinding.previewQrMarkerOverlay.clear()
                holder.imageBinding.livePhoto.release()
            }
            is VideoViewHolder ->
                PreviewMediaBinder.releaseVideoPlayer(holder.videoBinding.previewVideoPlayer)
        }
        super.onViewRecycled(holder)
    }

    private fun pausePlayerAt(position: Int) {
        val rv = recyclerView ?: return
        when (val vh = rv.findViewHolderForAdapterPosition(position)) {
            is VideoViewHolder ->
                PreviewMediaBinder.pauseVideoPlayer(vh.videoBinding.previewVideoPlayer)

            is ImageViewHolder -> vh.imageBinding.livePhoto.stopMotion()
        }
    }

    private fun startPlayerAt(position: Int) {
        val rv = recyclerView ?: return
        if (!previewInfoPhotoDialog.isVideoAutoPlayEnabled) {
            return
        }
        val vh = rv.findViewHolderForAdapterPosition(position) as? VideoViewHolder ?: return
        val player: ArkVideoPlayerView = vh.videoBinding.previewVideoPlayer
        try {
            player.startPlayLogic()
        } catch (_: Exception) {
        }
    }

    private fun releasePlayerAt(position: Int) {
        val rv = recyclerView ?: return
        when (val vh = rv.findViewHolderForAdapterPosition(position)) {
            is VideoViewHolder ->
                PreviewMediaBinder.releaseVideoPlayer(vh.videoBinding.previewVideoPlayer)

            is ImageViewHolder -> vh.imageBinding.livePhoto.release()
        }
    }

    private class ImageViewHolder(
        val imageBinding: ItemPicShowBinding,
        adapter: PreviewInfoViewPagerAdapter,
    ) : BaseViewHolder<ViewDataBinding>(imageBinding, adapter)

    private class VideoViewHolder(
        val videoBinding: ItemPreviewVideoBinding,
        adapter: PreviewInfoViewPagerAdapter,
    ) : BaseViewHolder<ViewDataBinding>(videoBinding, adapter)

    /**
     * 右下角下载 / 外部触发。
     *
     * @param position 当前页下标
     * @param showConfirm true 先弹底部操作栏；false 直接保存
     */
    @JvmOverloads
    fun saveCurrentItem(position: Int, showConfirm: Boolean = true) {
        if (position < 0 || position >= mList.size) {
            return
        }
        val ctx = recyclerView?.context ?: return
        val item = mList[position]
        if (showConfirm) {
            val config = previewInfoPhotoDialog.effectiveActionSheetConfig
            val saveText = config.actionText ?: ctx.getString(io.coderf.arklab.common.R.string.save_to_local)
            PreviewActionSheetDialog(ctx)
                .setConfig(config)
                .setActions(
                    listOf(
                        PreviewActionSheetAction(
                            PreviewActionSheetAction.ID_SAVE,
                            saveText,
                            config.actionTextColor,
                            config.actionTextSizePx,
                            config.actionTextBold,
                        ) { dialog ->
                            dialog.dismiss()
                            saveMedia(ctx, item.path, item.fileType)
                        },
                    ),
                )
                .build()
                .show()
        } else {
            saveMedia(ctx, item.path, item.fileType)
        }
    }

    private fun saveMedia(context: android.content.Context, path: String?, fileType: String?) {
        GalleryMediaSaver.saveAsync(
            context = context,
            source = path,
            fileType = fileType,
            onSuccess = { file ->
                Toast.makeText(context, "文件已保存至${file.absolutePath}", Toast.LENGTH_SHORT).show()
            },
            onFailed = { errorMsg ->
                Toast.makeText(context, errorMsg.ifBlank { "保存失败" }, Toast.LENGTH_SHORT,).show()
            },
        )
    }
}
