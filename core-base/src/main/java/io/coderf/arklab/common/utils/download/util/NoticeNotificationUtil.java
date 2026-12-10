package io.coderf.arklab.common.utils.download.util;

import android.annotation.TargetApi;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import io.coderf.arklab.common.api.AppManager;
import io.coderf.arklab.common.api.ConstantsHelper;

/**
 * 更新通知
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2017/10/13
 */
public class NoticeNotificationUtil extends ContextWrapper {
    private static NotificationManager mManager;

    public NoticeNotificationUtil(Context context) {
        super(context);
        mManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    }

    /**
     * 显示通知栏
     *
     * @param id 通知消息id
     */
    public NotificationCompat.Builder showNotification(int id, String title, String content, Intent intent, boolean isVibrate, boolean hasSound, int importance) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            createNotificationChannel(isVibrate, hasSound, importance);
        }
        PendingIntent contentIntent = null;
        if (intent != null) {
            int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    : PendingIntent.FLAG_UPDATE_CURRENT;
            contentIntent = PendingIntent.getActivity(this, 0, intent, flags);
        }
        // 普通 status 通知；不再伪装 CATEGORY_CALL / 全屏 Intent（与 DownloadNotificationUtil 一致）
        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(this, ConstantsHelper.NOTICE_CHANNEL_ID)
                .setContentTitle(title)
                .setTicker(content)
                .setContentText(content)
                .setSmallIcon(AppManager.getAppManager().getAppIcon(this))
                .setAutoCancel(true)
                .setDefaults(Notification.DEFAULT_ALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(Notification.CATEGORY_STATUS)
                .setContentIntent(contentIntent);
        mManager.notify(id, mBuilder.build());
        return mBuilder;
    }

    /**
     * 显示通知栏
     *
     * @param id 通知消息id
     */
    public NotificationCompat.Builder showNotification(int id, String title, String content) {
        return showNotification(id, title, content, null, false, false, NotificationManager.IMPORTANCE_DEFAULT);
    }

    /**
     * 显示通知栏
     *
     * @param id 通知消息id
     */
    public NotificationCompat.Builder showNotification(int id, String title, String content, int importance) {
        return showNotification(id, title, content, null, false, false, importance);
    }

    @TargetApi(Build.VERSION_CODES.O)
    public void createNotificationChannel(boolean isVibrate, boolean hasSound, int importance) {
        NotificationChannel channel = new NotificationChannel(ConstantsHelper.NOTICE_CHANNEL_ID,
                ConstantsHelper.NOTICE_CHANNEL_NAME, importance);
        channel.enableVibration(isVibrate);
        channel.enableLights(true);
        if (!hasSound) {
            channel.setSound(null, null);
        }
        mManager.createNotificationChannel(channel);
    }


    public void clearAllNotification() {
        if (mManager == null) {
            return;
        }
        mManager.cancelAll();
    }

    public void clearNotification(int id) {
        if (mManager == null) {
            return;
        }
        mManager.cancel(id);
    }

    public void clearNotification(String tag, int id) {
        if (mManager == null) {
            return;
        }
        mManager.cancel(tag, id);
    }
}
