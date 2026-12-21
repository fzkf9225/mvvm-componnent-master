package io.coderf.arklab.user.activity;
import androidx.annotation.NonNull;
import android.os.Bundle;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.user.R;
import io.coderf.arklab.user.databinding.ModifyPasswordActivityBinding;
import io.coderf.arklab.user.viewmodel.UserViewModel;

/**
 * 修改密码
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2020/12/25 13:48
 */
@AndroidEntryPoint
public class ModifyPasswordActivity extends BaseVbActivity<UserViewModel, ModifyPasswordActivityBinding> {
@Override
    public String setTitleBar() {
        return "修改密码";
    }

    @Override
    public void initView(Bundle savedInstanceState) {

    }

    @Override
    public void initData(Bundle bundle) {
        getBinding().modifyPasswordSubmit.setOnClickListener(v->{
        });
    }

}
