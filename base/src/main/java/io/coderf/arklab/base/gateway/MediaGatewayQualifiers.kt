package io.coderf.arklab.base.gateway

import javax.inject.Qualifier

/**
 * Activity 作用域 [MediaGateway]（绑宿主 Activity 的 MediaHelper / Lifecycle）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 9:50
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ActivityMediaGateway

/**
 * Fragment 作用域 [MediaGateway]（绑 Fragment 的 MediaHelper / Lifecycle；
 * Dialog 仍用宿主 [androidx.activity.ComponentActivity]）。
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class FragmentMediaGateway
