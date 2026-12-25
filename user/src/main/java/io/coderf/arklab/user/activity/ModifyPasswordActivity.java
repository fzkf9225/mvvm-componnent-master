package io.coderf.arklab.user.activity;

import android.os.Bundle;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.user.R;
import io.coderf.arklab.user.databinding.ModifyPasswordActivityBinding;

/**
 * 修改密码空壳页。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2020/12/25 13:48
 * @updated 2026/12/25
 */
@AndroidEntryPoint
public class ModifyPasswordActivity extends BaseVbActivity<EmptyViewModel, ModifyPasswordActivityBinding> {
    @Override
    public String setTitleBar() {
        return "修改密码";
    }

    @Override
    public void initView(Bundle savedInstanceState) {

    }

    @Override
    public void initData(Bundle bundle) {
        binding.modifyPasswordSubmit.setOnClickListener(v -> {
        });
    }

}
