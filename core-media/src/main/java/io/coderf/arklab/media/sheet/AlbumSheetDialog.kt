package io.coderf.arklab.media.sheet

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.textview.MaterialTextView
import io.coderf.arklab.common.bean.AttachmentBean
import io.coderf.arklab.common.enums.AttachmentTypeEnum
import io.coderf.arklab.common.utils.common.ShapeUtils
import io.coderf.arklab.common.utils.theme.ThemeAttrs
import io.coderf.arklab.gallery.PreviewPhotoDialog
import io.coderf.arklab.gallery.bean.PreviewItemMapper
import io.coderf.arklab.common.widget.recyclerview.RecycleViewDivider
import io.coderf.arklab.core.utils.CoreExecutors
import io.coderf.arklab.core.utils.DensityUtil
import io.coderf.arklab.core.utils.FileUtil
import io.coderf.arklab.media.R
import io.coderf.arklab.media.sheet.adapter.AlbumBucketAdapter
import io.coderf.arklab.media.sheet.adapter.AlbumGridAdapter
import io.coderf.arklab.media.sheet.data.AlbumLiveProbe
import io.coderf.arklab.media.sheet.data.AlbumStore
import io.coderf.arklab.media.sheet.data.AlbumThumbnailLoader
import io.coderf.arklab.media.sheet.model.AlbumBucket
import io.coderf.arklab.media.sheet.model.AlbumBucketKind
import io.coderf.arklab.media.sheet.model.AlbumMedia

/**
 * 微信式半屏相册。
 *
 * 高度约为屏幕 75%，左上 / 右上圆角；顶栏支持下拉关闭；相册列表从右侧相册图标打开。
 * 点关闭、遮罩（可配）或下拉只关闭，不回调发送。
 *
 * 包内结构：
 * - [AlbumSheetConfig] / [AlbumSheetResult] / [AlbumFilter]：对外 API
 * - model / data / adapter：模型、查询、列表
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 11:15
 */
class AlbumSheetDialog(
    context: Context,
    /** 图片 / 视频 / 混选 */
    private val filter: AlbumFilter,
    /** 最多可选数量 */
    private val maxCount: Int,
    /** 展示与交互配置 */
    private val config: AlbumSheetConfig = AlbumSheetConfig(),
    /** 点完成后的回调；关闭不会触发 */
    private val onSend: (AlbumSheetResult) -> Unit,
) : Dialog(context, R.style.media_action_sheet_dialog_style) {

    /** MediaStore 查询 */
    private val store = AlbumStore(context, filter)

    /** 网格 / 相册封面缩略图 */
    private val loader = AlbumThumbnailLoader(context)

    /** 实况角标探测 */
    private val liveProbe = AlbumLiveProbe(context)

    /** 查库串行执行（框架共享池，关闭 Dialog 时不要 shutdown） */
    private val worker = CoreExecutors.serial()

    /** 已选媒体，LinkedHashMap 保序，key 为 mediaId */
    private val selected = LinkedHashMap<Long, AlbumMedia>()

    /** 判定开始拖动的系统阈值 */
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    /** 下拉超过该距离才关闭 */
    private val dismissDistance = dp(96)

    private lateinit var rootView: View
    private lateinit var titleView: MaterialTextView
    private lateinit var albumsView: ImageView
    private lateinit var expandView: ImageView
    private lateinit var contentView: FrameLayout
    private lateinit var gridView: RecyclerView
    private lateinit var bucketView: RecyclerView
    private lateinit var emptyView: MaterialTextView
    private lateinit var mergeView: MaterialCheckBox
    private lateinit var originalGroup: View
    private lateinit var originalView: MaterialCheckBox
    private lateinit var originalSizeView: MaterialTextView
    private lateinit var sendView: MaterialButton
    private lateinit var gridAdapter: AlbumGridAdapter
    private lateinit var bucketAdapter: AlbumBucketAdapter

    /** 是否全屏 */
    private var expanded = false

    /** 相册列表面板是否打开 */
    private var bucketOpen = false

    /** 是否正在拉取分页 */
    private var loading = false

    /** 当前桶是否还有下一页 */
    private var hasMore = true

    /** 切换桶 / 重置列表时递增，丢弃过期回调 */
    private var pageToken = 0

    /** 当前展示的相册桶 */
    private var currentBucket: AlbumBucket = store.recentBucket()

    /** 顶栏按下时的屏幕 Y */
    private var downY = 0f

    /** 本次手势是否已进入下拉关闭 */
    private var draggingDismiss = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.media_album_sheet)
        setCanceledOnTouchOutside(config.cancelOnTouchOutside)
        rootView = findViewById(R.id.sheet_root)
        titleView = findViewById(R.id.sheet_title)
        albumsView = findViewById(R.id.sheet_albums)
        expandView = findViewById(R.id.sheet_expand)
        contentView = findViewById(R.id.sheet_content)
        gridView = findViewById(R.id.sheet_grid)
        bucketView = findViewById(R.id.sheet_buckets)
        emptyView = findViewById(R.id.sheet_empty)
        mergeView = findViewById(R.id.sheet_merge)
        originalGroup = findViewById(R.id.sheet_original_group)
        originalView = findViewById(R.id.sheet_original)
        originalSizeView = findViewById(R.id.sheet_original_size)
        sendView = findViewById(R.id.sheet_send)

        applyCircleChecks()
        applyConfiguredIcons()
        applyConfiguredTextsAndStyles()
        applySheetShape()
        applyFooterMargins()

        val thumbPx = dp(96)
        val span = config.spanCount.coerceAtLeast(1)
        gridAdapter = AlbumGridAdapter(
            loader,
            liveProbe,
            thumbPx,
            { id -> orderOf(id) },
            onPreview = { _, index -> openPreview(index) },
            onToggle = { media -> toggle(media) },
        )
        val bucketHeight = if (config.bucketItemHeightPx > 0) {
            config.bucketItemHeightPx
        } else {
            dp(52)
        }
        val coverRadius = if (config.bucketCoverRadiusPx >= 0f) {
            config.bucketCoverRadiusPx
        } else {
            dp(8).toFloat()
        }
        bucketAdapter = AlbumBucketAdapter(loader, thumbPx, bucketHeight, coverRadius) { bucket ->
            selectBucket(bucket)
        }
        gridView.layoutManager = GridLayoutManager(context, span)
        gridView.adapter = gridAdapter
        gridView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy <= 0 || loading || !hasMore || bucketOpen) {
                    return
                }
                val manager = recyclerView.layoutManager as? GridLayoutManager ?: return
                val preload = span * 2
                if (manager.findLastVisibleItemPosition() >= gridAdapter.itemCount - preload) {
                    loadPage(append = true)
                }
            }
        })
        bucketView.layoutManager = LinearLayoutManager(context)
        bucketView.adapter = bucketAdapter
        val dividerPx = DensityUtil.dp2px(context, 0.5f).coerceAtLeast(1)
        bucketView.addItemDecoration(
            RecycleViewDivider(
                context,
                LinearLayoutManager.VERTICAL,
                dividerPx,
                ThemeAttrs.outlineVariant(context),
                false,
            ).setHorizontalInset(dp(68), dp(16)),
        )

        val header = findViewById<View>(R.id.sheet_header)
        val closeView = findViewById<View>(R.id.sheet_close)
        closeView.setOnClickListener { dismiss() }
        albumsView.setOnClickListener { toggleBuckets() }
        expandView.setOnClickListener { toggleExpand() }
        // 顶栏任意位置可下拉；位移未过阈值时抬手仍触发点击
        val actions = findViewById<View>(R.id.sheet_actions)
        header.isClickable = true
        listOf(
            header,
            actions,
            closeView,
            titleView,
            albumsView,
            expandView
        ).forEach { bindHeaderDrag(it) }
        originalGroup.visibility = if (config.showOriginal) View.VISIBLE else View.GONE
        originalView.isChecked = config.resolveOriginalChecked()
        originalView.isEnabled = config.originalEditable
        originalView.isClickable = config.originalEditable
        originalView.setOnCheckedChangeListener { _, _ -> refreshActions() }
        sendView.setOnClickListener { send() }
        applySendSize()
        applyWindowSize()
        refreshActions()
        loadBuckets()
        loadPage(append = false)
    }

    override fun dismiss() {
        // CoreExecutors 为进程级共享池，只清业务缓存，禁止 shutdown
        loader.clear()
        liveProbe.clear()
        super.dismiss()
    }

    /** 关闭 Material 整块染色，保留圆形勾选矢量里的白色对勾 */
    private fun applyCircleChecks() {
        listOf(originalView, mergeView).forEach { checkBox ->
            checkBox.isUseMaterialThemeColors = false
            checkBox.buttonTintList = null
        }
    }

    /** 应用可配置的相册 / 全屏图标，并按主题着色 */
    private fun applyConfiguredIcons() {
        albumsView.setImageResource(resolveAlbumsIcon(open = false))
        expandView.setImageResource(resolveExpandIcon(expanded = false))
        albumsView.imageTintList = ColorStateList.valueOf(ThemeAttrs.onSurface(context))
        expandView.imageTintList = ColorStateList.valueOf(ThemeAttrs.onSurface(context))
        findViewById<ImageView>(R.id.sheet_close).imageTintList =
            ColorStateList.valueOf(ThemeAttrs.onSurface(context))
    }

    /** 应用标题 / 合并 / 原图 / 空态 / 完成按钮的文案与字色字号（未配置则保持布局默认） */
    private fun applyConfiguredTextsAndStyles() {
        if (config.titleTextColor != 0) {
            titleView.setTextColor(config.titleTextColor)
        }
        if (config.titleTextSizeSp > 0f) {
            titleView.textSize = config.titleTextSizeSp
        }

        if (!config.mergeText.isNullOrBlank()) {
            mergeView.text = config.mergeText
        }
        if (config.mergeTextColor != 0) {
            mergeView.setTextColor(config.mergeTextColor)
        }
        if (config.mergeTextSizeSp > 0f) {
            mergeView.textSize = config.mergeTextSizeSp
        }

        if (!config.originalText.isNullOrBlank()) {
            originalView.text = config.originalText
        }
        if (config.originalTextColor != 0) {
            originalView.setTextColor(config.originalTextColor)
        }
        if (config.originalTextSizeSp > 0f) {
            originalView.textSize = config.originalTextSizeSp
        }
        if (config.originalSizeTextColor != 0) {
            originalSizeView.setTextColor(config.originalSizeTextColor)
        }
        if (config.originalSizeTextSizeSp > 0f) {
            originalSizeView.textSize = config.originalSizeTextSizeSp
        }

        if (!config.emptyText.isNullOrBlank()) {
            emptyView.text = config.emptyText
        }
        if (config.emptyTextColor != 0) {
            emptyView.setTextColor(config.emptyTextColor)
        }

        if (config.sendButtonTextSizeSp > 0f) {
            sendView.textSize = config.sendButtonTextSizeSp
        }
        if (config.sendButtonCornerRadiusPx >= 0f) {
            sendView.cornerRadius = config.sendButtonCornerRadiusPx.toInt()
        }
    }

    private fun resolveAlbumsIcon(open: Boolean): Int {
        return if (open) {
            if (config.albumsOpenIconRes != 0) config.albumsOpenIconRes else R.drawable.media_ic_sheet_albums_open
        } else {
            if (config.albumsIconRes != 0) config.albumsIconRes else R.drawable.media_ic_sheet_albums
        }
    }

    private fun resolveExpandIcon(expanded: Boolean): Int {
        return if (expanded) {
            if (config.collapseIconRes != 0) config.collapseIconRes else R.drawable.media_ic_sheet_collapse
        } else {
            if (config.expandIconRes != 0) config.expandIconRes else R.drawable.media_ic_sheet_expand
        }
    }

    /** 合并左间距、原图相对发送按钮的右间距 */
    private fun applyFooterMargins() {
        val mergeStart = if (config.mergeStartMarginPx >= 0) config.mergeStartMarginPx else dp(16)
        val mergeParams = mergeView.layoutParams as? ViewGroup.MarginLayoutParams
        if (mergeParams != null) {
            mergeParams.marginStart = mergeStart
            mergeParams.topMargin = dp(2)
            mergeParams.bottomMargin = dp(2)
            mergeView.layoutParams = mergeParams
        }
        val originalEnd =
            if (config.originalEndMarginPx >= 0) config.originalEndMarginPx else dp(10)
        sendView.post {
            val sendWidth = sendView.width.coerceAtLeast(sendView.measuredWidth)
            val params = originalGroup.layoutParams as FrameLayout.LayoutParams
            params.gravity = Gravity.END or Gravity.CENTER_VERTICAL
            params.marginEnd = sendWidth + originalEnd
            originalGroup.layoutParams = params
        }
    }

    /** 半屏顶圆角；全屏时圆角收回。背景只画在 [rootView]，窗口保持透明，避免下拉时露出整窗白底 */
    private fun applySheetShape() {
        val radius = if (expanded) {
            0f
        } else if (config.sheetTopRadiusPx >= 0f) {
            config.sheetTopRadiusPx
        } else {
            dp(16).toFloat()
        }
        ShapeUtils.apply(
            rootView,
            radius,
            radius,
            0f,
            0f,
            true,
            ThemeAttrs.surface(context),
            false,
            0f,
            0,
        )
        clearWindowBackground()
    }

    /** 相册列表面板左下 / 右下圆角 */
    private fun applyBucketShape() {
        val bottom = if (config.bucketBottomRadiusPx >= 0f) {
            config.bucketBottomRadiusPx
        } else {
            dp(12).toFloat()
        }
        ShapeUtils.apply(
            bucketView,
            0f,
            0f,
            bottom,
            bottom,
            true,
            ThemeAttrs.surfaceContainer(context),
            false,
            0f,
            0,
        )
    }

    /** 半屏约 75% 高，全屏 MATCH_PARENT；切回时强制再 layout 避免底部穿透 */
    private fun applyWindowSize() {
        val window = window ?: return
        val height = if (expanded) {
            WindowManager.LayoutParams.MATCH_PARENT
        } else {
            (context.resources.displayMetrics.heightPixels * 0.75f).toInt()
        }
        clearWindowBackground()
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, height)
        window.setGravity(Gravity.BOTTOM)
        rootView.layoutParams = rootView.layoutParams.apply {
            this.width = ViewGroup.LayoutParams.MATCH_PARENT
            this.height = ViewGroup.LayoutParams.MATCH_PARENT
        }
        rootView.requestLayout()
        window.decorView.requestLayout()
    }

    /**
     * 窗口 / decor / content 一律透明。下拉只平移 [rootView]，若 decor 刷了 surface 色，
     * 全屏时会在原位置留下一整块白底直到 dismiss。
     */
    private fun clearWindowBackground() {
        val window = window ?: return
        val transparent = Color.TRANSPARENT.toDrawable()
        window.setBackgroundDrawable(transparent)
        window.decorView.background = null
        (window.decorView as? ViewGroup)?.getChildAt(0)?.background = null
    }

    private fun applySendSize() {
        val height = if (config.sendButtonHeightPx > 0) config.sendButtonHeightPx else dp(30)
        val params = sendView.layoutParams
        params.height = height
        if (config.sendButtonWidthPx > 0) {
            params.width = config.sendButtonWidthPx
        }
        sendView.layoutParams = params
        // 未自定义圆角时按高度做胶囊，和原先 30dp 高 / 15dp 圆角一致
        if (config.sendButtonCornerRadiusPx < 0f) {
            sendView.cornerRadius = height / 2
        }
    }

    /** 相册面板高度 = 内容区 × 配置比例 */
    private fun applyBucketPanelHeight() {
        val fraction = config.bucketListHeightFraction.coerceIn(0.4f, 0.9f)
        val contentHeight = contentView.height.takeIf { it > 0 } ?: contentView.measuredHeight
        val height = (contentHeight * fraction).toInt().coerceAtLeast(dp(160))
        val params = bucketView.layoutParams
        params.height = height
        bucketView.layoutParams = params
        applyBucketShape()
    }

    private fun toggleExpand() {
        expanded = !expanded
        expandView.setImageResource(resolveExpandIcon(expanded))
        expandView.contentDescription = context.getString(
            if (expanded) R.string.media_sheet_collapse else R.string.media_sheet_expand,
        )
        applyWindowSize()
        applySheetShape()
        if (bucketOpen) {
            contentView.post { applyBucketPanelHeight() }
        }
    }

    /**
     * 顶栏下拉关闭。位移没超过 [touchSlop] 时，抬手仍 [View.performClick]。
     */
    private fun bindHeaderDrag(view: View) {
        view.setOnTouchListener { target, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = event.rawY
                    draggingDismiss = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dy = event.rawY - downY
                    if (dy > touchSlop) {
                        draggingDismiss = true
                        val progress = (dy / dismissDistance).coerceIn(0f, 1f)
                        rootView.translationY = dy.coerceAtLeast(0f)
                        rootView.alpha = 1f - progress * 0.35f
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val dragged = draggingDismiss
                    if (dragged && event.rawY - downY >= dismissDistance) {
                        dismiss()
                    } else {
                        rootView.animate().translationY(0f).alpha(1f).setDuration(160L).start()
                        if (!dragged) {
                            target.performClick()
                        }
                    }
                    draggingDismiss = false
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    rootView.animate().translationY(0f).alpha(1f).setDuration(160L).start()
                    draggingDismiss = false
                    true
                }

                else -> false
            }
        }
    }

    private fun loadBuckets() {
        worker.execute {
            val buckets = try {
                store.loadBuckets()
            } catch (_: Exception) {
                emptyList()
            }
            titleView.post {
                if (!isShowing) {
                    return@post
                }
                bucketAdapter.submit(buckets)
                buckets.firstOrNull { it.kind == AlbumBucketKind.RECENT }?.let {
                    currentBucket = it
                    titleView.text = it.name
                }
            }
        }
    }

    /**
     * 加载当前桶的一页。
     *
     * @param append true 追加；false 重置并重新拉第一页
     */
    private fun loadPage(append: Boolean) {
        if (append && (loading || !hasMore)) {
            return
        }
        if (!append) {
            pageToken++
            hasMore = true
        }
        loading = true
        val token = pageToken
        val bucket = currentBucket
        val offset = if (append) gridAdapter.itemCount else 0
        worker.execute {
            val page = try {
                store.loadPage(bucket, offset, AlbumStore.PAGE_SIZE)
            } catch (_: Exception) {
                emptyList()
            }
            gridView.post {
                if (!isShowing || token != pageToken) {
                    return@post
                }
                gridAdapter.submit(page, append)
                hasMore = page.size >= AlbumStore.PAGE_SIZE
                loading = false
                emptyView.visibility =
                    if (gridAdapter.itemCount == 0) View.VISIBLE else View.GONE
            }
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun selectBucket(bucket: AlbumBucket) {
        currentBucket = bucket
        bucketAdapter.selectedId = bucket.id
        bucketAdapter.notifyDataSetChanged()
        titleView.text = bucket.name
        hideBuckets()
        hasMore = true
        gridAdapter.submit(emptyList(), false)
        loadPage(append = false)
    }

    private fun toggleBuckets() {
        if (bucketOpen) {
            hideBuckets()
        } else {
            bucketOpen = true
            albumsView.setImageResource(resolveAlbumsIcon(open = true))
            contentView.post {
                applyBucketPanelHeight()
                bucketView.visibility = View.VISIBLE
            }
        }
    }

    private fun hideBuckets() {
        bucketOpen = false
        bucketView.visibility = View.GONE
        albumsView.setImageResource(resolveAlbumsIcon(open = false))
    }

    /**
     * 打开大图预览：复用 [PreviewPhotoDialog]，关闭圆点指示器（相册量大）。
     * 预览范围为当前已加载进网格的数据；不影响半屏本身的选中态。
     */
    private fun openPreview(startIndex: Int) {
        val items = gridAdapter.list
        if (items.isEmpty() || startIndex !in items.indices) {
            return
        }
        val attachments = items.map { toPreviewAttachment(it) }
        PreviewPhotoDialog(context, PreviewItemMapper.from(attachments), startIndex)
            .setShowPageIndicator(false)
            .setShowDownloadButton(false)
            .setCanSaveImage(false)
            .show()
    }

    /** 半屏媒体 → 预览附件；视频必须提前标好类型 */
    private fun toPreviewAttachment(media: AlbumMedia): AttachmentBean {
        return AttachmentBean().apply {
            path = media.uri.toString()
            fileType = if (media.video) {
                AttachmentTypeEnum.VIDEO.typeValue
            } else {
                AttachmentTypeEnum.IMAGE.typeValue
            }
            if (media.sizeBytes > 0L) {
                fileSize = media.sizeBytes.toString()
            }
        }
    }

    /** 选中 / 取消选中；达到上限时 Toast */
    @SuppressLint("NotifyDataSetChanged")
    private fun toggle(media: AlbumMedia) {
        if (selected.containsKey(media.id)) {
            selected.remove(media.id)
        } else if (selected.size >= maxCount) {
            Toast.makeText(
                context,
                context.getString(R.string.media_sheet_max_selected, maxCount),
                Toast.LENGTH_SHORT,
            ).show()
            return
        } else {
            selected[media.id] = media
        }
        if (selected.size < 3) {
            mergeView.isChecked = false
        }
        gridAdapter.notifyDataSetChanged()
        refreshActions()
    }

    /** 选择序号，从 1 开始；未选返回 0 */
    private fun orderOf(id: Long): Int {
        val index = selected.keys.indexOf(id)
        return if (index < 0) 0 else index + 1
    }

    /** 刷新发送、合并、原图大小等底栏状态 */
    private fun refreshActions() {
        val count = selected.size
        val enabled = count > 0
        sendView.isEnabled = enabled
        sendView.text = if (count > 0) {
            if (config.sendButtonText.isNullOrBlank())
                context.getString(R.string.media_sheet_send_count, count)
            else
                "${config.sendButtonText}($count)"
        } else {
            if (config.sendButtonText.isNullOrBlank())
                context.getString(R.string.media_sheet_send)
            else
                config.sendButtonText
        }
        val buttonColor = if (enabled) {
            if (config.sendButtonColor != 0) config.sendButtonColor else ThemeAttrs.primary(context)
        } else {
            ThemeAttrs.outlineVariant(context)
        }
        sendView.backgroundTintList = ColorStateList.valueOf(buttonColor)
        sendView.setTextColor(
            when {
                !enabled -> ThemeAttrs.onSurfaceVariant(context)
                config.sendButtonTextColor != 0 -> config.sendButtonTextColor
                else -> ThemeAttrs.onPrimary(context)
            },
        )
        mergeView.visibility = if (config.showMerge && count >= 3) View.VISIBLE else View.GONE
        val showSize = config.showOriginal && originalView.isChecked && count > 0
        originalSizeView.visibility = if (showSize) View.VISIBLE else View.GONE
        if (showSize) {
            val bytes = selected.values.sumOf { it.sizeBytes.coerceAtLeast(0L) }
            originalSizeView.text = FileUtil.formatFileSize(bytes)
        }
        applyFooterMargins()
    }

    private fun send() {
        if (selected.isEmpty()) {
            return
        }
        val result = AlbumSheetResult(
            uris = selected.values.map { it.uri },
            original = if (config.showOriginal) {
                originalView.isChecked
            } else {
                config.resolveOriginalChecked()
            },
            mergeDisplay = mergeView.isVisible && mergeView.isChecked,
        )
        dismiss()
        onSend(result)
    }

    private fun dp(value: Int): Int = DensityUtil.dp2px(context, value.toFloat())
}
