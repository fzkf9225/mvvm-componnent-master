package io.coderf.arklab.common.bean

import android.os.Parcel
import android.os.Parcelable
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.databinding.BaseObservable
import io.coderf.arklab.common.widget.gridmenu.IGridMenuItem

/**
 * 分页网格菜单数据模型。
 *
 * 自定义菜单项可实现 [IGridMenuItem] 后映射为本类。图标优先使用 [iconUrl]，否则使用 [icon]。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2024/11/22 0:00
 * @updated 2026/12/31 12:00
 */
open class GridMenuBean : BaseObservable, Parcelable, IGridMenuItem {
    /** 稳定标识，供 Diff 判断是否为同一项；`0` 表示未指定。 */
    override var id: Int = 0

    /** 本地图标资源。 */
    @DrawableRes
    override var icon: Int = 0

    /** 网络图标地址；非空时优先于 [icon]。 */
    override var iconUrl: String? = null

    /** 菜单标题。 */
    override var title: String = ""

    /** 描述文案，点击跳转等业务可自行使用。 */
    var describe: String?

    /**
     * 目标页面类名，可通过
     * `intent.setComponent(ComponentName(context, className))` 跳转。
     */
    var componentName: String?

    /** 图标宽度（px）；空则回落到控件默认值。 */
    override var iconWidth: Float? = null

    /** 图标高度（px）；空则回落到控件默认值。 */
    override var iconHeight: Float? = null

    /** 图标与标题间距（px）；空则回落到控件默认值。 */
    override var iconTextMargin: Float? = null

    /** 标题颜色；空则回落到控件默认值。 */
    @ColorInt
    override var labelColor: Int? = null

    /** 标题字号（px）；空则回落到控件默认值。 */
    override var labelSize: Float? = null

    /** 单色图标着色；空则保持原图。 */
    @ColorInt
    override var iconTint: Int? = null

    /** 是否置灰展示。 */
    override var isGray: Boolean? = false

    /** 数字角标；`null` 或 `<=0` 时不显示数字。 */
    override var badgeNumber: Int? = null

    /** 文字角标；非空时覆盖数字角标。 */
    override var badgeText: String? = null

    /**
     * @param id 稳定标识
     * @param icon 本地图标资源
     * @param title 标题
     * @param describe 描述
     * @param componentName 目标页面类名
     * @param iconWidth 图标宽度（px）
     * @param iconHeight 图标高度（px）
     * @param iconTextMargin 图标与标题间距（px）
     * @param labelColor 标题颜色
     * @param labelSize 标题字号（px）
     */
    constructor(
        id: Int,
        @DrawableRes icon: Int,
        title: String,
        describe: String,
        componentName: String?,
        iconWidth: Float? = null,
        iconHeight: Float? = null,
        iconTextMargin: Float? = null,
        @ColorInt labelColor: Int? = null,
        labelSize: Float? = null
    ) {
        this.id = id
        this.icon = icon
        this.title = title
        this.describe = describe
        this.componentName = componentName
        this.iconWidth = iconWidth
        this.iconHeight = iconHeight
        this.iconTextMargin = iconTextMargin
        this.labelColor = labelColor
        this.labelSize = labelSize
    }

    constructor(
        id: Int,
        @DrawableRes icon: Int,
        title: String,
        describe: String,
        componentName: String?
    ) : this(id, icon, title, describe, componentName, null, null, null, null, null)

    constructor(
        id: Int,
        @DrawableRes icon: Int,
        title: String,
        componentName: String?
    ) : this(id, icon, title, "", componentName, null, null, null, null, null)

    /**
     * 从 Parcel 还原菜单项，字段顺序需与 [writeToParcel] 保持一致。
     *
     * @param parcel 序列化数据
     */
    constructor(parcel: Parcel) : this(
        id = parcel.readInt(),
        icon = parcel.readInt(),
        title = parcel.readString() ?: "",
        describe = parcel.readString() ?: "",
        componentName = parcel.readString(),
        iconWidth = parcel.readValue(Float::class.java.classLoader) as? Float,
        iconHeight = parcel.readValue(Float::class.java.classLoader) as? Float,
        iconTextMargin = parcel.readValue(Float::class.java.classLoader) as? Float,
        labelColor = parcel.readValue(Int::class.java.classLoader) as? Int,
        labelSize = parcel.readValue(Float::class.java.classLoader) as? Float
    ) {
        isGray = parcel.readValue(Boolean::class.java.classLoader) as? Boolean
        iconUrl = parcel.readString()
        iconTint = parcel.readValue(Int::class.java.classLoader) as? Int
        badgeNumber = parcel.readValue(Int::class.java.classLoader) as? Int
        badgeText = parcel.readString()
    }

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeInt(id)
        parcel.writeInt(icon)
        parcel.writeString(title)
        parcel.writeString(describe)
        parcel.writeString(componentName)
        parcel.writeValue(iconWidth)
        parcel.writeValue(iconHeight)
        parcel.writeValue(iconTextMargin)
        parcel.writeValue(labelColor)
        parcel.writeValue(labelSize)
        parcel.writeValue(isGray)
        parcel.writeString(iconUrl)
        parcel.writeValue(iconTint)
        parcel.writeValue(badgeNumber)
        parcel.writeString(badgeText)
    }

    override fun describeContents(): Int {
        return 0
    }

    /**
     * Diff / 分页使用的稳定键。
     *
     * `id != 0` 时用 id；否则回落到图标、标题、跳转类名与网络地址的组合，避免全部 `id=0` 被当成同一项。
     *
     * @return 稳定标识字符串
     */
    fun stableKey(): String {
        return if (id != 0) {
            "id:$id"
        } else {
            "k:$icon|$title|$componentName|$iconUrl"
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as GridMenuBean

        if (id != other.id) return false
        if (icon != other.icon) return false
        if (iconUrl != other.iconUrl) return false
        if (title != other.title) return false
        if (describe != other.describe) return false
        if (componentName != other.componentName) return false
        if (iconWidth != other.iconWidth) return false
        if (iconHeight != other.iconHeight) return false
        if (iconTextMargin != other.iconTextMargin) return false
        if (labelColor != other.labelColor) return false
        if (labelSize != other.labelSize) return false
        if (iconTint != other.iconTint) return false
        if (isGray != other.isGray) return false
        if (badgeNumber != other.badgeNumber) return false
        if (badgeText != other.badgeText) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + icon
        result = 31 * result + (iconUrl?.hashCode() ?: 0)
        result = 31 * result + title.hashCode()
        result = 31 * result + (describe?.hashCode() ?: 0)
        result = 31 * result + (componentName?.hashCode() ?: 0)
        result = 31 * result + (iconWidth?.hashCode() ?: 0)
        result = 31 * result + (iconHeight?.hashCode() ?: 0)
        result = 31 * result + (iconTextMargin?.hashCode() ?: 0)
        result = 31 * result + (labelColor ?: 0)
        result = 31 * result + (labelSize?.hashCode() ?: 0)
        result = 31 * result + (iconTint ?: 0)
        result = 31 * result + (isGray?.hashCode() ?: 0)
        result = 31 * result + (badgeNumber ?: 0)
        result = 31 * result + (badgeText?.hashCode() ?: 0)
        return result
    }

    override fun toString(): String {
        return "GridMenuBean(id=$id, icon=$icon, iconUrl=$iconUrl, title='$title', describe='$describe', " +
                "componentName=$componentName, iconWidth=$iconWidth, iconHeight=$iconHeight, " +
                "iconTextMargin=$iconTextMargin, labelColor=$labelColor, labelSize=$labelSize, " +
                "iconTint=$iconTint, isGray=$isGray, badgeNumber=$badgeNumber, badgeText=$badgeText)"
    }

    companion object CREATOR : Parcelable.Creator<GridMenuBean> {
        override fun createFromParcel(parcel: Parcel): GridMenuBean {
            return GridMenuBean(parcel)
        }

        override fun newArray(size: Int): Array<GridMenuBean?> {
            return arrayOfNulls(size)
        }
    }
}
