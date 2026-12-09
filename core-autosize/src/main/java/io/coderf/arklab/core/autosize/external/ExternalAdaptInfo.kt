package io.coderf.arklab.core.autosize.external

import android.app.Activity
import android.os.Parcel
import android.os.Parcelable

/**
 * 外部三方库适配参数。默认会对项目内所有模块（含三方 [Activity]）适配，
 * 若三方库设计图尺寸与项目不一致，用本类提供参数。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/9 18:19
 */
class ExternalAdaptInfo : Parcelable {
    private var isBaseOnWidth: Boolean = false
    private var sizeInDp: Float = 0f

    constructor(isBaseOnWidth: Boolean) {
        this.isBaseOnWidth = isBaseOnWidth
    }

    constructor(isBaseOnWidth: Boolean, sizeInDp: Float) {
        this.isBaseOnWidth = isBaseOnWidth
        this.sizeInDp = sizeInDp
    }

    private constructor(parcel: Parcel) {
        isBaseOnWidth = parcel.readByte().toInt() != 0
        sizeInDp = parcel.readFloat()
    }

    fun isBaseOnWidth(): Boolean = isBaseOnWidth

    fun setBaseOnWidth(baseOnWidth: Boolean) {
        isBaseOnWidth = baseOnWidth
    }

    fun getSizeInDp(): Float = sizeInDp

    fun setSizeInDp(sizeInDp: Float) {
        this.sizeInDp = sizeInDp
    }

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeByte(if (isBaseOnWidth) 1 else 0)
        dest.writeFloat(sizeInDp)
    }

    override fun toString(): String {
        return "ExternalAdaptInfo{isBaseOnWidth=$isBaseOnWidth, sizeInDp=$sizeInDp}"
    }

    companion object CREATOR : Parcelable.Creator<ExternalAdaptInfo> {
        override fun createFromParcel(source: Parcel): ExternalAdaptInfo =
            ExternalAdaptInfo(source)

        override fun newArray(size: Int): Array<ExternalAdaptInfo?> = arrayOfNulls(size)
    }
}
