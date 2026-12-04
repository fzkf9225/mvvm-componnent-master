package io.coderf.arklab.demo.activity;

import android.os.Bundle;
import android.text.TextUtils;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.enums.WebViewUrlTypeEnum;
import io.coderf.arklab.common.webview.WebViewConfig;
import io.coderf.arklab.demo.helper.WebViewDemoFileHelper;
import io.coderf.arklab.ui.activity.UiWebViewActivity;

/**
 * WebView <b>增强版</b>演示：core-form {@link UiWebViewActivity}（MediaHelper 相册选图 + 原生定位）。
 * <p>对比基础版见 {@link WebViewBasicDemoActivity}。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/4 15:25
 */
@AndroidEntryPoint
public class WebViewHybridDemoActivity extends UiWebViewActivity {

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
            config.setTitle("WebView 增强能力");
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
