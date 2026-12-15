package io.coderf.arklab.demo.activity;

import android.os.Bundle;
import android.text.TextUtils;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.enums.WebViewUrlTypeEnum;
import io.coderf.arklab.common.webview.WebViewConfig;
import io.coderf.arklab.demo.helper.WebViewDemoFileHelper;
import io.coderf.arklab.gnss.webview.GnssWebViewActivity;

/**
 * WebView <b>GNSS 增强</b>演示：core-gnss {@link GnssWebViewActivity}
 * （Location Bridge → GpsStarter；H5 仍用 Location.getOnce/watch）。
 * <p>对比基础版见 {@link WebViewBasicDemoActivity}；媒体选图见 {@link WebViewHybridDemoActivity}。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/14 11:50
 */
@AndroidEntryPoint
public class WebViewGnssDemoActivity extends GnssWebViewActivity {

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
            config.setLoadUrl("webview/hybrid_demo.html");
        }
        if (TextUtils.isEmpty(config.getTitle())) {
            config.setTitle("WebView GNSS 增强");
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
