package io.coderf.arklab.core.autosize.external

import android.app.Activity
import io.coderf.arklab.core.autosize.AutoSizeConfig

/**
 * 管理三方库适配信息。通过 [AutoSizeConfig.getExternalAdaptManager] 获取，勿自行 new。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/10 14:40
 */
@Suppress("TYPE_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
class ExternalAdaptManager {
    private var mCancelAdaptList: MutableList<String>? = null
    private var mExternalAdaptInfos: MutableMap<String, ExternalAdaptInfo>? = null
    private var isRun: Boolean = false

    /**
     * 将不需要适配的 [Activity]/Fragment 加入取消列表。
     */
    @Synchronized
    fun addCancelAdaptOfActivity(targetClass: Class<*>?): ExternalAdaptManager {
        requireNotNull(targetClass) { "targetClass == null" }
        if (!isRun) {
            isRun = true
        }
        if (mCancelAdaptList == null) {
            mCancelAdaptList = ArrayList()
        }
        mCancelAdaptList?.add(targetClass.canonicalName.orEmpty())
        return this
    }

    /**
     * 为三方库页面提供自定义适配参数。
     */
    @Synchronized
    fun addExternalAdaptInfoOfActivity(
        targetClass: Class<*>?,
        info: ExternalAdaptInfo?,
    ): ExternalAdaptManager {
        requireNotNull(targetClass) { "targetClass == null" }
        requireNotNull(info) { "info == null" }
        if (!isRun) {
            isRun = true
        }
        if (mExternalAdaptInfos == null) {
            mExternalAdaptInfos = HashMap(16)
        }
        mExternalAdaptInfos?.put(targetClass.canonicalName.orEmpty(), info)
        return this
    }

    @Synchronized
    fun isCancelAdapt(targetClass: Class<*>?): Boolean {
        requireNotNull(targetClass) { "targetClass == null" }
        val list = mCancelAdaptList ?: return false
        return list.contains(targetClass.canonicalName)
    }

    @Synchronized
    fun getExternalAdaptInfoOfActivity(targetClass: Class<*>?): ExternalAdaptInfo? {
        requireNotNull(targetClass) { "targetClass == null" }
        val map = mExternalAdaptInfos ?: return null
        return map[targetClass.canonicalName]
    }

    fun isRun(): Boolean = isRun

    fun setRun(run: Boolean): ExternalAdaptManager {
        isRun = run
        return this
    }
}
