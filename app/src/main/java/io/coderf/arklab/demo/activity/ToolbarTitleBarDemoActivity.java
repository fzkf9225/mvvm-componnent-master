package io.coderf.arklab.demo.activity;
import androidx.annotation.NonNull;
import android.os.Bundle;

import androidx.core.content.ContextCompat;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.databinding.ActivityToolbarTitleBarBinding;

/**
 * 页内 {@link io.coderf.arklab.common.widget.customview.TitleBar}：XML 属性与代码 API。
 */
@AndroidEntryPoint
public class ToolbarTitleBarDemoActivity extends BaseVbActivity<EmptyViewModel, ActivityToolbarTitleBarBinding> {
private boolean rightVisible = true;
    private boolean bindBackVisible = true;

    @Override
    public String setTitleBar() {
        return "TitleBar 控件";
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        getBinding().titleBarXml.setOnRightClickListener(() -> showToast("XML：保存"));

        getBinding().titleBarNoBack.setOnRightClickListener(() -> showToast("XML：更多"));

        int onPrimary = ContextCompat.getColor(this, io.coderf.arklab.common.R.color.onPrimary);
        int yellow = ContextCompat.getColor(this, io.coderf.arklab.common.R.color.theme_yellow);
        int red = ContextCompat.getColor(this, io.coderf.arklab.common.R.color.theme_red);
        getBinding().titleBarCode.setTitle("代码配置标题");
        getBinding().titleBarCode
                .setTitleColor(onPrimary)
                .setBackIcon(R.drawable.ic_toolbar_close)
                .setBackIconTint(red)
                .setShowBackButton(true)
                .setRightText("完成")
                .setRightTextColor(yellow)
                .setOnBackClickListener(() -> showToast("代码：返回，不关闭页面"))
                .setOnRightClickListener(() -> showToast("代码：完成"));

        getBinding().btnToggleRight.setOnClickListener(v -> {
            rightVisible = !rightVisible;
            getBinding().titleBarCode.setRightText(rightVisible ? "完成" : null);
            getBinding().btnToggleRight.setText(rightVisible ? "清空上面这条的右侧文字" : "恢复右侧文字「完成」");
        });

        int onSurface = ContextCompat.getColor(this, io.coderf.arklab.common.R.color.cardOnSurface);
        int primary = ContextCompat.getColor(this, io.coderf.arklab.common.R.color.themeColor);
        getBinding().titleBarBind
                .bind("bind() 标题", () -> showToast("bind()：返回"))
                .setTitleColor(onSurface)
                .setRightText("关闭")
                .setRightTextColor(primary)
                .setOnRightClickListener(() -> showToast("bind()：关闭"));

        getBinding().btnToggleBack.setOnClickListener(v -> {
            bindBackVisible = !bindBackVisible;
            getBinding().titleBarBind.setShowBackButton(bindBackVisible);
            getBinding().btnToggleBack.setText(bindBackVisible
                    ? "隐藏 bind 这条的返回按钮"
                    : "显示 bind 这条的返回按钮");
        });
    }

    @Override
    public void initData(Bundle bundle) {
    }
}
