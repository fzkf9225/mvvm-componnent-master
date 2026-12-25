package io.coderf.arklab.common.utils.download.update

import android.app.Activity
import android.widget.Toast
import io.coderf.arklab.common.base.BaseException
import io.coderf.arklab.common.utils.download.DownloadClient
import io.coderf.arklab.common.utils.download.DownloadPermissionHelper
import io.coderf.arklab.common.utils.download.core.config.DownloadConfig
import io.coderf.arklab.common.utils.download.update.UpdateConfig
import io.coderf.arklab.common.utils.download.update.ApkUpdateListener
import io.coderf.arklab.common.utils.download.util.DownloadNotificationUtil
import io.coderf.arklab.common.utils.download.util.DownloadUtil
import io.coderf.arklab.common.widget.dialog.UpdateMessageDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Random
import kotlin.concurrent.Volatile

/**
 * APK 版本更新管理器（单例，无 ViewModel 旁路）。
 *
 * - **静默更新**：[update] — 直接下载并调起安装
 * - **对话框更新**：[checkUpdateInfo] — 展示说明后由用户确认下载
 *
 * 下载委托 [DownloadClient.downloadAwait]；失败用 Toast / 通知栏自行交付，
 * 不走 [io.coderf.arklab.common.base.BaseViewModel.launchRequest]。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/16
 */
class UpdateManager private constructor() {

    private val supervisorJob = SupervisorJob()
    private val scope = CoroutineScope(supervisorJob + Dispatchers.Main.immediate)

    /** 当前协程栈正在下载的 URL 列表（供对话框防重复）。 */
    fun getDownloadingUrls(): List<String> =
        ArrayList(DownloadClient.getInstance().getDownloadingUrls())

    /**
     * 静默下载并安装 APK。
     *
     * @return 可 [Job.cancel] 的任务
     */
    fun update(config: DownloadConfig): Job {
        requireNotNull(config.context) { "DownloadConfig.context must not be null" }
        return executeUpdate(resolveUpdateDownloadConfig(config))
    }

    /** 显示框架内置更新说明对话框。 */
    fun checkUpdateInfo(config: UpdateConfig) {
        requireNotNull(config.context) { "UpdateConfig.context must not be null" }
        require(!config.fileUrl.isNullOrBlank()) { "UpdateConfig.fileUrl must not be blank" }
        UpdateMessageDialog(config.context)
            .setOnUpdateListener(ApkUpdateListener(config))
            .setCanCancel(config.isCancelEnable)
            .setUpdateMsgString(config.updateMessage)
            .setVersionName(config.currentVersionName)
            .builder()
            .show()
    }

    private fun executeUpdate(config: DownloadConfig): Job {
        val context = config.context
        return scope.launch {
            try {
                val file = DownloadClient.getInstance().downloadAwait(config)
                DownloadUtil.installApk(context.applicationContext, file)
            } catch (_: CancellationException) {
                // 主动取消：不弹失败通知
            } catch (e: Exception) {
                handleUpdateFailure(context, e)
            }
        }
    }

    private fun resolveUpdateDownloadConfig(config: DownloadConfig): DownloadConfig {
        if (!config.saveFileName.isNullOrBlank()) {
            return config
        }
        return DownloadConfig.Builder(config.context, config.fileUrl)
            .setSaveBasePath(config.saveBasePath)
            .setSaveFileName(UpdateConfig.DEFAULT_APK_FILE_NAME)
            .setVerifyRepeatDownload(config.isVerifyRepeatDownload)
            .setHeaders(config.headers)
            .setDownloadListener(config.downloadListener)
            .setShowToast(config.isShowToast)
            .setTimeoutsSec(
                config.connectTimeoutSec,
                config.readTimeoutSec,
                config.writeTimeoutSec
            )
            .build()
    }

    private fun handleUpdateFailure(context: Activity, throwable: Throwable) {
        val appCtx = context.applicationContext
        if (throwable is BaseException) {
            val code = throwable.errorCode
            if (BaseException.ErrorType.DOWNLOAD_URL_404.code == code
                || BaseException.ErrorType.DOWNLOADING_ERROR.code == code
                || BaseException.ErrorType.PERMISSION_DENIED.code == code
                || BaseException.ErrorType.DOWNLOAD_NOT_PERMISSION.code == code
                || BaseException.ErrorType.STORAGE_PERMISSION_DENIED.code == code
            ) {
                Toast.makeText(
                    appCtx,
                    throwable.errorMsg.orEmpty().ifBlank { "下载失败" },
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
        }
        val message = if (throwable is BaseException) {
            throwable.errorMsg
        } else {
            throwable.message
        }.orEmpty().ifBlank { "新版本下载失败" }
        DownloadNotificationUtil(appCtx)
            .sendNotificationFullScreen(Random().nextInt(), "新版本下载失败", message, null)
    }

    companion object {
        @Volatile
        private var instance: UpdateManager? = null

        @JvmStatic
        fun getInstance(): UpdateManager {
            return instance ?: synchronized(this) {
                instance ?: UpdateManager().also { instance = it }
            }
        }
    }
}
