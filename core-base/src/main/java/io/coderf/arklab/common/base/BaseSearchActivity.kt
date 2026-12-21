package io.coderf.arklab.common.base

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.lifecycle.MutableLiveData
import com.google.android.material.textview.MaterialTextView
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.common.databinding.BaseSearchActivityBinding
import io.coderf.arklab.common.widget.customview.CustomSearchEditText

/**
 * 搜索页 Activity 基类（ViewBinding）。
 *
 * 壳布局 [R.layout.base_search_activity]；子类一般只需消费 [keywordsLiveData]，
 * 并可往 [addMenuView] 加筛选入口。
 *
 * @param VM ViewModel 类型
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
abstract class BaseSearchActivity<VM : BaseViewModel> :
    BaseVbActivity<VM, BaseSearchActivityBinding>(),
    View.OnClickListener,
    CustomSearchEditText.OnInputSubmitListener {

    /** 当前搜索关键字；清空时为 null。 */
    val keywordsLiveData = MutableLiveData<String>()

    override fun initView(savedInstanceState: Bundle?) {
        binding.searchView.inputSearch.setOnInputSubmitListener(this)
        binding.searchView.search.setOnClickListener(this)
    }

    /**
     * 给 search 添加子菜单。
     *
     * @param hint item 提示文字
     * @param onClickListener 点击事件回调
     */
    fun addMenuView(hint: String, onClickListener: View.OnClickListener) {
        val view = LayoutInflater.from(this).inflate(R.layout.option_item, null)
        binding.searchView.llMenu.addView(view)
        val tvOptionMenu = view.findViewById<MaterialTextView>(R.id.tv_option_menu)
        tvOptionMenu.hint = hint
        tvOptionMenu.setOnClickListener(onClickListener)
    }

    override fun onClick(v: View) {
        if (R.id.search == v.id) {
            keywordsLiveData.value = binding.searchView.inputSearch.text?.toString()
        }
    }

    override fun onInputSubmit(query: String) {
        keywordsLiveData.value = query
    }

    override fun onInputClear() {
        keywordsLiveData.value = null
    }
}
