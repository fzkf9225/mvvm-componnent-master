package io.coderf.arklab.media.webview;

import androidx.annotation.NonNull;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.activity.WebViewActivity;
import io.coderf.arklab.common.utils.common.NativeWebChromeClient;
import io.coderf.arklab.media.MediaHelper;
import io.coderf.arklab.media.module.ActivityMediaHelper;

/**
 * core-media 增强 WebView：在 {@link WebViewActivity} 上增强文件选择（{@link MediaHelper}）。
 *
 * <p>定位仍用 base 默认 {@link io.coderf.arklab.common.helper.WebViewNativeLocationHelper}。
 * GNSS 增强请用 core-gnss 的 {@code GnssWebViewActivity}。</p>
 *
 * <p>启动：{@link io.coderf.arklab.common.webview.WebViewHelper#show}，
 * activityClass 传 {@code MediaWebViewActivity.class}。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/14 11:50
 */
@AndroidEntryPoint
public class MediaWebViewActivity extends WebViewActivity {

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
