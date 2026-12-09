package io.coderf.arklab.core.autosize.strategy

import android.app.Activity
import io.coderf.arklab.core.autosize.AutoSize
import io.coderf.arklab.core.autosize.AutoSizeConfig
import io.coderf.arklab.core.autosize.CancelAdapt
import io.coderf.arklab.core.autosize.CustomAdapt
import io.coderf.arklab.core.autosize.external.ExternalAdaptInfo
import io.coderf.arklab.core.autosize.util.AutoSizeLog
import java.util.Locale

/**
 * 默认适配策略。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2018/8/9 15:57
 */
class DefaultAutoAdaptStrategy : AutoAdaptStrategy {
    override fun applyAdapt(target: Any?, activity: Activity?) {
        if (target == null || activity == null) {
            return
        }
        val external = AutoSizeConfig.getInstance().getExternalAdaptManager()
        if (external.isRun()) {
            if (external.isCancelAdapt(target.javaClass)) {
                AutoSizeLog.w(
                    String.format(
                        Locale.ENGLISH,
                        "%s canceled the adaptation!",
                        target.javaClass.name,
                    ),
                )
                AutoSize.cancelAdapt(activity)
                return
            }
            val info: ExternalAdaptInfo? =
                external.getExternalAdaptInfoOfActivity(target.javaClass)
            if (info != null) {
                AutoSizeLog.d(
                    String.format(
                        Locale.ENGLISH,
                        "%s used %s for adaptation!",
                        target.javaClass.name,
                        ExternalAdaptInfo::class.java.name,
                    ),
                )
                AutoSize.autoConvertDensityOfExternalAdaptInfo(activity, info)
                return
            }
        }

        if (target is CancelAdapt) {
            AutoSizeLog.w(
                String.format(
                    Locale.ENGLISH,
                    "%s canceled the adaptation!",
                    target.javaClass.name,
                ),
            )
            AutoSize.cancelAdapt(activity)
            return
        }

        if (target is CustomAdapt) {
            AutoSizeLog.d(
                String.format(
                    Locale.ENGLISH,
                    "%s implemented by %s!",
                    target.javaClass.name,
                    CustomAdapt::class.java.name,
                ),
            )
            AutoSize.autoConvertDensityOfCustomAdapt(activity, target)
        } else {
            AutoSizeLog.d(
                String.format(
                    Locale.ENGLISH,
                    "%s used the global configuration.",
                    target.javaClass.name,
                ),
            )
            AutoSize.autoConvertDensityOfGlobal(activity)
        }
    }
}
