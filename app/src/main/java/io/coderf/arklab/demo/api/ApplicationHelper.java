package io.coderf.arklab.demo.api;

import android.app.NotificationManager;

import javax.inject.Inject;

import dagger.hilt.android.HiltAndroidApp;
import io.coderf.arklab.common.api.BaseApplication;
import io.coderf.arklab.common.api.Config;
import io.coderf.arklab.common.api.DefaultActivityLifecycleCallback;
import io.coderf.arklab.common.inter.ErrorService;
import io.coderf.arklab.demo.BuildConfig;
import io.coderf.arklab.ui.api.FormMediaGlobalConfig;
import io.coderf.arklab.webview.bridge.info.WebViewHostInfo;
import io.coderf.arklab.demo.webview.DemoWebViewHostInfoProvider;
import io.coderf.arklab.gnss.api.GpsSettingConfig;
import io.coderf.arklab.gnss.utils.DebugUtil;
import io.coderf.arklab.log.ArkLog;
import io.coderf.arklab.log.FileLogLevel;
import io.coderf.arklab.log.LogConfig;
import io.coderf.arklab.mqtt.Mqtt;
import io.coderf.arklab.ws.Ws;
import io.coderf.arklab.core.network.api.FileApiService;
import io.coderf.arklab.ui.api.MediaUploadConfig;
import io.coderf.arklab.ui.helper.CalendarDataSource;
import io.coderf.arklab.user.api.UserAccountHelper;

/**
 * ApplicationHelper 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/5/7 15:03
 */
@HiltAndroidApp
public class ApplicationHelper extends BaseApplication {
    @Inject
    ErrorService errorService;
    @Inject
    FileApiService fileApiService;

    @Override
    public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(new DefaultActivityLifecycleCallback(errorService));
        // 全局开关须在 init 前设置；不写则用默认值（适配开、崩溃捕获开、跟随系统夜间、Edge-to-Edge 开）
        Config.getInstance()
                .setResponseBodyLogConverterJson(true)
                .setFolderName("arklab")
                .setStableImageCacheKeyEnabled(true)
                .addStableImageCacheIgnoredQueryParams("X-Amz-Signature", "X-Amz-Date","X-Amz-Credential","X-Amz-Expires","X-Amz-Algorithm","X-Amz-SignedHeaders")
                .init(this)
                .enableDebug(BuildConfig.LOG_DEBUG, FileLogLevel.NONE);
        WebViewHostInfo.install(new DemoWebViewHostInfoProvider());
        // Config.init 已打开加密 MMKV；此处一次性迁明文敏感 key（token/账号密码/UserInfo）
        UserAccountHelper.migrateSecureStorageOnce();
        // 表单默认写 EXIF，内部同样写到 MediaGlobalConfig，方法：MediaGlobalConfig.setWriteCaptureExifMetadata(true)同理，二者选一即可
        FormMediaGlobalConfig.setWriteCaptureExifMetadata(true);

        GpsSettingConfig.getInstance()
                .init(this)
                .setNotificationChannelId(getApplicationContext().getPackageName() + ".GPSService")
                .setNotificationChannelName("位置服务")
                .setNotificationImportance(NotificationManager.IMPORTANCE_HIGH)
                .setNotificationEnableLights(true)
                .setNotificationShowBadge(true)
                .setMinTimeInterval(1000)
                .setMinDistanceInterval(0)
                .setFilterLargeJump(false)
                .setMinAccuracy(50f)
                .setFilterStaleLocation(false);

        ArkLog.init(this, LogConfig.builder()
                .showThreadInfo(true)
                .globalTag("ArkLab")
                .fileLogLevel(BuildConfig.LOG_DEBUG ? FileLogLevel.DEBUG : FileLogLevel.NONE)
                .build());

        if (BuildConfig.LOG_DEBUG) {
            DebugUtil.enableDebug(this, true);
            io.coderf.arklab.media.utils.DebugUtil.enableDebug(this, true);
            Mqtt.enableDebug(this, true);
            Ws.enableDebug(this, true);
            ArkLog.channel("speak").setEnableDebug(true);
        }
        CalendarDataSource.preload();
        MediaUploadConfig.getInstance()
                .setFileApiService(fileApiService)
                .setUploadUrl("minioc/upload");
    }

}
