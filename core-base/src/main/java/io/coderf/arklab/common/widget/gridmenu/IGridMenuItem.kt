package io.coderf.arklab.common.widget.gridmenu

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes

/**
 * 网格菜单项展示契约，便于业务模型映射到 [GridMenuBean]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/31 12:00
 */
interface IGridMenuItem {
    /** 稳定标识，供 Diff 判断是否为同一项；`0` 表示未指定。 */
    val id: Int

    /** 本地图标资源；无网络地址时使用。 */
    @get:DrawableRes
    val icon: Int

    /** 网络图标地址；非空时优先于 [icon]。 */
    val iconUrl: String?

    /** 菜单标题。 */
    val title: String

    /** 标题颜色；空则回落到控件默认值。 */
    @get:ColorInt
    val labelColor: Int?

    /** 标题字号（px）；空则回落到控件默认值。 */
    val labelSize: Float?

    /** 图标宽度（px）；空则回落到控件默认值。 */
    val iconWidth: Float?

    /** 图标高度（px）；空则回落到控件默认值。 */
    val iconHeight: Float?

    /** 图标与标题间距（px）；空则回落到控件默认值。 */
    val iconTextMargin: Float?

    /** 单色图标着色；空则保持原图。 */
    @get:ColorInt
    val iconTint: Int?

    /** 是否置灰展示。 */
    val isGray: Boolean?

    /** 数字角标；`null` 或 `<=0` 时不显示数字。文字角标优先。 */
    val badgeNumber: Int?

    /** 文字角标，如 `NEW`；非空时覆盖数字角标。 */
    val badgeText: String?
}
