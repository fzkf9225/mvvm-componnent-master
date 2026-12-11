package io.coderf.arklab.demo.activity;

import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.text.TextUtils;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.activity.WebViewActivity;
import io.coderf.arklab.common.enums.WebViewUrlTypeEnum;
import io.coderf.arklab.common.webview.WebViewConfig;

/**
 * WebView <b>网络页</b>演示：在 app 模块提供 Hilt 入口。
 * <p>默认加载公网 https 页面；无网络时会在加载前提示。</p>
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @updated 2026/12/11 10:55
 */
@AndroidEntryPoint
public class WebViewNetworkDemoActivity extends WebViewActivity {

    private static final String DEFAULT_NETWORK_URL = "https://blog.csdn.net/fzkf9225";

    @Override
    public void initData(Bundle bundle) {
        Bundle extras = getIntent().getExtras();
        WebViewConfig config = WebViewConfig.fromBundle(extras);
        if (TextUtils.isEmpty(config.getLoadUrl())) {
            config.setLoadUrl(DEFAULT_NETWORK_URL);
        }
        if (extras == null || !extras.containsKey(WebViewConfig.EXTRA_URL_TYPE)) {
            config.setUrlType(WebViewUrlTypeEnum.INTERNET);
        }
        if (TextUtils.isEmpty(config.getTitle())) {
            config.setTitle("WebView 网络示例");
        }

        if (!isNetworkAvailable()) {
            showToast("当前无可用网络，请检查 Wi-Fi/移动数据或模拟器网络设置");
        }

        super.initData(config.toBundle());
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        Network network = cm.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        return caps != null
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
