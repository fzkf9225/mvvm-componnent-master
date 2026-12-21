package io.coderf.arklab.demo.activity;
import androidx.annotation.NonNull;
import android.os.Bundle;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.utils.theme.EdgeToEdgeHelper;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.databinding.ActivityCoordinatorBinding;

/**
 * CoordinatorActivity 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/8/17 16:12
 */
@AndroidEntryPoint
public class CoordinatorActivity extends BaseVbActivity<EmptyViewModel, ActivityCoordinatorBinding> {
@Override
    protected boolean enableImmersionBar() {
        return true;
    }

    @Override
    public String setTitleBar() {
        return null;
    }

    @Override
    protected boolean hasToolBar() {
        return false;
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        // 覆盖基类挂在 root 上的 nav inset 监听：子 View 收不到分发，必须在 root 上同时顶开 pin Toolbar
        EdgeToEdgeHelper.applyPinnedToolbarTopInset(
                getBinding().getRoot(), getBinding().detailToolbar, shouldAdjustBottomForIme());
        getBinding().text.setText("关于Snackbar在4.4和emui3.1上高度显示不准确的问题是由于沉浸式使用了系统的" +
                "WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS或者WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION" +
                "属性造成的，目前尚不知有什么解决办法");
        Glide.with(this).asBitmap().load("https://bkimg.cdn.bcebos.com/pic/21a4462309f7905298220197bda2c0ca7bcb0a467f42")
                .apply(new RequestOptions().placeholder(io.coderf.arklab.common.R.mipmap.ic_default_image))
                .into(getBinding().mIv);
        getBinding().detailToolbar.setNavigationOnClickListener(v -> finish());
        getBinding().toolbarLayout.setCollapsedTitleTextAppearance(R.style.CollapsingToolbarTitleStyle);
        getBinding().toolbarLayout.setExpandedTitleTextAppearance(R.style.ExpandedToolbarTitleStyle);
        getBinding().fab.setOnClickListener(v -> showToast("点击事件"));
    }

    @Override
    public void initData(Bundle bundle) {

    }
}
