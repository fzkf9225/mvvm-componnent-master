package io.coderf.arklab.common.utils.download.update;

import android.app.Activity;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import java.io.File;
import java.util.Map;

import io.coderf.arklab.common.api.Config;
import io.coderf.arklab.common.utils.download.DownloadClient;
import io.coderf.arklab.common.utils.download.DownloadPermissionHelper;
import io.coderf.arklab.common.utils.download.listener.DownloadListener;
import io.coderf.arklab.common.utils.download.update.UpdateManager;
import io.coderf.arklab.common.utils.download.core.config.DownloadConfig;
import io.coderf.arklab.common.utils.download.update.UpdateConfig;
import io.coderf.arklab.common.utils.download.util.DownloadUtil;
import io.coderf.arklab.common.widget.dialog.ConfirmDialog;
import io.coderf.arklab.common.widget.dialog.UpdateMessageDialog;
import io.coderf.arklab.core.utils.FileUtil;

/**
 * {@link UpdateMessageDialog}「立即更新」按钮的默认实现。
 * <p>
 * 流程：权限检查 → 本地 APK 缓存检测 → {@link UpdateManager#update(DownloadConfig)} → 安装。
 *
 * @see UpdateManager#checkUpdateInfo(UpdateConfig)
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2024/11/7
 * @updated 2026/12/16
 */
public class ApkUpdateListener implements UpdateMessageDialog.OnUpdateListener {

    private final Activity mContext;
    private final String apkUrl;
    private final String saveFileName;
    private final boolean verifyRepeatDownload;
    private final Map<String, String> headers;
    private final DownloadListener downloadListener;
    private final boolean showToast;

    /** 由 {@link UpdateConfig} 构建（推荐）。 */
    public ApkUpdateListener(UpdateConfig config) {
        this(
                config.getContext(),
                config.getFileUrl(),
                config.getSaveFileName(),
                config.isVerifyRepeatDownload(),
                config.getHeaders(),
                config.getDownloadListener(),
                config.isShowToast()
        );
    }

    public ApkUpdateListener(
            Activity context,
            String apkUrl,
            String saveFileName,
            boolean verifyRepeatDownload,
            Map<String, String> headers,
            DownloadListener downloadListener,
            boolean showToast
    ) {
        this.mContext = context;
        this.apkUrl = apkUrl;
        this.saveFileName = TextUtils.isEmpty(saveFileName)
                ? UpdateConfig.DEFAULT_APK_FILE_NAME : saveFileName;
        this.verifyRepeatDownload = verifyRepeatDownload;
        this.headers = headers;
        this.downloadListener = downloadListener;
        this.showToast = showToast;
    }

    @Override
    public void onUpdate(View v) {
        if (TextUtils.isEmpty(apkUrl)) {
            Toast.makeText(mContext, "下载地址错误", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!DownloadPermissionHelper.hasStoragePermission(mContext)) {
            DownloadPermissionHelper.requestPermission(mContext,
                    this::proceedUpdate,
                    throwable -> Toast.makeText(mContext, throwable.getMessage(), Toast.LENGTH_SHORT).show());
            return;
        }
        proceedUpdate();
    }

    private void proceedUpdate() {
        String saveBasePath = FileUtil.getDefaultDownloadDir(
                mContext.getApplicationContext(), Config.getInstance().getFolderName());
        File targetFile = new File(saveBasePath, saveFileName);
        if (targetFile.exists() && targetFile.isFile()) {
            new ConfirmDialog(mContext)
                    .setMessage("当前版本已在WIFI环境下自动下载，是否直接安装？")
                    .setPositiveText("直接安装")
                    .setNegativeText("重新下载")
                    .setOnPositiveClickListener(dialog -> DownloadUtil.installApk(mContext.getApplicationContext(), targetFile))
                    .setOnNegativeClickListener(dialog -> download())
                    .builder()
                    .show();
            return;
        }
        if (verifyRepeatDownload && DownloadClient.getInstance().isDownloading(apkUrl)) {
            Toast.makeText(mContext, "新版本正在下载中，请勿重复下载！", Toast.LENGTH_SHORT).show();
            return;
        }
        download();
    }

    private void download() {
        DownloadConfig config = new DownloadConfig.Builder(mContext, apkUrl)
                .setSaveFileName(saveFileName)
                .setVerifyRepeatDownload(verifyRepeatDownload)
                .setHeaders(headers)
                .setDownloadListener(downloadListener)
                .setShowToast(showToast)
                .build();
        UpdateManager.getInstance().update(config);
    }
}
