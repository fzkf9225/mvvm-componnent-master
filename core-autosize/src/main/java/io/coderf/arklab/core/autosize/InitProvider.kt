package io.coderf.arklab.core.autosize

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.res.Configuration
import android.database.Cursor
import android.net.Uri
import android.util.DisplayMetrics
import io.coderf.arklab.core.autosize.util.AutoSizeUtils
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 通过声明 [ContentProvider] 自动完成初始化。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/19 11:55
 */
class InitProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        var application = context?.applicationContext
        if (application == null) {
            application = AutoSizeUtils.getApplicationByReflect()
        }
        AutoSizeConfig.getInstance()
            .setLog(false)
            .init(application as Application)
            .setUseDeviceSize(false)
            .setBaseOnWidth(!isPad(application))
        return true
    }

    /**
     * 平板判定：大屏 layout 或物理尺寸 ≥ 7 寸时按高度适配。
     */
    private fun isPad(context: Context): Boolean {
        return try {
            val largeLayout = (
                context.resources.configuration.screenLayout
                    and Configuration.SCREENLAYOUT_SIZE_MASK
                ) >= Configuration.SCREENLAYOUT_SIZE_LARGE
            val metrics: DisplayMetrics =
                context.applicationContext.resources.displayMetrics
            val x = (metrics.widthPixels / metrics.xdpi).toDouble().pow(2.0)
            val y = (metrics.heightPixels / metrics.ydpi).toDouble().pow(2.0)
            val screenInches = sqrt(x + y)
            largeLayout || screenInches >= 7.0
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
