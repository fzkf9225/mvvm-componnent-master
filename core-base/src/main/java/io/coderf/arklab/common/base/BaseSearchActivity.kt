package io.coderf.arklab.common.base;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import com.google.android.material.textview.MaterialTextView;

import androidx.lifecycle.MutableLiveData;

import io.coderf.arklab.common.R;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.databinding.BaseSearchActivityBinding;
import io.coderf.arklab.common.widget.customview.CustomSearchEditText;

/**
 * 搜索页 Activity 基类（ViewBinding）。
 * <p>
 * 壳布局 {@link R.layout#base_search_activity}；子类一般只需消费
 * {@link #getKeywordsLiveData()}，并可往 {@link #addMenuView} 加筛选入口。
 * </p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2.2.1 直接迁为 ViewBinding
 */
public abstract class BaseSearchActivity<VM extends BaseViewModel>
        extends BaseVbActivity<VM, BaseSearchActivityBinding>
        implements View.OnClickListener, CustomSearchEditText.OnInputSubmitListener {

    private final MutableLiveData<String> keywordsLiveData = new MutableLiveData<>();

    public MutableLiveData<String> getKeywordsLiveData() {
        return keywordsLiveData;
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        binding.searchView.inputSearch.setOnInputSubmitListener(this);
        binding.searchView.search.setOnClickListener(this);
    }

    /**
     * 给 search 添加子菜单。
     *
     * @param hint            item 提示文字
     * @param onClickListener 点击事件回调
     */
    public void addMenuView(String hint, View.OnClickListener onClickListener) {
        View view = LayoutInflater.from(this).inflate(R.layout.option_item, null);
        binding.searchView.llMenu.addView(view);
        MaterialTextView tvOptionMenu = view.findViewById(R.id.tv_option_menu);
        tvOptionMenu.setHint(hint);
        tvOptionMenu.setOnClickListener(onClickListener);
    }

    @Override
    public void onClick(View v) {
        if (R.id.search == v.getId()) {
            keywordsLiveData.setValue(binding.searchView.inputSearch.getText() == null
                    ? null
                    : binding.searchView.inputSearch.getText().toString());
        }
    }

    @Override
    public void onInputSubmit(String query) {
        keywordsLiveData.setValue(query);
    }

    @Override
    public void onInputClear() {
        keywordsLiveData.setValue(null);
    }
}
