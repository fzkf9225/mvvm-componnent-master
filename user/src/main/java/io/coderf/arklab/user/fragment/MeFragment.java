package io.coderf.arklab.user.fragment;

import android.os.Bundle;

import androidx.core.content.ContextCompat;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.BaseFragment;
import io.coderf.arklab.common.utils.theme.ThemeUtils;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.user.R;
import io.coderf.arklab.user.activity.ModifyPasswordActivity;
import io.coderf.arklab.user.activity.PersonalCenterActivity;
import io.coderf.arklab.user.activity.SettingActivity;
import io.coderf.arklab.user.api.UserAccountHelper;
import io.coderf.arklab.user.databinding.MeFragmentBinding;
import io.coderf.arklab.base.gateway.FragmentMediaGateway;
import io.coderf.arklab.base.gateway.MediaGateway;
import io.coderf.arklab.userapi.router.UserRouterService;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;

/**
 * 我的页面
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2020/3/26
 */
@AndroidEntryPoint
public class MeFragment extends BaseFragment<EmptyViewModel, MeFragmentBinding> {

    @Inject
    UserRouterService userRouterService;

    @Inject
    @FragmentMediaGateway
    MediaGateway mediaGateway;

    @Override
    protected int getLayoutId() {
        return R.layout.me_fragment;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        ThemeUtils.setupStatusBarAuto(requireActivity(),
                ThemeAttrs.primary(requireContext()));
        getBinding().imagePersonalCenter.setOnClickListener(v -> startActivity(PersonalCenterActivity.class));
        getBinding().tvUserName.setOnClickListener(v -> {
            if (UserAccountHelper.isLogin()) {
                return;
            }
            userRouterService.toLogin(requireContext(), getAuthManager().getLoginLauncher());
        });
        getBinding().tvSetting.setOnClickListener(v -> startActivity(SettingActivity.class));
        getBinding().tvModifyPassword.setOnClickListener(v -> startActivity(ModifyPasswordActivity.class));
        getBinding().headImg.setOnClickListener(v -> {
            if (!UserAccountHelper.isLogin()) {
                userRouterService.toLogin(requireContext(), getAuthManager().getLoginLauncher());
            } else {
                mediaGateway.pickImages(1, uris -> {
                    // 头像上传等业务回调
                });
            }
        });
    }

    @Override
    protected void initData(Bundle bundle) {
        bindUserHeader();
    }

    @Override
    public void onResume() {
        super.onResume();
        // 从登录页返回时 Fragment 可能仍存活，需重新绑定头像区
        bindUserHeader();
    }

    private void bindUserHeader() {
        if (UserAccountHelper.isLogin()) {
            getBinding().setUser(UserAccountHelper.getUser());
        } else {
            getBinding().setUser(null);
        }
    }
}
