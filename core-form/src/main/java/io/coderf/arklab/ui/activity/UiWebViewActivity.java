package io.coderf.arklab.ui.activity;

import androidx.annotation.NonNull;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.activity.WebViewActivity;
import io.coderf.arklab.common.utils.common.NativeWebChromeClient;
import io.coderf.arklab.media.MediaHelper;
import io.coderf.arklab.media.module.ActivityMediaHelper;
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
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/11 11:15
 */
@AndroidEntryPoint
public class UiWebViewActivity extends WebViewActivity {

    @Inject
    @ActivityMediaHelper
    MediaHelper mediaHelper;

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
