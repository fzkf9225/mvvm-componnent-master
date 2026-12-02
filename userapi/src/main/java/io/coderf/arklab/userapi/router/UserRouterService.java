package io.coderf.arklab.userapi.router;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * UserRouterService 接口。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/5/17 14:20
 */
public interface UserRouterService {
    /**
     * activity 跳转登录
     * @param mContext fromActivity
     * @param activityResultLauncher launcher
     */
    void toLogin(@NonNull Context mContext, @NonNull ActivityResultLauncher<Intent> activityResultLauncher);

    void toLogin(
            @NonNull Context mContext,
            @Nullable Bundle bundle,
            @NonNull ActivityResultLauncher<Intent> activityResultLauncher
    );

    void toLogin(@NonNull Context context);

    void toLogin(@NonNull Context context, @Nullable Bundle bundle);
}
