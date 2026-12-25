package io.coderf.arklab.demo.module

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.fragment.app.Fragment
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityComponent
import dagger.hilt.android.components.FragmentComponent
import io.coderf.arklab.base.gateway.ActivityMediaGateway
import io.coderf.arklab.base.gateway.FragmentMediaGateway
import io.coderf.arklab.base.gateway.MediaGateway
import io.coderf.arklab.demo.media.MediaHelperGateway
import io.coderf.arklab.media.MediaHelper
import io.coderf.arklab.media.module.ActivityMediaHelper
import io.coderf.arklab.media.module.FragmentMediaHelper

/**
 * Demo 组装层绑定 [MediaGateway]；业务模块只依赖 :base。
 *
 * Activity / Fragment 分限定符注入，与 [ActivityMediaHelper] / [FragmentMediaHelper] 对齐：
 * - Dialog / Preview 的窗口仍用 ComponentActivity
 * - Activity Result 与 MediaResult 观察跟对应 LifecycleOwner
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/7 Activity / Fragment 双作用域
 */
@Module
@InstallIn(ActivityComponent::class)
object ActivityMediaGatewayModule {

    @Provides
    @ActivityMediaGateway
    fun provideActivityMediaGateway(
        activity: Activity,
        @ActivityMediaHelper mediaHelper: MediaHelper,
    ): MediaGateway {
        val host = activity as? ComponentActivity
            ?: throw IllegalArgumentException(
                "ActivityMediaGateway requires ComponentActivity, but was ${activity.javaClass.name}",
            )
        return MediaHelperGateway(
            host = host,
            mediaHelper = mediaHelper,
            lifecycleOwner = host,
        )
    }
}

@Module
@InstallIn(FragmentComponent::class)
object FragmentMediaGatewayModule {

    @Provides
    @FragmentMediaGateway
    fun provideFragmentMediaGateway(
        fragment: Fragment,
        @FragmentMediaHelper mediaHelper: MediaHelper,
    ): MediaGateway {
        val host = fragment.requireActivity() as? ComponentActivity
            ?: throw IllegalArgumentException(
                "FragmentMediaGateway requires Fragment hosted by ComponentActivity, " +
                    "but was ${fragment.requireActivity().javaClass.name}",
            )
        return MediaHelperGateway(
            host = host,
            mediaHelper = mediaHelper,
            lifecycleOwner = fragment,
        )
    }
}
