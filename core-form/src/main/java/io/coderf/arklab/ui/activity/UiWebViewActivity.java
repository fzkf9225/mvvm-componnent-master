package io.coderf.arklab.ui.activity;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.activity.WebViewActivity;
import io.coderf.arklab.common.utils.common.NativeWebChromeClient;
import io.coderf.arklab.media.MediaBuilder;
import io.coderf.arklab.media.MediaHelper;
import io.coderf.arklab.media.enums.MediaPickerTypeEnum;
import io.coderf.arklab.ui.webview.MediaWebChromeClient;

/**
 * core-form 增强 WebView：在 {@link WebViewActivity} 基础上仅增强<b>文件选择</b>（core-media {@link MediaHelper}）。
 *
 * <p>
 *
 * 定位仍使用 common 模块原生 {@link io.coderf.arklab.common.helper.WebViewNativeLocationHelper}，
 *
 * 不依赖 core-gnss 轨迹/上传等复杂能力。
 *
 * </p>
 *
 * <p>对比：仅需 common 依赖时用 {@link WebViewActivity}；需要相册选图/媒体 Dialog 时用本类。
 * 启动请用 {@link io.coderf.arklab.common.webview.WebViewHelper#show(android.content.Context, io.coderf.arklab.common.webview.WebViewConfig, Class)}，
 * activityClass 传 {@code UiWebViewActivity.class}。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/4 15:20
 */
@AndroidEntryPoint
public class UiWebViewActivity extends WebViewActivity {

    @Nullable
    private MediaHelper mediaHelper;

    @Override
    public void initView(Bundle savedInstanceState) {
        mediaHelper = new MediaBuilder(this)
                .bindLifeCycle(this)
                // Photo Picker 优先，减少存储权限与「已授权仍提示拒绝」问题
                .setChooseType(MediaPickerTypeEnum.PICK)
                .setFileMaxSelectedCount(9)
                .setImageMaxSelectedCount(1)
                .setVideoMaxSelectedCount(1)
                .setWriteCaptureExifMetadata(false)
                .builder();
        super.initView(savedInstanceState);
    }

    @NonNull
    @Override
    protected NativeWebChromeClient createWebChromeClient() {
        return new MediaWebChromeClient(
                this,
                dialogsHelper,
                binding.progressBar,
                getWebTitleTextView(),
                mediaHelper
        );
    }

}
