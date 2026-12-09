package io.coderf.arklab.common.widget.photostack

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.ColorInt
import androidx.annotation.Px
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.textview.MaterialTextView
import io.coderf.arklab.common.helper.CornerShapeHelper
import kotlin.math.abs
import kotlin.math.min

/**
 * 微信式多图堆叠气泡：≥3 张堆叠拨动翻页，展开 / 收起按钮内置于控件。
 *
 * 卡片使用 [ShapeableImageView]；圆角、尺寸、展开按钮文案/颜色/位置等
 * 可通过 XML attr 或 [appearance] / setter API 配置。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 14:10
 * @updated 2026/12/7 14:50
 */
class PhotoStackView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    companion object {
        /** 达到该数量才启用堆叠与内置展开按钮；否则直接竖排 */
        const val MIN_STACK_COUNT = 3
        /** 堆叠态同时可见的卡片层数（顶卡 + 探边） */
        private const val VISIBLE_LAYERS = 3
        /** 每层探边相对顶卡的递进旋转角（度） */
        private const val ROT_STEP_DEG = 2.2f
        /** 每层探边相对顶卡的递进缩小比例 */
        private const val SCALE_STEP = 0.08f
        /** 快甩翻页速度阈值（px/ms） */
        private const val FLING_VELOCITY_PX_MS = 0.4f
        /** 首/末张边界弹性最大位移（逻辑上限，再换算为 progress） */
        private const val EDGE_RUBBER_PX = 24f
        /** 松手后 scrub 结算动画时长（ms） */
        private const val SETTLE_DURATION_MS = 220L
        /** 展开 / 收起高度过渡时长（ms） */
        private const val EXPAND_DURATION_MS = 280L
    }

    /** 外观与按钮配置；XML 与运行时 API 共用 */
    val appearance: PhotoStackAppearance = PhotoStackAppearance.from(context, attrs)

    /** 当前媒体列表（已过滤空 path） */
    private val items = ArrayList<PhotoStackItem>()
    /** 堆叠态顶卡在 [items] 中的下标 */
    private var currentIndex = 0
    /** 是否处于展开竖排态 */
    private var expanded = false
    /** 点击 / 翻页 / 展开收起回调 */
    private var listener: OnPhotoStackListener? = null

    /** 系统触摸滑动阈值，用于区分点击与横滑 */
    private val touchSlop: Int = ViewConfiguration.get(context).scaledTouchSlop

    /** 根壳：按 [PhotoStackToggleGravity] 排布按钮与媒体区 */
    private val shell: LinearLayout
    /** 内置展开 / 收起胶囊按钮 */
    private val toggleView: MaterialTextView
    /** 媒体宿主：同时挂载堆叠舞台与展开竖排容器 */
    private val mediaHost: FrameLayout
    /** 堆叠舞台：固定尺寸，内部复用最多 [VISIBLE_LAYERS] 张卡 */
    private val stackStage: FrameLayout
    /** 堆叠态复用的 ShapeableImageView 池 */
    private val stackCards: Array<ShapeableImageView>
    /** 展开态竖排容器 */
    private val expandContainer: LinearLayout

    /** 是否已判定为横向 scrub 翻页手势 */
    private var scrubbing = false
    /** ACTION_DOWN 时的 X，用于计算位移与方向 */
    private var downX = 0f
    /** ACTION_DOWN 时的 Y，用于与横向比较决定是否拦截 */
    private var downY = 0f
    /** 上一 MOVE 的 X，用于瞬时速度估计 */
    private var lastX = 0f
    /** 当前跟踪的指针 id */
    private var pointerId = MotionEvent.INVALID_POINTER_ID
    /** 当前 scrub 进度，范围约 0..1 */
    private var scrubProgress = 0f
    /** scrub 方向：`+1` 左滑看下一张；`-1` 右滑看上一张；`0` 静止 */
    private var scrubDirection = 0
    /** 指数平滑后的横向速度（px/ms），用于快甩判定 */
    private var velocityTrackerX = 0f
    /** 上一 MOVE 时间戳，配合 [lastX] 算速度 */
    private var lastMoveTime = 0L

    /** 松手后翻页 / 回弹结算动画 */
    private var settleAnimator: ValueAnimator? = null
    /** 展开 / 收起高度与透明度过渡动画 */
    private var expandAnimator: ValueAnimator? = null

    init {
        // 允许探边卡片画出父布局边界
        clipChildren = false
        clipToPadding = false

        toggleView = MaterialTextView(context).apply {
            includeFontPadding = false
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setOnClickListener { toggleExpand(true) }
        }
        stackStage = FrameLayout(context).apply {
            clipChildren = false
            clipToPadding = false
        }
        stackCards = Array(VISIBLE_LAYERS) { createCardImageView() }
        for (card in stackCards) {
            stackStage.addView(
                card,
                LayoutParams(appearance.cardWidthPx, appearance.cardHeightPx, Gravity.CENTER),
            )
        }
        expandContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isVisible = false
        }
        mediaHost = FrameLayout(context).apply {
            clipChildren = false
            clipToPadding = false
            addView(
                stackStage,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT),
            )
            addView(
                expandContainer,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT),
            )
        }
        shell = LinearLayout(context).apply {
            clipChildren = false
            clipToPadding = false
        }
        addView(shell, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        applyShellLayout()
        applyToggleStyle()
        applyCardMetrics()
        applyRestStackLayout()
        updateToggle()
    }

    /** 设置交互回调；传 null 清空 */
    fun setListener(listener: OnPhotoStackListener?) {
        this.listener = listener
    }

    /** 当前顶卡下标（展开态仍保留上次堆叠顶卡位置） */
    fun getCurrentIndex(): Int = currentIndex

    /** 当前媒体条数 */
    val itemCount: Int
        get() = items.size

    /** 是否已展开为竖排 */
    fun isExpanded(): Boolean = expanded

    /**
     * 批量修改 [appearance] 后一次性刷新布局与样式。
     *
     * @param block 在 [PhotoStackAppearance] 上写入字段
     */
    fun configure(block: PhotoStackAppearance.() -> Unit): PhotoStackView {
        appearance.block()
        applyAppearance()
        return this
    }

    /** 设置堆叠卡片宽度（px） */
    fun setCardWidth(@Px widthPx: Int): PhotoStackView {
        appearance.cardWidthPx = widthPx
        applyCardMetrics()
        return this
    }

    /** 设置堆叠卡片高度（px） */
    fun setCardHeight(@Px heightPx: Int): PhotoStackView {
        appearance.cardHeightPx = heightPx
        applyCardMetrics()
        return this
    }

    /** 设置统一圆角（px）；四角未单独指定时生效 */
    fun setCardCornerRadius(@Px radiusPx: Float): PhotoStackView {
        appearance.cardCornerRadiusPx = radiusPx
        applyAllCardShapes()
        return this
    }

    /**
     * 分别设置四角圆角（px）。
     *
     * @param leftTop 左上
     * @param rightTop 右上
     * @param rightBottom 右下
     * @param leftBottom 左下
     */
    fun setCardCornerRadii(
        @Px leftTop: Float,
        @Px rightTop: Float,
        @Px rightBottom: Float,
        @Px leftBottom: Float,
    ): PhotoStackView {
        appearance.cardLeftTopRadiusPx = leftTop
        appearance.cardRightTopRadiusPx = rightTop
        appearance.cardRightBottomRadiusPx = rightBottom
        appearance.cardLeftBottomRadiusPx = leftBottom
        applyAllCardShapes()
        return this
    }

    /** 设置卡片占位填充色 */
    fun setCardFillColor(@ColorInt color: Int): PhotoStackView {
        appearance.cardFillColor = color
        applyAllCardShapes()
        return this
    }

    /** 设置 Glide 占位图 */
    fun setPlaceholder(drawable: Drawable?): PhotoStackView {
        appearance.placeholder = drawable
        return this
    }

    /** 设置 Glide 错误图 */
    fun setError(drawable: Drawable?): PhotoStackView {
        appearance.error = drawable
        return this
    }

    /** 是否显示内置展开按钮（仍需 ≥ [MIN_STACK_COUNT]） */
    fun setToggleVisible(visible: Boolean): PhotoStackView {
        appearance.toggleVisible = visible
        updateToggle()
        return this
    }

    /** 收起态按钮文案，可含 `%d` */
    fun setToggleExpandText(text: String): PhotoStackView {
        appearance.toggleExpandText = text
        updateToggle()
        return this
    }

    /** 展开态按钮文案 */
    fun setToggleCollapseText(text: String): PhotoStackView {
        appearance.toggleCollapseText = text
        updateToggle()
        return this
    }

    /** 收起态是否在文案后追加数量 */
    fun setToggleShowCount(show: Boolean): PhotoStackView {
        appearance.toggleShowCount = show
        updateToggle()
        return this
    }

    /** 展开按钮文字颜色 */
    fun setToggleTextColor(@ColorInt color: Int): PhotoStackView {
        appearance.toggleTextColor = color
        applyToggleStyle()
        return this
    }

    /** 展开按钮文字大小（px） */
    fun setToggleTextSize(@Px sizePx: Float): PhotoStackView {
        appearance.toggleTextSizePx = sizePx
        applyToggleStyle()
        return this
    }

    /** 展开按钮背景色 */
    fun setToggleBackgroundColor(@ColorInt color: Int): PhotoStackView {
        appearance.toggleBackgroundColor = color
        applyToggleStyle()
        return this
    }

    /** 展开按钮圆角（px） */
    fun setToggleCornerRadius(@Px radiusPx: Float): PhotoStackView {
        appearance.toggleCornerRadiusPx = radiusPx
        applyToggleStyle()
        return this
    }

    /**
     * 展开按钮内边距。
     *
     * @param horizontalPx 左右
     * @param verticalPx 上下
     */
    fun setTogglePadding(@Px horizontalPx: Int, @Px verticalPx: Int): PhotoStackView {
        appearance.togglePaddingHorizontalPx = horizontalPx
        appearance.togglePaddingVerticalPx = verticalPx
        applyToggleStyle()
        return this
    }

    /** 展开按钮与卡片堆间距（px） */
    fun setToggleMargin(@Px marginPx: Int): PhotoStackView {
        appearance.toggleMarginPx = marginPx
        applyShellLayout()
        return this
    }

    /** 展开按钮相对卡片的方位 */
    fun setToggleGravity(gravity: PhotoStackToggleGravity): PhotoStackView {
        appearance.toggleGravity = gravity
        applyShellLayout()
        return this
    }

    /**
     * 设置探边参数。
     *
     * @param peekPx 第一层探出量
     * @param peekStepPx 更深一层额外探出量
     */
    fun setPeek(@Px peekPx: Float, @Px peekStepPx: Float = appearance.peekStepPx): PhotoStackView {
        appearance.peekPx = peekPx
        appearance.peekStepPx = peekStepPx
        applyCardMetrics()
        applyRestStackLayout()
        return this
    }

    /**
     * 设置媒体列表并重置到第一张、收起态。
     *
     * @param newItems 图片列表；空 path 会被过滤
     */
    fun setItems(newItems: List<PhotoStackItem>) {
        cancelAnimations()
        items.clear()
        items.addAll(newItems.filter { it.path.isNotBlank() })
        currentIndex = 0
        scrubProgress = 0f
        scrubDirection = 0
        expanded = false
        rebuildUi()
    }

    /**
     * 展开为竖排。
     *
     * @param animated 是否播放高度 / 透明度过渡
     */
    fun expand(animated: Boolean = true) {
        if (expanded || items.isEmpty()) {
            return
        }
        if (!canStack()) {
            // 不足堆叠阈值：直接竖排，无堆叠过渡
            expanded = true
            showExpandedUi(false)
            updateToggle()
            listener?.onExpandChanged(true)
            return
        }
        expanded = true
        showExpandedUi(animated)
        updateToggle()
        listener?.onExpandChanged(true)
    }

    /**
     * 收起为堆叠。
     *
     * @param animated 是否播放过渡
     */
    fun collapse(animated: Boolean = true) {
        if (!expanded) {
            return
        }
        expanded = false
        showStackedUi(animated)
        updateToggle()
        listener?.onExpandChanged(false)
    }

    /** 在展开与收起之间切换 */
    fun toggleExpand(animated: Boolean = true) {
        if (expanded) collapse(animated) else expand(animated)
    }

    /** 是否满足堆叠条件（数量 ≥ [MIN_STACK_COUNT]） */
    private fun canStack(): Boolean = items.size >= MIN_STACK_COUNT

    /** [configure] 后统一刷新壳布局、样式、卡片与按钮 */
    private fun applyAppearance() {
        applyShellLayout()
        applyToggleStyle()
        applyCardMetrics()
        applyAllCardShapes()
        applyRestStackLayout()
        updateToggle()
        requestLayout()
    }

    /**
     * 按 [PhotoStackToggleGravity] 重建 [shell] 子视图顺序与边距。
     *
     * START / END 的垂直对齐由 [applyToggleVerticalAlign] 按收起/展开态计算，
     * 此处只固定水平边距与子 View 顺序。
     */
    private fun applyShellLayout() {
        shell.removeAllViews()
        val gravity = appearance.toggleGravity
        val horizontal = gravity == PhotoStackToggleGravity.START ||
            gravity == PhotoStackToggleGravity.END
        shell.orientation = if (horizontal) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        val toggleLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        val margin = appearance.toggleMarginPx
        when (gravity) {
            PhotoStackToggleGravity.START -> {
                // 垂直位置交给 applyToggleVerticalAlign（TOP + topMargin）
                toggleLp.gravity = Gravity.TOP
                toggleLp.marginEnd = margin
            }
            PhotoStackToggleGravity.END -> {
                toggleLp.gravity = Gravity.TOP
                toggleLp.marginStart = margin
            }
            PhotoStackToggleGravity.TOP -> {
                toggleLp.gravity = Gravity.CENTER_HORIZONTAL
                toggleLp.bottomMargin = margin
            }
            PhotoStackToggleGravity.BOTTOM -> {
                toggleLp.gravity = Gravity.CENTER_HORIZONTAL
                toggleLp.topMargin = margin
            }
        }
        val mediaLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        // START/TOP：按钮在前；END/BOTTOM：媒体在前
        when (gravity) {
            PhotoStackToggleGravity.START, PhotoStackToggleGravity.TOP -> {
                shell.addView(toggleView, toggleLp)
                shell.addView(mediaHost, mediaLp)
            }
            PhotoStackToggleGravity.END, PhotoStackToggleGravity.BOTTOM -> {
                shell.addView(mediaHost, mediaLp)
                shell.addView(toggleView, toggleLp)
            }
        }
        applyToggleVerticalAlign()
    }

    /**
     * START / END：收起态相对堆叠卡垂直居中；展开态相对第一张图垂直居中。
     *
     * 避免展开后按钮落在整列中部，必须滚很远才能点「收起」。
     */
    private fun applyToggleVerticalAlign() {
        val gravity = appearance.toggleGravity
        if (gravity != PhotoStackToggleGravity.START && gravity != PhotoStackToggleGravity.END) {
            return
        }
        val lp = toggleView.layoutParams as? LinearLayout.LayoutParams ?: return
        lp.gravity = Gravity.TOP
        val firstMediaH = resolveFirstMediaHeightPx()
        val toggleH = measureToggleHeightPx()
        // 按钮中心与第一张（或堆叠卡）中心对齐
        lp.topMargin = ((firstMediaH - toggleH) / 2).coerceAtLeast(0)
        toggleView.layoutParams = lp
    }

    /**
     * 对齐参考高度：展开态取第一张图高度，收起态取堆叠卡片高度。
     */
    private fun resolveFirstMediaHeightPx(): Int {
        if (expanded || !canStack()) {
            val first = expandContainer.getChildAt(0)
            if (first != null) {
                if (first.height > 0) {
                    return first.height
                }
                val specW = MeasureSpec.makeMeasureSpec(
                    appearance.expandMaxWidthPx.coerceAtLeast(appearance.cardWidthPx),
                    MeasureSpec.AT_MOST,
                )
                val specH = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
                first.measure(specW, specH)
                if (first.measuredHeight > 0) {
                    return first.measuredHeight
                }
            }
            // 有原图比例时估算第一张高度
            val firstItem = items.firstOrNull()
            if (firstItem != null && firstItem.width > 0 && firstItem.height > 0) {
                return (appearance.expandMaxWidthPx * firstItem.height.toFloat() / firstItem.width)
                    .toInt()
                    .coerceAtLeast(1)
            }
        }
        return appearance.cardHeightPx.coerceAtLeast(1)
    }

    /** 测量展开按钮高度，用于与首图垂直居中计算 */
    private fun measureToggleHeightPx(): Int {
        if (toggleView.height > 0) {
            return toggleView.height
        }
        val spec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        toggleView.measure(spec, spec)
        return toggleView.measuredHeight.coerceAtLeast(1)
    }

    /** 将外观中的文字 / 颜色 / 圆角应用到 [toggleView] */
    private fun applyToggleStyle() {
        toggleView.setTextColor(appearance.toggleTextColor)
        toggleView.setTextSize(TypedValue.COMPLEX_UNIT_PX, appearance.toggleTextSizePx)
        toggleView.setPadding(
            appearance.togglePaddingHorizontalPx,
            appearance.togglePaddingVerticalPx,
            appearance.togglePaddingHorizontalPx,
            appearance.togglePaddingVerticalPx,
        )
        CornerShapeHelper.apply(
            toggleView,
            appearance.toggleCornerRadiusPx,
            appearance.toggleBackgroundColor,
        )
    }

    /** 按卡片宽高与探边量更新舞台与各卡 LayoutParams */
    private fun applyCardMetrics() {
        // 舞台宽度需容纳两侧探边，避免裁切
        val stageW = appearance.cardWidthPx + (appearance.peekPx * 4).toInt()
        stackStage.layoutParams = LayoutParams(stageW, appearance.cardHeightPx)
        for (card in stackCards) {
            val lp = card.layoutParams as? LayoutParams ?: continue
            lp.width = appearance.cardWidthPx
            lp.height = appearance.cardHeightPx
            card.layoutParams = lp
        }
        applyAllCardShapes()
    }

    /** 对堆叠池与展开容器内所有 ShapeableImageView 应用圆角 */
    private fun applyAllCardShapes() {
        for (card in stackCards) {
            applyCardShape(card)
        }
        for (i in 0 until expandContainer.childCount) {
            val child = expandContainer.getChildAt(i)
            if (child is ShapeableImageView) {
                applyCardShape(child)
            }
        }
    }

    /**
     * 应用 [ShapeAppearanceModel] 与填充底色。
     *
     * @param imageView 目标卡片
     */
    private fun applyCardShape(imageView: ShapeableImageView) {
        imageView.shapeAppearanceModel = CornerShapeHelper.shapeModel(
            appearance.resolvedLeftTopRadius(),
            appearance.resolvedRightTopRadius(),
            appearance.resolvedRightBottomRadius(),
            appearance.resolvedLeftBottomRadius(),
        )
        CornerShapeHelper.apply(
            imageView,
            appearance.resolvedLeftTopRadius(),
            appearance.resolvedRightTopRadius(),
            appearance.resolvedRightBottomRadius(),
            appearance.resolvedLeftBottomRadius(),
            true,
            appearance.cardFillColor,
            false,
            0f,
            0,
        )
    }

    /** 按可见性规则与展开状态刷新按钮文案 / 显隐，并校正左右侧垂直对齐 */
    private fun updateToggle() {
        val show = appearance.toggleVisible && canStack() && items.isNotEmpty()
        toggleView.isVisible = show
        if (show) {
            toggleView.text = appearance.resolveToggleText(expanded, items.size)
        }
        // 文案变化会影响按钮高度，需重新对齐
        applyToggleVerticalAlign()
        // 展开容器尚未完成 layout 时，下一帧再算一次首图高度
        post { applyToggleVerticalAlign() }
    }

    /** 根据 [items] / [expanded] / 是否可堆叠重建 UI */
    private fun rebuildUi() {
        if (items.isEmpty()) {
            stackStage.isVisible = false
            expandContainer.isVisible = false
            expandContainer.removeAllViews()
            toggleView.isVisible = false
            requestLayout()
            return
        }
        if (expanded || !canStack()) {
            showExpandedUi(false)
        } else {
            showStackedUi(false)
        }
        updateToggle()
    }

    /**
     * 显示堆叠态。
     *
     * @param animated 若当前正显示展开容器，则做收起过渡
     */
    private fun showStackedUi(animated: Boolean) {
        expandAnimator?.cancel()
        if (!canStack()) {
            // 不可堆叠：始终竖排
            stackStage.isVisible = false
            bindExpandViews()
            expandContainer.isVisible = true
            expandContainer.alpha = 1f
            layoutParamsHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
            requestLayout()
            return
        }
        bindStackCards()
        applyRestStackLayout()
        stackStage.isVisible = true
        stackStage.alpha = 1f

        if (!animated || !expandContainer.isVisible) {
            expandContainer.isVisible = false
            expandContainer.removeAllViews()
            layoutParamsHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
            requestLayout()
            return
        }

        // 从竖排高度插值到堆叠高度
        val startH = height.takeIf { it > 0 } ?: expandContainer.height
        val endH = appearance.cardHeightPx
        expandContainer.isVisible = true
        expandAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = EXPAND_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val p = anim.animatedValue as Float
                expandContainer.alpha = 1f - p
                stackStage.alpha = p
                layoutParamsHeight((startH + (endH - startH) * p).toInt().coerceAtLeast(1))
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    expandContainer.isVisible = false
                    expandContainer.removeAllViews()
                    expandContainer.alpha = 1f
                    stackStage.alpha = 1f
                    layoutParamsHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
                    requestLayout()
                }
            })
            start()
        }
    }

    /**
     * 显示展开竖排。
     *
     * @param animated 是否从堆叠高度过渡到竖排高度
     */
    private fun showExpandedUi(animated: Boolean) {
        expandAnimator?.cancel()
        bindExpandViews()
        expandContainer.alpha = if (animated) 0f else 1f
        expandContainer.isVisible = true

        if (!canStack()) {
            stackStage.isVisible = false
            expandContainer.alpha = 1f
            layoutParamsHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
            requestLayout()
            return
        }

        if (!animated) {
            stackStage.isVisible = false
            expandContainer.alpha = 1f
            layoutParamsHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
            requestLayout()
            return
        }

        stackStage.isVisible = true
        stackStage.alpha = 1f
        // 先测量竖排目标高度，再做高度动画，避免下方内容硬跳
        expandContainer.measure(
            MeasureSpec.makeMeasureSpec(appearance.expandMaxWidthPx, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )
        val startH = height.takeIf { it > 0 } ?: appearance.cardHeightPx
        val endH = expandContainer.measuredHeight.coerceAtLeast(1)
        expandAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = EXPAND_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val p = anim.animatedValue as Float
                stackStage.alpha = 1f - p
                expandContainer.alpha = p
                layoutParamsHeight((startH + (endH - startH) * p).toInt().coerceAtLeast(1))
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    stackStage.isVisible = false
                    stackStage.alpha = 1f
                    expandContainer.alpha = 1f
                    layoutParamsHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
                    requestLayout()
                }
            })
            start()
        }
    }

    /**
     * 临时改写自身 LayoutParams.height，供展开收起动画驱动。
     *
     * @param h 目标高度；动画结束后应回到 WRAP_CONTENT
     */
    private fun layoutParamsHeight(h: Int) {
        val lp = layoutParams ?: return
        lp.height = h
        layoutParams = lp
    }

    /** 按 [currentIndex] 绑定可见层图片与点击 */
    private fun bindStackCards() {
        for (card in stackCards) {
            card.isVisible = false
            card.translationX = 0f
            card.translationY = 0f
            card.rotation = 0f
            card.scaleX = 1f
            card.scaleY = 1f
            card.alpha = 1f
        }
        if (items.isEmpty()) {
            return
        }
        val slots = resolveStackSlots(currentIndex)
        for (i in slots.indices) {
            val slot = slots[i]
            val card = stackCards[i]
            card.isVisible = true
            card.tag = slot.index
            loadInto(card, items[slot.index].path)
            card.setOnClickListener {
                if (scrubbing || settleAnimator?.isRunning == true) {
                    return@setOnClickListener
                }
                val idx = card.tag as? Int ?: return@setOnClickListener
                // 仅顶卡响应点击，避免误点探边层
                if (idx == currentIndex) {
                    listener?.onItemClick(idx, items[idx])
                }
            }
        }
        for (i in slots.indices) {
            stackCards[i].elevation = slots[i].elevation
        }
    }

    /**
     * 堆叠可见槽位描述。
     *
     * @property index 对应 [items] 下标
     * @property side `-1` 左探边 / `0` 顶卡 / `1` 右探边
     * @property depth `0` 顶层，越大越靠后
     * @property elevation 绘制层级
     */
    private data class StackSlot(
        val index: Int,
        val side: Int,
        val depth: Int,
        val elevation: Float,
    )

    /**
     * 解析当前可见最多三层：顶卡 + 左右探边；边界时探边配额集中到另一侧。
     *
     * @param topIndex 顶卡下标
     */
    private fun resolveStackSlots(topIndex: Int): List<StackSlot> {
        val result = ArrayList<StackSlot>(VISIBLE_LAYERS)
        result.add(StackSlot(topIndex, 0, 0, 3f))
        val hasPrev = topIndex > 0
        val hasNext = topIndex < items.size - 1
        when {
            hasPrev && hasNext -> {
                result.add(StackSlot(topIndex - 1, -1, 1, 2f))
                result.add(StackSlot(topIndex + 1, 1, 1, 1f))
            }
            hasNext -> {
                // 首张：右侧两层探边
                result.add(StackSlot(topIndex + 1, 1, 1, 2f))
                if (topIndex + 2 < items.size) {
                    result.add(StackSlot(topIndex + 2, 1, 2, 1f))
                }
            }
            hasPrev -> {
                // 末张：左侧两层探边
                result.add(StackSlot(topIndex - 1, -1, 1, 2f))
                if (topIndex - 2 >= 0) {
                    result.add(StackSlot(topIndex - 2, -1, 2, 1f))
                }
            }
        }
        return result
    }

    /** 将各卡摆到静止堆叠姿态（无 scrub） */
    private fun applyRestStackLayout() {
        if (!canStack() || items.isEmpty()) {
            return
        }
        val slots = resolveStackSlots(currentIndex)
        for (i in stackCards.indices) {
            val card = stackCards[i]
            if (i >= slots.size) {
                card.isVisible = false
                continue
            }
            val slot = slots[i]
            card.isVisible = true
            applySlotTransform(card, slot, 0f, 0)
        }
    }

    /**
     * 对单卡应用静止或 scrub 变换。
     *
     * @param card 目标视图
     * @param slot 槽位信息
     * @param progress scrub 进度 0..1；静止传 0
     * @param direction scrub 方向；静止传 0
     */
    private fun applySlotTransform(
        card: ShapeableImageView,
        slot: StackSlot,
        progress: Float,
        direction: Int,
    ) {
        val p = progress.coerceIn(0f, 1f)
        val peekPx = appearance.peekPx
        val peekStepPx = appearance.peekStepPx
        if (direction == 0 || p == 0f || slot.side != 0) {
            // 静止摆位：探边卡按 depth 偏移 / 缩小 / 微旋
            val depth = slot.depth
            val side = slot.side
            val peek = if (side == 0) 0f else side * (peekPx + (depth - 1).coerceAtLeast(0) * peekStepPx)
            val scale = 1f - depth * SCALE_STEP
            val rot = side * depth * ROT_STEP_DEG
            card.translationX = peek
            card.translationY = 0f
            card.scaleX = scale
            card.scaleY = scale
            card.rotation = rot
            card.alpha = if (depth >= 2) 0.85f else 1f
            card.elevation = slot.elevation
            return
        }

        // 顶卡 scrub：前半峰形滑出，后半缩小落入对侧探边
        val peak = appearance.cardWidthPx * 0.5f
        val peakProgress = 0.45f
        val tx = if (p <= peakProgress) {
            direction * (-1) * peak * (p / peakProgress)
        } else {
            val t = (p - peakProgress) / (1f - peakProgress)
            val out = direction * (-1) * peak
            val landX = if (direction > 0) -peekPx else peekPx
            out + (landX - out) * t
        }
        val scale = if (p <= peakProgress) {
            1f
        } else {
            val t = (p - peakProgress) / (1f - peakProgress)
            1f - SCALE_STEP * t
        }
        val rot = if (p <= peakProgress) {
            0f
        } else {
            val t = (p - peakProgress) / (1f - peakProgress)
            (if (direction > 0) -ROT_STEP_DEG else ROT_STEP_DEG) * t
        }
        card.elevation = if (p > peakProgress) 1.5f else 3f
        card.translationX = tx
        card.translationY = 0f
        card.scaleX = scale
        card.scaleY = scale
        card.rotation = rot
        card.alpha = 1f
        applyIncomingTransform(p, direction)
    }

    /**
     * scrub 后半程：下一张从探边升顶，对侧探边略收拢。
     *
     * @param progress 总 scrub 进度
     * @param direction 翻页方向
     */
    private fun applyIncomingTransform(progress: Float, direction: Int) {
        val peakProgress = 0.45f
        val peekPx = appearance.peekPx
        val peekStepPx = appearance.peekStepPx
        if (progress <= peakProgress) {
            // 前半程探边卡保持静止
            val slots = resolveStackSlots(currentIndex)
            for (i in slots.indices) {
                if (slots[i].side == 0) continue
                applySlotTransform(stackCards[i], slots[i], 0f, 0)
            }
            return
        }
        val t = ((progress - peakProgress) / (1f - peakProgress)).coerceIn(0f, 1f)
        val nextIndex = if (direction > 0) currentIndex + 1 else currentIndex - 1
        if (nextIndex !in items.indices) {
            return
        }
        val slots = resolveStackSlots(currentIndex)
        for (i in slots.indices) {
            val slot = slots[i]
            if (slot.index == nextIndex) {
                // 升顶卡：从探边姿态插值到顶卡
                val startPeek = slot.side * (peekPx + (slot.depth - 1).coerceAtLeast(0) * peekStepPx)
                val startScale = 1f - slot.depth * SCALE_STEP
                val startRot = slot.side * slot.depth * ROT_STEP_DEG
                val card = stackCards[i]
                card.translationX = startPeek * (1f - t)
                card.scaleX = startScale + (1f - startScale) * t
                card.scaleY = card.scaleX
                card.rotation = startRot * (1f - t)
                card.alpha = 0.55f + 0.45f * t
                card.elevation = 2f + t
            } else if (slot.side != 0) {
                // 对侧探边略微收拢，模拟被新顶卡遮挡
                val card = stackCards[i]
                val startPeek = slot.side * (peekPx + (slot.depth - 1).coerceAtLeast(0) * peekStepPx)
                card.translationX = startPeek * (1f - 0.35f * t)
                card.alpha = 1f - 0.45f * t
            }
        }
    }

    /**
     * 按当前 scrub 进度刷新一帧。
     *
     * @param progress 0..1
     * @param direction 翻页方向
     */
    private fun applyScrubFrame(progress: Float, direction: Int) {
        if (!canStack()) return
        val slots = resolveStackSlots(currentIndex)
        for (i in slots.indices) {
            val slot = slots[i]
            val card = stackCards[i]
            if (slot.side == 0) {
                applySlotTransform(card, slot, progress, direction)
            }
        }
        if (progress > 0f && direction != 0) {
            applyIncomingTransform(progress, direction)
        } else {
            applyRestStackLayout()
        }
    }

    /** 重建展开竖排子视图（按原图比例或默认卡片尺寸） */
    private fun bindExpandViews() {
        expandContainer.removeAllViews()
        for ((index, item) in items.withIndex()) {
            val iv = createCardImageView()
            val w: Int
            val h: Int
            if (item.width > 0 && item.height > 0) {
                w = appearance.expandMaxWidthPx
                h = (appearance.expandMaxWidthPx * item.height.toFloat() / item.width)
                    .toInt()
                    .coerceAtLeast(1)
            } else {
                w = appearance.cardWidthPx
                h = appearance.cardHeightPx
            }
            val lp = LinearLayout.LayoutParams(w, h)
            if (index > 0) {
                lp.topMargin = appearance.expandGapPx
            }
            expandContainer.addView(iv, lp)
            loadInto(iv, item.path)
            val captured = index
            iv.setOnClickListener {
                listener?.onItemClick(captured, items[captured])
            }
        }
    }

    /** 创建带圆角的 ShapeableImageView 卡片 */
    private fun createCardImageView(): ShapeableImageView {
        return ShapeableImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            adjustViewBounds = false
            applyCardShape(this)
        }
    }

    /**
     * 用 Glide 加载图片到卡片。
     *
     * @param imageView 目标
     * @param path 本地路径 / Uri 字符串 / URL
     */
    private fun loadInto(imageView: ShapeableImageView, path: String) {
        val model: Any = if (path.startsWith("content://") || path.startsWith("file://") ||
            path.startsWith("http://") || path.startsWith("https://")
        ) {
            Uri.parse(path)
        } else {
            path
        }
        val options = RequestOptions().centerCrop().apply {
            appearance.placeholder?.let { placeholder(it) }
            appearance.error?.let { error(it) }
        }
        Glide.with(imageView)
            .load(model)
            .apply(options)
            .into(imageView)
    }

    /** 取消翻页结算与展开收起动画 */
    private fun cancelAnimations() {
        settleAnimator?.cancel()
        settleAnimator = null
        expandAnimator?.cancel()
        expandAnimator = null
    }

    /**
     * 判断触点是否落在展开按钮上，避免横滑手势抢走按钮点击。
     *
     * @param ev 原始触摸事件（相对本 View）
     */
    private fun isTouchOnToggle(ev: MotionEvent): Boolean {
        if (!toggleView.isVisible) {
            return false
        }
        val loc = IntArray(2)
        toggleView.getLocationOnScreen(loc)
        val evLoc = IntArray(2)
        getLocationOnScreen(evLoc)
        val sx = evLoc[0] + ev.x
        val sy = evLoc[1] + ev.y
        return sx >= loc[0] && sx < loc[0] + toggleView.width &&
            sy >= loc[1] && sy < loc[1] + toggleView.height
    }

    /**
     * 仅在堆叠态且横向主导时拦截，把纵滑交给外层 ScrollView；
     * 落在展开按钮上时不拦截。
     */
    @SuppressLint("ClickableViewAccessibility")
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (isTouchOnToggle(ev)) {
            return false
        }
        if (expanded || !canStack() || items.size <= 1) {
            return false
        }
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancelSettleOnly()
                pointerId = ev.getPointerId(0)
                downX = ev.x
                downY = ev.y
                lastX = downX
                lastMoveTime = ev.eventTime
                velocityTrackerX = 0f
                scrubProgress = 0f
                scrubDirection = 0
                scrubbing = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.x - downX
                val dy = ev.y - downY
                // 横向位移超过 touchSlop 且大于纵向时接管
                if (abs(dx) > touchSlop && abs(dx) > abs(dy)) {
                    scrubbing = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }
        }
        return false
    }

    /**
     * 堆叠态横向 scrub：跟手擦洗翻页进度，松手结算或回弹。
     */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isTouchOnToggle(event)) {
            return false
        }
        if (expanded || !canStack()) {
            return super.onTouchEvent(event)
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancelSettleOnly()
                pointerId = event.getPointerId(0)
                downX = event.x
                downY = event.y
                lastX = downX
                lastMoveTime = event.eventTime
                velocityTrackerX = 0f
                scrubProgress = 0f
                scrubDirection = 0
                scrubbing = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(pointerId)
                if (index < 0) return true
                val x = event.getX(index)
                val dx = x - downX
                val dy = event.getY(index) - downY
                if (!scrubbing) {
                    if (abs(dx) > touchSlop && abs(dx) > abs(dy)) {
                        scrubbing = true
                        parent?.requestDisallowInterceptTouchEvent(true)
                    } else {
                        return true
                    }
                }
                // 瞬时速度指数平滑，降低单帧抖动误触发快甩
                val dt = (event.eventTime - lastMoveTime).coerceAtLeast(1)
                val instantV = (x - lastX) / dt
                velocityTrackerX = velocityTrackerX * 0.3f + instantV * 0.7f
                lastX = x
                lastMoveTime = event.eventTime

                // dir: +1 左滑看下一张；-1 右滑看上一张
                val dir = if (dx < 0) 1 else -1
                val atStart = currentIndex == 0
                val atEnd = currentIndex == items.size - 1
                val blocked = (dir > 0 && atEnd) || (dir < 0 && atStart)
                val travel = abs(dx)
                val denom = width.takeIf { it > 0 }?.toFloat() ?: (appearance.cardWidthPx * 2f)
                var p = (travel / (denom * 0.55f)).coerceIn(0f, 1f)
                if (blocked) {
                    // 边界弹性：限制进度并轻微带动下层
                    p = min(p, EDGE_RUBBER_PX / (denom * 0.55f))
                    scrubDirection = dir
                    scrubProgress = p
                    applyEdgeRubber(p, dir)
                } else {
                    scrubDirection = dir
                    scrubProgress = p
                    applyScrubFrame(p, dir)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (!scrubbing) {
                    scrubbing = false
                    // 未形成横滑：交还点击给子 View
                    return false
                }
                val dir = scrubDirection
                val p = scrubProgress
                val fling = abs(velocityTrackerX) >= FLING_VELOCITY_PX_MS &&
                    ((dir > 0 && velocityTrackerX < 0) || (dir < 0 && velocityTrackerX > 0))
                val atStart = currentIndex == 0
                val atEnd = currentIndex == items.size - 1
                val blocked = (dir > 0 && atEnd) || (dir < 0 && atStart)
                // 过半或快甩则翻页，否则回弹
                val shouldTurn = !blocked && (p >= 0.5f || (fling && p > 0.05f))
                scrubbing = false
                settleScrub(shouldTurn, dir, p)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /** 仅取消翻页结算动画（不影响展开动画） */
    private fun cancelSettleOnly() {
        settleAnimator?.cancel()
        settleAnimator = null
    }

    /**
     * 首 / 末张继续外滑时的弹性预览：顶卡微移微旋，下层略联动。
     *
     * @param progress 被限制后的小进度
     * @param direction 尝试翻页的方向
     */
    private fun applyEdgeRubber(progress: Float, direction: Int) {
        val peekPx = appearance.peekPx
        val peekStepPx = appearance.peekStepPx
        val slots = resolveStackSlots(currentIndex)
        for (i in slots.indices) {
            val slot = slots[i]
            val card = stackCards[i]
            val basePeek = if (slot.side == 0) {
                0f
            } else {
                slot.side * (peekPx + (slot.depth - 1).coerceAtLeast(0) * peekStepPx)
            }
            val drag = direction * (-1) * EDGE_RUBBER_PX * progress
            card.translationX = basePeek + drag * (if (slot.side == 0) 1f else 0.35f)
            card.rotation = if (slot.side == 0) {
                direction * (-1) * ROT_STEP_DEG * 0.4f * progress
            } else {
                slot.side * slot.depth * ROT_STEP_DEG
            }
            card.scaleX = 1f - slot.depth * SCALE_STEP
            card.scaleY = card.scaleX
        }
    }

    /**
     * 松手后将 scrub 动画到完成翻页（progress→1）或回弹（progress→0）。
     *
     * @param turn 是否确认翻页
     * @param direction 翻页方向
     * @param fromProgress 松手时的进度
     */
    private fun settleScrub(turn: Boolean, direction: Int, fromProgress: Float) {
        settleAnimator?.cancel()
        val start = fromProgress
        val end = if (turn) 1f else 0f
        settleAnimator = ValueAnimator.ofFloat(start, end).apply {
            duration = (SETTLE_DURATION_MS * abs(end - start)).toLong()
                .coerceIn(80L, SETTLE_DURATION_MS)
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                applyScrubFrame(anim.animatedValue as Float, direction)
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (turn && direction != 0) {
                        val next = currentIndex + direction
                        if (next in items.indices) {
                            currentIndex = next
                            listener?.onPageChanged(currentIndex)
                        }
                    }
                    scrubProgress = 0f
                    scrubDirection = 0
                    // 结算后重新绑定，保证与静止态数学一致、无跳变
                    bindStackCards()
                    applyRestStackLayout()
                }
            })
            start()
        }
    }

    /** 控件离窗时释放动画，避免泄漏与回调打到已销毁视图 */
    override fun onDetachedFromWindow() {
        cancelAnimations()
        super.onDetachedFromWindow()
    }
}
