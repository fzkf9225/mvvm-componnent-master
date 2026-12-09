package io.coderf.arklab.core.autosize.strategy

import android.app.Activity
import android.content.res.Resources
import io.coderf.arklab.core.autosize.AutoSizeConfig
import io.coderf.arklab.core.autosize.CancelAdapt
import io.coderf.arklab.core.autosize.CustomAdapt
import io.coderf.arklab.core.autosize.OnAdaptListener
import java.util.concurrent.ConcurrentHashMap

/**
 * 包装策略：刷新屏幕尺寸、适配前后回调、按签名跳过重复 apply。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/10/30 15:07
 */
class WrapperAutoAdaptStrategy(
    private val mAutoAdaptStrategy: AutoAdaptStrategy?,
) : AutoAdaptStrategy {

    private val lastSignatures = ConcurrentHashMap<Int, Long>()

    override fun applyAdapt(target: Any?, activity: Activity?) {
        if (activity != null) {
            AutoSizeConfig.getInstance().refreshScreenSize(activity)
        }
        val listener: OnAdaptListener? = AutoSizeConfig.getInstance().getOnAdaptListener()
        if (target != null && activity != null) {
            listener?.onAdaptBefore(target, activity)
        }

        if (target != null && activity != null && shouldSkip(target, activity)) {
            if (target != null && activity != null) {
                listener?.onAdaptAfter(target, activity)
            }
            return
        }

        mAutoAdaptStrategy?.applyAdapt(target, activity)

        if (target != null && activity != null) {
            lastSignatures[System.identityHashCode(activity)] = buildSignature(target, activity)
            listener?.onAdaptAfter(target, activity)
        }
    }

    private fun shouldSkip(target: Any, activity: Activity): Boolean {
        val key = System.identityHashCode(activity)
        val previous = lastSignatures[key] ?: return false
        return previous == buildSignature(target, activity)
    }

    private fun buildSignature(target: Any, activity: Activity): Long {
        val config = AutoSizeConfig.getInstance()
        var sizeInDp = 0f
        var baseOnWidth = config.isBaseOnWidth()
        when (target) {
            is CancelAdapt -> {
                // 取消适配用固定哨兵，避免与正常适配签名碰撞
                return (
                    config.getMetricsGeneration().toLong() shl 32
                    ) xor 0xCAFEL
            }
            is CustomAdapt -> {
                sizeInDp = target.getSizeInDp()
                baseOnWidth = target.isBaseOnWidth()
            }
            else -> {
                sizeInDp = if (config.isBaseOnWidth()) {
                    config.getDesignWidthInDp().toFloat()
                } else {
                    config.getDesignHeightInDp().toFloat()
                }
            }
        }
        val fontScale = try {
            Resources.getSystem().configuration.fontScale
        } catch (_: Exception) {
            1f
        }
        val orientation = activity.resources.configuration.orientation
        var hash = config.getMetricsGeneration().toLong()
        hash = hash * 31 + config.getScreenWidth()
        hash = hash * 31 + config.getScreenHeight()
        hash = hash * 31 + orientation
        hash = hash * 31 + java.lang.Float.floatToIntBits(fontScale)
        hash = hash * 31 + java.lang.Float.floatToIntBits(sizeInDp)
        hash = hash * 31 + if (baseOnWidth) 1 else 0
        hash = hash * 31 + if (config.isUseDeviceSize()) 1 else 0
        hash = hash * 31 + (target.javaClass.name.hashCode().toLong() and 0xffffffffL)
        return hash
    }
}
