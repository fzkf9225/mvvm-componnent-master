package io.coderf.arklab.demo.activity;

import android.os.Build;
import android.os.Bundle;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.BaseActivity;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.bean.UseCase;
import io.coderf.arklab.demo.databinding.ActivityDialogBinding;

/**
 * Dialog 示例页。弹窗由页面 [DialogClicks] 处理，ViewModel 只提供空壳 chrome。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/25
 */
@AndroidEntryPoint
public class DialogActivity extends BaseActivity<EmptyViewModel, ActivityDialogBinding> {
    private UseCase useCase;
    private DialogClicks dialogClicks;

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
        dialogClicks = new DialogClicks(this);
        binding.setDialogClicks(dialogClicks);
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
