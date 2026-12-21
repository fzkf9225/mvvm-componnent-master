package io.coderf.arklab.webview.helper;

import android.location.Location;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * WebView Bridge 定位引擎抽象。
 * <p>默认实现 {@link WebViewNativeLocationHelper}；core-gnss 可提供 GpsStarter 实现并在
 * 增强 Activity 中通过 {@code createLocationHelper} 替换，无需改 H5 Location 插件协议。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/14 11:50
 */
public interface WebViewLocationEngine {

    /**
     * 单次定位（含权限）；失败时 {@link LocationCallback#onResult} 传 null。
     */
    void requestSingleLocation(@NonNull LocationCallback callback);

    /**
     * 持续定位（keepCallback 流）。
     */
    void startWatch(
            long minTimeMs,
            float minDistanceM,
            @NonNull WatchCallback callback
    );

    /** 停止持续定位。 */
    void stopWatch();

    /** 是否正在 watch。 */
    boolean isWatchActive();

    /** 释放全部定位资源（Activity destroy）。 */
    void cancel();

    /** 单次定位结果（主线程）。 */
    interface LocationCallback {
        void onResult(@Nullable Location location);
    }

    /** 持续定位回调（主线程）。 */
    interface WatchCallback {
        void onLocation(@NonNull Location location);

        void onFailed();
    }
}
