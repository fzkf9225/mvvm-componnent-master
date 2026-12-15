package io.coderf.arklab.demo.activity;

import android.os.Bundle;
import android.text.TextUtils;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.enums.WebViewUrlTypeEnum;
import io.coderf.arklab.common.webview.WebViewConfig;
import io.coderf.arklab.demo.helper.WebViewDemoFileHelper;
import io.coderf.arklab.media.webview.MediaWebViewActivity;

/**
 * WebView <b>媒体增强</b>演示：core-media {@link MediaWebViewActivity}（MediaHelper 相册选图）。
 * <p>对比基础版见 {@link WebViewBasicDemoActivity}；GNSS 定位增强见 {@link WebViewGnssDemoActivity}。</p>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/14 11:50
 */
@AndroidEntryPoint
public class WebViewHybridDemoActivity extends MediaWebViewActivity {

    public static final String DEMO_DOMAIN = "io.coderf.arklab.demo";

    @Override
    public void initData(Bundle bundle) {
        try {
            WebViewDemoFileHelper.ensureDemoFiles(this);
        } catch (Exception e) {
            showToast("演示文件准备失败：" + e.getMessage());
        }

        WebViewConfig config = WebViewConfig.fromBundle(getIntent().getExtras());
        if (TextUtils.isEmpty(config.getLoadUrl())) {
            config.setLoadUrl("webview/index.html");
        }
        if (TextUtils.isEmpty(config.getTitle())) {
            config.setTitle("WebView 媒体增强");
        }
        if (TextUtils.isEmpty(config.getDomain())) {
            config.setDomain(DEMO_DOMAIN);
        }
        config.setUrlType(WebViewUrlTypeEnum.ASSETS)
                .setHasToolbar(true)
                .setHasMenu(true)
                .setEnableJsBridge(true);

        super.initData(config.toBundle());
    }
}
