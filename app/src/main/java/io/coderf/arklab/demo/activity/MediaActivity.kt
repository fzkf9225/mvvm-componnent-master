package io.coderf.arklab.demo.activity

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import com.google.gson.Gson
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.adapter.ImageAddAdapter
import io.coderf.arklab.common.adapter.MediaAddAdapter
import io.coderf.arklab.common.adapter.VideoAddAdapter
import io.coderf.arklab.common.base.BaseActivity
import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.enums.UploadStatusEnum
import io.coderf.arklab.common.utils.common.AttachmentUtil
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.gallery.PreviewPhotoDialog
import io.coderf.arklab.common.widget.photostack.OnPhotoStackListener
import io.coderf.arklab.common.widget.photostack.PhotoStackItem
import io.coderf.arklab.common.widget.photostack.PhotoStackToggleGravity
import io.coderf.arklab.common.widget.photostack.PhotoStackView
import io.coderf.arklab.common.widget.recyclerview.FullyGridLayoutManager
import io.coderf.arklab.common.widget.recyclerview.GridSpacingItemDecoration
import io.coderf.arklab.core.utils.DensityUtil
import io.coderf.arklab.demo.R
import io.coderf.arklab.demo.bean.UseCase
import io.coderf.arklab.demo.databinding.ActivityMediaBinding
import io.coderf.arklab.demo.viewmodel.MediaViewModel
import io.coderf.arklab.media.MediaHelper
import io.coderf.arklab.media.sheet.AlbumSheetConfig
import io.coderf.arklab.media.bean.MediaResult
import io.coderf.arklab.media.crop.CropShapeEnum
import io.coderf.arklab.media.crop.ImageCropBuilder
import io.coderf.arklab.media.crop.OnImageCropListener
import io.coderf.arklab.media.dialog.OpenFileDialog
import io.coderf.arklab.media.dialog.OpenImageDialog
import io.coderf.arklab.media.dialog.OpenMediaDialog
import io.coderf.arklab.media.dialog.OpenShootDialog
import io.coderf.arklab.media.enums.MediaPickerTypeEnum
import io.coderf.arklab.media.enums.MediaTypeEnum
import io.coderf.arklab.media.listener.MediaListener
import io.coderf.arklab.media.module.ActivityMediaHelper
import io.coderf.arklab.media.utils.ExifUtil
import java.io.File
import java.io.FileNotFoundException
import javax.inject.Inject

/**
 * 媒体访问 Demo：选图/视频、水印、裁剪、堆叠气泡等。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/7 14:25
 */
@AndroidEntryPoint
class MediaActivity :
    BaseActivity<MediaViewModel, ActivityMediaBinding>(),
    ImageAddAdapter.ImageViewAddListener,
    ImageAddAdapter.ImageViewClearListener,
    VideoAddAdapter.VideoAddListener,
    VideoAddAdapter.VideoClearListener,
    MediaAddAdapter.MediaClearListener,
    MediaAddAdapter.MediaAddListener {

    private var useCase: UseCase? = null
    private lateinit var imageAddAdapter: ImageAddAdapter
    private lateinit var videoAddAdapter: VideoAddAdapter
    private lateinit var mediaAddAdapter: MediaAddAdapter

    @Inject
    @ActivityMediaHelper
    lateinit var mediaHelper: MediaHelper

    private val audioList = mutableListOf<String>()
    private val fileList = mutableListOf<String>()

    /** 堆叠 demo：内置按钮方位轮换下标 */
    private var photoStackGravityIndex = 0

    /** 堆叠 demo：是否隐藏内置按钮、改用外置控制 */
    private var photoStackExternalMode = false

    /** 堆叠 demo：样式预设下标 */
    private var photoStackStyleIndex = 0

    /** 堆叠 demo：探边预设下标 */
    private var photoStackPeekIndex = 0

    private var percentage = 0.0
    private val handler = Handler(Looper.getMainLooper())
    private val uploadProgressRunnable = object : Runnable {
        override fun run() {
            if (percentage >= 100) {
                imageAddAdapter.updateUploadStatus(0, UploadStatusEnum.SUCCESS, "上传成功！")
                handler.removeCallbacks(this)
                return
            }
            percentage++
            imageAddAdapter.updateUploadStatus(0, UploadStatusEnum.UPLOADING, "$percentage%")
            handler.postDelayed(this, 300)
        }
    }

    override fun getLayoutId(): Int = R.layout.activity_media

    override fun setTitleBar(): String? = null

    @SuppressLint("NotifyDataSetChanged")
    override fun initView(savedInstanceState: Bundle?) {
        binding.imageRecyclerView.clipChildren = false
        binding.videoRecyclerView.clipChildren = false
        binding.imageVideoRecyclerView.clipChildren = false

        // 新 API 最大可选数量较鸡肋，选择完后在回调里自行校验数量
        mediaHelper.getMediaBuilder()
            .setImageMaxSelectedCount(5)
            .setVideoMaxSelectedCount(2)
            .setMediaMaxSelectedCount(6)
            .setChooseType(MediaPickerTypeEnum.PICK)
            .setAlbumSheetConfig(
                AlbumSheetConfig(
                    spanCount = 4,
                    showMerge = true,
                    showOriginal = true,
                    cancelOnTouchOutside = true,
                    // 文案 / 样式示例：不配则走主题与字符串资源默认值
                    sendButtonText = "完成",
                    mergeText = "合并展示",
                    originalText = "原图",
                ),
            )
            .setWriteCaptureExifMetadata(true)
            .setWaterMark("仅测试使用")
            .setWaterMarkTextSize(DensityUtil.dp2px(this, 24f).toFloat())
            .setImageSelectedListener(object : MediaListener {
                override fun onSelectedCount(): Int = imageAddAdapter.list.size
            })
            .setVideoSelectedListener(object : MediaListener {
                override fun onSelectedCount(): Int = videoAddAdapter.list.size
            })
            .setAudioSelectedListener(object : MediaListener {
                override fun onSelectedCount(): Int = audioList.size
            })
            .setFileSelectedListener(object : MediaListener {
                override fun onSelectedCount(): Int = fileList.size
            })
            .setImageAndVideoSelectedListener(object : MediaListener {
                override fun onSelectedCount(): Int = mediaAddAdapter.list.size
            })
            .setImageTargetSizeKb(200)
            .setImageSkipUnderKb(200)

        binding.btnAlbumSheet.setOnClickListener {
            mediaHelper.openSheetImage()
        }
        binding.btnAlbumSheetVideo.setOnClickListener {
            mediaHelper.openSheetVideo()
        }
        binding.btnAlbumSheetMedia.setOnClickListener {
            mediaHelper.openSheetMedia()
        }

        binding.buttonImage.setOnClickListener {
            val sourceUri = binding.sourceImagePath
            if (sourceUri == null) {
                showToast("请先选择图片")
                return@setOnClickListener
            }
            try {
                contentResolver.openInputStream(sourceUri).use { inputStream ->
                    val bitmap = BitmapFactory.decodeStream(inputStream)
                    mediaHelper.startWaterMark(bitmap, 66)
                }
            } catch (e: FileNotFoundException) {
                e.printStackTrace()
                showToast(e.message)
            }
        }

        io.coderf.arklab.media.MediaUiStateBinder.bindResults(this, mediaHelper) { result ->
            if (result == null || result.isEmpty) {
                if (result is MediaResult.Pick) {
                    showToast("未选择图片")
                }
                return@bindResults
            }
            val mediaBean = result.mediaBean
            val mediaList = mediaBean.mediaList.orEmpty()
            val builder = mediaHelper.getMediaBuilder()
            when (result) {
                // 半屏未勾选原图会先压缩，最终走 Compress；勾选原图或系统选图走 Pick
                is MediaResult.Pick, is MediaResult.Compress -> when (mediaBean.mediaType) {
                    MediaTypeEnum.IMAGE -> {
                        mediaList.firstOrNull()?.let { binding.sourceImagePath = it }
                        val imageUri = mediaList.firstOrNull() ?: return@bindResults
                        if (result is MediaResult.Pick) {
                            val exifData = ExifUtil.getExifData(this, imageUri)
                            LogUtil.logger(TAG, "拍照元数据：$exifData")
                            binding.tvCaptureExif.text =
                                "拍照元数据（$imageUri）\n${exifData.toDisplayString()}"
                        }
                        appendWithinMax(
                            imageAddAdapter.list,
                            AttachmentUtil.uriListToAttachmentList(mediaList.toMutableList())?:emptyList(),
                            builder.imageMaxSelectedCount,
                        )
                        imageAddAdapter.notifyDataSetChanged()
                        percentage = 0.0
                        handler.post(uploadProgressRunnable)
                        binding.tvImage.text =
                            "图片选择（${imageAddAdapter.list.size}/${builder.imageMaxSelectedCount}）"
                        toastSheetFlags(mediaBean)
                        if (mediaBean.mergeDisplay && imageAddAdapter.list.size >= 3) {
                            refreshPhotoStackDemo()
                        }
                    }

                    MediaTypeEnum.VIDEO -> {
                        appendWithinMax(
                            videoAddAdapter.list,
                            AttachmentUtil.uriListToAttachmentList(mediaList.toMutableList())?:emptyList(),
                            builder.videoMaxSelectedCount,
                        )
                        videoAddAdapter.notifyDataSetChanged()
                        binding.tvVideo.text =
                            "视频选择（${videoAddAdapter.list.size}/${builder.videoMaxSelectedCount}）"
                        toastSheetFlags(mediaBean)
                    }

                    MediaTypeEnum.IMAGE_AND_VIDEO -> {
                        appendWithinMax(
                            mediaAddAdapter.list,
                            AttachmentUtil.uriListToAttachmentList(mediaList.toMutableList())?:emptyList(),
                            builder.mediaMaxSelectedCount,
                        )
                        mediaAddAdapter.notifyDataSetChanged()
                        binding.tvImageVideo.text =
                            "图片、视频混合选择（${mediaAddAdapter.list.size}/${builder.mediaMaxSelectedCount}）"
                        toastSheetFlags(mediaBean)
                    }

                    MediaTypeEnum.AUDIO -> {
                        if (result !is MediaResult.Pick) return@bindResults
                        audioList.clear()
                        audioList.addAll(coverUriToString(mediaList))
                        binding.chooseAudioResult.text =
                            "音频选择结果：${Gson().toJson(audioList)}"
                    }

                    MediaTypeEnum.FILE -> {
                        if (result !is MediaResult.Pick) return@bindResults
                        fileList.clear()
                        fileList.addAll(coverUriToString(mediaList))
                        binding.chooseFileResult.text =
                            "文件选择结果：${Gson().toJson(fileList)}"
                    }

                    else -> Unit
                }

                is MediaResult.WaterMark -> {
                    mediaList.firstOrNull()?.let { binding.waterMarkImagePath = it }
                }
            }
        }

        val mediaBuilder = mediaHelper.getMediaBuilder()
        imageAddAdapter = ImageAddAdapter(mediaBuilder.imageMaxSelectedCount).apply {
            setBgColor(Color.WHITE)
            setImageViewAddListener(this@MediaActivity)
            setImageViewClearListener(this@MediaActivity)
        }
        binding.imageRecyclerView.addItemDecoration(
            GridSpacingItemDecoration(DensityUtil.dp2px(this, 12f)),
        )
        binding.imageRecyclerView.layoutManager =
            object : FullyGridLayoutManager(this, 4) {
                override fun canScrollVertically(): Boolean = false
            }
        binding.imageRecyclerView.adapter = imageAddAdapter

        videoAddAdapter = VideoAddAdapter(mediaBuilder.videoMaxSelectedCount).apply {
            setVideoAddListener(this@MediaActivity)
            setVideoClearListener(this@MediaActivity)
            setBgColor(Color.WHITE)
        }
        binding.videoRecyclerView.addItemDecoration(
            GridSpacingItemDecoration(DensityUtil.dp2px(this, 12f)),
        )
        binding.videoRecyclerView.layoutManager =
            object : FullyGridLayoutManager(this, 4) {
                override fun canScrollVertically(): Boolean = false
            }
        binding.videoRecyclerView.adapter = videoAddAdapter

        mediaAddAdapter = MediaAddAdapter(mediaBuilder.mediaMaxSelectedCount).apply {
            setMediaClearListener(this@MediaActivity)
            setMediaAddListener(this@MediaActivity)
            setBgColor(Color.WHITE)
        }
        binding.imageVideoRecyclerView.addItemDecoration(
            GridSpacingItemDecoration(DensityUtil.dp2px(this, 12f)),
        )
        binding.imageVideoRecyclerView.layoutManager =
            object : FullyGridLayoutManager(this, 4) {
                override fun canScrollVertically(): Boolean = false
            }
        binding.imageVideoRecyclerView.adapter = mediaAddAdapter

        binding.tvImage.text =
            "图片选择（${imageAddAdapter.list.size}/${mediaBuilder.imageMaxSelectedCount}）"
        binding.tvVideo.text =
            "视频选择（${videoAddAdapter.list.size}/${mediaBuilder.videoMaxSelectedCount}）"
        binding.tvImageVideo.text =
            "图片、视频混合选择（${mediaAddAdapter.list.size}/${mediaBuilder.mediaMaxSelectedCount}）"

        binding.chooseAudio.setOnClickListener {
            mediaHelper.openFileDialog(it, null, OpenFileDialog.AUDIO)
        }
        binding.chooseFile.setOnClickListener {
            mediaHelper.openFileDialog(it, null, OpenFileDialog.FILE)
        }
        binding.waterMarkImage.setOnClickListener {
            val path = binding.waterMarkImagePath ?: return@setOnClickListener
            PreviewPhotoDialog(this)
                .createUriImageInfo(path)
                .currentPosition(0)
                .show()
        }
        binding.btnCropCircle.setOnClickListener { startCropDemo(CropShapeEnum.CIRCLE) }
        binding.btnCropSquare.setOnClickListener { startCropDemo(CropShapeEnum.SQUARE) }
        binding.btnCropRect.setOnClickListener { startCropDemo(CropShapeEnum.RECTANGLE) }
        binding.cropResultImage.setOnClickListener {
            val path = binding.cropResultImagePath ?: return@setOnClickListener
            PreviewPhotoDialog(this)
                .createUriImageInfo(path)
                .currentPosition(0)
                .show()
        }
        setupPhotoStackDemo()
    }

    /**
     * 堆叠气泡能力演示：
     * - 刷新数据
     * - 内置展开按钮方位轮换（左/右/上/下）
     * - 隐藏内置按钮，改用外置「展开/收起」
     * - 样式 / 探边等常用外观 API
     */
    private fun setupPhotoStackDemo() {
        binding.photoStackView.setListener(object : OnPhotoStackListener {
            override fun onItemClick(index: Int, item: PhotoStackItem) {
                val paths = imageAddAdapter.list.mapNotNull { bean ->
                    bean?.path?.takeIf { it.isNotEmpty() }
                }.ifEmpty { listOf(item.path) }
                PreviewPhotoDialog(this@MediaActivity)
                    .createImageInfo(paths)
                    .currentPosition(index.coerceAtMost(paths.lastIndex))
                    .show()
            }

            override fun onPageChanged(index: Int) {
                updatePhotoStackStatus("翻页到第 ${index + 1} 张")
            }

            override fun onExpandChanged(expanded: Boolean) {
                syncPhotoStackExternalToggleText()
                updatePhotoStackStatus(if (expanded) "已展开" else "已收起")
            }
        })
        binding.btnPhotoStackRefresh.setOnClickListener { refreshPhotoStackDemo() }
        binding.btnPhotoStackGravity.setOnClickListener { cyclePhotoStackGravity() }
        binding.btnPhotoStackExternalMode.setOnClickListener { togglePhotoStackExternalMode() }
        binding.btnPhotoStackExternalToggle.setOnClickListener {
            if (binding.photoStackView.itemCount == 0) {
                showToast("请先刷新堆叠")
                return@setOnClickListener
            }
            binding.photoStackView.toggleExpand(true)
        }
        binding.btnPhotoStackStyle.setOnClickListener { cyclePhotoStackStyle() }
        binding.btnPhotoStackPeek.setOnClickListener { cyclePhotoStackPeek() }
        updatePhotoStackDemoChrome()
    }

    private fun appendWithinMax(
        target: MutableList<AttachmentBean>,
        incoming: List<AttachmentBean>,
        max: Int,
    ) {
        val room = if (max < 0) incoming.size else (max - target.size).coerceAtLeast(0)
        val accepted = incoming.take(room)
        target.addAll(accepted)
        if (accepted.size < incoming.size) {
            showToast("最多选择 $max 个")
        }
    }

    private fun toastSheetFlags(mediaBean: io.coderf.arklab.media.bean.MediaBean) {
        if (!mediaBean.sendOriginal && !mediaBean.mergeDisplay) {
            return
        }
        showToast(
            "半屏结果：原图=${if (mediaBean.sendOriginal) "开" else "关"}，合并展示=${if (mediaBean.mergeDisplay) "开" else "关"}",
        )
    }

    private fun refreshPhotoStackDemo() {
        val selected = imageAddAdapter.list
        if (selected.size < PhotoStackView.MIN_STACK_COUNT) {
            showToast("请先在上方选择至少 ${PhotoStackView.MIN_STACK_COUNT} 张图片")
            return
        }
        val items = selected.mapNotNull { bean ->
            val path = bean?.getDisplayPath(true)?.takeIf { it.isNotEmpty() }
                ?: bean?.path?.takeIf { it.isNotEmpty() }
            path?.let { PhotoStackItem(it) }
        }
        if (items.size < PhotoStackView.MIN_STACK_COUNT) {
            showToast("有效图片不足 ${PhotoStackView.MIN_STACK_COUNT} 张")
            return
        }
        binding.photoStackView.setItems(items)
        syncPhotoStackExternalToggleText()
        updatePhotoStackStatus("已加载 ${items.size} 张")
        showToast("已刷新堆叠（${items.size} 张）")
    }

    /** 轮换内置展开按钮方位并立即刷新布局 */
    private fun cyclePhotoStackGravity() {
        val values = PhotoStackToggleGravity.entries
        photoStackGravityIndex = (photoStackGravityIndex + 1) % values.size
        val gravity = values[photoStackGravityIndex]
        binding.photoStackView.setToggleGravity(gravity)
        // 外置模式下仍改配置，切回内置时生效；同时更新按钮文案便于对照
        binding.btnPhotoStackGravity.text = "按钮方位:${gravityLabel(gravity)}"
        updatePhotoStackStatus("内置按钮方位 → ${gravityLabel(gravity)}")
        showToast("展开按钮方位：${gravityLabel(gravity)}")
    }

    /** 切换：内置胶囊按钮 ↔ 外置自定义按钮控制展开/收起 */
    private fun togglePhotoStackExternalMode() {
        photoStackExternalMode = !photoStackExternalMode
        binding.photoStackView.setToggleVisible(!photoStackExternalMode)
        binding.btnPhotoStackExternalMode.text =
            if (photoStackExternalMode) "外置控制:开" else "外置控制:关"
        binding.btnPhotoStackExternalToggle.visibility =
            if (photoStackExternalMode) View.VISIBLE else View.GONE
        binding.btnPhotoStackExternalToggle.isEnabled = photoStackExternalMode
        syncPhotoStackExternalToggleText()
        updatePhotoStackStatus(
            if (photoStackExternalMode) {
                "已隐藏内置按钮，请用「外置展开/收起」"
            } else {
                "已恢复内置展开按钮"
            },
        )
    }

    /** 轮换圆角 / 按钮配色 / 文案等常用外观 */
    private fun cyclePhotoStackStyle() {
        photoStackStyleIndex = (photoStackStyleIndex + 1) % 3
        val radius = DensityUtil.dp2px(this, 12f).toFloat()
        when (photoStackStyleIndex) {
            0 -> binding.photoStackView.configure {
                cardCornerRadiusPx = radius
                cardLeftTopRadiusPx = -1f
                cardRightTopRadiusPx = -1f
                cardRightBottomRadiusPx = -1f
                cardLeftBottomRadiusPx = -1f
                toggleExpandText = "展开 %d"
                toggleCollapseText = "收起"
                toggleTextColor = 0xFF8A8A8A.toInt()
                toggleBackgroundColor = 0xFFEDEDED.toInt()
                toggleShowCount = true
            }

            1 -> binding.photoStackView.configure {
                cardCornerRadiusPx = DensityUtil.dp2px(this@MediaActivity, 4f).toFloat()
                toggleExpandText = "查看全部"
                toggleCollapseText = "收起全部"
                toggleShowCount = false
                toggleTextColor = 0xFF2D8CF0.toInt()
                toggleBackgroundColor = 0xFFE8F3FF.toInt()
            }

            else -> binding.photoStackView.configure {
                // 四角分别设置示例
                cardLeftTopRadiusPx = DensityUtil.dp2px(this@MediaActivity, 16f).toFloat()
                cardRightTopRadiusPx = DensityUtil.dp2px(this@MediaActivity, 4f).toFloat()
                cardRightBottomRadiusPx = DensityUtil.dp2px(this@MediaActivity, 16f).toFloat()
                cardLeftBottomRadiusPx = DensityUtil.dp2px(this@MediaActivity, 4f).toFloat()
                toggleExpandText = "展开(%d)"
                toggleCollapseText = "收起"
                toggleShowCount = true
                toggleTextColor = Color.WHITE
                toggleBackgroundColor = 0xCC333333.toInt()
            }
        }
        updatePhotoStackStatus("样式预设 #${photoStackStyleIndex + 1}")
        showToast("已切换样式 #${photoStackStyleIndex + 1}")
    }

    /** 轮换探边露出量，直观看堆叠层次变化 */
    private fun cyclePhotoStackPeek() {
        photoStackPeekIndex = (photoStackPeekIndex + 1) % 3
        val (peekDp, stepDp) = when (photoStackPeekIndex) {
            0 -> 15f to 12f
            1 -> 8f to 6f
            else -> 22f to 16f
        }
        binding.photoStackView.setPeek(
            DensityUtil.dp2px(this, peekDp).toFloat(),
            DensityUtil.dp2px(this, stepDp).toFloat(),
        )
        updatePhotoStackStatus("探边 peek=${peekDp.toInt()}dp step=${stepDp.toInt()}dp")
        showToast("探边已更新")
    }

    private fun syncPhotoStackExternalToggleText() {
        if (!photoStackExternalMode) {
            return
        }
        binding.btnPhotoStackExternalToggle.text =
            if (binding.photoStackView.isExpanded()) "外置收起" else "外置展开"
    }

    private fun updatePhotoStackDemoChrome() {
        val gravity = PhotoStackToggleGravity.entries[photoStackGravityIndex]
        binding.btnPhotoStackGravity.text = "按钮方位:${gravityLabel(gravity)}"
        binding.btnPhotoStackExternalMode.text =
            if (photoStackExternalMode) "外置控制:开" else "外置控制:关"
        binding.btnPhotoStackExternalToggle.visibility =
            if (photoStackExternalMode) View.VISIBLE else View.GONE
        binding.btnPhotoStackExternalToggle.isEnabled = photoStackExternalMode
        syncPhotoStackExternalToggleText()
        updatePhotoStackStatus("就绪：先选图再点「刷新堆叠」")
    }

    private fun updatePhotoStackStatus(message: String) {
        val count = binding.photoStackView.itemCount
        val gravity = gravityLabel(PhotoStackToggleGravity.entries[photoStackGravityIndex])
        val mode = if (photoStackExternalMode) "外置" else "内置"
        binding.tvPhotoStackStatus.text =
            "状态：$message｜数量=$count｜方位=$gravity｜控制=$mode"
    }

    private fun gravityLabel(gravity: PhotoStackToggleGravity): String = when (gravity) {
        PhotoStackToggleGravity.START -> "左"
        PhotoStackToggleGravity.END -> "右"
        PhotoStackToggleGravity.TOP -> "上"
        PhotoStackToggleGravity.BOTTOM -> "下"
    }

    /**
     * 演示图片裁剪：使用当前已选源图，按指定形状打开裁剪页。
     *
     * @param cropShape 裁剪框形状
     */
    private fun startCropDemo(cropShape: CropShapeEnum) {
        val sourceUri = binding.sourceImagePath
        if (sourceUri == null) {
            showToast("请先选择图片")
            return
        }
        val builder = ImageCropBuilder(this)
            .setSourceUri(sourceUri)
            .setCropShape(cropShape)
            .setCropFrameScalable(true)
            .setBorderColor(0xFFFFFFFF.toInt())
            .setDimColor(0x99000000.toInt())
            .setCropEdgeInsetDp(16f)
            .setInitialCropScale(0.7f)
            .setCancelText("取消")
            .setCancelTextColor(0xFFFFFFFF.toInt())
            .setCancelTextSizeSp(16f)
            .setCancelBackgroundColor(0x33FFFFFF.toInt())
            .setConfirmText("完成")
            .setConfirmTextColor(0xFFFFFFFF.toInt())
            .setConfirmTextSizeSp(16f)
            .setConfirmBackgroundColor(0xFF2D8CF0.toInt())
            .setCancelButtonSizeDp(0f, 48f)
            .setConfirmButtonSizeDp(0f, 48f)
            .setOnImageCropListener(object : OnImageCropListener {
                override fun onCropSuccess(outputFile: File, outputUri: Uri) {
                    binding.cropResultImagePath = outputUri
                    showToast("裁剪成功：${outputFile.absolutePath}")
                    LogUtil.logger(
                        TAG,
                        "裁剪成功 path=${outputFile.absolutePath}, uri=$outputUri",
                    )
                }

                override fun onCropCancel() {
                    showToast("已取消裁剪")
                }

                override fun onCropError(message: String?, throwable: Throwable?) {
                    showToast(message ?: "裁剪失败")
                    LogUtil.logger(TAG, "裁剪失败：$message")
                }
            })
        if (cropShape == CropShapeEnum.RECTANGLE) {
            builder.setFreeCrop(true)
        }
        if (cropShape == CropShapeEnum.CIRCLE) {
            builder.setBorderColor(0xFF4CAF50.toInt())
                .setConfirmBackgroundColor(0xFF4CAF50.toInt())
                .setConfirmText("确认裁剪")
        }
        builder.builder().start(this)
    }

    private fun coverUriToString(uriList: List<Uri>?): List<String> {
        if (uriList == null) return emptyList()
        return uriList.map { it.toString() }
    }

    override fun initData(bundle: Bundle?) {
        useCase = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bundle?.getParcelable("args", UseCase::class.java)
        } else {
            @Suppress("DEPRECATION")
            bundle?.getParcelable("args")
        }
        toolbarBind?.toolbarConfig?.setTitle(useCase?.name)
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun imgClear(view: View, position: Int) {
        imageAddAdapter.list.removeAt(position)
        imageAddAdapter.notifyDataSetChanged()
        binding.tvImage.text =
            "图片选择（${imageAddAdapter.list.size}/${mediaHelper.getMediaBuilder().imageMaxSelectedCount}）"
    }

    override fun imgAdd(view: View) {
        LogUtil.logger(TAG, "上传是否成功：${imageAddAdapter.isUploadingSuccess}")
        mediaHelper.openImageDialog(view, OpenImageDialog.CAMERA_ALBUM)
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun videoClear(view: View, position: Int) {
        videoAddAdapter.list.removeAt(position)
        videoAddAdapter.notifyDataSetChanged()
        binding.tvVideo.text =
            "视频选择（${videoAddAdapter.list.size}/${mediaHelper.getMediaBuilder().videoMaxSelectedCount}）"
    }

    override fun videoAdd(view: View) {
        mediaHelper.openShootDialog(view, OpenShootDialog.CAMERA_ALBUM)
    }

    override fun mediaAdd(view: View) {
        mediaHelper.openMediaDialog(view, OpenMediaDialog.CAMERA_SHOOT_ALBUM)
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun mediaClear(view: View, position: Int) {
        mediaAddAdapter.list.removeAt(position)
        mediaAddAdapter.notifyDataSetChanged()
        binding.tvImageVideo.text =
            "图片、视频混合选择（${mediaAddAdapter.list.size}/${mediaHelper.getMediaBuilder().mediaMaxSelectedCount}）"
    }
}
