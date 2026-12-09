package io.coderf.arklab.core.autosize.util

import android.os.Parcel
import android.os.Parcelable
import android.util.DisplayMetrics

/**
 * [DisplayMetrics] 计算结果封装。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/11 16:42
 */
data class DisplayMetricsInfo(
    var density: Float = 0f,
    var densityDpi: Int = 0,
    var scaledDensity: Float = 0f,
    var xdpi: Float = 0f,
    var screenWidthDp: Int = 0,
    var screenHeightDp: Int = 0,
) : Parcelable {

    constructor(
        density: Float,
        densityDpi: Int,
        scaledDensity: Float,
        xdpi: Float,
    ) : this(density, densityDpi, scaledDensity, xdpi, 0, 0)

    private constructor(parcel: Parcel) : this(
        density = parcel.readFloat(),
        densityDpi = parcel.readInt(),
        scaledDensity = parcel.readFloat(),
        xdpi = parcel.readFloat(),
        screenWidthDp = parcel.readInt(),
        screenHeightDp = parcel.readInt(),
    )

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeFloat(density)
        dest.writeInt(densityDpi)
        dest.writeFloat(scaledDensity)
        dest.writeFloat(xdpi)
        dest.writeInt(screenWidthDp)
        dest.writeInt(screenHeightDp)
    }

    companion object CREATOR : Parcelable.Creator<DisplayMetricsInfo> {
        override fun createFromParcel(source: Parcel): DisplayMetricsInfo =
            DisplayMetricsInfo(source)

        override fun newArray(size: Int): Array<DisplayMetricsInfo?> = arrayOfNulls(size)
    }
}
