package io.coderf.arklab.demo.activity;

import android.os.Build;
import android.os.Bundle;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.BaseActivity;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.bean.UseCase;
import io.coderf.arklab.demo.databinding.ActivityDialogBinding;
import io.coderf.arklab.demo.viewmodel.DialogViewModel;

/**
 * DialogActivity 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@AndroidEntryPoint
public class DialogActivity extends BaseActivity<DialogViewModel, ActivityDialogBinding> {
    private UseCase useCase;
    @Override
    protected int getLayoutId() {
        return R.layout.activity_dialog;
    }

    @Override
    public String setTitleBar() {
        return "dialog示例";
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        getBinding().setDialogViewModel(getMViewModel());
    }

    @Override
    public void initData(Bundle bundle) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            useCase = bundle.getParcelable("args", UseCase.class);
        } else {
            useCase = bundle.getParcelable("args");
        }
        getToolbarBind().getToolbarConfig().setTitle(useCase.getName());
    }
}