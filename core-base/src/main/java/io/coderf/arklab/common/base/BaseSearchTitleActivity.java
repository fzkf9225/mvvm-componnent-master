package io.coderf.arklab.common.base;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.MutableLiveData;
import androidx.viewbinding.ViewBinding;

import io.coderf.arklab.common.R;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.bean.base.ToolbarConfig;
import io.coderf.arklab.common.databinding.BaseActivityTitleSearchBinding;
import io.coderf.arklab.common.utils.theme.EdgeToEdgeHelper;
import io.coderf.arklab.common.widget.customview.CustomSearchEditText;

/**
 * 带搜索框的标题栏 Activity（ViewBinding）。
 * <p>
 * 外壳 {@link R.layout#base_activity_title_search}；正文由子类 Binding 泛型 inflate 到
 * {@code searcher_title_container}。Toolbar 外观由 {@link ToolbarConfig} 命令式套用
 * （对齐原 DataBinding {@code @{toolbarConfig.*}}）。
 * </p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2.2.1 直接迁为 ViewBinding
 */
public abstract class BaseSearchTitleActivity<VM extends BaseViewModel, VB extends ViewBinding>
        extends BaseVbActivity<VM, VB> {

    protected BaseActivityTitleSearchBinding searchBinding;

    protected MutableLiveData<String> keywordsLiveData = new MutableLiveData<>();

    @Override
    protected boolean hasToolBar() {
        // 使用独立 search 外壳，不走 base_activity_constraint
        return false;
    }

    @Override
    protected void initToolbar() {
        searchBinding = BaseActivityTitleSearchBinding.inflate(getLayoutInflater());
        setContentView(searchBinding.getRoot());

        ToolbarConfig config = createdToolbarConfig();
        applySearchShellConfig(config);
        applySearchToolbarHeight(config);

        binding = inflateBinding(getLayoutInflater(), searchBinding.searcherTitleContainer, true);

        if (shouldApplyEdgeToEdge()) {
            // 正文只吃导航栏；状态栏由 MaterialToolbar insets 承担
            EdgeToEdgeHelper.applyNavigationBarInsets(
                    searchBinding.searcherTitleContainer, shouldAdjustBottomForIme());
        }

        searchBinding.searchToolBar.setNavigationOnClickListener(
                v -> getOnBackPressedDispatcher().onBackPressed());
    }

    /**
     * 将原布局 DataBinding 表达式改为命令式赋值，契约与 ToolbarConfig 字段一致。
     */
    protected void applySearchShellConfig(@NonNull ToolbarConfig config) {
        searchBinding.searchToolBar.setBackgroundColor(
                ContextCompat.getColor(this, config.getBgColor()));
        ToolbarConfig.bindNavigationIcon(
                searchBinding.searchToolBar,
                config.isShowBackButton(),
                config.getBackIconRes(),
                ContextCompat.getColor(this, config.getBackIconColor()));
        ToolbarConfig.bindToolbarElevationDp(
                searchBinding.searchToolBar, config.getElevationDp());
        CharSequence hint = config.getTitleHint();
        searchBinding.inputEdit.setHint(hint == null ? "" : hint);
        searchBinding.tvSearch.setTextColor(
                ContextCompat.getColor(this, config.getTextColor()));
    }

    /**
     * 将 {@link ToolbarConfig#getHeight()} 应用到搜索 MaterialToolbar；Edge-to-Edge 时叠加状态栏高度。
     */
    protected void applySearchToolbarHeight(ToolbarConfig config) {
        if (searchBinding == null || config == null) {
            return;
        }
        int height = config.getHeight();
        boolean customHeight = config.hasCustomHeight();
        if (shouldApplyEdgeToEdge()) {
            EdgeToEdgeHelper.applyToolbarInsets(searchBinding.searchToolBar, height, customHeight,
                    config.isKeepStatusBarHeight());
        } else {
            EdgeToEdgeHelper.applyToolbarHeight(searchBinding.searchToolBar, height, customHeight);
        }
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        searchBinding.inputEdit.setOnInputSubmitListener(onInputSubmitListener);
        searchBinding.tvSearch.setOnClickListener(onSearchClickListener);
    }

    protected View.OnClickListener onSearchClickListener = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            keywordsLiveData.setValue(searchBinding.inputEdit.getText() == null
                    ? null
                    : searchBinding.inputEdit.getText().toString());
        }
    };

    protected CustomSearchEditText.OnInputSubmitListener onInputSubmitListener =
            new CustomSearchEditText.OnInputSubmitListener() {
                @Override
                public void onInputSubmit(String query) {
                    keywordsLiveData.setValue(query);
                }

                @Override
                public void onInputClear() {
                    keywordsLiveData.setValue(null);
                }
            };

    /**
     * 默认主题色背景 + onPrimary 返回/文字。
     * 状态栏图标由 {@link ToolbarConfig#applyStatusBar()} 按背景亮度自动决定。
     * 子类可 override 后链式改 hint、字号等，末尾保留 {@link ToolbarConfig#applyStatusBar()}。
     */
    @Override
    public ToolbarConfig createdToolbarConfig() {
        return new ToolbarConfig(this)
                .setTitle(setTitleBar())
                .setTitleHint(getSearchHint())
                .setTextColor(R.color.onPrimary)
                .setBackIconRes(R.drawable.icon_fh)
                .setBgColor(R.color.themeColor)
                .setShowBackButton(true)
                .applyStatusBar();
    }

    /**
     * 搜索框默认 hint；子类可 override。
     */
    protected String getSearchHint() {
        return getString(R.string.please_enter);
    }

    public MutableLiveData<String> getKeywordsLiveData() {
        return keywordsLiveData;
    }
}
