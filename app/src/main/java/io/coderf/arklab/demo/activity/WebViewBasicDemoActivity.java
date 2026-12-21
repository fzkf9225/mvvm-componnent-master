package io.coderf.arklab.demo.activity;

import android.os.Bundle;
import android.text.TextUtils;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.webview.WebViewActivity;
import io.coderf.arklab.webview.WebViewUrlTypeEnum;
import io.coderf.arklab.webview.WebViewConfig;
import io.coderf.arklab.demo.helper.WebViewDemoFileHelper;

/**
 * WebView <b>基础版</b>演示：仅依赖 common 模块的 {@link WebViewActivity}。
 * <ul>
 *     <li>文件选择：系统选择器 + 拍照（{@link io.coderf.arklab.webview.chrome.NativeWebChromeClient}）</li>
 *     <li>定位：原生 {@link io.coderf.arklab.webview.helper.WebViewNativeLocationHelper}</li>
 *     <li>不依赖 core-media / core-gnss</li>
 * </ul>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/4 15:25
 */
@AndroidEntryPoint
public class WebViewBasicDemoActivity extends WebViewActivity {

    /** 与 Demo 包名一致，供 WebViewAssetLoader 虚拟域名使用 */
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
            config.setTitle("WebView 基础能力");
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
