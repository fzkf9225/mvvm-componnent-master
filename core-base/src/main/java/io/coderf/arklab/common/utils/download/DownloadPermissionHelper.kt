package io.coderf.arklab.common.utils.download

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import io.coderf.arklab.common.base.BaseException
import io.coderf.arklab.common.utils.log.LogUtil
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.functions.Consumer
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.function.Supplier
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 下载/更新模块的存储权限辅助。
 *
 * Android 10（API 29）及以下写入外部存储需要 [Manifest.permission.WRITE_EXTERNAL_STORAGE]，
 * Android 11+ 使用应用专属目录无需此权限。
 *
 * 真正弹窗仅发生在 API ≤29。申请使用 [ComponentActivity.getActivityResultRegistry]
 * 无 Lifecycle 注册，可在点击下载等 RESUMED 时机按需发起。
 *
 * Java：`hasStoragePermission` / `requestPermission` / `deferWithStoragePermission`
 * 协程：`awaitStoragePermission`
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @updated 2026/12/2
 */
object DownloadPermissionHelper {

    private const val TAG = "DownloadPermissionHelper"
    private const val REGISTRY_KEY_PREFIX = "arklab_download_storage_"
    private val requestSeq = AtomicInteger()

    /**
     * 是否已具备写入存储所需权限。
     * API 30+ 始终返回 `true`（使用应用专属目录）。
     */
    @JvmStatic
    fun hasStoragePermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return true
        }
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * 包装 Observable：无权限时挂起任务，授权后自动订阅 [supplier] 提供的下载流。
     */
    @JvmStatic
    fun <T : Any> deferWithStoragePermission(
        activity: Activity,
        supplier: Supplier<Observable<T>>,
    ): Observable<T> {
        return Observable.defer {
            if (hasStoragePermission(activity)) {
                supplier.get()
            } else {
                Observable.create { emitter ->
                    requestPermission(
                        activity,
                        {
                            val disposable = supplier.get()
                                .subscribe(emitter::onNext, emitter::onError, emitter::onComplete)
                            emitter.setDisposable(disposable)
                        },
                        Consumer(emitter::onError),
                    )
                }
            }
        }
    }

    /**
     * 申请存储权限并在授权后执行 [onGranted]。
     * 已有权限时同步执行 [onGranted]，不弹窗。
     *
     * @param onDenied 用户拒绝授权时的回调
     */
    @JvmStatic
    fun requestPermission(
        activity: Activity,
        onGranted: Runnable,
        onDenied: Consumer<Throwable>,
    ) {
        if (hasStoragePermission(activity)) {
            onGranted.run()
            return
        }
        val componentActivity = activity as? ComponentActivity
        if (componentActivity == null) {
            LogUtil.loggerE(TAG, "Activity 非 ComponentActivity，无法申请存储权限")
            notifyDenied(onDenied)
            return
        }

        val launcherRef = AtomicReference<ActivityResultLauncher<Array<String>>>()
        val key = REGISTRY_KEY_PREFIX + requestSeq.incrementAndGet()
        val launcher = componentActivity.activityResultRegistry.register(
            key,
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { result ->
            launcherRef.getAndSet(null)?.let { registered ->
                try {
                    registered.unregister()
                } catch (_: Exception) {
                }
            }
            val granted = result.isNotEmpty() && result.values.all { it }
            if (granted) {
                onGranted.run()
            } else {
                notifyDenied(onDenied)
            }
        }
        launcherRef.set(launcher)
        launcher.launch(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE))
    }

    /**
     * 已有权限立即返回；否则弹窗并挂起，授权后继续，拒绝则抛
     * [BaseException.ErrorType.DOWNLOAD_NOT_PERMISSION]。
     */
    @JvmStatic
    suspend fun awaitStoragePermission(activity: Activity) {
        if (hasStoragePermission(activity)) {
            return
        }
        suspendCancellableCoroutine { cont ->
            requestPermission(
                activity,
                {
                    if (cont.isActive) {
                        cont.resume(Unit)
                    }
                },
                Consumer { error ->
                    if (cont.isActive) {
                        cont.resumeWithException(
                            error ?: BaseException(BaseException.ErrorType.DOWNLOAD_NOT_PERMISSION)
                        )
                    }
                },
            )
        }
    }

    private fun notifyDenied(onDenied: Consumer<Throwable>) {
        try {
            onDenied.accept(BaseException(BaseException.ErrorType.DOWNLOAD_NOT_PERMISSION))
        } catch (_: Throwable) {
        }
    }
}
