package io.coderf.arklab.common.widget.gridmenu

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.text.TextUtils
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import io.coderf.arklab.common.bean.GridMenuBean
import io.coderf.arklab.common.databinding.AdapterGridMenuItemBinding
import io.coderf.arklab.common.utils.theme.ThemeAttrs
import io.coderf.arklab.common.widget.feedback.BadgeConfig
import io.coderf.arklab.common.widget.feedback.BadgeHandle
import io.coderf.arklab.common.widget.feedback.BadgeHelper
import io.coderf.arklab.core.utils.DensityUtil

/**
 * 单页网格菜单 Adapter。负责图标、标题、置灰、角标与点击回调。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/31 12:00
 */
@SuppressLint("UnsafeOptInUsageError")
internal class GridMenuAdapter(
    /** 所属菜单控件，用于读取默认样式与点击回调。 */
    private val gridMenuView: GridMenuView,
    /** 当前页在完整菜单中的起始下标，用于把页内位置映射回全局 position。 */
    private val pageStartIndex: Int,
) : RecyclerView.Adapter<GridMenuAdapter.MenuViewHolder>() {

    /** 当前页菜单数据。 */
    private val items = mutableListOf<GridMenuBean>()

    /**
     * 刷新当前页数据。
     *
     * @param data 当前页菜单项
     */
    fun submit(data: List<GridMenuBean>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MenuViewHolder {
        val binding = AdapterGridMenuItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MenuViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MenuViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    override fun onViewRecycled(holder: MenuViewHolder) {
        holder.detachBadge()
        super.onViewRecycled(holder)
    }

    /**
     * 菜单项 ViewHolder。
     *
     * @param binding item 布局绑定
     */
    inner class MenuViewHolder(
        private val binding: AdapterGridMenuItemBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        /** 当前挂在图标上的角标句柄；复用或回收时需 detach。 */
        private var badgeHandle: BadgeHandle? = null

        init {
            (itemView as? ViewGroup)?.clipChildren = false
            (itemView as? ViewGroup)?.clipToPadding = false
            itemView.setOnClickListener { view ->
                val pos = bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = items.getOrNull(pos) ?: return@setOnClickListener
                gridMenuView.onMenuClickListener?.onMenuClick(view, item, pageStartIndex + pos)
            }
            itemView.setOnLongClickListener { view ->
                val pos = bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnLongClickListener false
                val item = items.getOrNull(pos) ?: return@setOnLongClickListener false
                val listener = gridMenuView.onMenuClickListener ?: return@setOnLongClickListener false
                listener.onMenuLongClick(view, item, pageStartIndex + pos)
                true
            }
        }

        /**
         * 绑定菜单项展示。
         *
         * @param item 菜单数据
         * @param pagePosition 页内下标
         */
        fun bind(item: GridMenuBean, pagePosition: Int) {
            bindIcon(item)
            bindLabel(item)
            bindBadge(item)
            itemView.contentDescription = buildContentDescription(item)
            gridMenuView.itemDecorator?.decorate(itemView, item, pagePosition)
        }

        /** 移除角标，避免 RecyclerView 复用串号。 */
        fun detachBadge() {
            badgeHandle?.detach()
            badgeHandle = null
        }

        private fun bindIcon(item: GridMenuBean) {
            val iconView = binding.imageMenuIcon
            val iconLayoutParams = iconView.layoutParams as ConstraintLayout.LayoutParams
            iconLayoutParams.width = item.iconWidth?.toInt()
                ?: gridMenuView.defaultIconWidth
                ?: DensityUtil.dp2px(itemView.context, 27f)
            iconLayoutParams.height = item.iconHeight?.toInt()
                ?: gridMenuView.defaultIconHeight
                ?: DensityUtil.dp2px(itemView.context, 27f)
            iconView.layoutParams = iconLayoutParams

            val iconUrl = item.iconUrl
            if (!iconUrl.isNullOrBlank()) {
                val request = Glide.with(iconView).load(iconUrl)
                if (item.icon != 0) {
                    request.placeholder(item.icon).error(item.icon)
                }
                request.into(iconView)
            } else if (item.icon != 0) {
                Glide.with(iconView).clear(iconView)
                iconView.setImageResource(item.icon)
            } else {
                Glide.with(iconView).clear(iconView)
                iconView.setImageDrawable(null)
            }

            val tint = item.iconTint
            iconView.imageTintList = if (tint != null) ColorStateList.valueOf(tint) else null

            if (item.isGray == true) {
                val matrix = ColorMatrix()
                matrix.setSaturation(0f)
                iconView.colorFilter = ColorMatrixColorFilter(matrix)
                iconView.alpha = 0.6f
            } else {
                iconView.clearColorFilter()
                iconView.alpha = 1f
            }
        }

        private fun bindLabel(item: GridMenuBean) {
            val labelView = binding.tvWorkMenuName
            labelView.text = item.title
            labelView.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                item.labelSize
                    ?: gridMenuView.defaultLabelTextSize
                    ?: DensityUtil.sp2px(itemView.context, 14f).toFloat()
            )
            val defaultColor = gridMenuView.defaultLabelTextColor
                ?: ThemeAttrs.onSurface(itemView.context)
            val grayColor = ThemeAttrs.onSurfaceVariant(itemView.context)
            labelView.setTextColor(
                when {
                    item.labelColor != null -> item.labelColor!!
                    item.isGray == true -> grayColor
                    else -> defaultColor
                }
            )
            val textLayoutParams = labelView.layoutParams as ConstraintLayout.LayoutParams
            textLayoutParams.topMargin = item.iconTextMargin?.toInt()
                ?: gridMenuView.defaultLabelIconMargin
                ?: DensityUtil.dp2px(itemView.context, 10f)
            labelView.layoutParams = textLayoutParams

            val lines = gridMenuView.labelLines
            if (lines == 1) {
                labelView.maxLines = 1
                labelView.ellipsize = TextUtils.TruncateAt.END
            } else if (lines < Int.MAX_VALUE) {
                labelView.maxLines = lines
                labelView.ellipsize = TextUtils.TruncateAt.END
            } else {
                labelView.maxLines = Int.MAX_VALUE
                labelView.ellipsize = null
            }
        }

        private fun bindBadge(item: GridMenuBean) {
            detachBadge()
            val badgeText = item.badgeText
            val badgeNumber = item.badgeNumber ?: 0
            val config = BadgeConfig.builder().maxNumber(99).build()
            badgeHandle = when {
                !badgeText.isNullOrBlank() -> BadgeHelper.attachText(
                    binding.imageMenuIcon,
                    badgeText,
                    config
                )
                badgeNumber > 0 -> BadgeHelper.attach(
                    binding.imageMenuIcon,
                    badgeNumber,
                    config
                )
                else -> null
            }
        }

        private fun buildContentDescription(item: GridMenuBean): String {
            val badgeText = item.badgeText
            val badgeNumber = item.badgeNumber ?: 0
            return when {
                !badgeText.isNullOrBlank() -> "${item.title}，$badgeText"
                badgeNumber > 0 -> "${item.title}，$badgeNumber"
                else -> item.title
            }
        }
    }
}
