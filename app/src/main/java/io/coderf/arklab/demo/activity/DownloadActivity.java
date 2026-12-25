package io.coderf.arklab.demo.activity;

import android.os.Bundle;
import android.text.TextUtils;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.core.network.api.ApiRetrofit;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.utils.download.update.UpdateManager;
import io.coderf.arklab.common.utils.download.update.UpdateConfig;
import io.coderf.arklab.common.utils.download.listener.DownloadListener;
import io.coderf.arklab.common.utils.log.LogUtil;
import io.coderf.arklab.core.ui.state.ScreenUiState;
import io.coderf.arklab.demo.bean.UseCase;
import io.coderf.arklab.demo.databinding.ActivityDownloadBinding;
import io.coderf.arklab.demo.state.DownloadUiState;
import io.coderf.arklab.demo.viewmodel.DownloadViewModel;

/**
 * 下载 Demo：单文件 / 批量 / APK 更新均走协程 {@link io.coderf.arklab.common.utils.download.DownloadClient}。
 * 进度与结果由 {@link DownloadUiState} 驱动 {@link #render(ScreenUiState)}。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/25
 */
@AndroidEntryPoint
public class DownloadActivity extends BaseVbActivity<DownloadViewModel, ActivityDownloadBinding> {

    private UseCase useCase;

    @Override
    public String setTitleBar() {
        return null;
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        binding.buttonDownload.setOnClickListener(v -> {
            String url = binding.editUrl.getText().toString().trim();
            if (TextUtils.isEmpty(url)) {
                return;
            }
            getMViewModel().download(this, url);
        });

        binding.buttonUpdate.setOnClickListener(v -> {
            if (TextUtils.isEmpty(Objects.requireNonNull(binding.editApk.getText()).toString().trim())) {
                return;
            }
            UpdateConfig updateConfig = new UpdateConfig.Builder(this, binding.editApk.getText().toString().trim())
                    .setSaveFileName("app_v2.0.apk")
                    .setUpdateMessage("1. 修复已知问题\n2. 优化用户体验")
                    .setCurrentVersionName("1.0.0")
                    .setCancelEnable(true)
                    .setVerifyRepeatDownload(true)
                    .addHeader("Authorization", "Bearer token")
                    .setDownloadListener(new DownloadListener() {
                        @Override
                        public void onStart() {
                        }

                        @Override
                        public void onProgress(int progress) {
                        }

                        @Override
                        public void onFinish(File file) {
                        }

                        @Override
                        public void onError(Exception e) {
                            LogUtil.logger(ApiRetrofit.TAG, "下载失败：" + e.getMessage());
                        }
                    })
                    .build();

            UpdateManager.getInstance().checkUpdateInfo(updateConfig);
        });

        binding.buttonMulti.setOnClickListener(v -> {
            String raw = binding.editMulti.getText().toString().trim();
            if (TextUtils.isEmpty(raw)) {
                return;
            }
            List<String> urlList = Arrays.asList(raw.split(";"));
            getMViewModel().downloadBatch(this, urlList);
        });
    }

    @Override
    public void initData(Bundle bundle) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            useCase = bundle.getParcelable("args", UseCase.class);
        } else {
            useCase = bundle.getParcelable("args");
        }
        getToolbarBind().getToolbarConfig().setTitle(useCase.getName());
    }

    @Override
    protected void render(ScreenUiState state) {
        if (!(state instanceof DownloadUiState downloadState)) {
            return;
        }
        binding.progressDownload.setProgress(downloadState.getProgress());
        String message = downloadState.getResultMessage();
        binding.tvResult.setText(message == null ? "" : message);
    }
}
