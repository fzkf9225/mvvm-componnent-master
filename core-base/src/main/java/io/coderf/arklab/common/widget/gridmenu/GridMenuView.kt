package io.coderf.arklab.common.widget.gridmenu

import android.content.Context
import android.content.res.TypedArray
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.size
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.imageview.ShapeableImageView
import io.coderf.arklab.common.R
import io.coderf.arklab.common.bean.GridMenuBean
import io.coderf.arklab.common.utils.common.DrawableUtil
import io.coderf.arklab.common.utils.theme.ThemeAttrs
import io.coderf.arklab.common.widget.customview.CornerConstraintLayout
import io.coderf.arklab.common.widget.recyclerview.FullyGridLayoutManager
import io.coderf.arklab.common.widget.recyclerview.GridSpacingItemDecoration
import io.coderf.arklab.core.utils.DensityUtil

/**
 * 分页网格菜单。
 *
 * 使用 [ViewPager2] + 页内 [RecyclerView] 展示 [GridMenuBean]，不再依赖 Fragment。
 * 圆角 / 描边继承 [CornerConstraintLayout]。角标走 Material [io.coderf.arklab.common.widget.feedback.BadgeHelper]。
 * 长按编辑、拖拽排序作为后续可选项，当前仅保留点击与长按回调。
 *
 * 典型用法：
 * ```
 * gridMenuView.onMenuClickListener = listener
 * gridMenuView.initData(menuList)
 * ```
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2024/11/22
 * @updated 2026/12/31 12:00
 */
open class GridMenuView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CornerConstraintLayout(context, attrs, defStyleAttr) {

    /** 指示器高度；空则包裹内容。 */
    protected var dotHeight: Int? = null

    /** 指示器与底部距离。 */
    protected var dotBottomMargin = 0

    /** 指示器左侧边距。 */
    protected var dotLeftMargin: Int = 0

    /** 指示器右侧边距。 */
    protected var dotRightMargin: Int = 0

    /** 指示器圆点间距。 */
    protected var dotPadding: Int = 0

    /** 每行显示个数。 */
    var columnCount = 4
        private set

    /** 每页行数，用于分页。 */
    var rowCount = 2
        private set

    /** ViewPager 顶部间距。 */
    protected var pagerTopMargin = 0

    /** 标题最大行数。 */
    var labelLines = Int.MAX_VALUE

    /** 是否按内容自适应高度。 */
    protected var isWrap = true

    /** 网格内容左内边距。 */
    var contentPaddingStart = 0

    /** 网格内容右内边距。 */
    var contentPaddingEnd = 0

    /** 指示器与 ViewPager 的间距。 */
    protected var indicatorSpacing = 0

    /** 列间距。 */
    var columnMargin = 0

    /** 行间距；未单独配置时与 [columnMargin] 相同。 */
    var rowMargin: Int? = null

    /** 是否显示分页指示器。 */
    var showIndicator = true

    /** 控件级默认图标宽度。 */
    var defaultIconWidth: Int? = null

    /** 控件级默认图标高度。 */
    var defaultIconHeight: Int? = null

    /** 控件级默认标题颜色。 */
    var defaultLabelTextColor: Int? = null

    /** 控件级默认标题字号（px）。 */
    var defaultLabelTextSize: Float? = null

    /** 控件级默认图标与标题间距。 */
    var defaultLabelIconMargin: Int? = null

    /** 选中圆点默认样式，跟随主题主色。 */
    protected val defaultDrawableResCurrent: Drawable by lazy {
        DrawableUtil.createCircleDrawable(
            ThemeAttrs.primary(context),
            DensityUtil.dp2px(context, 5f)
        )
    }

    /** 未选中圆点默认样式，跟随主题 outline。 */
    protected val defaultDrawableResNormal: Drawable by lazy {
        DrawableUtil.createCircleDrawable(
            ThemeAttrs.outline(context),
            DensityUtil.dp2px(context, 5f)
        )
    }

    /** 选中圆点样式；空则使用 [defaultDrawableResCurrent]。 */
    var drawableResCurrent: Drawable? = null

    /** 未选中圆点样式；空则使用 [defaultDrawableResNormal]。 */
    var drawableResNormal: Drawable? = null

    /** 菜单点击 / 长按回调。 */
    var onMenuClickListener: OnMenuClickListener? = null

    /** 默认 item 绑定完成后的装饰回调。 */
    var itemDecorator: GridMenuItemDecorator? = null

    private var pageCallbackRegistered = false

    /** 按页切分后的菜单数据。 */
    private var pages: List<List<GridMenuBean>> = emptyList()

    private val menuViewPager by lazy {
        ViewPager2(context).apply {
            id = generateViewId()
            clipChildren = false
            clipToPadding = false
        }
    }

    private val dotsLayout by lazy {
        LinearLayout(context).apply {
            id = generateViewId()
            setVerticalGravity(Gravity.CENTER)
            setHorizontalGravity(Gravity.CENTER)
            orientation = LinearLayout.HORIZONTAL
        }
    }

    private var pagerAdapter: GridMenuPagerAdapter? = null

    /** 上一次指示器选中位置。 */
    protected var lastPos = 0

    private val onPageChangeCallback: ViewPager2.OnPageChangeCallback =
        object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                val pageSize = pagerAdapter?.itemCount ?: 0
                if (pageSize <= 0 || dotsLayout.childCount == 0) {
                    return
                }
                val realPos: Int = position % pageSize
                dotsLayout.getChildAt(realPos)?.background =
                    drawableResCurrent ?: defaultDrawableResCurrent
                if (lastPos >= 0 && lastPos < dotsLayout.size && lastPos != realPos) {
                    dotsLayout.getChildAt(lastPos)?.background =
                        drawableResNormal ?: defaultDrawableResNormal
                }
                lastPos = realPos
            }
        }

    init {
        clipChildren = false
        clipToPadding = false
        if (attrs == null) {
            setDefaultValues()
        } else {
            parseAttributes(context, attrs)
        }
        if (background == null) {
            setBgColorAndRadius(
                ThemeAttrs.surface(context),
                DensityUtil.dp2px(context, 16f).toFloat()
            )
        }
        removeAllViews()
        addView(menuViewPager, createPagerLayoutParams())
        addView(dotsLayout, createDotLayoutParams())
    }

    private fun setDefaultValues() {
        dotLeftMargin = DensityUtil.dp2px(context, 12f)
        dotRightMargin = DensityUtil.dp2px(context, 12f)
        dotBottomMargin = DensityUtil.dp2px(context, 12f)
        dotPadding = DensityUtil.dp2px(context, 4f)
        columnCount = 4
        rowCount = 2
        columnMargin = DensityUtil.dp2px(context, 8f)
        rowMargin = null
        pagerTopMargin = DensityUtil.dp2px(context, 18f)
        contentPaddingStart = DensityUtil.dp2px(context, 12f)
        contentPaddingEnd = DensityUtil.dp2px(context, 12f)
        indicatorSpacing = DensityUtil.dp2px(context, 12f)
        isWrap = true
        showIndicator = true
    }

    private fun parseAttributes(context: Context, attrs: AttributeSet) {
        val typedArray: TypedArray = context.obtainStyledAttributes(
            attrs,
            R.styleable.GridMenuView,
            0,
            0
        )
        try {
            dotHeight = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_dotHeight,
                0
            )
            if (dotHeight == 0) {
                dotHeight = null
            }
            isWrap = typedArray.getBoolean(R.styleable.GridMenuView_isWrap, true)
            showIndicator = typedArray.getBoolean(R.styleable.GridMenuView_showIndicator, true)
            labelLines = typedArray.getInt(R.styleable.GridMenuView_labelLines, Int.MAX_VALUE)
            dotBottomMargin = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_dotBottomMargin,
                DensityUtil.dp2px(context, 12f)
            )
            dotLeftMargin = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_dotLeftMargin,
                DensityUtil.dp2px(context, 12f)
            )
            dotRightMargin = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_dotRightMargin,
                DensityUtil.dp2px(context, 12f)
            )
            dotPadding = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_dotPadding,
                DensityUtil.dp2px(context, 4f)
            )
            columnCount = typedArray.getInt(R.styleable.GridMenuView_columnCount, 4).coerceAtLeast(1)
            rowCount = typedArray.getInt(R.styleable.GridMenuView_rowCount, 2).coerceAtLeast(1)
            pagerTopMargin = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_pagerTopMargin,
                DensityUtil.dp2px(context, 18f)
            )
            contentPaddingStart = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_contentPaddingStart,
                DensityUtil.dp2px(context, 12f)
            )
            contentPaddingEnd = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_contentPaddingEnd,
                DensityUtil.dp2px(context, 12f)
            )
            indicatorSpacing = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_indicatorSpacing,
                DensityUtil.dp2px(context, 12f)
            )
            columnMargin = typedArray.getDimensionPixelSize(
                R.styleable.GridMenuView_columnMargin,
                DensityUtil.dp2px(context, 8f)
            )
            if (typedArray.hasValue(R.styleable.GridMenuView_rowMargin)) {
                rowMargin = typedArray.getDimensionPixelSize(
                    R.styleable.GridMenuView_rowMargin,
                    columnMargin
                )
            }
            if (typedArray.hasValue(R.styleable.GridMenuView_iconWidth)) {
                defaultIconWidth = typedArray.getDimensionPixelSize(
                    R.styleable.GridMenuView_iconWidth,
                    0
                )
            }
            if (typedArray.hasValue(R.styleable.GridMenuView_iconHeight)) {
                defaultIconHeight = typedArray.getDimensionPixelSize(
                    R.styleable.GridMenuView_iconHeight,
                    0
                )
            }
            if (typedArray.hasValue(R.styleable.GridMenuView_labelTextColor)) {
                defaultLabelTextColor = typedArray.getColor(
                    R.styleable.GridMenuView_labelTextColor,
                    0
                )
            }
            if (typedArray.hasValue(R.styleable.GridMenuView_labelTextSize)) {
                defaultLabelTextSize = typedArray.getDimension(
                    R.styleable.GridMenuView_labelTextSize,
                    0f
                )
            }
            if (typedArray.hasValue(R.styleable.GridMenuView_labelIconMargin)) {
                defaultLabelIconMargin = typedArray.getDimensionPixelSize(
                    R.styleable.GridMenuView_labelIconMargin,
                    0
                )
            }
            if (typedArray.hasValue(R.styleable.GridMenuView_dotSelectedDrawable)) {
                drawableResCurrent = ContextCompat.getDrawable(
                    context,
                    typedArray.getResourceId(R.styleable.GridMenuView_dotSelectedDrawable, 0)
                )
            }
            if (typedArray.hasValue(R.styleable.GridMenuView_dotNormalDrawable)) {
                drawableResNormal = ContextCompat.getDrawable(
                    context,
                    typedArray.getResourceId(R.styleable.GridMenuView_dotNormalDrawable, 0)
                )
            }
        } finally {
            typedArray.recycle()
        }
    }

    /**
     * 设置菜单数据并刷新分页。
     *
     * 传入 `null` 或空列表时清空当前页和指示器。
     *
     * @param menuList 菜单数据
     */
    fun <T : GridMenuBean> initData(menuList: List<T>?) {
        val source = menuList.orEmpty()
        pages = if (source.isEmpty()) {
            emptyList()
        } else {
            source.chunked(pageSize())
        }
        bindIndicator(pages.size)
        if (pages.isEmpty()) {
            pagerAdapter = null
            menuViewPager.adapter = null
            menuViewPager.visibility = GONE
            updateWrapHeight(0)
            return
        }
        menuViewPager.visibility = VISIBLE
        pagerAdapter = GridMenuPagerAdapter(this, pages)
        menuViewPager.adapter = pagerAdapter
        menuViewPager.setCurrentItem(0, false)
        menuViewPager.isUserInputEnabled = pages.size > 1
        disablePagerChildClip()
        syncWrapHeight()
    }

    /**
     * 与 [initData] 相同，便于按属性语义调用。
     *
     * @param menuList 菜单数据
     */
    fun <T : GridMenuBean> setItems(menuList: List<T>?) {
        initData(menuList)
    }

    /** 每页容量：列数 × 行数。 */
    internal fun pageSize(): Int = (columnCount * rowCount).coerceAtLeast(1)

    /** @return 行间距；未配置时回落到列间距。 */
    fun getRowMarginOrDefault(): Int {
        return rowMargin ?: columnMargin
    }

    /**
     * 创建页内网格 RecyclerView。
     *
     * @return 已配置 LayoutManager、间距与内边距的网格列表
     */
    internal fun createPageRecyclerView(): RecyclerView {
        return RecyclerView(context).apply {
            layoutManager = object : FullyGridLayoutManager(context, columnCount) {
                override fun canScrollVertically(): Boolean = false
            }
            isNestedScrollingEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            clipChildren = false
            clipToPadding = false
            val columnGap = columnMargin
            val rowGap = getRowMarginOrDefault()
            addItemDecoration(GridSpacingItemDecoration.spacingOnly(columnGap, rowGap))
            setPadding(contentPaddingStart, 0, contentPaddingEnd, 0)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!pageCallbackRegistered) {
            menuViewPager.registerOnPageChangeCallback(onPageChangeCallback)
            pageCallbackRegistered = true
        }
        disablePagerChildClip()
    }

    override fun onDetachedFromWindow() {
        if (pageCallbackRegistered) {
            menuViewPager.unregisterOnPageChangeCallback(onPageChangeCallback)
            pageCallbackRegistered = false
        }
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w != oldw && pages.isNotEmpty()) {
            syncWrapHeight()
        }
    }

    private fun createPagerLayoutParams(): LayoutParams {
        return LayoutParams(
            0,
            if (isWrap) {
                LayoutParams.WRAP_CONTENT
            } else {
                0
            }
        ).apply {
            topToTop = LayoutParams.PARENT_ID
            startToStart = LayoutParams.PARENT_ID
            endToEnd = LayoutParams.PARENT_ID
            bottomToTop = dotsLayout.id
            if (!isWrap) {
                verticalWeight = 1f
            }
            topMargin = pagerTopMargin
        }
    }

    private fun createDotLayoutParams(): LayoutParams {
        return LayoutParams(
            LayoutParams.WRAP_CONTENT,
            dotHeight ?: LayoutParams.WRAP_CONTENT,
        ).apply {
            leftMargin = dotLeftMargin
            rightMargin = dotRightMargin
            bottomMargin = dotBottomMargin
            topToBottom = menuViewPager.id
            topMargin = indicatorSpacing
            endToEnd = LayoutParams.PARENT_ID
            startToStart = LayoutParams.PARENT_ID
            bottomToBottom = LayoutParams.PARENT_ID
        }
    }

    private fun bindIndicator(pageCount: Int) {
        dotsLayout.removeAllViews()
        dotsLayout.visibility = if (showIndicator && pageCount > 1) {
            VISIBLE
        } else {
            GONE
        }
        lastPos = 0
        if (pageCount <= 1) {
            return
        }
        for (i in 0 until pageCount) {
            val round = ShapeableImageView(context)
            round.background = if (i == 0) {
                drawableResCurrent ?: defaultDrawableResCurrent
            } else {
                drawableResNormal ?: defaultDrawableResNormal
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            if (i > 0) {
                params.leftMargin = dotPadding
            }
            dotsLayout.addView(round, params)
        }
    }

    private fun disablePagerChildClip() {
        val inner = menuViewPager.getChildAt(0) as? ViewGroup ?: return
        inner.clipChildren = false
        inner.clipToPadding = false
    }

    private fun syncWrapHeight() {
        if (!isWrap) {
            return
        }
        if (pages.isEmpty()) {
            updateWrapHeight(0)
            return
        }
        val contentWidth = width - paddingLeft - paddingRight
        if (contentWidth <= 0) {
            post { syncWrapHeight() }
            return
        }
        val pageHeight = measurePageHeight(pages.first(), contentWidth)
        updateWrapHeight(pageHeight)
    }

    private fun updateWrapHeight(pageHeight: Int) {
        if (!isWrap) {
            return
        }
        val params = menuViewPager.layoutParams ?: return
        if (params.height != pageHeight) {
            params.height = pageHeight
            menuViewPager.layoutParams = params
        }
    }

    private fun measurePageHeight(pageItems: List<GridMenuBean>, width: Int): Int {
        val recyclerView = createPageRecyclerView()
        val adapter = GridMenuAdapter(this, 0)
        recyclerView.adapter = adapter
        adapter.submit(pageItems)
        val widthSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
        val heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        recyclerView.measure(widthSpec, heightSpec)
        return recyclerView.measuredHeight
    }
}
