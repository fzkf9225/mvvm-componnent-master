package io.coderf.arklab.user.impl;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;

import java.util.Objects;

import javax.inject.Inject;

import io.coderf.arklab.userapi.router.UserRouterService;
import io.coderf.arklab.user.activity.LoginActivity;

/**
 * UserRouterServiceImpl 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/5/17 14:23
 */
public class UserRouterServiceImpl implements UserRouterService {

    @Inject
    public UserRouterServiceImpl() {
    }


    @Override
    public void toLogin(Context mContext, ActivityResultLauncher<Intent> activityResultLauncher) {
        // Context / Launcher 业务必填：Java 传 null 时明确失败。
        Objects.requireNonNull(mContext, "toLogin Context must not be null");
        Objects.requireNonNull(activityResultLauncher, "toLogin ActivityResultLauncher must not be null");
        activityResultLauncher.launch(new Intent(mContext, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
    }

    @Override
    public void toLogin(Context mContext, Bundle bundle, ActivityResultLauncher<Intent> activityResultLauncher) {
        Objects.requireNonNull(mContext, "toLogin Context must not be null");
        Objects.requireNonNull(activityResultLauncher, "toLogin ActivityResultLauncher must not be null");
        if (bundle == null || bundle.isEmpty()) {
            toLogin(mContext, activityResultLauncher);
            return;
        }
        activityResultLauncher.launch(new Intent(mContext, LoginActivity.class).putExtras(bundle)
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
    }

    @Override
    public void toLogin(Context context) {
        Objects.requireNonNull(context, "toLogin Context must not be null");
        Intent intent = new Intent(context, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        context.startActivity(intent);
    }

    @Override
    public void toLogin(Context context, Bundle bundle) {
        Objects.requireNonNull(context, "toLogin Context must not be null");
        if (bundle == null || bundle.isEmpty()) {
            toLogin(context);
            return;
        }
        Intent intent = new Intent(context, LoginActivity.class);
        intent.putExtras(bundle);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        context.startActivity(intent);
    }
}
