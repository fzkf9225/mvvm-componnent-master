package io.coderf.arklab.demo.activity;
import androidx.annotation.NonNull;
import android.os.Bundle;
import android.text.TextUtils;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.annotation.NeedLogin;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.databinding.ActivityTargetBinding;

/**
 * TargetActivity 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@NeedLogin(enable = true)
@AndroidEntryPoint
public class TargetActivity extends BaseVbActivity<EmptyViewModel, ActivityTargetBinding> {
public final static String ARGS = "ARGS";

    @Override
    public String setTitleBar() {
        return "测试登录拦截";
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        getBinding().buttonLogin.setOnClickListener(v-> errorService.toLogin(this));
    }

    @Override
    public void initData(Bundle bundle) {
        String args = bundle.getString(ARGS);
        getBinding().tvArgs.setText(TextUtils.isEmpty(args) ? "暂无参数" : args);
    }
}