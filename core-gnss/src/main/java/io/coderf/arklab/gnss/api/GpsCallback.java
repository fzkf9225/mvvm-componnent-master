package io.coderf.arklab.gnss.api;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.location.Location;
import android.text.TextUtils;

import androidx.core.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import io.coderf.arklab.gnss.utils.AppUtil;

/**
 * 外部配置与回调的扩展适配器
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/4/18 10:04
 */
public class GpsCallback {
    protected NotificationCompat.Builder nfc;
    private GpsSettingConfig config;

    private String logFileName;

    // 1. 动态配置：默认为全局单例，你可以重写此方法返回自定义配置
    public GpsSettingConfig getConfig() {
        if (config == null) {
            config = GpsSettingConfig.getInstance();
        }
        return config;
    }

    public Notification getNotification(Context context) {
        final GpsSettingConfig cfg = getConfig();
        if (nfc == null) {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            cfg.createNotificationChannel(manager);
            nfc = new NotificationCompat.Builder(context, cfg.getNotificationChannelId())
                    .setSmallIcon(cfg.getNotificationSmallIconResId() != 0 ?
                            cfg.getNotificationSmallIconResId() : AppUtil.getAppIcon(context))
                    .setLargeIcon(cfg.getNotificationLargeIconResId() != 0 ?
                            BitmapFactory.decodeResource(context.getResources(), cfg.getNotificationLargeIconResId()) :
                            BitmapFactory.decodeResource(context.getResources(), AppUtil.getAppIcon(context)))
                    .setPriority(mapImportanceToPriority(cfg.getNotificationImportance()))
                    .setCategory(NotificationCompat.CATEGORY_SERVICE)
                    .setVisibility(cfg.getNotificationLockscreenVisibility())
                    .setContentTitle(cfg.getNotificationTitle())
                    .setContentText(cfg.getNotificationContent())
                    .setOngoing(cfg.isNotificationOngoing())
                    .setOnlyAlertOnce(true);
        }

        // 使用固定的标题和内容，不动态更新
        nfc.setContentTitle(cfg.getNotificationTitle());
        nfc.setContentText(cfg.getNotificationContent());

        return nfc.build();
    }

    // 3. 位置回调：当位置经过滤镜校验后调用
    public void onLocationAccepted(Location location) {
        // 默认空实现，由子类实现上传逻辑

    }

    /**
     * 点位被质量过滤器丢弃时回调。默认空实现。
     *
     * @param location 被丢弃的位置，可能为 null（超时等无点场景）
     * @param reason   过滤原因（与服务日志文案一致，便于排查）
     */
    public void onLocationFiltered(Location location, String reason) {
    }

    /**
     * 会话真正开始记录后回调（重复 start 不会再次触发）。默认空实现。
     */
    public void onLoggingStarted() {
    }

    /**
     * 会话停止记录后回调。默认空实现。
     */
    public void onLoggingStopped() {
    }

    /**
     * 定位源不可用（数值与历史 {@code LocationProvider.OUT_OF_SERVICE} 一致）。
     * 新代码请用本常量，勿再引用已废弃的 LocationProvider 状态常量。
     */
    public static final int PROVIDER_OUT_OF_SERVICE = 0;

    /**
     * 定位源临时不可用（数值与历史 {@code LocationProvider.TEMPORARILY_UNAVAILABLE} 一致）。
     */
    public static final int PROVIDER_TEMPORARILY_UNAVAILABLE = 1;

    /**
     * 定位源可用（数值与历史 {@code LocationProvider.AVAILABLE} 一致）。
     */
    public static final int PROVIDER_AVAILABLE = 2;

    /**
     * 定位源状态变化。status 取值为 {@link #PROVIDER_OUT_OF_SERVICE} /
     * {@link #PROVIDER_TEMPORARILY_UNAVAILABLE} / {@link #PROVIDER_AVAILABLE}。
     * <p>Android 10+ 系统很少再回调旧的 {@code LocationListener#onStatusChanged}，
     * 更多通过 enabled/disabled 路径转发；数值保持兼容便于存量宿主判断。</p>
     */
    public void onStatusChanged(String provider, int status) {

    }

    private static int mapImportanceToPriority(int importance) {
        if (importance >= NotificationManager.IMPORTANCE_HIGH) {
            return NotificationCompat.PRIORITY_HIGH;
        }
        if (importance == NotificationManager.IMPORTANCE_DEFAULT) {
            return NotificationCompat.PRIORITY_DEFAULT;
        }
        if (importance == NotificationManager.IMPORTANCE_LOW) {
            return NotificationCompat.PRIORITY_LOW;
        }
        return NotificationCompat.PRIORITY_MIN;
    }

    /**
     * 日志文件名称
     */
    public String getLogFileName() {
        final GpsSettingConfig cfg = getConfig();
        if (TextUtils.isEmpty(logFileName)) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
            logFileName = cfg.getEffectiveFileNamePrefix() + "_" + sdf.format(new Date()) + "." + cfg.getFileLogType();
        }
        return logFileName;
    }

    /**
     * 达到最大记录时间
     *
     * @param maxTrackDurationMinutes 最大记录时间，单位：分钟
     */
    public void toLimitTracking(long maxTrackDurationMinutes) {

    }


}
