package io.coderf.arklab.common.helper;

import android.Manifest;
import android.annotation.SuppressLint;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.coderf.arklab.common.utils.log.LogUtil;
import io.coderf.arklab.common.utils.permission.PermissionManager;
import io.coderf.arklab.common.utils.permission.WebViewPermissionHelper;

/**
 * WebView JSBridge 定位：仅使用 Android 原生 {@link LocationManager}，不依赖 core-gnss。
 * <p>支持单次 [requestSingleLocation] 与持续 [startWatch] / [stopWatch]（供 Bridge keepCallback）。</p>
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @updated 2026/12/14 11:50
 */
public class WebViewNativeLocationHelper implements WebViewLocationEngine {

    private static final String TAG = "WebViewNativeLocationHelper";

    private static final String[] LOCATION_PERMISSIONS = new String[]{
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    private static final long LOCATION_TIMEOUT_MS = 15_000L;
    private static final long DEFAULT_WATCH_MIN_TIME_MS = 1_000L;
    private static final float DEFAULT_WATCH_MIN_DISTANCE_M = 0f;

    private final ComponentActivity activity;
    private final PermissionManager permissionManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    private CancellationSignal cancellationSignal;
    private boolean singleFinished;

    @Nullable
    private LocationListener watchListener;
    @Nullable
    private LocationManager watchManager;
    private boolean watchActive;

    public WebViewNativeLocationHelper(@NonNull ComponentActivity activity) {
        this.activity = activity;
        this.permissionManager = new PermissionManager(activity);
    }

    /**
     * 请求单次定位（含运行时权限申请）。
     *
     * @param callback 主线程回调，失败为 null
     */
    @Override
    public void requestSingleLocation(@NonNull WebViewLocationEngine.LocationCallback callback) {
        singleFinished = false;
        WebViewPermissionHelper.request(
                activity,
                permissionManager,
                LOCATION_PERMISSIONS,
                PermissionManager.GrantMode.ANY_GRANTED,
                () -> fetchLocation(callback),
                () -> deliverSingle(callback, null)
        );
    }

    /**
     * 开始持续定位（含权限）。多次回调 [WatchCallback.onLocation]；失败一次 [WatchCallback.onFailed]。
     *
     * @param minTimeMs     最小间隔毫秒，&lt;=0 用默认 1000
     * @param minDistanceM  最小位移米，&lt;0 用默认 0
     */
    @Override
    public void startWatch(
            long minTimeMs,
            float minDistanceM,
            @NonNull WebViewLocationEngine.WatchCallback callback
    ) {
        stopWatchInternal();
        final long timeMs = minTimeMs > 0 ? minTimeMs : DEFAULT_WATCH_MIN_TIME_MS;
        final float distanceM = minDistanceM >= 0 ? minDistanceM : DEFAULT_WATCH_MIN_DISTANCE_M;
        WebViewPermissionHelper.request(
                activity,
                permissionManager,
                LOCATION_PERMISSIONS,
                PermissionManager.GrantMode.ANY_GRANTED,
                () -> beginWatchUpdates(timeMs, distanceM, callback),
                () -> activity.runOnUiThread(callback::onFailed)
        );
    }

    /** 停止持续定位。 */
    @Override
    public void stopWatch() {
        stopWatchInternal();
    }

    /** 是否正在 watch。 */
    @Override
    public boolean isWatchActive() {
        return watchActive;
    }

    /**
     * 取消单次请求并停止 watch（Activity onDestroy 时调用）。
     */
    @Override
    public void cancel() {
        singleFinished = true;
        if (cancellationSignal != null) {
            cancellationSignal.cancel();
            cancellationSignal = null;
        }
        mainHandler.removeCallbacksAndMessages(null);
        stopWatchInternal();
    }

    @SuppressLint("MissingPermission")
    private void beginWatchUpdates(
            long minTimeMs,
            float minDistanceM,
            @NonNull WebViewLocationEngine.WatchCallback callback
    ) {
        LocationManager locationManager = activity.getSystemService(LocationManager.class);
        if (locationManager == null || !isLocationEnabled(locationManager)) {
            LogUtil.logger(TAG, "watch: location unavailable");
            activity.runOnUiThread(callback::onFailed);
            return;
        }
        String provider = pickWatchProvider(locationManager);
        if (provider == null) {
            activity.runOnUiThread(callback::onFailed);
            return;
        }
        watchManager = locationManager;
        watchListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                if (!watchActive) {
                    return;
                }
                activity.runOnUiThread(() -> callback.onLocation(location));
            }

            @Override
            public void onProviderDisabled(@NonNull String p) {
            }

            @Override
            public void onStatusChanged(String p, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(@NonNull String p) {
            }
        };
        try {
            locationManager.requestLocationUpdates(
                    provider,
                    minTimeMs,
                    minDistanceM,
                    watchListener,
                    Looper.getMainLooper()
            );
            watchActive = true;
            LogUtil.logger(TAG, "watch started provider=" + provider);
            Location last = getBestLastKnown(locationManager);
            if (last != null) {
                activity.runOnUiThread(() -> callback.onLocation(last));
            }
        } catch (Exception e) {
            LogUtil.logger(TAG, "watch start failed: " + e.getMessage());
            watchListener = null;
            watchManager = null;
            watchActive = false;
            activity.runOnUiThread(callback::onFailed);
        }
    }

    @SuppressLint("MissingPermission")
    private void stopWatchInternal() {
        if (watchManager != null && watchListener != null) {
            try {
                watchManager.removeUpdates(watchListener);
            } catch (Exception ignored) {
            }
        }
        watchListener = null;
        watchManager = null;
        watchActive = false;
    }

    @Nullable
    private static String pickWatchProvider(@NonNull LocationManager locationManager) {
        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return LocationManager.GPS_PROVIDER;
        }
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            return LocationManager.NETWORK_PROVIDER;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
            return LocationManager.FUSED_PROVIDER;
        }
        return null;
    }

    @SuppressLint("MissingPermission")
    private void fetchLocation(@NonNull WebViewLocationEngine.LocationCallback callback) {
        LocationManager locationManager = activity.getSystemService(LocationManager.class);
        if (locationManager == null) {
            deliverSingle(callback, null);
            return;
        }
        if (!isLocationEnabled(locationManager)) {
            LogUtil.logger(TAG, "location providers disabled");
            deliverSingle(callback, null);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            cancellationSignal = new CancellationSignal();
            CancellationSignal signal = cancellationSignal;
            locationManager.getCurrentLocation(
                    LocationManager.FUSED_PROVIDER,
                    signal,
                    activity.getMainExecutor(),
                    location -> {
                        if (singleFinished) {
                            return;
                        }
                        if (location != null) {
                            deliverSingle(callback, location);
                        } else {
                            deliverSingle(callback, getBestLastKnown(locationManager));
                        }
                    }
            );
            mainHandler.postDelayed(() -> {
                if (singleFinished || signal.isCanceled()) {
                    return;
                }
                signal.cancel();
                deliverSingle(callback, getBestLastKnown(locationManager));
            }, LOCATION_TIMEOUT_MS);
            return;
        }

        Location cached = getBestLastKnown(locationManager);
        if (cached != null && System.currentTimeMillis() - cached.getTime() < 60_000L) {
            deliverSingle(callback, cached);
            return;
        }
        requestLegacySingleUpdate(locationManager, callback);
    }

    @SuppressLint("MissingPermission")
    private void requestLegacySingleUpdate(
            @NonNull LocationManager locationManager,
            @NonNull WebViewLocationEngine.LocationCallback callback
    ) {
        String provider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                ? LocationManager.GPS_PROVIDER
                : LocationManager.NETWORK_PROVIDER;
        LocationListener listener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                locationManager.removeUpdates(this);
                deliverSingle(callback, location);
            }

            @Override
            public void onProviderDisabled(@NonNull String provider) {
                locationManager.removeUpdates(this);
                deliverSingle(callback, getBestLastKnown(locationManager));
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(@NonNull String provider) {
            }
        };
        try {
            locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper());
            mainHandler.postDelayed(() -> {
                locationManager.removeUpdates(listener);
                deliverSingle(callback, getBestLastKnown(locationManager));
            }, LOCATION_TIMEOUT_MS);
        } catch (Exception e) {
            LogUtil.logger(TAG, "requestSingleUpdate failed: " + e.getMessage());
            deliverSingle(callback, getBestLastKnown(locationManager));
        }
    }

    @SuppressLint("MissingPermission")
    @Nullable
    private Location getBestLastKnown(@NonNull LocationManager locationManager) {
        Location best = null;
        for (String provider : new String[]{
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
        }) {
            try {
                Location loc = locationManager.getLastKnownLocation(provider);
                if (loc == null) {
                    continue;
                }
                if (best == null || loc.getTime() > best.getTime()) {
                    best = loc;
                }
            } catch (Exception ignored) {
            }
        }
        return best;
    }

    private static boolean isLocationEnabled(@NonNull LocationManager locationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return locationManager.isLocationEnabled();
        }
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }

    private void deliverSingle(
            @NonNull WebViewLocationEngine.LocationCallback callback,
            @Nullable Location location
    ) {
        if (singleFinished) {
            return;
        }
        singleFinished = true;
        if (cancellationSignal != null) {
            cancellationSignal.cancel();
            cancellationSignal = null;
        }
        activity.runOnUiThread(() -> callback.onResult(location));
    }

}
